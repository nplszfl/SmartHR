package com.smarthr.recruitment.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("recruitment_funnel")
public class RecruitmentFunnel extends BaseEntity {
    private Long candidateId;
    private Long jobId;
    private String stage; // applied, screening, interview, offer, hired, rejected
    private Integer stageOrder;
    private LocalDateTime enteredAt;
    private LocalDateTime exitedAt;
    private Long durationHours;
    private String exitReason;
    private String source; // linkedin, indeed, referral, website
    private String channel;
}