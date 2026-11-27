package com.smartats.enterprise.service;

import com.smartats.enterprise.dto.JobDTO;
import java.util.List;

public interface JobService {

    JobDTO createJob(JobDTO jobDTO);

    JobDTO getJobById(Long id);

    List<JobDTO> getAllJobs();

    List<JobDTO> getActiveJobs();

    JobDTO updateJob(Long id, JobDTO jobDTO);

    void deleteJob(Long id);
}
