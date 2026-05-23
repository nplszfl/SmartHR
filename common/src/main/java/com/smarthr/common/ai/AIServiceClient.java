package com.smarthr.common.ai;

import com.smarthr.common.dto.ApiResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;
import java.util.Map;

/**
 * Shared AI service client for candidate-service.
 * Provides access to SmartHR AI service capabilities.
 */
@FeignClient(name = "ai-service", url = "${ai.service.url:http://localhost:8085}")
public interface AIServiceClient {

    @PostMapping("/api/v1/ai/candidates/analyze")
    ApiResponse<AnalyzeCandidateResponse> analyzeCandidate(@RequestBody AnalyzeCandidateRequest request);

    @PostMapping("/api/v1/ai/candidates/score")
    ApiResponse<ScoreCandidateResponse> scoreCandidate(@RequestBody ScoreCandidateRequest request);

    @PostMapping("/api/v1/ai/candidates/summary")
    ApiResponse<String> generateSummary(@RequestBody Map<String, String> request);

    @PostMapping("/api/v1/ai/interview/questions")
    ApiResponse<List<String>> suggestQuestions(@RequestBody Map<String, String> request);

    // Request/Response DTOs
    record AnalyzeCandidateRequest(
        String candidateName,
        String resumeText,
        String jobRequirements
    ) {}

    record AnalyzeCandidateResponse(
        Double matchScore,
        List<String> skillsMatched,
        List<String> skillsMissing,
        String summary,
        List<String> recommendations,
        Integer suggestedExperienceLevel
    ) {}

    record ScoreCandidateRequest(
        String candidateId,
        String resumeText,
        String jobTitle,
        String jobDescription,
        List<String> requiredSkills
    ) {}

    record ScoreCandidateResponse(
        Double overallScore,
        Double skillScore,
        List<String> strengths,
        List<String> weaknesses,
        List<String> missingRequirements,
        String recommendation,
        String analysis
    ) {}

    // Job-related AI endpoints for job-service
    @PostMapping("/api/v1/ai/job/analyze")
    ApiResponse<JobAnalysisResponse> analyzeJob(@RequestBody JobAnalysisRequest request);

    @PostMapping("/api/v1/ai/job/description")
    ApiResponse<String> generateJobDescription(@RequestBody Map<String, String> request);

    @PostMapping("/api/v1/ai/job/questions")
    ApiResponse<List<String>> suggestInterviewQuestions(@RequestBody Map<String, String> request);

    @PostMapping("/api/v1/ai/job/match")
    ApiResponse<Double> calculateMatchScore(@RequestBody Map<String, String> request);

    record JobAnalysisRequest(
        String jobTitle,
        String requirements,
        String description,
        List<String> requiredSkills
    ) {}

    record JobAnalysisResponse(
        List<String> suggestedSkills,
        String marketSalaryRange,
        String candidatePersona,
        List<String> interviewFocusAreas,
        Double difficultyScore,
        String hiringTimeline
    ) {}
}