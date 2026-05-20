package com.smarthr.interview.controller;

import com.smarthr.interview.dto.InterviewDTO;
import com.smarthr.interview.dto.InterviewRequest;
import com.smarthr.interview.service.InterviewService;
import com.smarthr.common.dto.ApiResponse;
import com.smarthr.common.dto.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Interview REST API Controller.
 * Manages interview scheduling, lifecycle, and feedback.
 */
@RestController
@RequestMapping("/api/v1/interviews")
@RequiredArgsConstructor
public class InterviewController {

    private final InterviewService interviewService;

    /**
     * Create a new interview.
     */
    @PostMapping
    public ApiResponse<InterviewDTO> create(@Valid @RequestBody InterviewRequest request) {
        InterviewDTO interview = interviewService.create(request);
        return ApiResponse.success(interview);
    }

    /**
     * Get interview by ID.
     */
    @GetMapping("/{id}")
    public ApiResponse<InterviewDTO> getById(@PathVariable Long id) {
        InterviewDTO interview = interviewService.getById(id);
        return ApiResponse.success(interview);
    }

    /**
     * Update an interview.
     */
    @PutMapping("/{id}")
    public ApiResponse<InterviewDTO> update(@PathVariable Long id,
                                           @Valid @RequestBody InterviewRequest request) {
        InterviewDTO interview = interviewService.update(id, request);
        return ApiResponse.success(interview);
    }

    /**
     * Delete an interview.
     */
    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        interviewService.delete(id);
        return ApiResponse.success("Interview deleted", null);
    }

    /**
     * List all interviews with pagination and optional filters.
     */
    @GetMapping
    public ApiResponse<PageResponse<InterviewDTO>> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer size,
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) Long jobId,
            @RequestParam(required = false) Long interviewerId,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Integer type) {
        PageResponse<InterviewDTO> response = interviewService.list(page, size, candidateId, jobId, interviewerId, status, type);
        return ApiResponse.success(response);
    }

    /**
     * Get interviews by candidate.
     */
    @GetMapping("/candidate/{candidateId}")
    public ApiResponse<List<InterviewDTO>> getByCandidate(@PathVariable Long candidateId) {
        return ApiResponse.success(interviewService.getByCandidateId(candidateId));
    }

    /**
     * Get interviews by job.
     */
    @GetMapping("/job/{jobId}")
    public ApiResponse<List<InterviewDTO>> getByJob(@PathVariable Long jobId) {
        return ApiResponse.success(interviewService.getByJobId(jobId));
    }

    /**
     * Get interviews by interviewer.
     */
    @GetMapping("/interviewer/{interviewerId}")
    public ApiResponse<List<InterviewDTO>> getByInterviewer(@PathVariable Long interviewerId) {
        return ApiResponse.success(interviewService.getByInterviewerId(interviewerId));
    }

    /**
     * Get interviews by status.
     */
    @GetMapping("/status/{status}")
    public ApiResponse<List<InterviewDTO>> getByStatus(@PathVariable Integer status) {
        return ApiResponse.success(interviewService.getByStatus(status));
    }

    /**
     * Get upcoming interviews within specified hours.
     */
    @GetMapping("/upcoming")
    public ApiResponse<List<InterviewDTO>> getUpcoming(
            @RequestParam(defaultValue = "24") Integer hours) {
        return ApiResponse.success(interviewService.getUpcoming(hours));
    }

    /**
     * Start an interview - marks it as in progress.
     */
    @PostMapping("/{id}/start")
    public ApiResponse<InterviewDTO> startInterview(@PathVariable Long id) {
        return ApiResponse.success(interviewService.startInterview(id));
    }

    /**
     * Complete an interview with rating, feedback, and recommendation.
     */
    @PostMapping("/{id}/complete")
    public ApiResponse<InterviewDTO> completeInterview(
            @PathVariable Long id,
            @RequestParam(required = false) Integer rating,
            @RequestParam(required = false) String feedback,
            @RequestParam(required = false) String recommendation) {
        return ApiResponse.success(interviewService.completeInterview(id, rating, feedback, recommendation));
    }

    /**
     * Cancel an interview.
     */
    @PostMapping("/{id}/cancel")
    public ApiResponse<InterviewDTO> cancelInterview(@PathVariable Long id) {
        return ApiResponse.success(interviewService.cancelInterview(id));
    }

    /**
     * Reschedule an interview to a new time.
     */
    @PostMapping("/{id}/reschedule")
    public ApiResponse<InterviewDTO> rescheduleInterview(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime newScheduledAt) {
        return ApiResponse.success(interviewService.rescheduleInterview(id, newScheduledAt));
    }

    /**
     * Get interview statistics by status.
     */
    @GetMapping("/stats")
    public ApiResponse<Map<String, Long>> getStats() {
        return ApiResponse.success(Map.of(
            "scheduled", interviewService.countByStatus(1),
            "inProgress", interviewService.countByStatus(2),
            "completed", interviewService.countByStatus(3),
            "cancelled", interviewService.countByStatus(4),
            "rescheduled", interviewService.countByStatus(5)
        ));
    }
}
