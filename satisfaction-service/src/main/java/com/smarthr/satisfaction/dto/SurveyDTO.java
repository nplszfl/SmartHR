package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class SurveyDTO {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private Integer overallScore;
    private Integer workEnvironmentScore;
    private Integer managementScore;
    private Integer compensationScore;
    private Integer workLifeBalanceScore;
    private Integer careerGrowthScore;
    private String comments;
    private String category;
    private LocalDate surveyDate;
    private LocalDateTime submittedAt;
    private Boolean isAnonymous;
}