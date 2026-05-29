package com.smarthr.scheduling.dto;

import lombok.Builder;
import lombok.Data;
import java.util.List;

@Data
@Builder
public class ScheduleResponse {
    private List<ShiftDTO> shifts;
    private int totalShifts;
    private int conflictsDetected;
    private List<ConflictDTO> conflicts;
}