package com.smartats.enterprise.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.smartats.enterprise.entity.Application;
import com.smartats.enterprise.entity.Candidate;
import com.smartats.enterprise.entity.Job;

public interface ApplicationRepository extends JpaRepository<Application, Long> {

    List<Application> findByCandidate(Candidate candidate);

    List<Application> findByJob(Job job);

    List<Application> findByStatus(String status);

    List<Application> findByJobOrderByMatchScoreDesc(Job job);

    boolean existsByCandidateAndJob(Candidate candidate, Job job);
}
