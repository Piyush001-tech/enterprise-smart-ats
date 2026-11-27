package com.smartats.enterprise.repository;

import com.smartats.enterprise.entity.Resume;
import com.smartats.enterprise.entity.Candidate;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {

    List<Resume> findByCandidate(Candidate candidate);

    Optional<Resume> findFirstByCandidateOrderByUploadedAtDesc(Candidate candidate);
}
