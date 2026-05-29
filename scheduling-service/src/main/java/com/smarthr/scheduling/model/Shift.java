package com.smarthr.scheduling.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("shift")
public class Shift extends BaseEntity {
    private Long employeeId;
    private LocalDate shiftDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String shiftType; // morning, afternoon, night, custom
    private String status; // scheduled, in_progress, completed, cancelled
    private String department;
    private String notes;
    private Integer priority; // 1-5, higher = more important
}