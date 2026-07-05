package com.campusplacement.portal.service;

import com.campusplacement.portal.dto.*;
import com.campusplacement.portal.entity.*;
import com.campusplacement.portal.exception.ApiException;
import com.campusplacement.portal.repository.*;
import com.campusplacement.portal.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepo;
    private final StudentRepository studentRepo;
    private final PasswordEncoder encoder;
    private final JwtService jwtService;
    private final AuthenticationManager authManager;

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        if (userRepo.existsByEmailIgnoreCase(req.getEmail()))
            throw new ApiException(409, "Email already registered");
        if (studentRepo.existsByRollNumberIgnoreCase(req.getRollNumber()))
            throw new ApiException(409, "Roll number already registered");

        User user = User.builder()
                .fullName(req.getFullName().trim())
                .email(req.getEmail().trim().toLowerCase())
                .passwordHash(encoder.encode(req.getPassword()))
                .role(Role.STUDENT)
                .active(true)
                .build();
        user = userRepo.save(user);

        Student student = Student.builder()
                .user(user)
                .rollNumber(req.getRollNumber().trim())
                .mobile(req.getMobile())
                .branch(req.getBranch())
                .department(req.getDepartment())
                .year(req.getYear())
                .cgpa(req.getCgpa())
                .build();
        student = studentRepo.save(student);

        return issue(user, student.getId());
    }

    public AuthResponse login(LoginRequest req) {
        authManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getEmail(), req.getPassword()));
        User user = userRepo.findByEmailIgnoreCase(req.getEmail())
                .orElseThrow(() -> new ApiException(401, "Invalid credentials"));
        if (!user.isActive()) throw new ApiException(403, "Account deactivated");
        Long sid = user.getRole() == Role.STUDENT
                ? studentRepo.findByUserId(user.getId()).map(Student::getId).orElse(null)
                : null;
        return issue(user, sid);
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest req) {
        User u = userRepo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(404, "User not found"));
        if (!encoder.matches(req.getCurrentPassword(), u.getPasswordHash()))
            throw new ApiException(400, "Current password is incorrect");
        u.setPasswordHash(encoder.encode(req.getNewPassword()));
        userRepo.save(u);
    }

    /**
     * Simulated password reset (no email integration for MVP): accepts email + newPassword.
     * In production, replace with token-based email flow.
     */
    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        User u = userRepo.findByEmailIgnoreCase(req.getEmail())
                .orElseThrow(() -> new ApiException(404, "No account with that email"));
        u.setPasswordHash(encoder.encode(req.getNewPassword()));
        userRepo.save(u);
    }

    private AuthResponse issue(User user, Long studentId) {
        String token = jwtService.generateToken(user.getEmail(), Map.of(
                "role", user.getRole().name(),
                "userId", user.getId()
        ));
        return AuthResponse.builder()
                .token(token)
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .studentId(studentId)
                .build();
    }
}
