package com.smarthr.recruitment.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChannelEffectivenessDTO {
    private String channel;
    private String source;
    private Integer candidatesGenerated;
    private Integer interviewsConducted;
    private Integer offersExtended;
    private Integer hiresMade;
    private Double interviewRate;
    private Double offerRate;
    private Double hireRate;
    private Double overallConversionRate;
    private Double costPerCandidate;
    private Double costPerHire;
}