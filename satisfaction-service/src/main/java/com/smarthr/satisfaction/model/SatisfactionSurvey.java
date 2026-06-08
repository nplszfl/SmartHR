package com.smarthr.satisfaction.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("satisfaction_survey")
public class SatisfactionSurvey extends BaseEntity {
    private Long employeeId;
    private String employeeName; // anonymous, stored separately
    private Integer overallScore; // 1-5
    private Integer workEnvironmentScore;
    private Integer managementScore;
    private Integer compensationScore;
    private Integer workLifeBalanceScore;
    private Integer careerGrowthScore;
    private String comments;
    private String category; // quarterly, annual, exit
    private LocalDate surveyDate;
    private LocalDateTime submittedAt;
    private Boolean isAnonymous;
    /** Optional department tag — set from SurveyRequest.department when present. */
    private String department;
}