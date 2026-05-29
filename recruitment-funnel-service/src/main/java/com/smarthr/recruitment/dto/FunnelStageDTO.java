package com.smarthr.recruitment.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class FunnelStageDTO {
    private Long id;
    private Long candidateId;
    private Long jobId;
    private String stage;
    private Integer stageOrder;
    private LocalDateTime enteredAt;
    private LocalDateTime exitedAt;
    private Long durationHours;
    private String exitReason;
    private String source;
    private String channel;
}