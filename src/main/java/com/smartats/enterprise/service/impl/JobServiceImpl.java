package com.smartats.enterprise.service.impl;

import com.smartats.enterprise.dto.JobDTO;
import com.smartats.enterprise.entity.Job;
import com.smartats.enterprise.repository.JobRepository;
import com.smartats.enterprise.service.JobService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class JobServiceImpl implements JobService {

    private final JobRepository jobRepository;

    public JobServiceImpl(JobRepository jobRepository) {
        this.jobRepository = jobRepository;
    }

    @Override
    public JobDTO createJob(JobDTO dto) {

        Job job = new Job();
        job.setTitle(dto.getTitle());
        job.setDescription(dto.getDescription());
        job.setRequiredSkills(dto.getRequiredSkills());
        job.setMinExperience(dto.getMinExperience());
        job.setLocation(dto.getLocation());
        job.setEmploymentType(dto.getEmploymentType());
        job.setSalaryRange(dto.getSalaryRange());
        job.setActive(true);

        return convertToDTO(jobRepository.save(job));
    }

    @Override
    @Transactional(readOnly = true)
    public JobDTO getJobById(Long id) {

        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job not found"));

        return convertToDTO(job);
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobDTO> getAllJobs() {
        return jobRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<JobDTO> getActiveJobs() {
        return jobRepository.findByActiveTrue()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    public JobDTO updateJob(Long id, JobDTO dto) {

        Job job = jobRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Job not found"));

        job.setTitle(dto.getTitle());
        job.setDescription(dto.getDescription());
        job.setRequiredSkills(dto.getRequiredSkills());
        job.setMinExperience(dto.getMinExperience());
        job.setLocation(dto.getLocation());
        job.setEmploymentType(dto.getEmploymentType());
        job.setSalaryRange(dto.getSalaryRange());
        if (dto.getActive() != null) {
            job.setActive(dto.getActive());
        }

        return convertToDTO(jobRepository.save(job));
    }

    @Override
    public void deleteJob(Long id) {

        if (!jobRepository.existsById(id)) {
            throw new IllegalArgumentException("Job not found");
        }

        jobRepository.deleteById(id);
    }

    private JobDTO convertToDTO(Job job) {

        JobDTO dto = new JobDTO();

        dto.setId(job.getId());
        dto.setTitle(job.getTitle());
        dto.setDescription(job.getDescription());
        dto.setRequiredSkills(job.getRequiredSkills());
        dto.setMinExperience(job.getMinExperience());
        dto.setLocation(job.getLocation());
        dto.setEmploymentType(job.getEmploymentType());
        dto.setSalaryRange(job.getSalaryRange());
        dto.setActive(job.isActive());

        return dto;
    }
}
