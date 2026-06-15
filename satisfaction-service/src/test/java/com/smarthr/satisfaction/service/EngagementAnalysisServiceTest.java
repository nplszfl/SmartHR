package com.smarthr.satisfaction.service;

import com.smarthr.common.exception.BusinessException;
import com.smarthr.satisfaction.dto.DimensionRankingDto;
import com.smarthr.satisfaction.dto.EngagementScoreDto;
import com.smarthr.satisfaction.dto.EngagementSurveyRequest;
import com.smarthr.satisfaction.dto.EngagementTrendDto;
import com.smarthr.satisfaction.model.EngagementDimension;
import com.smarthr.satisfaction.model.EngagementSurvey;
import com.smarthr.satisfaction.repository.EngagementSurveyRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link EngagementAnalysisService}.
 *
 * Covers all five public methods, including edge cases:
 * - empty input,
 * - single-dimension data,
 * - weighted composite correctness,
 * - threshold filtering for at-risk,
 * - trend direction derivation,
 * - input validation (invalid dimension, score out of range, non-positive period count).
 */
@ExtendWith(MockitoExtension.class)
class EngagementAnalysisServiceTest {

    @Mock
    private EngagementSurveyRepository repository;

    private EngagementAnalysisService service;

    @BeforeEach
    void setUp() {
        service = new EngagementAnalysisService(repository);
    }

    // ---------------------------------------------------------------------
    // Helpers
    // ---------------------------------------------------------------------

    private static EngagementSurvey row(Long employeeId, String period, EngagementDimension dim,
                                        Integer score, Long departmentId) {
        EngagementSurvey r = new EngagementSurvey();
        r.setEmployeeId(employeeId);
        r.setPeriod(period);
        r.setDimension(dim.name());
        r.setScore(score);
        r.setDepartmentId(departmentId);
        r.setCreatedAt(LocalDateTime.now());
        return r;
    }

    private static EngagementSurveyRequest req(Long employeeId, String period,
                                               EngagementDimension dim, Integer score, Long deptId) {
        EngagementSurveyRequest r = new EngagementSurveyRequest();
        r.setEmployeeId(employeeId);
        r.setPeriod(period);
        r.setDimension(dim == null ? null : dim.name());
        r.setScore(score);
        r.setDepartmentId(deptId);
        return r;
    }

    // ==================== recordSurvey ====================

    @Test
    @DisplayName("recordSurvey: persists a row with the right fields and timestamp")
    void recordSurvey_persistsRow() {
        EngagementSurveyRequest request = req(101L, "2026-Q1",
                EngagementDimension.WORK_CONTENT, 8, 7L);
        when(repository.insert(any(EngagementSurvey.class))).thenReturn(1);

        EngagementSurvey saved = service.recordSurvey(request);

        ArgumentCaptor<EngagementSurvey> captor = ArgumentCaptor.forClass(EngagementSurvey.class);
        verify(repository).insert(captor.capture());
        EngagementSurvey inserted = captor.getValue();
        assertThat(inserted.getEmployeeId()).isEqualTo(101L);
        assertThat(inserted.getPeriod()).isEqualTo("2026-Q1");
        assertThat(inserted.getDimension()).isEqualTo("WORK_CONTENT");
        assertThat(inserted.getScore()).isEqualTo(8);
        assertThat(inserted.getDepartmentId()).isEqualTo(7L);
        assertThat(inserted.getCreatedAt()).isNotNull();
        assertThat(saved.getEmployeeId()).isEqualTo(101L);
    }

    @Test
    @DisplayName("recordSurvey: rejects unknown dimension name")
    void recordSurvey_invalidDimension() {
        EngagementSurveyRequest request = req(1L, "2026-Q1", null, 5, 1L);
        request.setDimension("NOT_A_REAL_DIM");

        assertThatThrownBy(() -> service.recordSurvey(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Unknown dimension");
        verify(repository, never()).insert(any(EngagementSurvey.class));
    }

    @Test
    @DisplayName("recordSurvey: rejects score outside 1..10")
    void recordSurvey_scoreOutOfRange() {
        EngagementSurveyRequest request = req(1L, "2026-Q1", EngagementDimension.TEAM, 11, 1L);
        assertThatThrownBy(() -> service.recordSurvey(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("between 1 and 10");
        verify(repository, never()).insert(any(EngagementSurvey.class));
    }

    @Test
    @DisplayName("recordSurvey: rejects null score")
    void recordSurvey_nullScore() {
        EngagementSurveyRequest request = req(1L, "2026-Q1", EngagementDimension.TEAM, null, 1L);
        assertThatThrownBy(() -> service.recordSurvey(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("between 1 and 10");
    }

    // ==================== calculateEngagementScore ====================

    @Test
    @DisplayName("calculateEngagementScore: returns null composite when no data exists")
    void calculateEngagementScore_empty() {
        when(repository.findByEmployeeIdAndPeriod(1L, "2026-Q1")).thenReturn(Collections.emptyList());

        EngagementScoreDto dto = service.calculateEngagementScore(1L, "2026-Q1");

        assertThat(dto.getEmployeeId()).isEqualTo(1L);
        assertThat(dto.getPeriod()).isEqualTo("2026-Q1");
        assertThat(dto.getCompositeScore()).isNull();
        assertThat(dto.getDimensionsScored()).isZero();
    }

    @Test
    @DisplayName("calculateEngagementScore: weighted composite with full dimension coverage")
    void calculateEngagementScore_fullCoverage() {
        // Every dimension answered with 10 -> composite must be 10.0.
        List<EngagementSurvey> rows = new ArrayList<>();
        for (EngagementDimension d : EngagementDimension.values()) {
            rows.add(row(1L, "2026-Q1", d, 10, 1L));
        }
        when(repository.findByEmployeeIdAndPeriod(1L, "2026-Q1")).thenReturn(rows);

        EngagementScoreDto dto = service.calculateEngagementScore(1L, "2026-Q1");

        assertThat(dto.getCompositeScore()).isEqualTo(10.0);
        assertThat(dto.getGrade()).isEqualTo("EXCELLENT");
        assertThat(dto.getDimensionsScored()).isEqualTo(EngagementDimension.values().length);
        assertThat(dto.getPerDimensionScore()).containsKeys("WORK_CONTENT", "COMPENSATION", "CAREER_GROWTH");
    }

    @Test
    @DisplayName("calculateEngagementScore: weighted composite reflects dimension weights")
    void calculateEngagementScore_weightsAreApplied() {
        // WORK_CONTENT=10 (w=0.20), COMPENSATION=2 (w=0.20), other 5 dims = 6 (w=0.60).
        // Sum of weights = 0.20+0.20+0.15+0.15+0.10+0.10+0.10 = 1.0
        // weighted = 10*0.20 + 2*0.20 + 6*0.15 + 6*0.15 + 6*0.10 + 6*0.10 + 6*0.10
        //          = 2.0 + 0.4 + 0.9 + 0.9 + 0.6 + 0.6 + 0.6 = 6.0
        List<EngagementSurvey> rows = new ArrayList<>();
        rows.add(row(1L, "2026-Q1", EngagementDimension.WORK_CONTENT, 10, 1L));
        rows.add(row(1L, "2026-Q1", EngagementDimension.COMPENSATION, 2, 1L));
        rows.add(row(1L, "2026-Q1", EngagementDimension.CAREER_GROWTH, 6, 1L));
        rows.add(row(1L, "2026-Q1", EngagementDimension.MANAGEMENT, 6, 1L));
        rows.add(row(1L, "2026-Q1", EngagementDimension.WORK_LIFE_BALANCE, 6, 1L));
        rows.add(row(1L, "2026-Q1", EngagementDimension.TEAM, 6, 1L));
        rows.add(row(1L, "2026-Q1", EngagementDimension.COMPANY_CULTURE, 6, 1L));
        when(repository.findByEmployeeIdAndPeriod(1L, "2026-Q1")).thenReturn(rows);

        EngagementScoreDto dto = service.calculateEngagementScore(1L, "2026-Q1");

        assertThat(dto.getCompositeScore()).isCloseTo(6.0, org.assertj.core.data.Offset.offset(0.001));
    }

    @Test
    @DisplayName("calculateEngagementScore: single-dimension input still produces a composite")
    void calculateEngagementScore_singleDimension() {
        when(repository.findByEmployeeIdAndPeriod(1L, "2026-Q1"))
                .thenReturn(List.of(row(1L, "2026-Q1", EngagementDimension.TEAM, 7, 1L)));

        EngagementScoreDto dto = service.calculateEngagementScore(1L, "2026-Q1");

        assertThat(dto.getCompositeScore()).isEqualTo(7.0);
        assertThat(dto.getDimensionsScored()).isEqualTo(1);
        assertThat(dto.getPerDimensionScore()).containsEntry("TEAM", 7.0);
    }

    @Test
    @DisplayName("calculateEngagementScore: duplicate rows for same dimension are averaged")
    void calculateEngagementScore_duplicatesAveraged() {
        when(repository.findByEmployeeIdAndPeriod(1L, "2026-Q1"))
                .thenReturn(List.of(
                        row(1L, "2026-Q1", EngagementDimension.WORK_CONTENT, 8, 1L),
                        row(1L, "2026-Q1", EngagementDimension.WORK_CONTENT, 4, 1L)
                ));

        EngagementScoreDto dto = service.calculateEngagementScore(1L, "2026-Q1");

        assertThat(dto.getCompositeScore()).isCloseTo(6.0, org.assertj.core.data.Offset.offset(0.001));
        assertThat(dto.getPerDimensionScore()).containsEntry("WORK_CONTENT", 6.0);
    }

    // ==================== getDimensionRanking ====================

    @Test
    @DisplayName("getDimensionRanking: returns weak-first ordering and surfaces weakest dimension")
    void getDimensionRanking_ordersWeakestFirst() {
        List<EngagementSurvey> rows = List.of(
                row(1L, "2026-Q1", EngagementDimension.WORK_CONTENT, 9, 10L),
                row(2L, "2026-Q1", EngagementDimension.WORK_CONTENT, 7, 10L),
                row(1L, "2026-Q1", EngagementDimension.COMPENSATION, 4, 10L),
                row(2L, "2026-Q1", EngagementDimension.COMPENSATION, 6, 10L),
                row(1L, "2026-Q1", EngagementDimension.TEAM, 8, 10L)
        );
        when(repository.findByDepartmentIdAndPeriod(10L, "2026-Q1")).thenReturn(rows);

        DimensionRankingDto dto = service.getDimensionRanking(10L, "2026-Q1");

        assertThat(dto.getTotalResponses()).isEqualTo(5);
        assertThat(dto.getDepartmentAverage()).isEqualTo((9 + 7 + 4 + 6 + 8) / 5.0);
        // Compensation averages 5.0 (lowest), then WORK_CONTENT 8.0, then TEAM 8.0.
        // When ties exist, we still expect COMPENSATION at rank 0.
        assertThat(dto.getWeakestDimension()).isEqualTo("COMPENSATION");
        assertThat(dto.getWeakestScore()).isEqualTo(5.0);
        assertThat(dto.getRanking().get(0).getDimensionCode()).isEqualTo("COMPENSATION");
        assertThat(dto.getRanking().get(0).isAlert()).isTrue(); // 5.0 < 6.0
        assertThat(dto.getRanking().get(0).getRespondents()).isEqualTo(2);
    }

    @Test
    @DisplayName("getDimensionRanking: empty data still returns a stable DTO")
    void getDimensionRanking_empty() {
        when(repository.findByDepartmentIdAndPeriod(10L, "2026-Q1")).thenReturn(Collections.emptyList());

        DimensionRankingDto dto = service.getDimensionRanking(10L, "2026-Q1");

        assertThat(dto.getTotalResponses()).isZero();
        assertThat(dto.getRanking()).isEmpty();
        assertThat(dto.getDepartmentAverage()).isNull();
    }

    @Test
    @DisplayName("getDimensionRanking: dimensions with no responses are flagged as alert")
    void getDimensionRanking_unansweredDimensionsAlert() {
        when(repository.findByDepartmentIdAndPeriod(10L, "2026-Q1"))
                .thenReturn(List.of(
                        row(1L, "2026-Q1", EngagementDimension.WORK_CONTENT, 8, 10L)
                ));

        DimensionRankingDto dto = service.getDimensionRanking(10L, "2026-Q1");

        // 7 dimensions expected in ranking, only WORK_CONTENT was answered.
        assertThat(dto.getRanking()).hasSize(EngagementDimension.values().length);
        long unansweredAlert = dto.getRanking().stream()
                .filter(e -> e.getRespondents() == 0 && e.isAlert()).count();
        assertThat(unansweredAlert).isEqualTo(EngagementDimension.values().length - 1);
    }

    // ==================== getAtRiskEmployees ====================

    @Test
    @DisplayName("getAtRiskEmployees: returns only employees below the threshold")
    void getAtRiskEmployees_filtersByThreshold() {
        when(repository.findDistinctEmployeeIdsByPeriod("2026-Q1")).thenReturn(List.of(1L, 2L, 3L));

        // Emp 1: high composite (~7.5), safe.
        when(repository.findByEmployeeIdAndPeriod(1L, "2026-Q1")).thenReturn(fullRow(8, 8, 7, 7, 7, 7, 7));
        // Emp 2: low composite (~3.0), at risk.
        when(repository.findByEmployeeIdAndPeriod(2L, "2026-Q1")).thenReturn(fullRow(3, 3, 3, 3, 3, 3, 3));
        // Emp 3: borderline (~5.5), at risk when threshold=6.0.
        when(repository.findByEmployeeIdAndPeriod(3L, "2026-Q1")).thenReturn(fullRow(5, 6, 5, 5, 5, 5, 5));

        List<EngagementScoreDto> atRisk = service.getAtRiskEmployees("2026-Q1", 6.0);

        assertThat(atRisk).hasSize(2);
        // Worst first.
        assertThat(atRisk.get(0).getEmployeeId()).isEqualTo(2L);
        assertThat(atRisk.get(1).getEmployeeId()).isEqualTo(3L);
        assertThat(atRisk.get(0).getCompositeScore()).isLessThan(atRisk.get(1).getCompositeScore());
    }

    @Test
    @DisplayName("getAtRiskEmployees: empty when no employees have submitted for the period")
    void getAtRiskEmployees_noSubmissions() {
        when(repository.findDistinctEmployeeIdsByPeriod("2026-Q1")).thenReturn(Collections.emptyList());

        List<EngagementScoreDto> atRisk = service.getAtRiskEmployees("2026-Q1", 6.0);

        assertThat(atRisk).isEmpty();
        verify(repository, never()).findByEmployeeIdAndPeriod(anyLong(), eq("2026-Q1"));
    }

    @Test
    @DisplayName("getAtRiskEmployees: respects a higher threshold")
    void getAtRiskEmployees_higherThreshold() {
        when(repository.findDistinctEmployeeIdsByPeriod("2026-Q1")).thenReturn(List.of(1L));
        when(repository.findByEmployeeIdAndPeriod(1L, "2026-Q1"))
                .thenReturn(fullRow(7, 7, 7, 7, 7, 7, 7));

        // 7.0 is safe at threshold=6.0...
        assertThat(service.getAtRiskEmployees("2026-Q1", 6.0)).isEmpty();
        // ...but at risk at threshold=7.5.
        List<EngagementScoreDto> atRisk = service.getAtRiskEmployees("2026-Q1", 7.5);
        assertThat(atRisk).hasSize(1);
        assertThat(atRisk.get(0).getEmployeeId()).isEqualTo(1L);
    }

    // ==================== getEngagementTrend ====================

    @Test
    @DisplayName("getEngagementTrend: derives improving trend when latest > earliest by >0.3")
    void getEngagementTrend_improving() {
        when(repository.findByDepartmentIdAndPeriods(eq(10L), any())).thenReturn(List.of(
                row(1L, "2025-Q4", EngagementDimension.WORK_CONTENT, 5, 10L),
                row(2L, "2025-Q4", EngagementDimension.COMPENSATION, 5, 10L),
                row(1L, "2026-Q1", EngagementDimension.WORK_CONTENT, 6, 10L),
                row(2L, "2026-Q1", EngagementDimension.COMPENSATION, 7, 10L),
                row(1L, "2026-Q2", EngagementDimension.WORK_CONTENT, 9, 10L),
                row(2L, "2026-Q2", EngagementDimension.COMPENSATION, 9, 10L)
        ));

        EngagementTrendDto trend = service.getEngagementTrend(10L, 3);

        assertThat(trend.getPoints()).hasSize(3);
        assertThat(trend.getPoints().get(0).getPeriod()).isEqualTo("2025-Q4");
        assertThat(trend.getPoints().get(0).getCompositeScore()).isCloseTo(5.0, org.assertj.core.data.Offset.offset(0.001));
        assertThat(trend.getPoints().get(2).getPeriod()).isEqualTo("2026-Q2");
        assertThat(trend.getPoints().get(2).getCompositeScore()).isCloseTo(9.0, org.assertj.core.data.Offset.offset(0.001));
        assertThat(trend.getEarliestComposite()).isCloseTo(5.0, org.assertj.core.data.Offset.offset(0.001));
        assertThat(trend.getLatestComposite()).isCloseTo(9.0, org.assertj.core.data.Offset.offset(0.001));
        assertThat(trend.getDelta()).isCloseTo(4.0, org.assertj.core.data.Offset.offset(0.001));
        assertThat(trend.getTrend()).isEqualTo("improving");
    }

    @Test
    @DisplayName("getEngagementTrend: declining trend when delta < -0.3")
    void getEngagementTrend_declining() {
        when(repository.findByDepartmentIdAndPeriods(eq(10L), any())).thenReturn(List.of(
                row(1L, "2026-Q1", EngagementDimension.WORK_CONTENT, 9, 10L),
                row(2L, "2026-Q1", EngagementDimension.COMPENSATION, 9, 10L),
                row(1L, "2026-Q2", EngagementDimension.WORK_CONTENT, 5, 10L),
                row(2L, "2026-Q2", EngagementDimension.COMPENSATION, 5, 10L)
        ));

        EngagementTrendDto trend = service.getEngagementTrend(10L, 2);

        assertThat(trend.getTrend()).isEqualTo("declining");
        assertThat(trend.getDelta()).isCloseTo(-4.0, org.assertj.core.data.Offset.offset(0.001));
    }

    @Test
    @DisplayName("getEngagementTrend: returns empty points when no data exists")
    void getEngagementTrend_empty() {
        when(repository.findByDepartmentIdAndPeriods(eq(10L), any()))
                .thenReturn(Collections.emptyList());

        EngagementTrendDto trend = service.getEngagementTrend(10L, 6);

        assertThat(trend.getPoints()).hasSize(6);
        assertThat(trend.getPoints()).allSatisfy(p -> {
            assertThat(p.getRespondents()).isZero();
            assertThat(p.getCompositeScore()).isNull();
        });
        assertThat(trend.getTrend()).isEqualTo("stable");
    }

    @Test
    @DisplayName("getEngagementTrend: rejects non-positive period count")
    void getEngagementTrend_invalidPeriods() {
        assertThatThrownBy(() -> service.getEngagementTrend(10L, 0))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("periods must be positive");
        verify(repository, never()).findByDepartmentIdAndPeriods(anyLong(), any());
    }

    // ---------------------------------------------------------------------
    // Composite test helper: builds a list of rows that covers all dimensions
    // with the supplied scores (in enum order).
    // ---------------------------------------------------------------------
    private static List<EngagementSurvey> fullRow(int... scores) {
        EngagementDimension[] dims = EngagementDimension.values();
        if (scores.length != dims.length) {
            throw new IllegalArgumentException("expected " + dims.length + " scores");
        }
        List<EngagementSurvey> rows = new ArrayList<>();
        for (int i = 0; i < dims.length; i++) {
            rows.add(row(1L, "2026-Q1", dims[i], scores[i], 1L));
        }
        return rows;
    }
}