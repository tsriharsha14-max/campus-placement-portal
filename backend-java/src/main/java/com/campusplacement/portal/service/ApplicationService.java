package com.campusplacement.portal.service;

import com.campusplacement.portal.dto.ApplicationStatusUpdateRequest;
import com.campusplacement.portal.entity.*;
import com.campusplacement.portal.exception.ApiException;
import com.campusplacement.portal.repository.ApplicationRepository;
import com.campusplacement.portal.repository.JobRepository;
import com.campusplacement.portal.util.SkillUtil;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class ApplicationService {

    private final ApplicationRepository appRepo;
    private final JobRepository jobRepo;

    /** Business-rule eligibility check. */
    public String eligibility(Student s, Job j) {
        if (!"OPEN".equalsIgnoreCase(j.getStatus())) return "Job is closed.";
        if (j.getDeadline() != null && j.getDeadline().isBefore(LocalDate.now()))
            return "Deadline has passed.";
        if (j.getMinCgpa() != null && (s.getCgpa() == null || s.getCgpa().compareTo(j.getMinCgpa()) < 0))
            return "Minimum CGPA required: " + j.getMinCgpa();
        if (j.getEligibleYear() != null && s.getYear() != null && !j.getEligibleYear().equals(s.getYear()))
            return "Eligible year is " + j.getEligibleYear();
        if (j.getEligibleBranches() != null && !j.getEligibleBranches().isBlank()) {
            String br = s.getBranch() == null ? "" : s.getBranch().toLowerCase(Locale.ROOT);
            boolean ok = false;
            for (String b : j.getEligibleBranches().split(",")) {
                if (b.trim().toLowerCase(Locale.ROOT).equals(br)) { ok = true; break; }
            }
            if (!ok) return "Your branch is not eligible.";
        }
        return null; // eligible
    }

    @Transactional
    public Application apply(Student s, Long jobId) {
        Job j = jobRepo.findById(jobId).orElseThrow(() -> new ApiException(404, "Job not found"));
        String reason = eligibility(s, j);
        if (reason != null) throw new ApiException(400, "You are not eligible. " + reason);
        appRepo.findByStudentIdAndJobId(s.getId(), j.getId()).ifPresent(a -> {
            throw new ApiException(409, "Already applied");
        });
        Application a = Application.builder()
                .student(s).job(j)
                .status(ApplicationStatus.APPLIED)
                .skillMatchPercent(SkillUtil.matchPercent(j.getRequiredSkills(), s.getSkills()))
                .build();
        return appRepo.save(a);
    }

    @Transactional
    public void withdraw(Student s, Long applicationId) {
        Application a = appRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException(404, "Application not found"));
        if (!a.getStudent().getId().equals(s.getId()))
            throw new ApiException(403, "Not your application");
        if (a.getStatus() == ApplicationStatus.SELECTED || a.getStatus() == ApplicationStatus.REJECTED)
            throw new ApiException(400, "Cannot withdraw once final decision is made");
        Job j = a.getJob();
        if (j.getDeadline() != null && j.getDeadline().isBefore(LocalDate.now()))
            throw new ApiException(400, "Deadline has passed");
        a.setStatus(ApplicationStatus.WITHDRAWN);
        appRepo.save(a);
    }

    public List<Application> byStudent(Long studentId) {
        return appRepo.findByStudentIdOrderByAppliedAtDesc(studentId);
    }

    public Page<Application> byJob(Long jobId, Pageable p) {
        return appRepo.findByJobId(jobId, p);
    }

    @Transactional
    public Application updateStatus(Long applicationId, ApplicationStatusUpdateRequest req) {
        Application a = appRepo.findById(applicationId)
                .orElseThrow(() -> new ApiException(404, "Application not found"));
        a.setStatus(req.getStatus());
        if (req.getNote() != null) a.setNote(req.getNote());
        return appRepo.save(a);
    }

    /** Simple check: eligible = OPEN + CGPA + branch + year all pass. */
    public boolean isEligibleForStudent(Student s, Job j) {
        return eligibility(s, j) == null;
    }

    public BigDecimal safeCgpa(BigDecimal c) { return c == null ? BigDecimal.ZERO : c; }
}
