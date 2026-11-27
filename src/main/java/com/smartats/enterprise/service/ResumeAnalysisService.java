package com.smartats.enterprise.service;

import com.smartats.enterprise.dto.ResumeAnalysisDTO;
import com.smartats.enterprise.entity.Resume;
import com.smartats.enterprise.entity.Job;
import com.smartats.enterprise.repository.ResumeRepository;
import com.smartats.enterprise.repository.JobRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class ResumeAnalysisService {

    private final ResumeRepository resumeRepository;
    private final JobRepository jobRepository;

    private static final Map<String, List<String>> SKILL_ALIASES = Map.of(
        "java", List.of("java"),
        "spring boot", List.of("spring boot", "springboot"),
        "sql", List.of("sql", "structured query language"),
        "postgresql", List.of("postgresql", "postgres"),
        "rest api", List.of("rest api", "restful api", "restful services")
    );

    public ResumeAnalysisService(
            ResumeRepository resumeRepository,
            JobRepository jobRepository) {
        this.resumeRepository = resumeRepository;
        this.jobRepository = jobRepository;
    }

    public ResumeAnalysisDTO analyzeResume(Long resumeId, Long jobId) {

        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new IllegalArgumentException("Resume not found"));

        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new IllegalArgumentException("Job not found"));

        String resumeText = resume.getExtractedText();

        if (resumeText == null || resumeText.isBlank()) {
            throw new IllegalArgumentException("Resume contains no readable text");
        }

        String requiredSkills = job.getRequiredSkills();

        if (requiredSkills == null || requiredSkills.isBlank()) {
            throw new IllegalArgumentException("Job has no required skills");
        }

        List<String> skills = Arrays.stream(requiredSkills.split("[,;]"))
                .map(String::trim)
                .filter(skill -> !skill.isEmpty())
                .distinct()
                .toList();

        String searchableResume = normalize(resumeText);

        List<String> matchedSkills = skills.stream()
                .filter(skill -> isSkillPresent(searchableResume, skill))
                .toList();

        List<String> missingSkills = skills.stream()
                .filter(skill -> !isSkillPresent(searchableResume, skill))
                .toList();

        double percentage = skills.isEmpty()
                ? 0
                : Math.round(matchedSkills.size() * 10000.0 / skills.size()) / 100.0;

        String recommendation;

        if (percentage >= 80) {
            recommendation = "Strong Match";
        } else if (percentage >= 60) {
            recommendation = "Good Match";
        } else if (percentage >= 40) {
            recommendation = "Partial Match";
        } else {
            recommendation = "Low Match";
        }

        ResumeAnalysisDTO result = new ResumeAnalysisDTO();
        result.setResumeId(resume.getId());
        result.setJobId(job.getId());
        result.setJobTitle(job.getTitle());
        result.setMatchPercentage(percentage);
        result.setMatchedSkills(matchedSkills);
        result.setMissingSkills(missingSkills);
        result.setRecommendation(recommendation);

        return result;
    }

    private boolean isSkillPresent(String resumeText, String skill) {

        String normalizedSkill = normalize(skill);

        List<String> aliases = SKILL_ALIASES.getOrDefault(
                normalizedSkill,
                List.of(normalizedSkill)
        );

        return aliases.stream().anyMatch(alias ->
                containsWholePhrase(resumeText, normalize(alias))
        );
    }

    private String normalize(String text) {
        return text.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9+#.]+", " ")
                .trim()
                .replaceAll("\\s+", " ");
    }

    private boolean containsWholePhrase(String text, String phrase) {
        return (" " + text + " ").contains(" " + phrase + " ");
    }
}
