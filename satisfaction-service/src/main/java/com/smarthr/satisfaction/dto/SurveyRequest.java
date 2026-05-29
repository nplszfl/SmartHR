package com.smarthr.satisfaction.dto;

import lombok.Data;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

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
}