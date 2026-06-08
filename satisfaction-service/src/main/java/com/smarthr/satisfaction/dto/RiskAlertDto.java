package com.smarthr.satisfaction.dto;

import lombok.Data;
import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Notification payload emitted when a critical turnover risk is detected
 * or its severity escalates. Downstream notification/email workers consume
 * this DTO to fan out alerts to HR / managers.
 */
@Data
public class RiskAlertDto implements Serializable {
    private Long riskId;
    private Long employeeId;
    private String riskLevel;
    private Integer satisfactionScore;
    private String recommendation;
    private String previousRiskLevel;
    /** ALERT_TRIGGERED when newly detected, ESCALATED when risk level worsens. */
    private String alertType;
    private List<String> recipients;
    private String subject;
    private String message;
    /** ISO-8601 timestamp. */
    private String createdAt;
    /** Map of risk-factor code -> human-readable description. */
    private Map<String, String> riskFactors;
}
