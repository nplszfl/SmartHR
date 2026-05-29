package com.smarthr.recruitment.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("recruitment_channel")
public class RecruitmentChannel extends BaseEntity {
    private String channelName;
    private String source; // linkedin, indeed, referral, website
    private Integer candidatesGenerated;
    private Integer interviewsConducted;
    private Integer offersExtended;
    private Integer hiresMade;
    private Double totalSpent;
    private String status; // active, inactive, testing
}