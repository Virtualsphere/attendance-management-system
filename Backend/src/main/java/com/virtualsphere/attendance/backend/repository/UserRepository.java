package com.virtualsphere.attendance.backend.repository;

import com.virtualsphere.attendance.backend.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import com.virtualsphere.attendance.backend.model.Role;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsernameIgnoreCase(String username);

    long countByRoleAndActiveTrue(Role role);
}
