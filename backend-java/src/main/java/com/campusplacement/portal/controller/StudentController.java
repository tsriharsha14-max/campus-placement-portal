package com.campusplacement.portal.controller;

import com.campusplacement.portal.dto.StudentProfileUpdateRequest;
import com.campusplacement.portal.entity.Application;
import com.campusplacement.portal.entity.Job;
import com.campusplacement.portal.entity.Student;
import com.campusplacement.portal.service.*;
import com.campusplacement.portal.util.SkillUtil;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

@RestController
@RequestMapping("/api/student")
@PreAuthorize("hasRole('STUDENT')")
@RequiredArgsConstructor
public class StudentController {

    private final CurrentUserService current;
    private final StudentService studentService;
    private final JobService jobService;
    private final ApplicationService applicationService;
    private final FileStorageService fileStorage;

    @GetMapping("/me")
    public Map<String, Object> me(Authentication a) {
        Student s = current.student(a.getName());
        Map<String, Object> out = toStudentJson(s);
        out.put("completion", studentService.completion(s));
        return out;
    }

    @PutMapping("/me")
    public Map<String, Object> updateMe(@Valid @RequestBody StudentProfileUpdateRequest r, Authentication a) {
        Student s = studentService.updateProfile(current.student(a.getName()), r);
        return toStudentJson(s);
    }

    @PostMapping("/me/resume")
    public Map<String, Object> uploadResume(@RequestParam("file") MultipartFile file, Authentication a) {
        Student s = current.student(a.getName());
        s.setResumeUrl(fileStorage.saveResume(file));
        studentService.updateProfile(s, new StudentProfileUpdateRequest());
        return Map.of("resumeUrl", s.getResumeUrl());
    }

    @PostMapping("/me/avatar")
    public Map<String, Object> uploadAvatar(@RequestParam("file") MultipartFile file, Authentication a) {
        Student s = current.student(a.getName());
        s.setProfilePictureUrl(fileStorage.saveProfilePicture(file));
        studentService.updateProfile(s, new StudentProfileUpdateRequest());
        return Map.of("profilePictureUrl", s.getProfilePictureUrl());
    }

    @GetMapping("/jobs")
    public Map<String, Object> jobs(Authentication a,
                                    @RequestParam(required = false) String q,
                                    @RequestParam(required = false) String location,
                                    @RequestParam(required = false) String jobType,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "12") int size) {
        Student s = current.student(a.getName());
        Page<Job> pg = jobService.search(q, location, jobType, "OPEN",
                PageRequest.of(page, size, Sort.by("createdAt").descending()));
        List<Map<String, Object>> items = pg.map(j -> jobJsonForStudent(s, j)).getContent();
        return Map.of("items", items, "total", pg.getTotalElements(), "page", page, "size", size);
    }

    @GetMapping("/jobs/{id}")
    public Map<String, Object> jobDetail(@PathVariable Long id, Authentication a) {
        Student s = current.student(a.getName());
        return jobJsonForStudent(s, jobService.get(id));
    }

    @PostMapping("/jobs/{id}/apply")
    public Map<String, Object> apply(@PathVariable Long id, Authentication a) {
        Student s = current.student(a.getName());
        Application app = applicationService.apply(s, id);
        return toApplicationJson(app);
    }

    @GetMapping("/applications")
    public List<Map<String, Object>> myApps(Authentication a) {
        Student s = current.student(a.getName());
        return applicationService.byStudent(s.getId()).stream().map(this::toApplicationJson).toList();
    }

    @DeleteMapping("/applications/{id}")
    public Map<String, Object> withdraw(@PathVariable Long id, Authentication a) {
        Student s = current.student(a.getName());
        applicationService.withdraw(s, id);
        return Map.of("ok", true);
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard(Authentication a) {
        Student s = current.student(a.getName());
        List<Application> apps = applicationService.byStudent(s.getId());
        long applied = apps.size();
        long shortlisted = apps.stream().filter(x -> x.getStatus().name().equals("SHORTLISTED")).count();
        long selected = apps.stream().filter(x -> x.getStatus().name().equals("SELECTED")).count();
        // count eligible OPEN jobs (best-effort, iterate a small page)
        List<Job> jobs = jobService.search(null, null, null, "OPEN", PageRequest.of(0, 100)).getContent();
        long eligible = jobs.stream().filter(j -> applicationService.isEligibleForStudent(s, j)).count();
        Map<String, Object> out = new HashMap<>();
        out.put("applied", applied);
        out.put("shortlisted", shortlisted);
        out.put("selected", selected);
        out.put("eligibleJobs", eligible);
        out.put("completion", studentService.completion(s));
        out.put("recentApplications", apps.stream().limit(5).map(this::toApplicationJson).toList());
        return out;
    }

    // --- helpers ---
    private Map<String, Object> toStudentJson(Student s) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", s.getId());
        m.put("fullName", s.getUser().getFullName());
        m.put("email", s.getUser().getEmail());
        m.put("rollNumber", s.getRollNumber());
        m.put("mobile", s.getMobile());
        m.put("branch", s.getBranch());
        m.put("department", s.getDepartment());
        m.put("year", s.getYear());
        m.put("cgpa", s.getCgpa());
        m.put("skills", s.getSkills());
        m.put("about", s.getAbout());
        m.put("resumeUrl", s.getResumeUrl());
        m.put("profilePictureUrl", s.getProfilePictureUrl());
        return m;
    }

    private Map<String, Object> jobJsonForStudent(Student s, Job j) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", j.getId());
        m.put("title", j.getTitle());
        m.put("companyName", j.getCompanyName());
        m.put("location", j.getLocation());
        m.put("jobType", j.getJobType());
        m.put("packageOffered", j.getPackageOffered());
        m.put("minCgpa", j.getMinCgpa());
        m.put("eligibleBranches", j.getEligibleBranches());
        m.put("eligibleYear", j.getEligibleYear());
        m.put("requiredSkills", j.getRequiredSkills());
        m.put("description", j.getDescription());
        m.put("responsibilities", j.getResponsibilities());
        m.put("vacancies", j.getVacancies());
        m.put("deadline", j.getDeadline());
        m.put("status", j.getStatus());
        m.put("skillMatch", SkillUtil.matchPercent(j.getRequiredSkills(), s.getSkills()));
        String ineligible = applicationService.eligibility(s, j);
        m.put("eligible", ineligible == null);
        m.put("ineligibleReason", ineligible);
        return m;
    }

    private Map<String, Object> toApplicationJson(Application a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("status", a.getStatus());
        m.put("skillMatch", a.getSkillMatchPercent());
        m.put("appliedAt", a.getAppliedAt());
        m.put("job", Map.of(
                "id", a.getJob().getId(),
                "title", a.getJob().getTitle(),
                "companyName", a.getJob().getCompanyName(),
                "packageOffered", a.getJob().getPackageOffered(),
                "location", a.getJob().getLocation(),
                "deadline", a.getJob().getDeadline()
        ));
        return m;
    }
}
