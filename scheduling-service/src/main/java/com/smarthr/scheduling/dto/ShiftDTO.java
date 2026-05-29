package com.smarthr.scheduling.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class ShiftDTO {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private LocalDate shiftDate;
    private LocalTime startTime;
    private LocalTime endTime;
    private String shiftType;
    private String status;
    private String department;
    private String notes;
    private Integer priority;
}