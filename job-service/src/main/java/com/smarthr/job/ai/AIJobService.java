package com.smarthr.job.ai;

import com.smarthr.common.ai.AIServiceClient;
import com.smarthr.common.dto.ApiResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class AIJobService {

    private final AIServiceClient aiServiceClient;

    public JobAnalysisResponse analyzeJob(JobAnalysisRequest request) {
        log.info("Analyzing job via AI service: {}", request.getJobTitle());

        try {
            AIServiceClient.JobAnalysisRequest aiRequest = new AIServiceClient.JobAnalysisRequest(
                    request.getJobTitle(),
                    request.getRequirements(),
                    request.getDescription(),
                    request.getRequiredSkills()
            );

            ApiResponse<AIServiceClient.JobAnalysisResponse> response = aiServiceClient.analyzeJob(aiRequest);

            if (response.getData() != null) {
                AIServiceClient.JobAnalysisResponse aiResponse = response.getData();
                JobAnalysisResponse jobResponse = new JobAnalysisResponse();
                jobResponse.setSuggestedSkills(aiResponse.suggestedSkills());
                jobResponse.setMarketSalaryRange(aiResponse.marketSalaryRange());
                jobResponse.setCandidatePersona(aiResponse.candidatePersona());
                jobResponse.setInterviewFocusAreas(aiResponse.interviewFocusAreas());
                jobResponse.setDifficultyScore(aiResponse.difficultyScore());
                jobResponse.setHiringTimeline(aiResponse.hiringTimeline());

                log.info("Job analysis completed successfully for: {}", request.getJobTitle());
                return jobResponse;
            }

            log.warn("AI service returned empty response, using fallback");
            return createFallbackResponse(request.getJobTitle());

        } catch (Exception e) {
            log.error("Failed to analyze job via AI service: {}", e.getMessage());
            return createFallbackResponse(request.getJobTitle());
        }
    }

    public String generateJobDescription(String title, String requirements) {
        log.info("Generating job description via AI service for: {}", title);

        try {
            Map<String, String> request = new HashMap<>();
            request.put("title", title);
            request.put("requirements", requirements);

            ApiResponse<String> response = aiServiceClient.generateJobDescription(request);

            if (response.getData() != null) {
                log.info("Job description generated successfully for: {}", title);
                return response.getData();
            }

            log.warn("AI service returned empty description, using fallback");
            return createFallbackDescription(title);

        } catch (Exception e) {
            log.error("Failed to generate job description via AI service: {}", e.getMessage());
            return createFallbackDescription(title);
        }
    }

    public List<String> suggestInterviewQuestions(String jobTitle, String requirements) {
        log.info("Suggesting interview questions via AI service for: {}", jobTitle);

        try {
            Map<String, String> request = new HashMap<>();
            request.put("jobTitle", jobTitle);
            request.put("requirements", requirements);

            ApiResponse<List<String>> response = aiServiceClient.suggestInterviewQuestions(request);

            if (response.getData() != null && !response.getData().isEmpty()) {
                log.info("Generated {} interview questions for: {}", response.getData().size(), jobTitle);
                return response.getData();
            }

            log.warn("AI service returned empty questions, using fallback");
            return createFallbackQuestions();

        } catch (Exception e) {
            log.error("Failed to suggest interview questions via AI service: {}", e.getMessage());
            return createFallbackQuestions();
        }
    }

    public Double calculateMatchScore(String candidateSkills, String jobRequirements) {
        log.info("Calculating match score via AI service");

        try {
            Map<String, String> request = new HashMap<>();
            request.put("candidateSkills", candidateSkills);
            request.put("jobRequirements", jobRequirements);

            ApiResponse<Double> response = aiServiceClient.calculateMatchScore(request);

            if (response.getData() != null) {
                log.info("Match score calculated: {}", response.getData());
                return response.getData();
            }

            log.warn("AI service returned null score, using default");
            return 0.5;

        } catch (Exception e) {
            log.error("Failed to calculate match score via AI service: {}", e.getMessage());
            return 0.5;
        }
    }

    private JobAnalysisResponse createFallbackResponse(String jobTitle) {
        log.info("Creating fallback response for job: {}", jobTitle);

        JobAnalysisResponse response = new JobAnalysisResponse();
        response.setSuggestedSkills(Arrays.asList("Java", "Spring Boot", "Microservices", "Docker", "Kubernetes"));
        response.setMarketSalaryRange("$80,000 - $120,000");
        response.setCandidatePersona("5+ years experience, strong technical background, excellent communication skills");
        response.setInterviewFocusAreas(Arrays.asList(
                "System design",
                "Problem solving",
                "Technical architecture",
                "Team collaboration"
        ));
        response.setDifficultyScore(7.5);
        response.setHiringTimeline("4-6 weeks");

        return response;
    }

    private String createFallbackDescription(String title) {
        return "We are looking for a talented " + title + " to join our team. " +
               "The ideal candidate will have strong technical skills and be passionate about innovation.";
    }

    private List<String> createFallbackQuestions() {
        return Arrays.asList(
                "Describe your experience with similar projects",
                "How do you approach complex technical challenges?",
                "Tell me about a time you mentored junior developers",
                "How do you stay updated with latest technologies?"
        );
    }
}