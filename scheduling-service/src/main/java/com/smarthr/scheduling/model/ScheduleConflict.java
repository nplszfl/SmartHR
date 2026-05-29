package com.smarthr.scheduling.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("schedule_conflict")
public class ScheduleConflict extends BaseEntity {
    private Long employeeId;
    private Long shiftId1;
    private Long shiftId2;
    private String conflictType; // overlap, insufficient_rest, double_booking
    private String severity; // low, medium, high
    private String status; // detected, acknowledged, resolved
    private String resolution;
    private LocalDateTime resolvedAt;
}