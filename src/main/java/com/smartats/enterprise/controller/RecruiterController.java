package com.smartats.enterprise.controller;

import com.smartats.enterprise.dto.RecruiterDTO;
import com.smartats.enterprise.service.RecruiterService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/recruiters")
@CrossOrigin(origins = "*")
public class RecruiterController {

    private final RecruiterService recruiterService;

    public RecruiterController(RecruiterService recruiterService) {
        this.recruiterService = recruiterService;
    }

    @PostMapping
    public ResponseEntity<RecruiterDTO> createRecruiter(
            @RequestBody RecruiterDTO dto) {
        return ResponseEntity.ok(recruiterService.createRecruiter(dto));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RecruiterDTO> getRecruiter(@PathVariable Long id) {
        return ResponseEntity.ok(recruiterService.getRecruiterById(id));
    }

    @GetMapping
    public ResponseEntity<List<RecruiterDTO>> getAllRecruiters() {
        return ResponseEntity.ok(recruiterService.getAllRecruiters());
    }

    @PutMapping("/{id}")
    public ResponseEntity<RecruiterDTO> updateRecruiter(
            @PathVariable Long id,
            @RequestBody RecruiterDTO dto) {
        return ResponseEntity.ok(recruiterService.updateRecruiter(id, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRecruiter(@PathVariable Long id) {
        recruiterService.deleteRecruiter(id);
        return ResponseEntity.noContent().build();
    }
}
