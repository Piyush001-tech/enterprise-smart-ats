package com.smartats.enterprise.service;

import com.smartats.enterprise.dto.ResumeDTO;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface ResumeService {

    ResumeDTO uploadResume(Long candidateId, MultipartFile file);

    ResumeDTO getResumeById(Long id);

    List<ResumeDTO> getResumesByCandidate(Long candidateId);

    void deleteResume(Long id);
}
