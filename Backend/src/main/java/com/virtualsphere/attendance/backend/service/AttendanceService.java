package com.virtualsphere.attendance.backend.service;

import com.virtualsphere.attendance.backend.dto.*;
import com.virtualsphere.attendance.backend.exception.ResourceNotFoundException;
import com.virtualsphere.attendance.backend.model.Employee;
import com.virtualsphere.attendance.backend.model.OfficeHours;
import com.virtualsphere.attendance.backend.model.Pass;
import com.virtualsphere.attendance.backend.repository.EmployeeRepository;
import com.virtualsphere.attendance.backend.repository.PassRepository;
import com.virtualsphere.attendance.backend.service.DayCalculator.DayResult;
import com.virtualsphere.attendance.backend.service.DayCalculator.MovementKind;
import com.virtualsphere.attendance.backend.service.DayCalculator.Presence;
import com.virtualsphere.attendance.backend.service.DayCalculator.Status;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AttendanceService {

    private static final int RECENT_PASSES = 30;
    private static final Comparator<Employee> BY_NAME =
            Comparator.comparing(Employee::getFullName, String.CASE_INSENSITIVE_ORDER);

    private final EmployeeRepository employeeRepository;
    private final PassRepository passRepository;
    private final OfficeService officeService;
    private final DoorService doorService;

    /** An employee with one result per day of the month. */
    public record EmployeeMonth(Employee employee, List<DayResult> days) {
    }

    // ---- Reading ---------------------------------------------------------------

    public Dashboard dashboard() {
        LocalDateTime now = LocalDateTime.now();
        OfficeCalendar calendar = officeService.calendar();
        LocalDate today = calendar.workDate(now);
        List<Pass> passes = passRepository.findBetween(today, today);
        List<EmployeeDay> days = daily(today, passes, calendar, now);
        OfficeHours hours = calendar.on(today);
        DoorService.Status door = doorService.status();
        return new Dashboard(today, now, calendar.holiday(today) != null
                || hours.weeklyOffDays().contains(today.getDayOfWeek()), calendar.holiday(today),
                OfficeHoursResponse.from(hours), door.online(), door.lastMessageAt(), days.size(),
                count(days, d -> d.presence() == Presence.INSIDE), count(days, d -> d.presence() == Presence.OUTSIDE),
                count(days, d -> d.presence() == Presence.LEFT), count(days, d -> d.status() == Status.LATE),
                count(days, d -> d.status() == Status.NOT_IN), count(days, d -> d.status() == Status.ABSENT),
                days, recent(passes));
    }

    public List<EmployeeDay> daily(LocalDate date) {
        return daily(date, passRepository.findBetween(date, date), officeService.calendar(), LocalDateTime.now());
    }

    private List<EmployeeDay> daily(LocalDate date, List<Pass> passes, OfficeCalendar calendar, LocalDateTime now) {
        Map<Long, List<Pass>> byEmployee = valid(passes).collect(Collectors.groupingBy(p -> p.getEmployee().getId()));
        LocalDate today = calendar.workDate(now);
        return employeeRepository.findAll().stream().sorted(BY_NAME)
                .filter(e -> employedOn(e, date) || byEmployee.containsKey(e.getId()))
                .map(e -> EmployeeDay.of(e, result(e, date, byEmployee.getOrDefault(e.getId(), List.of()), calendar,
                        now, today)))
                .toList();
    }

    public DayDetail dayDetail(Long employeeId, LocalDate date) {
        Employee employee = employee(employeeId);
        List<Pass> passes = passRepository.findForEmployee(employeeId, date, date);
        OfficeCalendar calendar = officeService.calendar();
        LocalDateTime now = LocalDateTime.now();
        DayResult day = result(employee, date, valid(passes).toList(), calendar, now, calendar.workDate(now));
        Map<Long, String> directions = directions(passes);
        return new DayDetail(EmployeeDay.of(employee, day),
                passes.stream().map(p -> PassResponse.of(p, directions.get(p.getId()))).toList());
    }

    /** Every employee who worked here in the month (or only {@code employeeId}), with all its days. */
    public List<EmployeeMonth> month(YearMonth month, Long employeeId) {
        LocalDate from = month.atDay(1);
        LocalDate to = month.atEndOfMonth();
        List<Pass> passes = employeeId == null ? passRepository.findBetween(from, to)
                : passRepository.findForEmployee(employeeId, from, to);
        Map<Long, Map<LocalDate, List<Pass>>> grouped = valid(passes).collect(Collectors.groupingBy(
                p -> p.getEmployee().getId(), Collectors.groupingBy(Pass::getWorkDate)));
        List<Employee> employees = employeeId == null ? employeeRepository.findAll() : List.of(employee(employeeId));
        OfficeCalendar calendar = officeService.calendar();
        LocalDateTime now = LocalDateTime.now();
        LocalDate today = calendar.workDate(now);

        List<EmployeeMonth> months = new ArrayList<>();
        for (Employee e : employees.stream().sorted(BY_NAME).toList()) {
            boolean employed = !e.getJoiningDate().isAfter(to) && (e.getLeftOn() == null || !e.getLeftOn().isBefore(from));
            if (employeeId == null && !employed && !grouped.containsKey(e.getId())) {
                continue;
            }
            Map<LocalDate, List<Pass>> own = grouped.getOrDefault(e.getId(), Map.of());
            months.add(new EmployeeMonth(e, from.datesUntil(to.plusDays(1))
                    .map(d -> result(e, d, own.getOrDefault(d, List.of()), calendar, now, today)).toList()));
        }
        return months;
    }

    public List<MonthlySummary> monthlySummaries(YearMonth month) {
        return month(month, null).stream().map(AttendanceService::summarize).toList();
    }

    public static MonthlySummary summarize(EmployeeMonth m) {
        int present = 0, absent = 0, late = 0, early = 0, missingExit = 0, extra = 0, trips = 0, worked = 0, outside = 0;
        for (DayResult d : m.days()) {
            if (d.attended()) {
                if (d.dayOff()) {
                    extra++;
                } else {
                    present++;
                }
            } else if (d.status() == Status.ABSENT) {
                absent++;
            }
            late += d.status() == Status.LATE ? 1 : 0;
            early += d.earlyMinutes() > 0 ? 1 : 0;
            missingExit += d.exitMissing() ? 1 : 0;
            trips += (int) d.movements().stream().filter(x -> x.kind() != MovementKind.LEFT_EARLY).count();
            worked += d.workedMinutes();
            outside += d.outsideMinutes();
        }
        Employee e = m.employee();
        int attended = present + extra;
        return new MonthlySummary(e.getId(), e.getEmployeeCode(), e.getFullName(), e.getDepartment(), present + absent,
                present, absent, late, early, missingExit, extra, trips, worked, attended == 0 ? 0 : worked / attended,
                outside);
    }

    // ---- Corrections -------------------------------------------------------------

    @Transactional
    public DayDetail addPass(AddPassRequest r, String username) {
        Employee employee = employee(r.employeeId());
        OfficeCalendar calendar = officeService.calendar();
        LocalDateTime time = r.date().atTime(r.time());
        if (calendar.workDate(time).isBefore(r.date())) {
            time = time.plusDays(1); // e.g. 00:30 on the working day that started the evening before
        }
        if (time.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("This time is still in the future.");
        }
        if (passRepository.findForEmployee(employee.getId(), r.date(), r.date()).stream()
                .map(Pass::getPassTime).anyMatch(time::equals)) {
            throw new IllegalArgumentException("There is already an entry at this time.");
        }
        Pass pass = new Pass();
        pass.setEmployee(employee);
        pass.setPassTime(time);
        pass.setWorkDate(r.date());
        pass.setSource(Pass.Source.MANUAL);
        pass.setReason(blankToNull(r.reason()));
        markEdited(pass, username);
        passRepository.save(pass);
        return dayDetail(employee.getId(), r.date());
    }

    @Transactional
    public DayDetail updatePass(Long passId, UpdatePassRequest r, String username) {
        Pass pass = passRepository.findById(passId)
                .orElseThrow(() -> new ResourceNotFoundException("Entry not found: " + passId));
        if (r.reason() != null) {
            pass.setReason(blankToNull(r.reason()));
        }
        if (r.ignored() != null) {
            pass.setIgnored(r.ignored());
        }
        markEdited(pass, username);
        passRepository.save(pass);
        return dayDetail(pass.getEmployee().getId(), pass.getWorkDate());
    }

    private static void markEdited(Pass pass, String username) {
        pass.setEditedBy(username);
        pass.setEditedAt(LocalDateTime.now().withNano(0));
    }

    // ---- Helpers -----------------------------------------------------------------

    private static DayResult result(Employee e, LocalDate date, List<Pass> passes, OfficeCalendar calendar,
                                    LocalDateTime now, LocalDate today) {
        return DayCalculator.calculate(date, passes, calendar.on(date), calendar.holiday(date), employedOn(e, date), now,
                today);
    }

    private static boolean employedOn(Employee e, LocalDate date) {
        return !date.isBefore(e.getJoiningDate()) && (e.getLeftOn() == null || !date.isAfter(e.getLeftOn()));
    }

    private static java.util.stream.Stream<Pass> valid(List<Pass> passes) {
        return passes.stream().filter(p -> !p.isIgnored());
    }

    /** Pass id -> IN / OUT, from each pass's position in the employee's day. Expects passes in time order. */
    private static Map<Long, String> directions(List<Pass> passes) {
        Map<Long, Integer> position = new HashMap<>();
        Map<Long, String> directions = new HashMap<>();
        valid(passes).forEach(p -> directions.put(p.getId(),
                position.merge(p.getEmployee().getId(), 1, Integer::sum) % 2 == 1 ? "IN" : "OUT"));
        return directions;
    }

    private static List<Dashboard.RecentPass> recent(List<Pass> passes) {
        Map<Long, String> directions = directions(passes);
        List<Pass> newest = new ArrayList<>(valid(passes).toList());
        Collections.reverse(newest);
        return newest.stream().limit(RECENT_PASSES).map(p -> new Dashboard.RecentPass(p.getPassTime(),
                p.getEmployee().getFullName(), p.getEmployee().getDepartment(), directions.get(p.getId()),
                p.getSource().name(), p.getReason())).toList();
    }

    private static int count(List<EmployeeDay> days, java.util.function.Predicate<DayResult> test) {
        return (int) days.stream().map(EmployeeDay::day).filter(test).count();
    }

    private Employee employee(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found: " + id));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }
}
