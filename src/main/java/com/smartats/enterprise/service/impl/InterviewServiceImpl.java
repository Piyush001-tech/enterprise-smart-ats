package com.smartats.enterprise.service.impl;

import com.smartats.enterprise.dto.InterviewDTO;
import com.smartats.enterprise.entity.Application;
import com.smartats.enterprise.entity.Interview;
import com.smartats.enterprise.repository.ApplicationRepository;
import com.smartats.enterprise.repository.InterviewRepository;
import com.smartats.enterprise.service.InterviewService;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class InterviewServiceImpl implements InterviewService {

    private final InterviewRepository interviewRepository;
    private final ApplicationRepository applicationRepository;

    public InterviewServiceImpl(
            InterviewRepository interviewRepository,
            ApplicationRepository applicationRepository) {
        this.interviewRepository = interviewRepository;
        this.applicationRepository = applicationRepository;
    }

    @Override
    public InterviewDTO scheduleInterview(InterviewDTO dto) {

        Application application = applicationRepository.findById(dto.getApplicationId())
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));

        Interview interview = new Interview();
        interview.setApplication(application);
        interview.setInterviewDate(dto.getInterviewDate());
        interview.setInterviewType(dto.getInterviewType());
        interview.setMeetingLink(dto.getMeetingLink());
        interview.setInterviewerName(dto.getInterviewerName());
        interview.setStatus("SCHEDULED");
        interview.setFeedback(dto.getFeedback());

        return convertToDTO(interviewRepository.save(interview));
    }

    @Override
    @Transactional(readOnly = true)
    public InterviewDTO getInterviewById(Long id) {

        Interview interview = interviewRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Interview not found"));

        return convertToDTO(interview);
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewDTO> getAllInterviews() {
        return interviewRepository.findAll()
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<InterviewDTO> getInterviewsByApplication(Long applicationId) {

        Application application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new IllegalArgumentException("Application not found"));

        return interviewRepository.findByApplication(application)
                .stream()
                .map(this::convertToDTO)
                .toList();
    }

    @Override
    public InterviewDTO updateInterview(Long id, InterviewDTO dto) {

        Interview interview = interviewRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Interview not found"));

        interview.setInterviewDate(dto.getInterviewDate());
        interview.setInterviewType(dto.getInterviewType());
        interview.setMeetingLink(dto.getMeetingLink());
        interview.setInterviewerName(dto.getInterviewerName());
        interview.setStatus(dto.getStatus());
        interview.setFeedback(dto.getFeedback());

        return convertToDTO(interviewRepository.save(interview));
    }

    @Override
    public void deleteInterview(Long id) {

        if (!interviewRepository.existsById(id)) {
            throw new IllegalArgumentException("Interview not found");
        }

        interviewRepository.deleteById(id);
    }

    private InterviewDTO convertToDTO(Interview interview) {

        InterviewDTO dto = new InterviewDTO();

        dto.setId(interview.getId());
        dto.setApplicationId(interview.getApplication().getId());
        dto.setInterviewDate(interview.getInterviewDate());
        dto.setInterviewType(interview.getInterviewType());
        dto.setMeetingLink(interview.getMeetingLink());
        dto.setInterviewerName(interview.getInterviewerName());
        dto.setStatus(interview.getStatus());
        dto.setFeedback(interview.getFeedback());

        return dto;
    }
}
