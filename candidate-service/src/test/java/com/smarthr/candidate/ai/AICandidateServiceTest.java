package com.smarthr.candidate.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smarthr.common.ai.DeepSeekClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Unit tests for AICandidateService.
 *
 * The AI service wraps DeepSeekClient.chat() calls and must:
 * - gracefully fall back to safe defaults when the AI call throws
 * - correctly parse JSON responses into ResumeAnalysisResponse
 * - build deterministic fallback questions when AI is unavailable
 */
@ExtendWith(MockitoExtension.class)
class AICandidateServiceTest {

    @Mock private DeepSeekClient deepSeekClient;
    private ObjectMapper objectMapper;
    private AICandidateService service;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        service = new AICandidateService(deepSeekClient, objectMapper);
    }

    @Test
    @DisplayName("analyzeResume returns fallback when DeepSeek throws")
    void analyzeResumeFallsBackOnAiError() {
        when(deepSeekClient.chat(anyString(), anyString()))
                .thenThrow(new RuntimeException("DeepSeek down"));

        ResumeAnalysisRequest request = new ResumeAnalysisRequest();
        request.setCandidateName("Jane Doe");
        request.setResumeText("Senior Java engineer with 8 years of experience");
        request.setJobRequirements("Backend developer, Java + Spring Boot");

        ResumeAnalysisResponse response = service.analyzeResume(request);

        assertThat(response).isNotNull();
        assertThat(response.getMatchScore()).isEqualTo(50.0);
        assertThat(response.getSkillsMatched()).isEmpty();
        assertThat(response.getSkillsMissing()).isEmpty();
        assertThat(response.getSummary()).contains("AI analysis temporarily unavailable");
        assertThat(response.getRecommendations())
                .contains("Review resume manually")
                .contains("Schedule technical interview if experience matches");
        assertThat(response.getSuggestedExperienceLevel()).isEqualTo(3);
    }

    @Test
    @DisplayName("analyzeResume parses well-formed JSON from DeepSeek")
    void analyzeResumeParsesJsonResponse() throws Exception {
        String json = """
                {
                  "matchScore": 87.5,
                  "skillsMatched": ["Java", "Spring Boot", "PostgreSQL"],
                  "skillsMissing": ["Kubernetes"],
                  "summary": "Strong backend candidate",
                  "recommendations": ["Move to onsite"],
                  "suggestedExperienceLevel": 4
                }
                """;
        when(deepSeekClient.chat(anyString(), anyString())).thenReturn(json);

        ResumeAnalysisRequest request = new ResumeAnalysisRequest();
        request.setCandidateName("Alice");
        request.setResumeText("10 years backend");
        request.setJobRequirements("Senior backend");

        ResumeAnalysisResponse response = service.analyzeResume(request);

        assertThat(response.getMatchScore()).isEqualTo(87.5);
        assertThat(response.getSkillsMatched())
                .containsExactly("Java", "Spring Boot", "PostgreSQL");
        assertThat(response.getSkillsMissing()).containsExactly("Kubernetes");
        assertThat(response.getSummary()).isEqualTo("Strong backend candidate");
        assertThat(response.getSuggestedExperienceLevel()).isEqualTo(4);
    }

    @Test
    @DisplayName("analyzeResume tolerates JSON wrapped in markdown fences")
    void analyzeResumeStripsMarkdownFences() {
        String json = "```json\n{\"matchScore\":72.0,\"summary\":\"ok\",\"suggestedExperienceLevel\":3}\n```";
        when(deepSeekClient.chat(anyString(), anyString())).thenReturn(json);

        ResumeAnalysisRequest request = new ResumeAnalysisRequest();
        request.setCandidateName("Bob");
        request.setResumeText("Backend dev");
        request.setJobRequirements("Java role");

        ResumeAnalysisResponse response = service.analyzeResume(request);

        assertThat(response.getMatchScore()).isEqualTo(72.0);
        assertThat(response.getSummary()).isEqualTo("ok");
    }

    @Test
    @DisplayName("generateCandidateSummary returns trimmed AI text")
    void generateCandidateSummaryReturnsTrimmedText() {
        when(deepSeekClient.chat(anyString(), anyString())).thenReturn("  Skilled Java developer.  ");

        String result = service.generateCandidateSummary("Alice", "Some resume text");

        assertThat(result).isEqualTo("Skilled Java developer.");
    }

    @Test
    @DisplayName("generateCandidateSummary returns default when DeepSeek throws")
    void generateCandidateSummaryFallsBackOnError() {
        when(deepSeekClient.chat(anyString(), anyString()))
                .thenThrow(new RuntimeException("API down"));

        String result = service.generateCandidateSummary("Alice", "Some resume text");

        assertThat(result).isNotBlank();
        assertThat(result.toLowerCase()).contains("experienced professional");
    }

    @Test
    @DisplayName("suggestInterviewQuestions returns 4 fallback questions when AI fails")
    void suggestInterviewQuestionsFallback() {
        when(deepSeekClient.chat(anyString(), anyString()))
                .thenThrow(new RuntimeException("AI unavailable"));

        List<String> questions = service.suggestInterviewQuestions(
                "Backend with Java + Spring Boot",
                "Java, Spring, SQL");

        assertThat(questions).hasSize(4);
        assertThat(questions).anyMatch(q -> q.toLowerCase().contains("experience"));
        assertThat(questions).anyMatch(q -> q.toLowerCase().contains("technical problems"));
    }

    @Test
    @DisplayName("suggestInterviewQuestions parses JSON array from AI")
    void suggestInterviewQuestionsParsesJsonArray() throws Exception {
        String json = "[\"Question 1\", \"Question 2\", \"Question 3\", \"Question 4\"]";
        when(deepSeekClient.chat(anyString(), anyString())).thenReturn(json);

        List<String> questions = service.suggestInterviewQuestions(
                "Java backend role", "Java, Spring");

        assertThat(questions).containsExactly(
                "Question 1", "Question 2", "Question 3", "Question 4");
    }

    @Test
    @DisplayName("suggestInterviewQuestions handles null candidate skills")
    void suggestInterviewQuestionsHandlesNullCandidateSkills() {
        when(deepSeekClient.chat(anyString(), anyString()))
                .thenThrow(new RuntimeException("down"));

        // Should not throw NullPointerException
        List<String> questions = service.suggestInterviewQuestions("Java role", null);

        assertThat(questions).isNotEmpty();
    }
}
