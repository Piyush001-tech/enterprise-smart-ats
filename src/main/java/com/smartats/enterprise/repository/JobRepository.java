package com.smartats.enterprise.repository;

import com.smartats.enterprise.entity.Job;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByActiveTrue();

    List<Job> findByTitleContainingIgnoreCase(String title);
}
