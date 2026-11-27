package com.smartats.enterprise.controller;

import com.smartats.enterprise.repository.*;
import com.smartats.enterprise.entity.User;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "*")
public class AdminController {

    private final UserRepository users;
    private final CandidateRepository candidates;
    private final JobRepository jobs;
    private final ApplicationRepository applications;
    private final InterviewRepository interviews;

    public AdminController(UserRepository users,
                           CandidateRepository candidates,
                           JobRepository jobs,
                           ApplicationRepository applications,
                           InterviewRepository interviews) {
        this.users = users;
        this.candidates = candidates;
        this.jobs = jobs;
        this.applications = applications;
        this.interviews = interviews;
    }

    @GetMapping("/overview")
    public ResponseEntity<Map<String, Long>> overview() {
        Map<String, Long> result = new LinkedHashMap<>();
        result.put("totalUsers", users.count());
        result.put("totalCandidates", candidates.count());
        result.put("totalRecruiters", users.findAll().stream()
                .filter(u -> u.getRole() == User.Role.RECRUITER).count());
        result.put("totalJobs", jobs.count());
        result.put("totalApplications", applications.count());
        result.put("totalInterviews", interviews.count());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/users")
    public ResponseEntity<List<Map<String, Object>>> allUsers() {
        List<Map<String, Object>> result = users.findAll().stream().map(user -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", user.getId());
            row.put("fullName", user.getFullName());
            row.put("email", user.getEmail());
            row.put("role", user.getRole() == null ? "UNKNOWN" : user.getRole().name());
            return row;
        }).toList();

        return ResponseEntity.ok(result);
    }
}
