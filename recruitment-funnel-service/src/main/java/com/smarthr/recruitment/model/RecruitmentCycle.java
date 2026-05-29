package com.smarthr.recruitment.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("recruitment_cycle")
public class RecruitmentCycle extends BaseEntity {
    private Long jobId;
    private String jobTitle;
    private String department;
    private Integer totalCandidates;
    private Integer hiredCount;
    private LocalDate startDate;
    private LocalDate endDate;
    private Integer cycleDays;
    private Double costPerHire;
    private String status; // open, closed, on_hold
}