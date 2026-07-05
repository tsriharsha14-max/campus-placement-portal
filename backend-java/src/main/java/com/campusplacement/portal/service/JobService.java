package com.campusplacement.portal.service;

import com.campusplacement.portal.dto.JobRequest;
import com.campusplacement.portal.entity.Job;
import com.campusplacement.portal.exception.ApiException;
import com.campusplacement.portal.repository.JobRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class JobService {

    private final JobRepository jobRepo;

    public Page<Job> search(String q, String location, String jobType, String status, Pageable p) {
        return jobRepo.search(nullIfBlank(q), nullIfBlank(location), nullIfBlank(jobType), nullIfBlank(status), p);
    }

    public Job get(Long id) {
        return jobRepo.findById(id).orElseThrow(() -> new ApiException(404, "Job not found"));
    }

    @Transactional
    public Job create(JobRequest r) { return jobRepo.save(mapNew(r)); }

    @Transactional
    public Job update(Long id, JobRequest r) {
        Job j = get(id);
        apply(j, r);
        return jobRepo.save(j);
    }

    @Transactional
    public void delete(Long id) {
        if (!jobRepo.existsById(id)) throw new ApiException(404, "Job not found");
        jobRepo.deleteById(id);
    }

    @Transactional
    public Job close(Long id) {
        Job j = get(id);
        j.setStatus("CLOSED");
        return jobRepo.save(j);
    }

    private Job mapNew(JobRequest r) {
        Job j = new Job();
        apply(j, r);
        if (j.getStatus() == null || j.getStatus().isBlank()) j.setStatus("OPEN");
        return j;
    }

    private void apply(Job j, JobRequest r) {
        j.setTitle(r.getTitle());
        j.setCompanyName(r.getCompanyName());
        j.setLocation(r.getLocation());
        j.setJobType(r.getJobType());
        j.setPackageOffered(r.getPackageOffered());
        j.setMinCgpa(r.getMinCgpa());
        j.setEligibleBranches(r.getEligibleBranches());
        j.setEligibleYear(r.getEligibleYear());
        j.setRequiredSkills(r.getRequiredSkills());
        j.setDescription(r.getDescription());
        j.setResponsibilities(r.getResponsibilities());
        j.setVacancies(r.getVacancies());
        j.setDeadline(r.getDeadline());
        if (r.getStatus() != null) j.setStatus(r.getStatus());
    }

    private String nullIfBlank(String s) { return (s == null || s.isBlank()) ? null : s; }
}
