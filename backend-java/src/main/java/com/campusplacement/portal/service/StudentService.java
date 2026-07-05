package com.campusplacement.portal.service;

import com.campusplacement.portal.dto.StudentProfileUpdateRequest;
import com.campusplacement.portal.entity.Student;
import com.campusplacement.portal.entity.User;
import com.campusplacement.portal.exception.ApiException;
import com.campusplacement.portal.repository.StudentRepository;
import com.campusplacement.portal.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepo;
    private final UserRepository userRepo;

    @Transactional
    public Student updateProfile(Student s, StudentProfileUpdateRequest req) {
        if (req.getFullName() != null) {
            User u = s.getUser();
            u.setFullName(req.getFullName().trim());
            userRepo.save(u);
        }
        if (req.getMobile() != null) s.setMobile(req.getMobile());
        if (req.getBranch() != null) s.setBranch(req.getBranch());
        if (req.getDepartment() != null) s.setDepartment(req.getDepartment());
        if (req.getYear() != null) s.setYear(req.getYear());
        if (req.getCgpa() != null) s.setCgpa(req.getCgpa());
        if (req.getSkills() != null) s.setSkills(req.getSkills());
        if (req.getAbout() != null) s.setAbout(req.getAbout());
        return studentRepo.save(s);
    }

    /**
     * Compute profile completion percentage across key fields.
     */
    public Map<String, Object> completion(Student s) {
        Map<String, Boolean> checks = new HashMap<>();
        checks.put("personal", nonBlank(s.getUser().getFullName()) && nonBlank(s.getMobile()));
        checks.put("education", s.getBranch() != null && s.getDepartment() != null
                && s.getYear() != null && s.getCgpa() != null);
        checks.put("skills", nonBlank(s.getSkills()));
        checks.put("resume", nonBlank(s.getResumeUrl()));
        checks.put("profilePicture", nonBlank(s.getProfilePictureUrl()));
        checks.put("about", nonBlank(s.getAbout()));
        long done = checks.values().stream().filter(Boolean::booleanValue).count();
        int pct = (int) Math.round((done * 100.0) / checks.size());
        Map<String, Object> out = new HashMap<>();
        out.put("checks", checks);
        out.put("percent", pct);
        return out;
    }

    private boolean nonBlank(String v) { return v != null && !v.isBlank(); }
}
