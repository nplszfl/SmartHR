package com.smarthr.satisfaction.service;

import com.smarthr.satisfaction.dto.DepartmentSatisfactionDto;
import com.smarthr.satisfaction.dto.QuestionAnalysisDto;
import com.smarthr.satisfaction.dto.SurveyDTO;
import com.smarthr.satisfaction.dto.SurveyQuestionResponse;
import com.smarthr.satisfaction.dto.SurveyRequest;
import com.smarthr.satisfaction.dto.SurveyResponseDto;
import com.smarthr.satisfaction.dto.TopDimensionDto;
import com.smarthr.satisfaction.model.SatisfactionSurvey;
import com.smarthr.satisfaction.model.SurveyResponse;
import com.smarthr.satisfaction.model.TurnoverRisk;
import com.smarthr.satisfaction.repository.SatisfactionSurveyRepository;
import com.smarthr.satisfaction.repository.SurveyResponseRepository;
import com.smarthr.satisfaction.repository.TurnoverRiskRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Tests for new business features added on top of the existing SatisfactionService.
 * Covers: per-question answer persistence, department analytics, top/bottom dimensions,
 * question-level analytics, anonymous survey lookup and risk-level counts.
 *
 * RED-phase expectations: each test asserts behaviour that the current production
 * code does not yet implement.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class SatisfactionServiceNewFeaturesTest {

    @Mock private SatisfactionSurveyRepository surveyRepository;
    @Mock private SurveyResponseRepository responseRepository;
    @Mock private TurnoverRiskRepository riskRepository;

    private SatisfactionService satisfactionService;

    @BeforeEach
    void setUp() {
        satisfactionService = new SatisfactionService(surveyRepository, riskRepository, responseRepository);
    }

    // ==================== Per-Question Answers (SurveyResponse) ====================

    @Test
    @DisplayName("submitSurvey persists each per-question response to survey_response")
    void submitSurvey_persistsPerQuestionResponses() {
        // Arrange
        SurveyRequest request = baseRequest();
        request.setQuestionResponses(List.of(
                question("work_environment", "Rate your work environment", 5),
                question("compensation", "Rate your compensation", 3)
        ));
        when(surveyRepository.insert(any(SatisfactionSurvey.class))).thenReturn(1);

        // Act
        SurveyDTO result = satisfactionService.submitSurvey(request);

        // Assert — the service must insert BOTH the survey header AND the per-question rows
        ArgumentCaptor<SatisfactionSurvey> surveyCap = ArgumentCaptor.forClass(SatisfactionSurvey.class);
        verify(surveyRepository, times(1)).insert(surveyCap.capture());
        assertThat(surveyCap.getValue().getEmployeeId()).isEqualTo(42L);

        ArgumentCaptor<SurveyResponse> responseCap = ArgumentCaptor.forClass(SurveyResponse.class);
        verify(responseRepository, times(2)).insert(responseCap.capture());
        List<SurveyResponse> persisted = responseCap.getAllValues();
        assertThat(persisted).extracting(SurveyResponse::getQuestionCode)
                .containsExactlyInAnyOrder("work_environment", "compensation");
        assertThat(persisted).allSatisfy(r -> {
            assertThat(r.getSurveyId()).isEqualTo(result.getId());
            assertThat(r.getSubmittedAt()).isNotNull();
        });
    }

    @Test
    @DisplayName("submitSurvey with no per-question answers still succeeds and writes no response rows")
    void submitSurvey_emptyQuestionResponses_doesNotWriteResponseRows() {
        // Arrange
        SurveyRequest request = baseRequest(); // empty questionResponses by default
        when(surveyRepository.insert(any(SatisfactionSurvey.class))).thenReturn(1);

        // Act
        SurveyDTO result = satisfactionService.submitSurvey(request);

        // Assert
        verify(responseRepository, times(0)).insert(any(SurveyResponse.class));
        assertThat(result.getEmployeeId()).isEqualTo(42L);
    }

    @Test
    @DisplayName("getSurveyResponses returns all per-question answers for a given survey")
    void getSurveyResponses_returnsResponsesForSurvey() {
        // Arrange
        SurveyResponse r1 = responseRow(1L, 100L, "compensation", "How fair is pay?", 4);
        SurveyResponse r2 = responseRow(2L, 100L, "management", "Rate management", 5);
        when(responseRepository.findBySurveyId(100L)).thenReturn(List.of(r1, r2));

        // Act
        List<SurveyResponseDto> result = satisfactionService.getSurveyResponses(100L);

        // Assert
        assertThat(result).hasSize(2);
        assertThat(result).extracting(SurveyResponseDto::getQuestionCode)
                .containsExactlyInAnyOrder("compensation", "management");
        assertThat(result.get(0).getSurveyId()).isEqualTo(100L);
    }

    // ==================== Department Satisfaction Analytics ====================

    @Test
    @DisplayName("getDepartmentSatisfaction computes averages and letter grade")
    void getDepartmentSatisfaction_returnsAggregatedMetrics() {
        // Arrange
        when(surveyRepository.findByDepartmentAndDateRange(anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(
                        surveyWithScores(Long.valueOf(1L), 5, 5, 4, 5, 5, 5),
                        surveyWithScores(Long.valueOf(2L), 4, 4, 4, 4, 4, 4),
                        surveyWithScores(Long.valueOf(3L), 3, 3, 3, 3, 3, 3)
                ));

        // Act
        DepartmentSatisfactionDto result = satisfactionService.getDepartmentSatisfaction(
                "Engineering", LocalDate.now().minusMonths(3), LocalDate.now());

        // Assert
        assertThat(result.getDepartment()).isEqualTo("Engineering");
        assertThat(result.getTotalSurveys()).isEqualTo(3L);
        assertThat(result.getAverageOverallScore()).isEqualTo(4.0);
        assertThat(result.getGrade()).isIn("A", "B");          // 4.0 is B+/A- territory
        assertThat(result.getCategory()).isIn("EXCELLENT", "GOOD");
        assertThat(result.getEngagementScore()).isNotNull();   // 2 promoters (4,5) of 3 = 66.66%
    }

    @Test
    @DisplayName("getDepartmentSatisfaction with no data returns zero-valued DTO")
    void getDepartmentSatisfaction_emptyData_returnsZeroes() {
        // Arrange
        when(surveyRepository.findByDepartmentAndDateRange(anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());

        // Act
        DepartmentSatisfactionDto result = satisfactionService.getDepartmentSatisfaction(
                "UnknownDept", LocalDate.now().minusMonths(1), LocalDate.now());

        // Assert
        assertThat(result.getDepartment()).isEqualTo("UnknownDept");
        assertThat(result.getTotalSurveys()).isEqualTo(0L);
        assertThat(result.getAverageOverallScore()).isNull();
        assertThat(result.getGrade()).isEqualTo("F");
    }

    @Test
    @DisplayName("listDepartmentSatisfactionRollup returns one row per department")
    void listDepartmentSatisfactionRollup_returnsPerDepartmentSummary() {
        // Arrange
        when(surveyRepository.listDistinctDepartments()).thenReturn(List.of("Engineering", "Sales"));
        when(surveyRepository.countByDepartment("Engineering")).thenReturn(10L);
        when(surveyRepository.countByDepartment("Sales")).thenReturn(5L);
        when(surveyRepository.findByDepartmentAvgScore("Engineering")).thenReturn(4.2);
        when(surveyRepository.findByDepartmentAvgScore("Sales")).thenReturn(3.5);

        // Act
        List<DepartmentSatisfactionDto> result = satisfactionService.listDepartmentSatisfactionRollup();

        // Assert
        assertThat(result).hasSize(2);
        assertThat(result).extracting(DepartmentSatisfactionDto::getDepartment)
                .containsExactlyInAnyOrder("Engineering", "Sales");
        DepartmentSatisfactionDto eng = result.stream()
                .filter(d -> "Engineering".equals(d.getDepartment())).findFirst().orElseThrow();
        assertThat(eng.getTotalSurveys()).isEqualTo(10L);
        assertThat(eng.getAverageOverallScore()).isEqualTo(4.2);
    }

    // ==================== Top / Bottom Dimensions ====================

    @Test
    @DisplayName("getTopAndBottomDimensions ranks dimensions by average score")
    void getTopAndBottomDimensions_ranksByAverage() {
        // Arrange — surveys where management scores highest (5,5) and work-life balance lowest (2,3).
        when(surveyRepository.findByDateRange(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of(
                        surveyWithScores(Long.valueOf(1L), 3, 4, 5, 3, 2, 3),
                        surveyWithScores(Long.valueOf(2L), 4, 5, 5, 4, 3, 4)
                ));

        // Act
        List<TopDimensionDto> result = satisfactionService.getTopAndBottomDimensions(
                LocalDate.now().minusMonths(1), LocalDate.now());

        // Assert — top dimension is management (avg 5.0), last is work-life balance (avg 2.5)
        assertThat(result).isNotEmpty();
        TopDimensionDto top = result.get(0);
        assertThat(top.getDimensionCode()).isEqualTo("management");
        assertThat(top.getAverageScore()).isEqualTo(5.0);
        assertThat(top.getRank()).isEqualTo(0);
        assertThat(top.getLabel()).isNotBlank();

        TopDimensionDto bottom = result.get(result.size() - 1);
        assertThat(bottom.getDimensionCode()).isEqualTo("workLifeBalance");
        assertThat(bottom.getAverageScore()).isEqualTo(2.5);
    }

    @Test
    @DisplayName("getTopAndBottomDimensions returns empty list when there is no data")
    void getTopAndBottomDimensions_emptyData_returnsEmpty() {
        when(surveyRepository.findByDateRange(any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(List.of());

        List<TopDimensionDto> result = satisfactionService.getTopAndBottomDimensions(
                LocalDate.now().minusMonths(1), LocalDate.now());

        assertThat(result).isEmpty();
    }

    // ==================== Per-Question Analytics ====================

    @Test
    @DisplayName("getQuestionAnalytics computes engagement and trend delta")
    void getQuestionAnalytics_aggregatesQuestionLevelMetrics() {
        // Arrange
        when(responseRepository.countByQuestionCode("compensation")).thenReturn(10L);
        when(responseRepository.averageScoreByQuestionCode("compensation")).thenReturn(4.0);
        when(responseRepository.countPromoters("compensation")).thenReturn(7L);
        when(responseRepository.countDetractors("compensation")).thenReturn(1L);
        when(responseRepository.averageScoreByQuestionCodeAndDateRange(
                anyString(), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(4.2);

        // Act
        QuestionAnalysisDto result = satisfactionService.getQuestionAnalytics(
                "compensation",
                LocalDate.now().minusMonths(1),
                LocalDate.now().minusDays(7),
                LocalDate.now());

        // Assert
        assertThat(result.getQuestionCode()).isEqualTo("compensation");
        assertThat(result.getTotalResponses()).isEqualTo(10L);
        assertThat(result.getAverageScore()).isEqualTo(4.0);
        assertThat(result.getPromoters()).isEqualTo(7L);
        assertThat(result.getDetractors()).isEqualTo(1L);
        // engagement = (7-1)/10*100 = 60
        assertThat(result.getEngagementScore()).isEqualTo(60.0);
    }

    // ==================== Anonymous Survey Lookup ====================

    @Test
    @DisplayName("getAnonymousSurveys returns DTOs for isAnonymous=true only")
    void getAnonymousSurveys_returnsOnlyAnonymous() {
        // Arrange
        SatisfactionSurvey anon = new SatisfactionSurvey();
        anon.setId(1L);
        anon.setIsAnonymous(true);
        anon.setOverallScore(4);
        when(surveyRepository.findAnonymousSurveys()).thenReturn(List.of(anon));

        // Act
        List<SurveyDTO> result = satisfactionService.getAnonymousSurveys();

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getIsAnonymous()).isTrue();
        verify(surveyRepository).findAnonymousSurveys();
    }

    // ==================== Risk Counts ====================

    @Test
    @DisplayName("countByRiskLevel delegates to repository")
    void countByRiskLevel_delegatesToRepository() {
        // Arrange
        when(riskRepository.countByRiskLevel("high")).thenReturn(7L);

        // Act
        Long result = satisfactionService.countByRiskLevel("high");

        // Assert
        assertThat(result).isEqualTo(7L);
        verify(riskRepository).countByRiskLevel("high");
    }

    @Test
    @DisplayName("getAverageScoreByCategory returns the repository average")
    void getAverageScoreByCategory_returnsAverage() {
        // Arrange
        when(surveyRepository.findAverageScoreByCategory("quarterly")).thenReturn(4.25);

        // Act
        Double result = satisfactionService.getAverageScoreByCategory("quarterly");

        // Assert
        assertThat(result).isEqualTo(4.25);
        verify(surveyRepository, atLeastOnce()).findAverageScoreByCategory("quarterly");
    }

    // ==================== helpers ====================

    private SurveyRequest baseRequest() {
        SurveyRequest request = new SurveyRequest();
        request.setEmployeeId(42L);
        request.setOverallScore(4);
        request.setWorkEnvironmentScore(4);
        request.setManagementScore(4);
        request.setCompensationScore(3);
        request.setWorkLifeBalanceScore(4);
        request.setCareerGrowthScore(4);
        request.setCategory("quarterly");
        request.setIsAnonymous(false);
        request.setDepartment("Engineering");
        request.setQuestionResponses(new ArrayList<>());
        return request;
    }

    private SurveyQuestionResponse question(String code, String text, Integer score) {
        SurveyQuestionResponse q = new SurveyQuestionResponse();
        q.setQuestionCode(code);
        q.setQuestionText(text);
        q.setScore(score);
        q.setAnswerType("SCORE");
        return q;
    }

    private SurveyResponse responseRow(Long id, Long surveyId, String code, String text, Integer score) {
        SurveyResponse r = new SurveyResponse();
        r.setId(id);
        r.setSurveyId(surveyId);
        r.setQuestionCode(code);
        r.setQuestionText(text);
        r.setScore(score);
        return r;
    }

    private SatisfactionSurvey surveyWithScores(Long id, int overall, int we, int mgmt, int comp, int wlb, int cg) {
        SatisfactionSurvey s = new SatisfactionSurvey();
        s.setId(id);
        s.setEmployeeId(id);
        s.setOverallScore(overall);
        s.setWorkEnvironmentScore(we);
        s.setManagementScore(mgmt);
        s.setCompensationScore(comp);
        s.setWorkLifeBalanceScore(wlb);
        s.setCareerGrowthScore(cg);
        s.setSurveyDate(LocalDate.now().minusDays(1));
        s.setDepartment("Engineering");
        return s;
    }
}