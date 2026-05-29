package com.smarthr.recruitment.dto;

import lombok.Data;
import jakarta.validation.constraints.NotNull;

@Data
public class FunnelRequest {
    @NotNull(message = "Candidate ID is required")
    private Long candidateId;
    @NotNull(message = "Job ID is required")
    private Long jobId;
    @NotNull(message = "Stage is required")
    private String stage;
    private Integer stageOrder;
    private String source;
    private String channel;
}