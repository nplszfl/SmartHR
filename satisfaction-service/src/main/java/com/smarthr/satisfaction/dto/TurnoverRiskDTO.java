package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.time.LocalDate;
import java.math.BigDecimal;

@Data
public class TurnoverRiskDTO {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private String riskLevel;
    private Integer satisfactionScore;
    private Integer tenureMonths;
    private Integer lastPromotionMonths;
    private Integer performanceRating;
    private Integer managerChangeCount;
    private BigDecimal salaryAdjustmentPercent;
    private String riskFactors;
    private LocalDate assessmentDate;
    private String recommendation;
    private LocalDate nextReviewDate;
}