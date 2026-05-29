package com.smarthr.recruitment.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConversionRatesDTO {
    private Long totalCandidates;
    private Long appliedCount;
    private Long screeningCount;
    private Long interviewCount;
    private Long offerCount;
    private Long hiredCount;
    private Long rejectedCount;
    private Double screeningRate;
    private Double interviewRate;
    private Double offerRate;
    private Double hireRate;
    private Double overallConversionRate;
}