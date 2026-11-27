package com.smartats.enterprise.service.impl;

import com.smartats.enterprise.dto.ResumeDTO;
import com.smartats.enterprise.entity.Candidate;
import com.smartats.enterprise.entity.Resume;
import com.smartats.enterprise.repository.CandidateRepository;
import com.smartats.enterprise.repository.ResumeRepository;
import com.smartats.enterprise.service.ResumeService;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class ResumeServiceImpl implements ResumeService {

    private final ResumeRepository resumeRepository;
    private final CandidateRepository candidateRepository;

    public ResumeServiceImpl(
            ResumeRepository resumeRepository,
            CandidateRepository candidateRepository) {
        this.resumeRepository = resumeRepository;
        this.candidateRepository = candidateRepository;
    }

    @Override
    public ResumeDTO uploadResume(Long candidateId, MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please upload a resume");
        }

        String originalName = file.getOriginalFilename();

        if (originalName == null ||
                !originalName.toLowerCase().endsWith(".pdf")) {
            throw new IllegalArgumentException("Only PDF files are supported");
        }

        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found"));

        Path uploadDirectory = Paths.get("uploads", "resumes")
                .toAbsolutePath().normalize();

        String storedName = UUID.randomUUID() + ".pdf";
        Path destination = uploadDirectory.resolve(storedName);

        try {
            Files.createDirectories(uploadDirectory);
            Files.copy(file.getInputStream(), destination);

            String extractedText;

            try (PDDocument document = PDDocument.load(destination.toFile())) {
                PDFTextStripper stripper = new PDFTextStripper();
                extractedText = stripper.getText(document);
            }

            Resume resume = new Resume();
            resume.setCandidate(candidate);
            resume.setFileName(originalName);
            resume.setFileType("application/pdf");
            resume.setFilePath(destination.toString());
            resume.setExtractedText(extractedText);

            return convertToDTO(resumeRepository.save(resume));

        } catch (IOException e) {
            try {
                Files.deleteIfExists(destination);
            } catch (IOException ignored) {
            }

            throw new RuntimeException("Unable to process PDF resume", e);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public ResumeDTO getResumeById(Long id) {

        Resume resume = resumeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));

        return convertToDTO(resume);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumeDTO> getResumesByCandidate(Long candidateId) {

        Candidate candidate = candidateRepository.findById(candidateId)
                .orElseThrow(() -> new IllegalArgumentException("Candidate not found"));

        return resumeRepository.findByCandidate(candidate)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    public void deleteResume(Long id) {

        Resume resume = resumeRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));

        try {
            if (resume.getFilePath() != null) {
                Files.deleteIfExists(Paths.get(resume.getFilePath()));
            }
        } catch (IOException e) {
            throw new RuntimeException("Unable to delete resume file", e);
        }

        resumeRepository.delete(resume);
    }

    private ResumeDTO convertToDTO(Resume resume) {

        ResumeDTO dto = new ResumeDTO();

        dto.setId(resume.getId());
        dto.setCandidateId(resume.getCandidate().getId());
        dto.setFileName(resume.getFileName());
        dto.setFileType(resume.getFileType());
        dto.setExtractedText(resume.getExtractedText());
        dto.setUploadedAt(resume.getUploadedAt());

        return dto;
    }
}
