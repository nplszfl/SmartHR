package com.smarthr.scheduling.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ConflictDTO {
    private Long id;
    private Long employeeId;
    private String employeeName;
    private Long shiftId1;
    private Long shiftId2;
    private String conflictType;
    private String severity;
    private String status;
    private String resolution;
    private LocalDateTime resolvedAt;
    private LocalDateTime createTime;
}