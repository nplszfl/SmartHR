package com.smarthr.satisfaction.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Per-employee weighted engagement score for a single period.
 *
 * The composite score is computed as the weighted average of dimension scores (each 1-10).
 * {@code perDimensionScore} maps dimension name (e.g. WORK_CONTENT) to that dimension's
 * average score for the period, so callers can drill into what's driving the composite.
 */
@Data
public class EngagementScoreDto implements Serializable {
    private Long employeeId;
    private String period;
    /** Weighted composite score on 1-10 scale. Null if no survey data for the period. */
    private Double compositeScore;
    /** Grade bucket: EXCELLENT (>=8), GOOD (>=6.5), AT_RISK (>=5), LOW (<5). */
    private String grade;
    /** Number of dimension rows used to compute the composite. */
    private int dimensionsScored;
    /** Dimension name -> average score for the period. */
    private Map<String, Double> perDimensionScore = new LinkedHashMap<>();
}