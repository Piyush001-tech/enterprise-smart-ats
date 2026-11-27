package com.smartats.enterprise.service.impl;

import com.smartats.enterprise.dto.RecruiterDTO;
import com.smartats.enterprise.entity.Recruiter;
import com.smartats.enterprise.repository.RecruiterRepository;
import com.smartats.enterprise.service.RecruiterService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class RecruiterServiceImpl implements RecruiterService {

    private final RecruiterRepository recruiterRepository;

    public RecruiterServiceImpl(RecruiterRepository recruiterRepository) {
        this.recruiterRepository = recruiterRepository;
    }

    @Override
    public RecruiterDTO createRecruiter(RecruiterDTO dto) {

        if (recruiterRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }

        Recruiter recruiter = new Recruiter();
        recruiter.setFullName(dto.getFullName());
        recruiter.setEmail(dto.getEmail());
        recruiter.setCompanyName(dto.getCompanyName());
        recruiter.setPhone(dto.getPhone());

        return convertToDTO(recruiterRepository.save(recruiter));
    }

    @Override
    @Transactional(readOnly = true)
    public RecruiterDTO getRecruiterById(Long id) {

        Recruiter recruiter = recruiterRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Recruiter not found"));

        return convertToDTO(recruiter);
    }

    @Override
    @Transactional(readOnly = true)
    public List<RecruiterDTO> getAllRecruiters() {
        return recruiterRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    public RecruiterDTO updateRecruiter(Long id, RecruiterDTO dto) {

        Recruiter recruiter = recruiterRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Recruiter not found"));

        recruiterRepository.findByEmail(dto.getEmail()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new IllegalArgumentException("Email already exists");
            }
        });

        recruiter.setFullName(dto.getFullName());
        recruiter.setEmail(dto.getEmail());
        recruiter.setCompanyName(dto.getCompanyName());
        recruiter.setPhone(dto.getPhone());

        return convertToDTO(recruiterRepository.save(recruiter));
    }

    @Override
    public void deleteRecruiter(Long id) {

        if (!recruiterRepository.existsById(id)) {
            throw new IllegalArgumentException("Recruiter not found");
        }

        recruiterRepository.deleteById(id);
    }

    private RecruiterDTO convertToDTO(Recruiter recruiter) {

        RecruiterDTO dto = new RecruiterDTO();

        dto.setId(recruiter.getId());
        dto.setFullName(recruiter.getFullName());
        dto.setEmail(recruiter.getEmail());
        dto.setCompanyName(recruiter.getCompanyName());
        dto.setPhone(recruiter.getPhone());

        return dto;
    }
}
