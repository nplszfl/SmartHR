package com.smarthr.satisfaction.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.io.Serializable;

/**
 * Payload for POST /api/engagement/survey.
 *
 * One row per dimension score. The {@code dimension} field accepts the
 * {@link com.smarthr.satisfaction.model.EngagementDimension} name (e.g. WORK_CONTENT).
 */
@Data
public class EngagementSurveyRequest implements Serializable {
    @NotNull
    private Long employeeId;
    @NotBlank
    private String period;
    @NotBlank
    private String dimension;
    @NotNull
    @Min(1)
    @Max(10)
    private Integer score;
    private String comment;
    private Long departmentId;
    private String department;
}