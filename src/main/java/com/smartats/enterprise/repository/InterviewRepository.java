package com.smartats.enterprise.repository;

import com.smartats.enterprise.entity.Interview;
import com.smartats.enterprise.entity.Application;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    List<Interview> findByApplication(Application application);

    List<Interview> findByStatus(String status);
}
