package com.smartats.enterprise.service.impl;

import com.smartats.enterprise.dto.ApplicationDTO;
import com.smartats.enterprise.exception.DuplicateApplicationException;
import com.smartats.enterprise.entity.Application;
import com.smartats.enterprise.entity.Candidate;
import com.smartats.enterprise.entity.Job;
import com.smartats.enterprise.repository.ApplicationRepository;
import com.smartats.enterprise.repository.CandidateRepository;
import com.smartats.enterprise.repository.JobRepository;
import com.smartats.enterprise.service.ApplicationService;
import com.smartats.enterprise.service.ResumeAnalysisService;
import com.smartats.enterprise.repository.ResumeRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class ApplicationServiceImpl implements ApplicationService {

    private final ApplicationRepository applicationRepository;
    private final CandidateRepository candidateRepository;
    private final JobRepository jobRepository;
    private final ResumeRepository resumeRepository;
    private final ResumeAnalysisService resumeAnalysisService;

    public ApplicationServiceImpl(
            ApplicationRepository applicationRepository,
            CandidateRepository candidateRepository,
            JobRepository jobRepository,
            ResumeRepository resumeRepository,
            ResumeAnalysisService resumeAnalysisService) {
        this.applicationRepository = applicationRepository;
        this.candidateRepository = candidateRepository;
        this.jobRepository = jobRepository;
        this.resumeRepository = resumeRepository;
        this.resumeAnalysisService = resumeAnalysisService;
    }

    @Override
    public ApplicationDTO createApplication(ApplicationDTO dto) {

        Candidate candidate = candidateRepository.findById(dto.getCandidateId())
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found"));

        Job job = jobRepository.findById(dto.getJobId())
                .orElseThrow(() -> new IllegalArgumentException("Job not found"));

        if (!job.isActive()) {
            throw new IllegalArgumentException("This job is not active");
        }

        if (applicationRepository.existsByCandidateAndJob(candidate, job)) {
            throw new DuplicateApplicationException("You have already applied for this job");
        }

        var resume = resumeRepository
                .findFirstByCandidateOrderByUploadedAtDesc(candidate)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Please upload a resume before applying"));

        double calculatedMatchScore = resumeAnalysisService
                .analyzeResume(resume.getId(), job.getId())
                .getMatchPercentage();

        Application application = new Application();
        application.setCandidate(candidate);
        application.setJob(job);
        application.setStatus("APPLIED");
        application.setMatchScore(calculatedMatchScore);

        return convertToDTO(applicationRepository.save(application));
    }

    @Override
    @Transactional(readOnly = true)
    public ApplicationDTO getApplicationById(Long id) {

        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));

        return convertToDTO(application);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationDTO> getAllApplications() {
        return applicationRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationDTO> getApplicationsByCandidate(Long candidateId) {

        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found"));

        return applicationRepository.findByCandidate(candidate)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ApplicationDTO> getApplicationsByJob(Long jobId) {

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found"));

        return applicationRepository.findByJob(job)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    public ApplicationDTO updateApplicationStatus(Long id, String status) {

        Application application = applicationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));

        application.setStatus(status);

        return convertToDTO(applicationRepository.save(application));
    }

    @Override
    public void deleteApplication(Long id) {

        if (!applicationRepository.existsById(id)) {
            throw new IllegalArgumentException("Application not found");
        }

        applicationRepository.deleteById(id);
    }

    private ApplicationDTO convertToDTO(Application application) {

        ApplicationDTO dto = new ApplicationDTO();

        dto.setId(application.getId());
        dto.setCandidateId(application.getCandidate().getId());
        dto.setJobId(application.getJob().getId());
        dto.setStatus(application.getStatus());
        dto.setMatchScore(application.getMatchScore());
        dto.setAppliedAt(application.getAppliedAt());

        return dto;
    }
}
