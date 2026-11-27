package com.smartats.enterprise.service;

import com.smartats.enterprise.dto.ApplicationDTO;
import java.util.List;

public interface ApplicationService {

    ApplicationDTO createApplication(ApplicationDTO applicationDTO);

    ApplicationDTO getApplicationById(Long id);

    List<ApplicationDTO> getAllApplications();

    List<ApplicationDTO> getApplicationsByCandidate(Long candidateId);

    List<ApplicationDTO> getApplicationsByJob(Long jobId);

    ApplicationDTO updateApplicationStatus(Long id, String status);

    void deleteApplication(Long id);
}
