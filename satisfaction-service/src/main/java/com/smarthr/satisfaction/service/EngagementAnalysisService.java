package com.smarthr.satisfaction.service;

import com.smarthr.common.exception.BusinessException;
import com.smarthr.satisfaction.dto.DimensionRankingDto;
import com.smarthr.satisfaction.dto.EngagementScoreDto;
import com.smarthr.satisfaction.dto.EngagementTrendDto;
import com.smarthr.satisfaction.dto.EngagementSurveyRequest;
import com.smarthr.satisfaction.model.EngagementDimension;
import com.smarthr.satisfaction.model.EngagementSurvey;
import com.smarthr.satisfaction.repository.EngagementSurveyRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Multi-dimensional employee engagement analysis.
 *
 * Each engagement survey is one row = one employee's score on one dimension for one
 * period. The composite engagement score is a weighted average of all dimensions
 * supplied by an employee (weights live in {@link EngagementDimension}).
 *
 * Design notes:
 * - The composite is intentionally tolerant of partial data — if an employee only
 *   answered WORK_CONTENT, the composite is computed from that single dimension
 *   normalised to its weight. (This is a deliberate choice so a quick pulse check
 *   still surfaces a useful signal rather than returning null.)
 * - Dimension ranking for a department sorts weakest-first so HR sees the alert
 *   surfaces without doing any further sorting in the UI.
 * - At-risk detection is intentionally a single method that can be called from
 *   either a scheduled job or an on-demand dashboard.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EngagementAnalysisService {

    /** Default alert threshold for "at risk" dimension flags (1-10 scale). */
    public static final double DEFAULT_ALERT_THRESHOLD = 6.0;

    private final EngagementSurveyRepository repository;

    // ==================== Recording ====================

    /**
     * Persist a single dimension score for an employee.
     *
     * Validates the dimension name and score range before writing.
     */
    @Transactional
    public EngagementSurvey recordSurvey(EngagementSurveyRequest request) {
        EngagementDimension dimension = parseDimension(request.getDimension());
        if (request.getScore() == null || request.getScore() < 1 || request.getScore() > 10) {
            throw new BusinessException(400, "score must be between 1 and 10");
        }

        EngagementSurvey row = new EngagementSurvey();
        row.setEmployeeId(request.getEmployeeId());
        row.setPeriod(request.getPeriod());
        row.setDimension(dimension.name());
        row.setScore(request.getScore());
        row.setComment(request.getComment());
        row.setDepartmentId(request.getDepartmentId());
        row.setDepartment(request.getDepartment());
        LocalDateTime now = LocalDateTime.now();
        row.setCreatedAt(now);

        repository.insert(row);
        log.info("Recorded engagement survey: employee={} period={} dimension={} score={}",
                request.getEmployeeId(), request.getPeriod(), dimension, request.getScore());
        return row;
    }

    // ==================== Composite Score ====================

    /**
     * Weighted composite engagement score for an employee in a given period.
     * Returns a DTO with composite + per-dimension breakdown. Null composite when
     * there is no survey data for that employee+period.
     */
    public EngagementScoreDto calculateEngagementScore(Long employeeId, String period) {
        List<EngagementSurvey> rows = repository.findByEmployeeIdAndPeriod(employeeId, period);

        EngagementScoreDto dto = new EngagementScoreDto();
        dto.setEmployeeId(employeeId);
        dto.setPeriod(period);

        if (rows.isEmpty()) {
            return dto; // composite remains null
        }

        // Per-dimension average (an employee may have answered the same dimension twice;
        // we average those rows so they don't get double-weighted).
        Map<EngagementDimension, Double> avgByDim = new LinkedHashMap<>();
        Map<EngagementDimension, Integer> countByDim = new HashMap<>();
        for (EngagementSurvey row : rows) {
            EngagementDimension dim = parseDimensionOrNull(row.getDimension());
            if (dim == null || row.getScore() == null) continue;
            avgByDim.merge(dim, row.getScore().doubleValue(), Double::sum);
            countByDim.merge(dim, 1, Integer::sum);
        }
        Map<String, Double> perDimOut = new LinkedHashMap<>();
        Map<EngagementDimension, Double> avgClean = new LinkedHashMap<>();
        for (Map.Entry<EngagementDimension, Double> e : avgByDim.entrySet()) {
            int count = countByDim.getOrDefault(e.getKey(), 1);
            double avg = e.getValue() / count;
            avgClean.put(e.getKey(), avg);
            perDimOut.put(e.getKey().name(), avg);
        }

        double composite = computeWeightedComposite(avgClean);
        dto.setCompositeScore(composite);
        dto.setGrade(gradeFor(composite));
        dto.setDimensionsScored(avgClean.size());
        dto.setPerDimensionScore(perDimOut);
        return dto;
    }

    // ==================== Department Dimension Ranking ====================

    /**
     * Ranks dimensions within a department for a given period.
     * Dimensions are returned weakest-first so the top of the list is the action item.
     * Empty ranking (with zero totalResponses) when no data is present.
     */
    public DimensionRankingDto getDimensionRanking(Long departmentId, String period) {
        List<EngagementSurvey> rows = repository.findByDepartmentIdAndPeriod(departmentId, period);

        DimensionRankingDto dto = new DimensionRankingDto();
        dto.setDepartmentId(departmentId);
        dto.setPeriod(period);
        dto.setTotalResponses(rows.size());

        if (rows.isEmpty()) {
            return dto;
        }

        // Per-dimension average and respondent count across the department.
        Map<EngagementDimension, double[]> sumCount = new HashMap<>();
        // sumCount[0] = sum, [1] = count
        for (EngagementSurvey row : rows) {
            EngagementDimension dim = parseDimensionOrNull(row.getDimension());
            if (dim == null || row.getScore() == null) continue;
            sumCount.computeIfAbsent(dim, k -> new double[2]);
            double[] sc = sumCount.get(dim);
            sc[0] += row.getScore();
            sc[1] += 1;
        }

        List<DimensionRankingDto.DimensionEntry> entries = new ArrayList<>();
        for (Map.Entry<EngagementDimension, double[]> e : sumCount.entrySet()) {
            double avg = e.getValue()[1] == 0 ? 0.0 : e.getValue()[0] / e.getValue()[1];
            DimensionRankingDto.DimensionEntry entry = new DimensionRankingDto.DimensionEntry();
            entry.setDimensionCode(e.getKey().name());
            entry.setLabel(e.getKey().getLabel());
            entry.setAverageScore(avg);
            entry.setRespondents((int) e.getValue()[1]);
            entry.setAlert(avg < DEFAULT_ALERT_THRESHOLD);
            entries.add(entry);
        }

        // Ensure every known dimension shows up (even when no one answered it) so the
        // ranking UI has a stable shape.
        for (EngagementDimension dim : EngagementDimension.values()) {
            if (sumCount.containsKey(dim)) continue;
            DimensionRankingDto.DimensionEntry entry = new DimensionRankingDto.DimensionEntry();
            entry.setDimensionCode(dim.name());
            entry.setLabel(dim.getLabel());
            entry.setAverageScore(null);
            entry.setRespondents(0);
            entry.setAlert(true);
            entries.add(entry);
        }

        // Sort: nulls go last, then ascending by score (weakest first).
        entries.sort(Comparator.comparingDouble(
                (DimensionRankingDto.DimensionEntry e) -> e.getAverageScore() == null
                        ? Double.MAX_VALUE : e.getAverageScore()));
        for (int i = 0; i < entries.size(); i++) {
            entries.get(i).setRank(i);
        }
        dto.setRanking(entries);

        // Department-wide average across all submitted rows (treats every row equally,
        // not weighted by dimension — this is the "what is the overall mood" number).
        double deptAvg = rows.stream()
                .filter(r -> r.getScore() != null)
                .mapToInt(EngagementSurvey::getScore)
                .average()
                .orElse(0.0);
        dto.setDepartmentAverage(deptAvg);

        DimensionRankingDto.DimensionEntry weakest = entries.get(0);
        dto.setWeakestDimension(weakest.getDimensionCode());
        dto.setWeakestScore(weakest.getAverageScore());
        return dto;
    }

    // ==================== At-Risk Employees ====================

    /**
     * Returns at-risk employee summaries for a given period.
     *
     * An employee is "at risk" when their composite weighted score falls below the
     * supplied threshold (default 6.0). Iterates over distinct employees that have
     * submitted surveys in the period; cheaper than scanning every employee in the
     * system and matches how HR actually uses this endpoint.
     */
    public List<EngagementScoreDto> getAtRiskEmployees(String period, double threshold) {
        List<Long> employeeIds = repository.findDistinctEmployeeIdsByPeriod(period);
        if (employeeIds.isEmpty()) {
            return Collections.emptyList();
        }

        List<EngagementScoreDto> atRisk = new ArrayList<>();
        for (Long employeeId : employeeIds) {
            EngagementScoreDto score = calculateEngagementScore(employeeId, period);
            if (score.getCompositeScore() != null && score.getCompositeScore() < threshold) {
                atRisk.add(score);
            }
        }
        // Worst first so HR can triage.
        atRisk.sort(Comparator.comparingDouble(EngagementScoreDto::getCompositeScore));
        return atRisk;
    }

    // ==================== Department Trend ====================

    /**
     * Returns the last {@code periods} engagement periods for a department, in
     * chronological order (oldest first). {@code periods} are generated as
     * "YYYY-Qn" strings counting backwards from the current quarter.
     */
    public EngagementTrendDto getEngagementTrend(Long departmentId, int periods) {
        if (periods <= 0) {
            throw new BusinessException(400, "periods must be positive");
        }

        List<String> periodKeys = generateRecentPeriods(periods);
        List<EngagementSurvey> rows = repository.findByDepartmentIdAndPeriods(departmentId, periodKeys);

        // Group rows by period string.
        Map<String, List<EngagementSurvey>> byPeriod = rows.stream()
                .filter(r -> r.getPeriod() != null)
                .collect(Collectors.groupingBy(EngagementSurvey::getPeriod));

        List<EngagementTrendDto.PeriodPoint> points = new ArrayList<>();
        for (String periodKey : periodKeys) {
            List<EngagementSurvey> periodRows = byPeriod.getOrDefault(periodKey, Collections.emptyList());
            EngagementTrendDto.PeriodPoint point = new EngagementTrendDto.PeriodPoint();
            point.setPeriod(periodKey);
            point.setRespondents(periodRows.size());
            if (!periodRows.isEmpty()) {
                point.setCompositeScore(computeWeightedCompositeFromRows(periodRows));
            }
            points.add(point);
        }

        EngagementTrendDto dto = new EngagementTrendDto();
        dto.setDepartmentId(departmentId);
        dto.setPeriods(periods);
        dto.setPoints(points);

        // Trend derived from first vs last non-null point.
        List<EngagementTrendDto.PeriodPoint> withData = points.stream()
                .filter(p -> p.getCompositeScore() != null)
                .collect(Collectors.toList());
        if (withData.size() >= 2) {
            EngagementTrendDto.PeriodPoint first = withData.get(0);
            EngagementTrendDto.PeriodPoint last = withData.get(withData.size() - 1);
            dto.setEarliestComposite(first.getCompositeScore());
            dto.setLatestComposite(last.getCompositeScore());
            double delta = last.getCompositeScore() - first.getCompositeScore();
            dto.setDelta(delta);
            if (delta > 0.3) dto.setTrend("improving");
            else if (delta < -0.3) dto.setTrend("declining");
            else dto.setTrend("stable");
        } else if (withData.size() == 1) {
            dto.setEarliestComposite(withData.get(0).getCompositeScore());
            dto.setLatestComposite(withData.get(0).getCompositeScore());
            dto.setDelta(0.0);
            dto.setTrend("stable");
        } else {
            dto.setTrend("stable");
        }
        return dto;
    }

    // ==================== Internal helpers ====================

    /**
     * Compute weighted composite from already-averaged dimension scores.
     * If only some dimensions are present, the weights are renormalised so the
     * result still falls in the 1-10 range.
     */
    static double computeWeightedComposite(Map<EngagementDimension, Double> avgByDim) {
        if (avgByDim.isEmpty()) return 0.0;
        double weightedSum = 0.0;
        double weightUsed = 0.0;
        for (Map.Entry<EngagementDimension, Double> e : avgByDim.entrySet()) {
            weightedSum += e.getValue() * e.getKey().getWeight();
            weightUsed += e.getKey().getWeight();
        }
        return weightUsed == 0.0 ? 0.0 : weightedSum / weightUsed;
    }

    /** Computes weighted composite directly from raw rows (groups by dimension first). */
    static double computeWeightedCompositeFromRows(List<EngagementSurvey> rows) {
        Map<EngagementDimension, double[]> sumCount = new HashMap<>();
        for (EngagementSurvey row : rows) {
            EngagementDimension dim = parseDimensionOrNull(row.getDimension());
            if (dim == null || row.getScore() == null) continue;
            sumCount.computeIfAbsent(dim, k -> new double[2]);
            double[] sc = sumCount.get(dim);
            sc[0] += row.getScore();
            sc[1] += 1;
        }
        Map<EngagementDimension, Double> avg = new LinkedHashMap<>();
        for (Map.Entry<EngagementDimension, double[]> e : sumCount.entrySet()) {
            avg.put(e.getKey(), e.getValue()[0] / e.getValue()[1]);
        }
        return computeWeightedComposite(avg);
    }

    static EngagementDimension parseDimension(String name) {
        if (name == null) {
            throw new BusinessException(400, "dimension is required");
        }
        try {
            return EngagementDimension.valueOf(name);
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(400, "Unknown dimension: " + name);
        }
    }

    static EngagementDimension parseDimensionOrNull(String name) {
        if (name == null) return null;
        try {
            return EngagementDimension.valueOf(name);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    static String gradeFor(double composite) {
        if (composite >= 8.0) return "EXCELLENT";
        if (composite >= 6.5) return "GOOD";
        if (composite >= 5.0) return "AT_RISK";
        return "LOW";
    }

    /**
     * Generates the last N periods as "YYYY-Qn" strings, oldest first.
     * Uses java.time so it's deterministic regardless of locale/server timezone.
     */
    static List<String> generateRecentPeriods(int n) {
        java.time.LocalDate now = java.time.LocalDate.now();
        int currentYear = now.getYear();
        int currentQuarter = (now.getMonthValue() - 1) / 3 + 1;

        List<String> result = new ArrayList<>();
        int year = currentYear;
        int quarter = currentQuarter;
        for (int i = 0; i < n; i++) {
            result.add(0, year + "-Q" + quarter);
            quarter--;
            if (quarter == 0) {
                quarter = 4;
                year--;
            }
        }
        return result;
    }
}