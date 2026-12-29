package com.virtualsphere.attendance.backend.repository;

import com.virtualsphere.attendance.backend.model.DoorReader;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DoorReaderRepository extends JpaRepository<DoorReader, Long> {
}
