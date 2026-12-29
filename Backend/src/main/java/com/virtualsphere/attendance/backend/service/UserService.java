package com.virtualsphere.attendance.backend.service;

import com.virtualsphere.attendance.backend.dto.UserRequest;
import com.virtualsphere.attendance.backend.exception.DuplicateResourceException;
import com.virtualsphere.attendance.backend.exception.ResourceNotFoundException;
import com.virtualsphere.attendance.backend.model.Role;
import com.virtualsphere.attendance.backend.model.User;
import com.virtualsphere.attendance.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final int MIN_PASSWORD = 6;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public List<User> findAll() {
        return userRepository.findAll();
    }

    @Transactional
    public User create(UserRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new IllegalArgumentException("Password is required when creating a user");
        }
        return apply(new User(), request);
    }

    @Transactional
    public User update(Long id, UserRequest request) {
        User user = find(id);
        if (request.role() != Role.ADMIN || !request.active()) {
            requireAnotherAdmin(user);
        }
        return apply(user, request);
    }

    private User apply(User user, UserRequest r) {
        String username = r.username().trim();
        userRepository.findByUsernameIgnoreCase(username).filter(other -> !other.getId().equals(user.getId()))
                .ifPresent(other -> {
                    throw new DuplicateResourceException("Username already exists: " + username);
                });
        user.setUsername(username);
        if (r.password() != null && !r.password().isBlank()) {
            if (r.password().length() < MIN_PASSWORD) {
                throw new IllegalArgumentException("The password must be at least " + MIN_PASSWORD + " characters.");
            }
            user.setPassword(passwordEncoder.encode(r.password()));
        }
        user.setFullName(r.fullName() == null ? null : r.fullName().trim());
        user.setRole(r.role());
        user.setActive(r.active());
        return userRepository.save(user);
    }

    @Transactional
    public void delete(Long id) {
        User user = find(id);
        requireAnotherAdmin(user);
        userRepository.delete(user);
    }

    /** Nobody could manage the system any more without an active administrator. */
    private void requireAnotherAdmin(User user) {
        if (user.getRole() == Role.ADMIN && user.isActive()
                && userRepository.countByRoleAndActiveTrue(Role.ADMIN) <= 1) {
            throw new IllegalArgumentException("This is the only active administrator account.");
        }
    }

    private User find(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }
}
