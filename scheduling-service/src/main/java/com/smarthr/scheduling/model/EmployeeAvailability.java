package com.smarthr.scheduling.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("employee_availability")
public class EmployeeAvailability extends BaseEntity {
    private Long employeeId;
    private Integer dayOfWeek; // 1=Monday, 7=Sunday
    private LocalTime startTime;
    private LocalTime endTime;
    private String availabilityType; // available, preferred, unavailable
    private String notes;
}