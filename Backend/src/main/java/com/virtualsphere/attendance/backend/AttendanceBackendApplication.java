package com.virtualsphere.attendance.backend;

import java.util.TimeZone;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class AttendanceBackendApplication {

    static final String DEFAULT_TIMEZONE = "Asia/Kolkata";

    public static void main(String[] args) {
        // Times are stored without a zone, so pin the zone instead of trusting the host clock's setting.
        // Override with the APP_TIMEZONE environment variable.
        String zone = System.getenv().getOrDefault("APP_TIMEZONE", DEFAULT_TIMEZONE);
        TimeZone.setDefault(TimeZone.getTimeZone(zone));
        SpringApplication.run(AttendanceBackendApplication.class, args);
    }
}
