package com.virtualsphere.attendance.backend.repository;

import com.virtualsphere.attendance.backend.model.Pass;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface PassRepository extends JpaRepository<Pass, Long> {

    @Query("select p from Pass p join fetch p.employee where p.workDate between :from and :to order by p.passTime, p.id")
    List<Pass> findBetween(LocalDate from, LocalDate to);

    @Query("select p from Pass p join fetch p.employee where p.employee.id = :employeeId"
            + " and p.workDate between :from and :to order by p.passTime, p.id")
    List<Pass> findForEmployee(Long employeeId, LocalDate from, LocalDate to);

    Optional<Pass> findFirstByEmployeeIdAndSourceOrderByPassTimeDesc(Long employeeId, Pass.Source source);

    boolean existsByEmployeeIdAndPassTimeBetween(Long employeeId, LocalDateTime from, LocalDateTime to);

    boolean existsByEmployeeId(Long employeeId);
}
