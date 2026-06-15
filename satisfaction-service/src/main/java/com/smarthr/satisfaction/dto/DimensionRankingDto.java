package com.smarthr.satisfaction.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Per-department dimension ranking for a single period.
 *
 * Dimensions are sorted ascending by average score — the weakest dimension appears first
 * so HR can immediately see what to focus on. The {@code alert} flag marks dimensions
 * that fall below 6.0 (configurable threshold, exposed via constructor later if needed).
 */
@Data
public class DimensionRankingDto implements Serializable {
    private Long departmentId;
    private String period;
    private int totalResponses;
    /** Overall department average across all dimensions and employees (1-10). */
    private Double departmentAverage;
    /** Ranked dimensions, weakest first. */
    private List<DimensionEntry> ranking = new ArrayList<>();
    /** Weakest dimension's name — convenience field for "what to fix first". */
    private String weakestDimension;
    /** Weakest dimension's score. */
    private Double weakestScore;

    @Data
    public static class DimensionEntry implements Serializable {
        /** Dimension code, e.g. "WORK_CONTENT". */
        private String dimensionCode;
        private String label;
        /** Average score for this dimension across all employees in the period. */
        private Double averageScore;
        /** 0-based rank within the department (0 = weakest). */
        private int rank;
        /** True when the average is below the alert threshold (6.0). */
        private boolean alert;
        /** Number of employees that submitted a score for this dimension. */
        private int respondents;
    }
}