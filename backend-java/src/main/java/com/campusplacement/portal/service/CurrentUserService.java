package com.campusplacement.portal.service;

import com.campusplacement.portal.entity.Student;
import com.campusplacement.portal.entity.User;
import com.campusplacement.portal.exception.ApiException;
import com.campusplacement.portal.repository.StudentRepository;
import com.campusplacement.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class CurrentUserService {

    private final UserRepository userRepo;
    private final StudentRepository studentRepo;

    public User user(String email) {
        return userRepo.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(401, "Not authenticated"));
    }

    public Student student(String email) {
        User u = user(email);
        return studentRepo.findByUserId(u.getId())
                .orElseThrow(() -> new ApiException(404, "Student profile not found"));
    }
}
