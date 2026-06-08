package com.smarthr.satisfaction.dto;

import lombok.Data;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Per-question answer attached to a satisfaction survey.
 * Maps 1:1 to the (orphaned) survey_response table that this change wires up.
 */
@Data
public class SurveyQuestionResponse {
    /** Stable code such as "work_environment" used for analytics aggregation. */
    @NotBlank(message = "questionCode is required")
    @Size(max = 64)
    private String questionCode;

    /** Human-readable question text shown in reports. */
    @NotBlank(message = "questionText is required")
    @Size(max = 256)
    private String questionText;

    /** Optional numeric score (1-5). Required when answerType == SCORE. */
    @Min(1) @Max(5)
    private Integer score;

    /** Optional free-text answer. Required when answerType == TEXT. */
    @Size(max = 1024)
    private String answer;

    /** SCORE or TEXT — defaults to SCORE if score is present. */
    private String answerType = "SCORE";
}