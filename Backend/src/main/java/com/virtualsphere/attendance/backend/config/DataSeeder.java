package com.virtualsphere.attendance.backend.config;

import com.virtualsphere.attendance.backend.model.OfficeHours;
import com.virtualsphere.attendance.backend.model.Role;
import com.virtualsphere.attendance.backend.model.User;
import com.virtualsphere.attendance.backend.repository.OfficeHoursRepository;
import com.virtualsphere.attendance.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** First start on an empty database: the admin / admin123 login and default office hours (09:30 - 18:30). */
@Component
@Order(1)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final UserRepository userRepository;
    private final OfficeHoursRepository officeHoursRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(UserRepository userRepository, OfficeHoursRepository officeHoursRepository,
                      PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.officeHoursRepository = officeHoursRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        if (officeHoursRepository.count() == 0) {
            OfficeHours hours = new OfficeHours();
            hours.setEffectiveFrom(LocalDate.now());
            officeHoursRepository.save(hours);
        }
        // Only on an empty database: a renamed or removed "admin" must not come back with a known password.
        if (userRepository.count() == 0) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setFullName("System Administrator");
            admin.setRole(Role.ADMIN);
            admin.setActive(true);
            userRepository.save(admin);
            log.info("Seeded default admin user (username: admin / password: admin123). Please change it after first login.");
        }
    }
}
