package com.virtualsphere.attendance.backend.controller;

import com.virtualsphere.attendance.backend.dto.LoginRequest;
import com.virtualsphere.attendance.backend.dto.LoginResponse;
import com.virtualsphere.attendance.backend.model.User;
import com.virtualsphere.attendance.backend.repository.UserRepository;
import com.virtualsphere.attendance.backend.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final JwtService jwtService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        User user = userRepository.findByUsernameIgnoreCase(request.username()).orElseThrow();
        return new LoginResponse(jwtService.generateToken(user), user.getUsername(), user.getFullName(), user.getRole());
    }
}
