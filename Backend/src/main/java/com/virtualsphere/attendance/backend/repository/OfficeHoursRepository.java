package com.virtualsphere.attendance.backend.repository;

import com.virtualsphere.attendance.backend.model.OfficeHours;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface OfficeHoursRepository extends JpaRepository<OfficeHours, Long> {

    List<OfficeHours> findAllByOrderByEffectiveFromAsc();

    Optional<OfficeHours> findByEffectiveFrom(LocalDate effectiveFrom);
}
