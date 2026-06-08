package com.smarthr.satisfaction.dto;

import lombok.Data;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;

@Data
public class SurveyRequest {
    @NotNull(message = "Employee ID is required")
    private Long employeeId;
    @Min(value = 1, message = "Overall score must be between 1 and 5")
    @Max(value = 5, message = "Overall score must be between 1 and 5")
    private Integer overallScore;
    @Min(1) @Max(5)
    private Integer workEnvironmentScore;
    @Min(1) @Max(5)
    private Integer managementScore;
    @Min(1) @Max(5)
    private Integer compensationScore;
    @Min(1) @Max(5)
    private Integer workLifeBalanceScore;
    @Min(1) @Max(5)
    private Integer careerGrowthScore;
    private String comments;
    private String category = "quarterly";
    private Boolean isAnonymous = true;

    /**
     * Optional department tag — added so the new Department Satisfaction
     * analytics can roll up surveys without an extra join to employee-service.
     * Optional to keep existing API requests backward-compatible.
     */
    @Size(max = 64)
    private String department;

    /**
     * Optional per-question answers. When present, each entry is persisted
     * into the (previously orphaned) survey_response table for analytics.
     */
    @Valid
    private List<SurveyQuestionResponse> questionResponses = new ArrayList<>();
}