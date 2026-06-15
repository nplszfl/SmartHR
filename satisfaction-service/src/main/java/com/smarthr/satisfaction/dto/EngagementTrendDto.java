package com.smarthr.satisfaction.dto;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Department engagement trend over the last N periods.
 *
 * Each {@link PeriodPoint} holds the weighted average composite for a single period.
 * The overall trend ("improving" / "declining" / "stable") is derived from comparing
 * the most recent period to the earliest in the window.
 */
@Data
public class EngagementTrendDto implements Serializable {
    private Long departmentId;
    private int periods;
    private Double latestComposite;
    private Double earliestComposite;
    private Double delta;
    /** "improving" | "declining" | "stable" */
    private String trend;
    private List<PeriodPoint> points = new ArrayList<>();

    @Data
    public static class PeriodPoint implements Serializable {
        private String period;
        private Double compositeScore;
        private int respondents;
    }
}