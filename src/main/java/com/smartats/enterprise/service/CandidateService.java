package com.smartats.enterprise.service;

import com.smartats.enterprise.dto.CandidateDTO;
import java.util.List;

public interface CandidateService {

    CandidateDTO createCandidate(CandidateDTO candidateDTO);

    CandidateDTO getCandidateById(Long id);

    List<CandidateDTO> getAllCandidates();

    CandidateDTO updateCandidate(Long id, CandidateDTO candidateDTO);

    void deleteCandidate(Long id);
}
