package com.smartats.enterprise.service;

import com.smartats.enterprise.dto.InterviewDTO;
import java.util.List;

public interface InterviewService {

    InterviewDTO scheduleInterview(InterviewDTO interviewDTO);

    InterviewDTO getInterviewById(Long id);

    List<InterviewDTO> getAllInterviews();

    List<InterviewDTO> getInterviewsByApplication(Long applicationId);

    InterviewDTO updateInterview( Long id, InterviewDTO interviewDTO);

    void deleteInterview(Long id);
}
