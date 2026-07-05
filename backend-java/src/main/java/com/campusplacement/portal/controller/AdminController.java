package com.campusplacement.portal.controller;

import com.campusplacement.portal.dto.ApplicationStatusUpdateRequest;
import com.campusplacement.portal.dto.JobRequest;
import com.campusplacement.portal.entity.*;
import com.campusplacement.portal.repository.*;
import com.campusplacement.portal.service.ApplicationService;
import com.campusplacement.portal.service.JobService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class AdminController {

    private final StudentRepository studentRepo;
    private final UserRepository userRepo;
    private final JobRepository jobRepo;
    private final ApplicationRepository appRepo;
    private final JobService jobService;
    private final ApplicationService applicationService;

    // ---------- Dashboard ----------
    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalStudents", studentRepo.count());
        m.put("totalJobs", jobRepo.count());
        m.put("openJobs", jobRepo.countByStatus("OPEN"));
        m.put("closedJobs", jobRepo.countByStatus("CLOSED"));
        m.put("totalApplications", appRepo.count());
        m.put("selectedCount", appRepo.countByStatus(ApplicationStatus.SELECTED));
        m.put("shortlistedCount", appRepo.countByStatus(ApplicationStatus.SHORTLISTED));
        m.put("rejectedCount", appRepo.countByStatus(ApplicationStatus.REJECTED));
        return m;
    }

    // ---------- Students ----------
    @GetMapping("/students")
    public Map<String, Object> students(@RequestParam(required = false) String q,
                                        @RequestParam(defaultValue = "0") int page,
                                        @RequestParam(defaultValue = "20") int size) {
        Page<Student> pg = studentRepo.search(
                (q == null || q.isBlank()) ? null : q,
                PageRequest.of(page, size, Sort.by("id").descending()));
        return Map.of("items", pg.map(this::toStudentJson).getContent(),
                      "total", pg.getTotalElements(), "page", page, "size", size);
    }

    @PatchMapping("/students/{id}/active")
    public Map<String, Object> setActive(@PathVariable Long id, @RequestParam boolean active) {
        Student s = studentRepo.findById(id).orElseThrow();
        User u = s.getUser();
        u.setActive(active);
        userRepo.save(u);
        return Map.of("ok", true, "active", active);
    }

    @DeleteMapping("/students/{id}")
    public Map<String, Object> deleteStudent(@PathVariable Long id) {
        Student s = studentRepo.findById(id).orElseThrow();
        studentRepo.delete(s);
        userRepo.delete(s.getUser());
        return Map.of("ok", true);
    }

    // ---------- Jobs CRUD ----------
    @GetMapping("/jobs")
    public Map<String, Object> jobs(@RequestParam(required = false) String q,
                                    @RequestParam(required = false) String status,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "20") int size) {
        Page<Job> pg = jobService.search(q, null, null, status,
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        return Map.of("items", pg.getContent(), "total", pg.getTotalElements(),
                      "page", page, "size", size);
    }

    @PostMapping("/jobs")
    public Job createJob(@Valid @RequestBody JobRequest r) { return jobService.create(r); }

    @PutMapping("/jobs/{id}")
    public Job updateJob(@PathVariable Long id, @Valid @RequestBody JobRequest r) {
        return jobService.update(id, r);
    }

    @DeleteMapping("/jobs/{id}")
    public Map<String, Object> deleteJob(@PathVariable Long id) {
        jobService.delete(id);
        return Map.of("ok", true);
    }

    @PostMapping("/jobs/{id}/close")
    public Job closeJob(@PathVariable Long id) { return jobService.close(id); }

    // ---------- Applications ----------
    @GetMapping("/jobs/{jobId}/applications")
    public Map<String, Object> applicationsByJob(@PathVariable Long jobId,
                                                 @RequestParam(defaultValue = "0") int page,
                                                 @RequestParam(defaultValue = "20") int size) {
        Page<Application> pg = applicationService.byJob(jobId, PageRequest.of(page, size, Sort.by("appliedAt").descending()));
        return Map.of("items", pg.map(this::toApplicationJson).getContent(),
                      "total", pg.getTotalElements(), "page", page, "size", size);
    }

    @PatchMapping("/applications/{id}/status")
    public Map<String, Object> updateStatus(@PathVariable Long id,
                                            @Valid @RequestBody ApplicationStatusUpdateRequest r) {
        Application a = applicationService.updateStatus(id, r);
        return toApplicationJson(a);
    }

    // ---------- helpers ----------
    private Map<String, Object> toStudentJson(Student s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("fullName", s.getUser().getFullName());
        m.put("email", s.getUser().getEmail());
        m.put("active", s.getUser().isActive());
        m.put("rollNumber", s.getRollNumber());
        m.put("branch", s.getBranch());
        m.put("department", s.getDepartment());
        m.put("year", s.getYear());
        m.put("cgpa", s.getCgpa());
        m.put("skills", s.getSkills());
        return m;
    }

    private Map<String, Object> toApplicationJson(Application a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("status", a.getStatus());
        m.put("skillMatch", a.getSkillMatchPercent());
        m.put("appliedAt", a.getAppliedAt());
        m.put("student", Map.of(
                "id", a.getStudent().getId(),
                "fullName", a.getStudent().getUser().getFullName(),
                "rollNumber", a.getStudent().getRollNumber(),
                "cgpa", Optional.ofNullable(a.getStudent().getCgpa()).orElse(null),
                "branch", a.getStudent().getBranch()
        ));
        m.put("job", Map.of("id", a.getJob().getId(),
                            "title", a.getJob().getTitle(),
                            "companyName", a.getJob().getCompanyName()));
        return m;
    }
}
