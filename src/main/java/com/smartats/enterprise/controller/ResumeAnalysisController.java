package com.smartats.enterprise.controller;

import com.smartats.enterprise.dto.ResumeAnalysisDTO;
import com.smartats.enterprise.service.ResumeAnalysisService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resume-analysis")
@CrossOrigin(origins = "*")
public class ResumeAnalysisController {

    private final ResumeAnalysisService resumeAnalysisService;

    public ResumeAnalysisController(
            ResumeAnalysisService resumeAnalysisService) {
        this.resumeAnalysisService = resumeAnalysisService;
    }

    @GetMapping("/{resumeId}/{jobId}")
    public ResponseEntity<ResumeAnalysisDTO> analyzeResume(
            @PathVariable Long resumeId,
            @PathVariable Long jobId) {

        return ResponseEntity.ok(
                resumeAnalysisService.analyzeResume(resumeId, jobId)
        );
    }
}
