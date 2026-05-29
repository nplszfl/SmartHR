package com.smarthr.satisfaction.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.math.BigDecimal;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("turnover_risk")
public class TurnoverRisk extends BaseEntity {
    private Long employeeId;
    private String riskLevel; // low, medium, high, critical
    private Integer satisfactionScore;
    private Integer tenureMonths;
    private Integer lastPromotionMonths;
    private Integer performanceRating;
    private Integer managerChangeCount;
    private BigDecimal salaryAdjustmentPercent;
    private String riskFactors; // JSON array of factors
    private LocalDate assessmentDate;
    private String recommendation;
    private LocalDate nextReviewDate;
}