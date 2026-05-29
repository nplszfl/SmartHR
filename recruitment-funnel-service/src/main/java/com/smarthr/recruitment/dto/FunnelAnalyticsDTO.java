package com.smarthr.recruitment.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class FunnelAnalyticsDTO {
    private Long totalCandidates;
    private Map<String, Long> stageDistribution;
    private Map<String, Double> averageStageDuration;
    private Map<String, Long> sourceDistribution;
    private List<ConversionRatesDTO> conversionTimeline;
    private Double overallConversionRate;
    private Long avgTimeToHire;
    private Long avgTimeInEachStage;
    private Map<String, ChannelEffectivenessDTO> channelPerformance;
}