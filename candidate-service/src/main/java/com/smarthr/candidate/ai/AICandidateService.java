package com.smarthr.candidate.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarthr.common.ai.DeepSeekClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * AI-powered candidate service using DeepSeek.
 * Replaces mock implementation with real DeepSeek integration.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AICandidateService {

    private final DeepSeekClient deepSeekClient;
    private final ObjectMapper objectMapper;

    private static final String RESUME_ANALYSIS_SYSTEM_PROMPT = """
        You are an expert HR recruitment analyst. Your task is to evaluate resumes against job requirements.
        Analyze the resume and job description, then provide a comprehensive scoring report in JSON format.
        
        Return a JSON object with the following structure:
        - matchScore: Overall match score from 0-100
        - skillsMatched: Array of skills found in resume that match job requirements
        - skillsMissing: Array of required skills not found in resume
        - summary: Brief summary of candidate's suitability
        - recommendations: Array of recommendations for the hiring team
        - suggestedExperienceLevel: Integer representing suggested experience level (1-5)
        
        Be objective and evidence-based in your evaluation. Parse the resume content carefully to identify skills, experience, and qualifications.
        """;

    private static final String SUMMARY_GENERATION_SYSTEM_PROMPT = """
        You are an expert HR recruitment analyst. Generate a concise, professional summary of a candidate
        based on their resume. Focus on their key qualifications, relevant experience, and notable strengths.
        Keep the summary to 2-3 sentences. Be specific and avoid generic phrases.
        """;

    private static final String INTERVIEW_QUESTIONS_SYSTEM_PROMPT = """
        You are an expert technical interviewer. Based on the job requirements and candidate skills,
        suggest the most relevant and insightful interview questions. Focus on questions that reveal:
        - Problem-solving abilities
        - Technical depth and hands-on experience
        - Cultural fit and communication skills
        - Specific technologies mentioned in job requirements
        
        Return a JSON array of 4-6 interview questions as strings. Make questions specific and actionable,
        avoiding generic or theoretical questions.
        """;

    public ResumeAnalysisResponse analyzeResume(ResumeAnalysisRequest request) {
        log.info("Analyzing resume for candidate: {}", request.getCandidateName());

        String userPrompt = buildResumeAnalysisPrompt(request);

        try {
            String response = deepSeekClient.chat(RESUME_ANALYSIS_SYSTEM_PROMPT, userPrompt);
            return parseResumeAnalysisResponse(response, request);
        } catch (Exception e) {
            log.error("Failed to analyze resume with AI: {}", e.getMessage());
            return createFallbackResumeResponse(request);
        }
    }

    public String generateCandidateSummary(String candidateName, String resumeText) {
        log.info("Generating summary for candidate: {}", candidateName);

        String userPrompt = String.format("""
            Candidate Name: %s
            
            Resume Content:
            %s
            
            Generate a professional candidate summary.
            """, candidateName, resumeText);

        try {
            return deepSeekClient.chat(SUMMARY_GENERATION_SYSTEM_PROMPT, userPrompt);
        } catch (Exception e) {
            log.error("Failed to generate summary with AI: {}", e.getMessage());
            return "Experienced professional with strong technical skills. Recommended for further evaluation.";
        }
    }

    public List<String> suggestInterviewQuestions(String jobRequirements, String candidateSkills) {
        log.info("Suggesting interview questions based on job requirements");

        String userPrompt = String.format("""
            Job Requirements:
            %s
            
            Candidate Skills:
            %s
            
            Return a JSON array of 4-6 interview questions.
            """, jobRequirements, candidateSkills != null ? candidateSkills : "Not provided");

        try {
            String response = deepSeekClient.chat(INTERVIEW_QUESTIONS_SYSTEM_PROMPT, userPrompt);
            return parseInterviewQuestionsResponse(response);
        } catch (Exception e) {
            log.error("Failed to generate interview questions with AI: {}", e.getMessage());
            return Arrays.asList(
                "Describe your experience with the key technologies mentioned in the job requirements.",
                "How do you approach solving complex technical problems?",
                "Tell me about a challenging project you worked on and how you overcame obstacles.",
                "Describe your experience working with cross-functional teams."
            );
        }
    }

    private String buildResumeAnalysisPrompt(ResumeAnalysisRequest request) {
        StringBuilder prompt = new StringBuilder();
        prompt.append("Analyze the following resume for the candidate: ").append(request.getCandidateName()).append("\n\n");
        prompt.append("RESUME:\n").append(request.getResumeText());
        if (request.getJobRequirements() != null && !request.getJobRequirements().isEmpty()) {
            prompt.append("\n\nJOB REQUIREMENTS:\n").append(request.getJobRequirements());
        }
        prompt.append("\n\nReturn ONLY a valid JSON object with no additional text.");
        return prompt.toString();
    }

    private ResumeAnalysisResponse parseResumeAnalysisResponse(String response, ResumeAnalysisRequest request) {
        try {
            String cleanedResponse = cleanJsonResponse(response);
            JsonNode root = objectMapper.readTree(cleanedResponse);

            ResumeAnalysisResponse.ResumeAnalysisResponseBuilder builder = ResumeAnalysisResponse.builder()
                    .matchScore(getDoubleValue(root, "matchScore", 50.0))
                    .summary(getTextValue(root, "summary"))
                    .suggestedExperienceLevel(getIntValue(root, "suggestedExperienceLevel", 3));

            if (root.has("skillsMatched") && root.get("skillsMatched").isArray()) {
                List<String> skillsMatched = new ArrayList<>();
                root.get("skillsMatched").forEach(n -> skillsMatched.add(n.asText()));
                builder.skillsMatched(skillsMatched);
            } else {
                builder.skillsMatched(new ArrayList<>());
            }

            if (root.has("skillsMissing") && root.get("skillsMissing").isArray()) {
                List<String> skillsMissing = new ArrayList<>();
                root.get("skillsMissing").forEach(n -> skillsMissing.add(n.asText()));
                builder.skillsMissing(skillsMissing);
            } else {
                builder.skillsMissing(new ArrayList<>());
            }

            if (root.has("recommendations") && root.get("recommendations").isArray()) {
                List<String> recommendations = new ArrayList<>();
                root.get("recommendations").forEach(n -> recommendations.add(n.asText()));
                builder.recommendations(recommendations);
            } else {
                builder.recommendations(new ArrayList<>());
            }

            return builder.build();
        } catch (Exception e) {
            log.error("Failed to parse resume analysis response: {}", e.getMessage());
            return createFallbackResumeResponse(request);
        }
    }

    private List<String> parseInterviewQuestionsResponse(String response) {
        try {
            String cleanedResponse = cleanJsonResponse(response);
            JsonNode root = objectMapper.readTree(cleanedResponse);

            List<String> questions = new ArrayList<>();
            if (root.isArray()) {
                root.forEach(n -> questions.add(n.asText()));
            }
            return questions;
        } catch (Exception e) {
            log.error("Failed to parse interview questions response: {}", e.getMessage());
            return Arrays.asList(
                "Describe your experience with the key technologies mentioned in the job requirements.",
                "How do you approach solving complex technical problems?",
                "Tell me about a challenging project you worked on and how you overcame obstacles."
            );
        }
    }

    private String cleanJsonResponse(String response) {
        String cleaned = response.trim();
        if (cleaned.startsWith("```json")) {
            cleaned = cleaned.substring(7);
        } else if (cleaned.startsWith("```")) {
            cleaned = cleaned.substring(3);
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.substring(0, cleaned.length() - 3);
        }
        return cleaned.trim();
    }

    private String getTextValue(JsonNode node, String field) {
        return node.has(field) && !node.get(field).isNull() ? node.get(field).asText() : null;
    }

    private double getDoubleValue(JsonNode node, String field, double defaultValue) {
        return node.has(field) && !node.get(field).isNull() ? node.get(field).asDouble() : defaultValue;
    }

    private int getIntValue(JsonNode node, String field, int defaultValue) {
        return node.has(field) && !node.get(field).isNull() ? node.get(field).asInt() : defaultValue;
    }

    private ResumeAnalysisResponse createFallbackResumeResponse(ResumeAnalysisRequest request) {
        return ResumeAnalysisResponse.builder()
                .matchScore(50.0)
                .skillsMatched(new ArrayList<>())
                .skillsMissing(new ArrayList<>())
                .summary("AI analysis temporarily unavailable. Manual review recommended.")
                .recommendations(Arrays.asList(
                    "Review resume manually",
                    "Consider for initial screening",
                    "Schedule technical interview if experience matches"
                ))
                .suggestedExperienceLevel(3)
                .build();
    }
}