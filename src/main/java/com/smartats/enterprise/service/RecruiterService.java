package com.smartats.enterprise.service;

import com.smartats.enterprise.dto.RecruiterDTO;
import java.util.List;

public interface RecruiterService {

    RecruiterDTO createRecruiter(RecruiterDTO recruiterDTO);

    RecruiterDTO getRecruiterById(Long id);

    List<RecruiterDTO> getAllRecruiters();

    RecruiterDTO updateRecruiter(Long id, RecruiterDTO recruiterDTO);

    void deleteRecruiter(Long id);
}
