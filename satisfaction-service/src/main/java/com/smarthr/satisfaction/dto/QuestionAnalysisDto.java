package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.io.Serializable;

/**
 * Aggregated analytics for a single survey question across many responses.
 * Used by getQuestionAnalytics(questionCode) in SatisfactionService.
 */
@Data
public class QuestionAnalysisDto implements Serializable {
    private String questionCode;
    private String questionText;
    private Long totalResponses;
    private Double averageScore;
    private Long promoters;        // 4-5
    private Long detractors;       // 1-2
    private Double engagementScore; // (promoters - detractors) / total * 100
    private Double trendDelta;     // avg(thisMonth) - avg(lastMonth)
}