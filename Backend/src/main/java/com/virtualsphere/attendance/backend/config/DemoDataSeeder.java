package com.virtualsphere.attendance.backend.config;

import com.virtualsphere.attendance.backend.model.*;
import com.virtualsphere.attendance.backend.repository.*;
import com.virtualsphere.attendance.backend.service.OfficeCalendar;
import com.virtualsphere.attendance.backend.service.OfficeService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Random;

/** "demo" profile only: invented employees and about two months of door passes, up to the current time. */
@Component
@Order(2)
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
@RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {

    private static final String[][] PEOPLE = {
            {"Aarav Mehta", "Software", "Software Engineer"}, {"Diya Sharma", "Software", "Team Lead"},
            {"Kabir Rao", "Hardware", "RFID Engineer"}, {"Meera Iyer", "Accounts", "Accountant"},
            {"Rohan Gupta", "Sales", "Sales Executive"}, {"Sneha Patil", "HR", "HR Executive"},
            {"Vikram Nair", "Hardware", "Technician"}, {"Zoya Khan", "Sales", "Sales Manager"}};
    private static final String[] REASONS = {"Client meeting", "Bank work", "Lunch outside", "Courier pickup",
            "Doctor appointment", null, null};

    private final EmployeeRepository employeeRepository;
    private final PassRepository passRepository;
    private final OfficeHoursRepository officeHoursRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final OfficeService officeService;

    @Override
    @Transactional
    public void run(String... args) {
        if (employeeRepository.count() > 0) {
            return;
        }
        User boss = new User();
        boss.setUsername("boss");
        boss.setPassword(passwordEncoder.encode("boss123"));
        boss.setFullName("Company Boss");
        boss.setRole(Role.VIEWER);
        userRepository.save(boss);

        LocalDate today = LocalDate.now();
        LocalDate start = today.minusMonths(1).withDayOfMonth(1);
        List<OfficeHours> hours = officeHoursRepository.findAll();
        hours.forEach(h -> h.setEffectiveFrom(start));
        officeHoursRepository.saveAllAndFlush(hours);
        OfficeCalendar calendar = officeService.calendar();
        Random random = new Random(42);

        for (int i = 0; i < PEOPLE.length; i++) {
            Employee e = new Employee();
            e.setEmployeeCode(String.format("VS%03d", i + 1));
            e.setFullName(PEOPLE[i][0]);
            e.setDepartment(PEOPLE[i][1]);
            e.setDesignation(PEOPLE[i][2]);
            e.setEpc(String.format("E2000000DE0000000000%04X", i + 1));
            e.setJoiningDate(start);
            employeeRepository.save(e);
            for (LocalDate day = start; !day.isAfter(today); day = day.plusDays(1)) {
                if (!calendar.on(day).weeklyOffDays().contains(day.getDayOfWeek()) && random.nextInt(100) >= 6) {
                    seedDay(e, day, random);
                }
            }
        }
    }

    private void seedDay(Employee e, LocalDate day, Random random) {
        pass(e, day, LocalTime.of(9, 10).plusSeconds(random.nextInt(45 * 60)), null);
        if (random.nextInt(100) < 55) {
            LocalTime out = LocalTime.of(12, 30).plusSeconds(random.nextInt(150 * 60));
            pass(e, day, out, REASONS[random.nextInt(REASONS.length)]);
            pass(e, day, out.plusSeconds(15 * 60 + random.nextInt(60 * 60)), null);
        }
        if (random.nextInt(100) >= 3) {
            pass(e, day, LocalTime.of(18, 15).plusSeconds(random.nextInt(60 * 60)), null);
        }
    }

    private void pass(Employee e, LocalDate day, LocalTime time, String reason) {
        LocalDateTime at = day.atTime(time);
        if (at.isAfter(LocalDateTime.now())) {
            return;
        }
        Pass p = new Pass();
        p.setEmployee(e);
        p.setPassTime(at);
        p.setWorkDate(day);
        p.setSource(Pass.Source.READER);
        p.setReason(reason);
        passRepository.save(p);
    }
}
