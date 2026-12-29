package com.virtualsphere.attendance.backend.service;

import com.virtualsphere.attendance.backend.model.DoorReader;
import com.virtualsphere.attendance.backend.model.Employee;
import com.virtualsphere.attendance.backend.model.Pass;
import com.virtualsphere.attendance.backend.repository.DoorReaderRepository;
import com.virtualsphere.attendance.backend.repository.EmployeeRepository;
import com.virtualsphere.attendance.backend.repository.PassRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the door reader's tag reads into passes. A tag in front of the antenna is reported again
 * every half second, so reads count as one walk until the tag was out of range for the configured
 * "repeat" time. Messages are handled one after another, in the order the reader sends them.
 */
@Service
public class DoorService {

    private static final Logger log = LoggerFactory.getLogger(DoorService.class);

    /** The reader sends a heartbeat every 10 seconds. */
    private static final Duration OFFLINE_AFTER = Duration.ofSeconds(45);
    /** Reader timestamps outside this window mean its clock is not set; the arrival time is used instead. */
    private static final Duration MAX_AGE = Duration.ofDays(30);
    private static final Duration MAX_AHEAD = Duration.ofMinutes(2);
    /**
     * After a network outage the reader sends one record per tag with only the first and last time it
     * was seen. When those are this far apart they are two separate walks (e.g. came in, later left).
     */
    private static final Duration SEPARATE_WALKS = Duration.ofMinutes(5);
    private static final int RECENT_LIMIT = 60;

    public enum Outcome { RECORDED, REPEAT, UNKNOWN_TAG, INACTIVE_EMPLOYEE }

    /** A tag record from the reader; first / last seen are epoch milliseconds on the reader's clock. */
    public record TagRead(String epc, Integer antenna, Double rssi, Long firstSeen, Long lastSeen) {
    }

    /** One line of the "recent reads" list on the Door Reader page. */
    public record RecentRead(LocalDateTime time, String epc, String employee, Integer antenna, Double rssi,
                             Outcome outcome) {
    }

    public record Status(boolean online, LocalDateTime lastMessageAt, String lastIp, String readerName) {
    }

    private final DoorReaderRepository doorRepository;
    private final EmployeeRepository employeeRepository;
    private final PassRepository passRepository;
    private final OfficeService officeService;
    private final TransactionTemplate transaction;

    private final Object lock = new Object();
    /** Employee id -> last time the tag was in range. Guarded by lock. */
    private final Map<Long, LocalDateTime> lastSeen = new HashMap<>();
    /** Newest first. Guarded by lock. */
    private final Deque<RecentRead> recent = new ArrayDeque<>();
    private volatile Status status = new Status(false, null, null, null);

    public DoorService(DoorReaderRepository doorRepository, EmployeeRepository employeeRepository,
                       PassRepository passRepository, OfficeService officeService,
                       PlatformTransactionManager transactionManager) {
        this.doorRepository = doorRepository;
        this.employeeRepository = employeeRepository;
        this.passRepository = passRepository;
        this.officeService = officeService;
        this.transaction = new TransactionTemplate(transactionManager);
    }

    // ---- URL token -------------------------------------------------------------

    /** The secret last part of the reader URL; created on first use. */
    public String token() {
        synchronized (lock) {
            return doorRepository.findById(DoorReader.ID).map(DoorReader::getToken).orElseGet(this::renewToken);
        }
    }

    /** Makes the old URL invalid and returns the new token. */
    public String renewToken() {
        synchronized (lock) {
            DoorReader door = doorRepository.findById(DoorReader.ID).orElseGet(DoorReader::new);
            door.setToken(randomToken());
            return doorRepository.save(door).getToken();
        }
    }

    /** Short enough to type into a reader by hand (no look-alike characters), too long to guess. */
    private static String randomToken() {
        String alphabet = "abcdefghjkmnpqrstuvwxyz23456789";
        return new SecureRandom().ints(12, 0, alphabet.length()).mapToObj(i -> alphabet.substring(i, i + 1))
                .collect(java.util.stream.Collectors.joining());
    }

    public boolean isValidToken(String candidate) {
        return MessageDigest.isEqual(token().getBytes(StandardCharsets.UTF_8),
                candidate.getBytes(StandardCharsets.UTF_8));
    }

    // ---- Status ----------------------------------------------------------------

    public void markSeen(String ip, String readerName) {
        status = new Status(true, LocalDateTime.now(), ip, readerName);
    }

    public Status status() {
        Status s = status;
        boolean online = s.lastMessageAt() != null
                && s.lastMessageAt().isAfter(LocalDateTime.now().minus(OFFLINE_AFTER));
        return new Status(online, s.lastMessageAt(), s.lastIp(), s.readerName());
    }

    public List<RecentRead> recentReads() {
        synchronized (lock) {
            return List.copyOf(recent);
        }
    }

    // ---- Reads -----------------------------------------------------------------

    /** Stores the passes in one reader message, all or nothing: on an exception the reader sends it again. */
    public void process(List<TagRead> reads, Instant arrivedAt) {
        if (reads.isEmpty()) {
            return;
        }
        synchronized (lock) {
            Map<Long, LocalDateTime> seenNow = new HashMap<>();
            List<RecentRead> results = new ArrayList<>();
            transaction.executeWithoutResult(tx -> {
                OfficeCalendar calendar = officeService.calendar();
                for (TagRead read : reads) {
                    results.add(handle(read, arrivedAt, calendar, seenNow));
                }
            });
            // Only after the commit, otherwise a re-sent message would be taken for a repeat.
            lastSeen.putAll(seenNow);
            results.forEach(this::remember);
        }
    }

    private RecentRead handle(TagRead read, Instant arrivedAt, OfficeCalendar calendar,
                              Map<Long, LocalDateTime> seenNow) {
        String epc = read.epc().trim().toUpperCase();
        LocalDateTime first = toLocal(read.firstSeen(), arrivedAt);
        LocalDateTime last = toLocal(read.lastSeen(), arrivedAt);
        if (last.isBefore(first)) {
            last = first;
        }
        Employee employee = employeeRepository.findByEpc(epc).orElse(null);
        if (employee == null || !employee.isActive()) {
            return new RecentRead(first, epc, employee == null ? null : employee.getFullName(), read.antenna(),
                    read.rssi(), employee == null ? Outcome.UNKNOWN_TAG : Outcome.INACTIVE_EMPLOYEE);
        }

        LocalDateTime previous = seenNow.getOrDefault(employee.getId(), lastSeen.get(employee.getId()));
        if (previous == null) {
            previous = passRepository.findFirstByEmployeeIdAndSourceOrderByPassTimeDesc(employee.getId(),
                    Pass.Source.READER).map(Pass::getPassTime).orElse(null);
        }
        boolean recorded = record(employee, first, previous, calendar);
        if (Duration.between(first, last).compareTo(SEPARATE_WALKS) >= 0) {
            recorded |= record(employee, last, first, calendar);
        }
        seenNow.put(employee.getId(), previous != null && previous.isAfter(last) ? previous : last);
        return new RecentRead(first, epc, employee.getFullName(), read.antenna(), read.rssi(),
                recorded ? Outcome.RECORDED : Outcome.REPEAT);
    }

    private boolean record(Employee employee, LocalDateTime time, LocalDateTime previous, OfficeCalendar calendar) {
        int gap = calendar.on(time.toLocalDate()).getRepeatSeconds();
        // Reads arrive in order, so anything older than the last sighting is a message the reader sent twice.
        if (previous != null && time.isBefore(previous.plusSeconds(gap))) {
            return false;
        }
        // Also covers a pass the admin already added by hand for this moment.
        if (passRepository.existsByEmployeeIdAndPassTimeBetween(employee.getId(), time.minusSeconds(gap),
                time.plusSeconds(gap))) {
            return false;
        }
        Pass pass = new Pass();
        pass.setEmployee(employee);
        pass.setPassTime(time);
        pass.setWorkDate(calendar.workDate(time));
        pass.setSource(Pass.Source.READER);
        passRepository.save(pass);
        log.info("Door: {} ({}) at {}", employee.getFullName(), employee.getEmployeeCode(), time);
        return true;
    }

    private static LocalDateTime toLocal(Long readerMillis, Instant arrivedAt) {
        Instant time = arrivedAt;
        if (readerMillis != null) {
            Instant claimed = Instant.ofEpochMilli(readerMillis);
            if (claimed.isAfter(arrivedAt.minus(MAX_AGE)) && claimed.isBefore(arrivedAt.plus(MAX_AHEAD))) {
                time = claimed;
            }
        }
        return LocalDateTime.ofInstant(time, ZoneId.systemDefault()).withNano(0);
    }

    /** Keeps one line per tag while it stays in range instead of two per second. */
    private void remember(RecentRead read) {
        if (read.outcome() != Outcome.RECORDED) {
            boolean shown = recent.stream().filter(r -> r.epc().equals(read.epc())).findFirst()
                    .map(r -> read.time().isBefore(r.time().plusSeconds(30))).orElse(false);
            if (shown) {
                return;
            }
        }
        recent.addFirst(read);
        while (recent.size() > RECENT_LIMIT) {
            recent.removeLast();
        }
    }
}
