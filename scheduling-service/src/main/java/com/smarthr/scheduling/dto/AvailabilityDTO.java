package com.smarthr.scheduling.dto;

import lombok.Data;
import java.time.LocalTime;

@Data
public class AvailabilityDTO {
    private Long id;
    private Long employeeId;
    private Integer dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;
    private String availabilityType;
    private String notes;
}