package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.io.Serializable;
import java.time.LocalDate;
import java.util.Map;

/**
 * Period-over-period satisfaction comparison.
 *
 * Compares two date ranges (e.g. Q1 vs Q2) and reports the change in
 * every dimension plus an overall verdict (IMPROVED / DECLINED / STABLE).
 */
@Data
public class PeriodComparisonDto implements Serializable {
    /** Label of the earlier period, e.g. "Q1 2026". */
    private String previousPeriodLabel;
    /** Label of the later period, e.g. "Q2 2026". */
    private String currentPeriodLabel;

    private LocalDate previousStart;
    private LocalDate previousEnd;
    private LocalDate currentStart;
    private LocalDate currentEnd;

    private Long previousResponseCount;
    private Long currentResponseCount;
    private Double previousAverageScore;
    private Double currentAverageScore;
    /** current - previous, signed. */
    private Double overallChange;
    /** Overall verdict: IMPROVED / DECLINED / STABLE. */
    private String verdict;
    /** Per-dimension absolute deltas (dimension name -> change). */
    private Map<String, Double> dimensionDeltas;
    /** Per-dimension percent change (dimension name -> percent). */
    private Map<String, Double> dimensionPercentChanges;
}
