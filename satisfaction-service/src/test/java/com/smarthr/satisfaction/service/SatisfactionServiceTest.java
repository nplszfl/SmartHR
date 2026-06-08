package com.smarthr.satisfaction.service;

import com.smarthr.common.exception.BusinessException;
import com.smarthr.satisfaction.dto.SurveyDTO;
import com.smarthr.satisfaction.dto.SurveyRequest;
import com.smarthr.satisfaction.dto.TurnoverRiskDTO;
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
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SatisfactionServiceTest {

    @Mock
    private SatisfactionSurveyRepository surveyRepository;

    @Mock
    private TurnoverRiskRepository riskRepository;

    @Mock
    private SurveyResponseRepository responseRepository;

    private SatisfactionService satisfactionService;

    @BeforeEach
    void setUp() {
        satisfactionService = new SatisfactionService(surveyRepository, riskRepository, responseRepository);
    }

    // ==================== Survey Tests ====================

    @Test
    void submitSurvey_withValidRequest_returnsSurvey() {
        // Arrange
        SurveyRequest request = new SurveyRequest();
        request.setEmployeeId(1L);
        request.setOverallScore(4);
        request.setWorkEnvironmentScore(4);
        request.setManagementScore(5);
        request.setCompensationScore(3);
        request.setWorkLifeBalanceScore(4);
        request.setCareerGrowthScore(4);
        request.setCategory("quarterly");
        request.setIsAnonymous(true);

        when(surveyRepository.insert(any(SatisfactionSurvey.class))).thenReturn(1);

        // Act
        SurveyDTO result = satisfactionService.submitSurvey(request);

        // Assert
        assertThat(result.getEmployeeId()).isEqualTo(1L);
        assertThat(result.getOverallScore()).isEqualTo(4);
        assertThat(result.getIsAnonymous()).isTrue();
        verify(surveyRepository).insert(any(SatisfactionSurvey.class));
        // No per-question responses were supplied, so no response rows should be written.
        verify(responseRepository, times(0)).insert(any(SurveyResponse.class));
    }

    @Test
    void getSurveyById_notFound_throwsException() {
        // Arrange
        Long surveyId = 999L;
        when(surveyRepository.selectById(surveyId)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> satisfactionService.getSurveyById(surveyId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Survey not found");
    }

    @Test
    void getSurveysByEmployee_returnsSurveys() {
        // Arrange
        Long employeeId = 1L;
        SatisfactionSurvey survey = new SatisfactionSurvey();
        survey.setId(1L);
        survey.setEmployeeId(employeeId);
        survey.setOverallScore(4);
        survey.setSurveyDate(LocalDate.now());

        when(surveyRepository.findByEmployeeId(employeeId)).thenReturn(List.of(survey));

        // Act
        List<SurveyDTO> result = satisfactionService.getSurveysByEmployee(employeeId);

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getOverallScore()).isEqualTo(4);
    }

    @Test
    void getRecentSurveys_returnsLimitedResults() {
        // Arrange
        SatisfactionSurvey survey1 = new SatisfactionSurvey();
        survey1.setId(1L);
        survey1.setEmployeeId(1L);
        survey1.setOverallScore(4);
        survey1.setSubmittedAt(LocalDateTime.now());

        SatisfactionSurvey survey2 = new SatisfactionSurvey();
        survey2.setId(2L);
        survey2.setEmployeeId(2L);
        survey2.setOverallScore(5);
        survey2.setSubmittedAt(LocalDateTime.now().minusHours(1));

        when(surveyRepository.selectList(null)).thenReturn(List.of(survey1, survey2));

        // Act
        List<SurveyDTO> result = satisfactionService.getRecentSurveys(1);

        // Assert
        assertThat(result).hasSize(1);
    }

    // ==================== Trend Analysis Tests ====================

    @Test
    void getSatisfactionTrend_withData_returnsTrend() {
        // Arrange
        LocalDate now = LocalDate.now();
        SatisfactionSurvey survey1 = new SatisfactionSurvey();
        survey1.setId(1L);
        survey1.setOverallScore(3);
        survey1.setSurveyDate(now.minusMonths(3));
        
        SatisfactionSurvey survey2 = new SatisfactionSurvey();
        survey2.setId(2L);
        survey2.setOverallScore(4);
        survey2.setSurveyDate(now);

        when(surveyRepository.findByDateRange(any(), any())).thenReturn(List.of(survey1, survey2));

        // Act
        var result = satisfactionService.getSatisfactionTrend("quarterly", 6);

        // Assert
        assertThat(result.getAverageScore()).isNotNull();
        assertThat(result.getTotalResponses()).isEqualTo(2);
    }

    @Test
    void getSatisfactionTrend_noData_returnsEmpty() {
        // Arrange
        when(surveyRepository.findByDateRange(any(), any())).thenReturn(List.of());

        // Act
        var result = satisfactionService.getSatisfactionTrend("quarterly", 6);

        // Assert
        assertThat(result.getAverageScore()).isNull();
        assertThat(result.getTotalResponses()).isEqualTo(0);
    }

    // ==================== Turnover Risk Tests ====================

    @Test
    void assessTurnoverRisk_noSurveys_setsMediumRisk() {
        // Arrange
        Long employeeId = 1L;
        when(surveyRepository.findByEmployeeId(employeeId)).thenReturn(List.of());
        when(riskRepository.insert(any(TurnoverRisk.class))).thenReturn(1);

        // Act
        TurnoverRiskDTO result = satisfactionService.assessTurnoverRisk(employeeId);

        // Assert
        assertThat(result.getRiskLevel()).isEqualTo("medium");
        assertThat(result.getEmployeeId()).isEqualTo(employeeId);
    }

    @Test
    void assessTurnoverRisk_lowScore_setsCriticalRisk() {
        // Arrange
        Long employeeId = 1L;
        SatisfactionSurvey lowScoreSurvey = new SatisfactionSurvey();
        lowScoreSurvey.setOverallScore(2);

        when(surveyRepository.findByEmployeeId(employeeId)).thenReturn(List.of(lowScoreSurvey));
        when(riskRepository.insert(any(TurnoverRisk.class))).thenReturn(1);

        // Act
        TurnoverRiskDTO result = satisfactionService.assessTurnoverRisk(employeeId);

        // Assert
        assertThat(result.getRiskLevel()).isEqualTo("critical");
    }

    @Test
    void assessTurnoverRisk_highScore_setsLowRisk() {
        // Arrange
        Long employeeId = 1L;
        SatisfactionSurvey highScoreSurvey = new SatisfactionSurvey();
        highScoreSurvey.setOverallScore(5);

        when(surveyRepository.findByEmployeeId(employeeId)).thenReturn(List.of(highScoreSurvey));
        when(riskRepository.insert(any(TurnoverRisk.class))).thenReturn(1);

        // Act
        TurnoverRiskDTO result = satisfactionService.assessTurnoverRisk(employeeId);

        // Assert
        assertThat(result.getRiskLevel()).isEqualTo("low");
    }

    @Test
    void getRiskAnalysis_returnsAnalysis() {
        // Arrange
        TurnoverRisk highRisk = new TurnoverRisk();
        highRisk.setId(1L);
        highRisk.setEmployeeId(1L);
        highRisk.setRiskLevel("high");
        highRisk.setSatisfactionScore(2);

        when(riskRepository.selectList(null)).thenReturn(List.of(highRisk));
        when(riskRepository.findHighRisk()).thenReturn(List.of(highRisk));

        // Act
        var result = satisfactionService.getRiskAnalysis();

        // Assert
        assertThat(result.getHighRiskCount()).isEqualTo(1);
        assertThat(result.getCriticalRisks()).hasSize(1);
    }

    @Test
    void updateRiskReview_notFound_throwsException() {
        // Arrange
        Long riskId = 999L;
        when(riskRepository.selectById(riskId)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> 
                satisfactionService.updateRiskReview(riskId, "Reviewed", LocalDate.now()))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Risk record not found");
    }
}