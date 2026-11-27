package com.smartats.enterprise.dto;

import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

public class ApplicationDTO {

    private Long id;

    @NotNull
    private Long candidateId;

    @NotNull
    private Long jobId;

    private String status;

    private Double matchScore;

    private LocalDateTime appliedAt;

    public ApplicationDTO() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCandidateId() { return candidateId; }
    public void setCandidateId(Long candidateId) { this.candidateId = candidateId; }

    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Double getMatchScore() { return matchScore; }
    public void setMatchScore(Double matchScore) { this.matchScore = matchScore; }

    public LocalDateTime getAppliedAt() { return appliedAt; }
    public void setAppliedAt(LocalDateTime appliedAt) { this.appliedAt = appliedAt; }
}
