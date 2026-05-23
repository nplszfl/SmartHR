package com.smarthr.ai.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarthr.ai.client.DeepSeekClient;
import com.smarthr.ai.dto.*;
import com.smarthr.ai.service.*;
import com.smarthr.common.ai.AIServiceClient;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Slf4j
@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
public class AiController {

    private final ResumeParsingService resumeParsingService;
    private final ResumeScoringService resumeScoringService;
    private final InterviewAnalysisService interviewAnalysisService;
    private final InterviewQuestionsService interviewQuestionsService;
    private final TurnoverPredictionService turnoverPredictionService;
    private final TalentMatchingService talentMatchingService;
    private final DeepSeekClient deepSeekClient;
    private final ObjectMapper objectMapper;

    @Value("${deepseek.api.model}")
    private String deepSeekModel;

    /**
     * POST /api/v1/ai/resume/parse
     * AI extracts and structures resume information
     */
    @PostMapping("/resume/parse")
    public ResponseEntity<ApiResponse<ResumeParseResponse>> parseResume(
            @Valid @RequestBody ResumeParseRequest request) {
        log.info("Received resume parse request for candidate: {}", request.getCandidateName());
        
        try {
            ResumeParseResponse response = resumeParsingService.parseResume(request);
            return ResponseEntity.ok(ApiResponse.success("Resume parsed successfully", response));
        } catch (Exception e) {
            log.error("Failed to parse resume: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to parse resume: " + e.getMessage()));
        }
    }

    /**
     * POST /api/v1/ai/resume/score
     * AI scores resume against job requirements
     */
    @PostMapping("/resume/score")
    public ResponseEntity<ApiResponse<ResumeScoreResponse>> scoreResume(
            @Valid @RequestBody ResumeScoreRequest request) {
        log.info("Received resume score request for job: {}", request.getJobTitle());
        
        try {
            ResumeScoreResponse response = resumeScoringService.scoreResume(request);
            return ResponseEntity.ok(ApiResponse.success("Resume scored successfully", response));
        } catch (Exception e) {
            log.error("Failed to score resume: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to score resume: " + e.getMessage()));
        }
    }

    /**
     * POST /api/v1/ai/interview/analyze
     * AI analyzes interview performance and generates feedback
     */
    @PostMapping("/interview/analyze")
    public ResponseEntity<ApiResponse<InterviewAnalysisResponse>> analyzeInterview(
            @Valid @RequestBody InterviewAnalysisRequest request) {
        log.info("Received interview analysis request for candidate: {}", request.getCandidateName());
        
        try {
            InterviewAnalysisResponse response = interviewAnalysisService.analyzeInterview(request);
            return ResponseEntity.ok(ApiResponse.success("Interview analyzed successfully", response));
        } catch (Exception e) {
            log.error("Failed to analyze interview: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to analyze interview: " + e.getMessage()));
        }
    }

    /**
     * POST /api/v1/ai/interview/questions
     * AI generates interview questions based on job description
     */
    @PostMapping("/interview/questions")
    public ResponseEntity<ApiResponse<InterviewQuestionsResponse>> generateInterviewQuestions(
            @Valid @RequestBody InterviewQuestionsRequest request) {
        log.info("Received interview questions request for type: {}", request.getInterviewType());
        
        try {
            InterviewQuestionsResponse response = interviewQuestionsService.generateQuestions(request);
            return ResponseEntity.ok(ApiResponse.success("Interview questions generated successfully", response));
        } catch (Exception e) {
            log.error("Failed to generate interview questions: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to generate interview questions: " + e.getMessage()));
        }
    }

    /**
     * POST /api/v1/ai/turnover/predict
     * AI predicts employee turnover risk
     */
    @PostMapping("/turnover/predict")
    public ResponseEntity<ApiResponse<TurnoverPredictionResponse>> predictTurnover(
            @Valid @RequestBody TurnoverPredictionRequest request) {
        log.info("Received turnover prediction request for employee: {}", request.getEmployeeId());
        
        try {
            TurnoverPredictionResponse response = turnoverPredictionService.predictTurnover(request);
            return ResponseEntity.ok(ApiResponse.success("Turnover risk predicted successfully", response));
        } catch (Exception e) {
            log.error("Failed to predict turnover: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to predict turnover: " + e.getMessage()));
        }
    }

    /**
     * POST /api/v1/ai/talent/match
     * AI matches candidates to best-fit jobs
     */
    @PostMapping("/talent/match")
    public ResponseEntity<ApiResponse<TalentMatchResponse>> matchTalent(
            @Valid @RequestBody TalentMatchRequest request) {
        log.info("Received talent match request for {} candidates and {} jobs",
                request.getCandidates().size(), request.getJobs().size());

        try {
            TalentMatchResponse response = talentMatchingService.matchTalent(request);
            return ResponseEntity.ok(ApiResponse.success("Talent matching completed successfully", response));
        } catch (Exception e) {
            log.error("Failed to match talent: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to match talent: " + e.getMessage()));
        }
    }

    /**
     * POST /api/v1/ai/job/analyze
     * AI analyzes a job posting and provides insights
     */
    @PostMapping("/job/analyze")
    public ResponseEntity<ApiResponse<AIServiceClient.JobAnalysisResponse>> analyzeJob(
            @RequestBody Map<String, Object> request) {
        log.info("Received job analysis request for: {}", request.get("jobTitle"));

        try {
            String jobTitle = (String) request.get("jobTitle");
            String requirements = (String) request.get("requirements");
            String description = (String) request.get("description");
            @SuppressWarnings("unchecked")
            List<String> requiredSkills = (List<String>) request.get("requiredSkills");

            String systemPrompt = "You are an expert HR analyst. Analyze job postings and provide comprehensive insights including suggested skills, market salary range, candidate persona, interview focus areas, difficulty score, and hiring timeline. Return a JSON object with these fields: suggestedSkills (array), marketSalaryRange (string), candidatePersona (string), interviewFocusAreas (array), difficultyScore (number 1-10), hiringTimeline (string).";

            String userPrompt = String.format("""
                Analyze this job posting:
                Title: %s
                Requirements: %s
                Description: %s
                Required Skills: %s

                Return ONLY the JSON object with the analysis.
                """, jobTitle, requirements != null ? requirements : "", description != null ? description : "", requiredSkills != null ? String.join(", ", requiredSkills) : "");

            String response = deepSeekClient.chat(systemPrompt, userPrompt);

            // Parse JSON response
            AIServiceClient.JobAnalysisResponse analysis = objectMapper.readValue(response, AIServiceClient.JobAnalysisResponse.class);

            return ResponseEntity.ok(ApiResponse.success("Job analyzed successfully", analysis));
        } catch (Exception e) {
            log.error("Failed to analyze job: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to analyze job: " + e.getMessage()));
        }
    }

    /**
     * POST /api/v1/ai/job/description
     * AI generates a job description
     */
    @PostMapping("/job/description")
    public ResponseEntity<ApiResponse<String>> generateJobDescription(
            @RequestBody Map<String, String> request) {
        log.info("Received job description generation request for: {}", request.get("title"));

        try {
            String title = request.get("title");
            String requirements = request.get("requirements");

            String systemPrompt = "You are an expert HR professional specializing in writing compelling job descriptions.";

            String userPrompt = String.format("""
                Write a comprehensive job description for: %s

                Requirements/Qualifications:
                %s

                Include: Overview, Responsibilities, Qualifications, Benefits.
                Write in a professional yet engaging tone.
                """, title, requirements != null ? requirements : "");

            String description = deepSeekClient.chat(systemPrompt, userPrompt);
            return ResponseEntity.ok(ApiResponse.success("Job description generated successfully", description));
        } catch (Exception e) {
            log.error("Failed to generate job description: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to generate job description: " + e.getMessage()));
        }
    }

    /**
     * POST /api/v1/ai/job/questions
     * AI suggests interview questions for a job
     */
    @PostMapping("/job/questions")
    public ResponseEntity<ApiResponse<List<String>>> suggestInterviewQuestions(
            @RequestBody Map<String, String> request) {
        log.info("Received interview questions request for: {}", request.get("jobTitle"));

        try {
            String jobTitle = request.get("jobTitle");
            String requirements = request.get("requirements");

            String systemPrompt = "You are an expert HR interviewer. Generate relevant interview questions based on the job description.";

            String userPrompt = String.format("""
                Generate 5-8 interview questions for the following position:
                Title: %s
                Requirements: %s

                Return a JSON array of question strings only, no additional text.
                """, jobTitle, requirements != null ? requirements : "");

            String response = deepSeekClient.chat(systemPrompt, userPrompt);

            // Parse response as JSON array
            List<String> questions = objectMapper.readValue(response, List.class);

            return ResponseEntity.ok(ApiResponse.success("Interview questions generated successfully", questions));
        } catch (Exception e) {
            log.error("Failed to generate interview questions: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to generate interview questions: " + e.getMessage()));
        }
    }

    /**
     * POST /api/v1/ai/job/match
     * AI calculates match score between candidate and job
     */
    @PostMapping("/job/match")
    public ResponseEntity<ApiResponse<Double>> calculateMatchScore(
            @RequestBody Map<String, String> request) {
        log.info("Received match score calculation request");

        try {
            String candidateSkills = request.get("candidateSkills");
            String jobRequirements = request.get("jobRequirements");

            String systemPrompt = "You are an expert HR analyst specializing in candidate-job matching.";

            String userPrompt = String.format("""
                Calculate the match score between the following candidate and job.

                Candidate Skills: %s
                Job Requirements: %s

                Return ONLY a single number between 0 and 1 representing the match score (e.g., 0.75).
                No explanation, just the number.
                """, candidateSkills, jobRequirements);

            String response = deepSeekClient.chat(systemPrompt, userPrompt).trim();

            // Try to extract a number from response
            double score = 0.5;
            try {
                // Remove any non-numeric characters except decimal point
                String numericResponse = response.replaceAll("[^0-9.]", "");
                if (!numericResponse.isEmpty()) {
                    score = Double.parseDouble(numericResponse);
                    score = Math.max(0, Math.min(1, score)); // Clamp between 0 and 1
                }
            } catch (NumberFormatException e) {
                log.warn("Could not parse match score response: {}", response);
            }

            return ResponseEntity.ok(ApiResponse.success("Match score calculated", score));
        } catch (Exception e) {
            log.error("Failed to calculate match score: {}", e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("Failed to calculate match score: " + e.getMessage()));
        }
    }

    /**
     * GET /api/v1/ai/health
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<ApiResponse<HealthResponse>> healthCheck() {
        boolean deepSeekConnected = false;
        try {
            deepSeekConnected = deepSeekClient.healthCheck();
        } catch (Exception e) {
            log.warn("DeepSeek health check failed: {}", e.getMessage());
        }

        HealthResponse health = HealthResponse.builder()
                .status(deepSeekConnected ? "UP" : "DEGRADED")
                .service("SmartHR AI Service")
                .version("1.0.0")
                .timestamp(LocalDateTime.now())
                .deepseekConnected(deepSeekConnected)
                .deepseekModel(deepSeekConnected ? deepSeekModel : null)
                .build();

        if (deepSeekConnected) {
            return ResponseEntity.ok(ApiResponse.success("Service is healthy", health));
        } else {
            return ResponseEntity.status(503)
                    .body(ApiResponse.error("DeepSeek API is not connected", health));
        }
    }

    /**
     * Global exception handler for validation errors
     */
    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationErrors(
            org.springframework.web.bind.MethodArgumentNotValidException ex) {
        String errors = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Validation failed");
        
        return ResponseEntity.badRequest()
                .body(ApiResponse.error("Validation failed: " + errors));
    }

    /**
     * Global exception handler for other exceptions
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleGenericError(Exception ex) {
        log.error("Unexpected error: {}", ex.getMessage(), ex);
        return ResponseEntity.internalServerError()
                .body(ApiResponse.error("An unexpected error occurred: " + ex.getMessage()));
    }
}
