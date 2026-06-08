package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.io.Serializable;
import java.util.Map;

/**
 * Department-level satisfaction breakdown.
 * Shows average scores per dimension for a given department / period.
 */
@Data
public class DepartmentSatisfactionDto implements Serializable {
    private String department;
    private Long totalSurveys;
    private Double averageOverallScore;
    private Double averageWorkEnvironment;
    private Double averageManagement;
    private Double averageCompensation;
    private Double averageWorkLifeBalance;
    private Double averageCareerGrowth;
    /** Letter grade derived from average overall score (A/B/C/D/F). */
    private String grade;
    /** Score bucket: EXCELLENT / GOOD / FAIR / POOR. */
    private String category;
    /** Net Promoter-like score (promoters 4-5 minus detractors 1-2) in percent. */
    private Double engagementScore;
    /** Distribution of overall scores (1..5) → number of surveys. */
    private Map<Integer, Long> scoreDistribution;
}
