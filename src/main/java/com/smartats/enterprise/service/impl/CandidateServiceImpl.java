package com.smartats.enterprise.service.impl;

import com.smartats.enterprise.dto.CandidateDTO;
import com.smartats.enterprise.entity.Candidate;
import com.smartats.enterprise.repository.CandidateRepository;
import com.smartats.enterprise.service.CandidateService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CandidateServiceImpl implements CandidateService {

    private final CandidateRepository candidateRepository;

    public CandidateServiceImpl(CandidateRepository candidateRepository) {
        this.candidateRepository = candidateRepository;
    }

    @Override
    public CandidateDTO createCandidate(CandidateDTO dto) {

        if (candidateRepository.existsByEmail(dto.getEmail())) {
            throw new IllegalArgumentException("Email already exists");
        }

        Candidate candidate = new Candidate();
        candidate.setFullName(dto.getFullName());
        candidate.setEmail(dto.getEmail());
        candidate.setPhone(dto.getPhone());
        candidate.setEducation(dto.getEducation());
        candidate.setExperienceYears(dto.getExperienceYears());
        candidate.setSkills(dto.getSkills());

        return convertToDTO(candidateRepository.save(candidate));
    }

    @Override
    @Transactional(readOnly = true)
    public CandidateDTO getCandidateById(Long id) {
        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found"));

        return convertToDTO(candidate);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CandidateDTO> getAllCandidates() {
        return candidateRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    public CandidateDTO updateCandidate(Long id, CandidateDTO dto) {

        Candidate candidate = candidateRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found"));

        candidateRepository.findByEmail(dto.getEmail()).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new IllegalArgumentException("Email already exists");
            }
        });

        candidate.setFullName(dto.getFullName());
        candidate.setEmail(dto.getEmail());
        candidate.setPhone(dto.getPhone());
        candidate.setEducation(dto.getEducation());
        candidate.setExperienceYears(dto.getExperienceYears());
        candidate.setSkills(dto.getSkills());

        return convertToDTO(candidateRepository.save(candidate));
    }

    @Override
    public void deleteCandidate(Long id) {

        if (!candidateRepository.existsById(id)) {
            throw new IllegalArgumentException("Candidate not found");
        }

        candidateRepository.deleteById(id);
    }

    private CandidateDTO convertToDTO(Candidate candidate) {

        CandidateDTO dto = new CandidateDTO();

        dto.setId(candidate.getId());
        dto.setFullName(candidate.getFullName());
        dto.setEmail(candidate.getEmail());
        dto.setPhone(candidate.getPhone());
        dto.setEducation(candidate.getEducation());
        dto.setExperienceYears(candidate.getExperienceYears());
        dto.setSkills(candidate.getSkills());

        return dto;
    }
}
