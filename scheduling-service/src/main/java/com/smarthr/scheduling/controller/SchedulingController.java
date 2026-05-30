package com.smarthr.scheduling.controller;

import com.smarthr.scheduling.dto.*;
import com.smarthr.scheduling.service.SchedulingService;
import com.smarthr.common.dto.ApiResponse;
import com.smarthr.common.dto.PageResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/scheduling")
@RequiredArgsConstructor
public class SchedulingController {
    private final SchedulingService schedulingService;

    // ==================== Employee Availability ====================

    @PostMapping("/availability")
    public ApiResponse<AvailabilityDTO> createAvailability(@Valid @RequestBody AvailabilityRequest request) {
        return ApiResponse.success(schedulingService.createAvailability(request));
    }

    @GetMapping("/availability/employee/{employeeId}")
    public ApiResponse<List<AvailabilityDTO>> getAvailabilityByEmployee(@PathVariable Long employeeId) {
        return ApiResponse.success(schedulingService.getAvailabilityByEmployee(employeeId));
    }

    @GetMapping("/availability/day/{dayOfWeek}")
    public ApiResponse<List<AvailabilityDTO>> getAvailabilityByDay(@PathVariable Integer dayOfWeek) {
        return ApiResponse.success(schedulingService.getAvailabilityByDayOfWeek(dayOfWeek));
    }

    @PutMapping("/availability/{id}")
    public ApiResponse<AvailabilityDTO> updateAvailability(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request) {
        return ApiResponse.success(schedulingService.updateAvailability(id, request));
    }

    @DeleteMapping("/availability/{id}")
    public ApiResponse<Void> deleteAvailability(@PathVariable Long id) {
        schedulingService.deleteAvailability(id);
        return ApiResponse.success("Availability deleted successfully", null);
    }

    // ==================== Shift Management ====================

    @PostMapping("/shifts")
    public ApiResponse<ShiftDTO> createShift(@Valid @RequestBody ShiftRequest request) {
        return ApiResponse.success(schedulingService.createShift(request));
    }

    @GetMapping("/shifts/{id}")
    public ApiResponse<ShiftDTO> getShift(@PathVariable Long id) {
        return ApiResponse.success(schedulingService.getShiftById(id));
    }

    @GetMapping("/shifts/employee/{employeeId}")
    public ApiResponse<List<ShiftDTO>> getShiftsByEmployee(@PathVariable Long employeeId) {
        return ApiResponse.success(schedulingService.getShiftsByEmployee(employeeId));
    }

    @GetMapping("/shifts/date/{date}")
    public ApiResponse<List<ShiftDTO>> getShiftsByDate(@PathVariable @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ApiResponse.success(schedulingService.getShiftsByDate(date));
    }

    @GetMapping("/shifts/range")
    public ApiResponse<PageResponse<ShiftDTO>> getShiftsByDateRange(
            @RequestParam(required = false) Long employeeId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.success(schedulingService.getShiftsByDateRange(employeeId, startDate, endDate, page, size));
    }

    @PutMapping("/shifts/{id}")
    public ApiResponse<ShiftDTO> updateShift(@PathVariable Long id, @Valid @RequestBody ShiftRequest request) {
        return ApiResponse.success(schedulingService.updateShift(id, request));
    }

    @DeleteMapping("/shifts/{id}")
    public ApiResponse<Void> deleteShift(@PathVariable Long id) {
        schedulingService.deleteShift(id);
        return ApiResponse.success("Shift deleted successfully", null);
    }

    @PatchMapping("/shifts/{id}/status")
    public ApiResponse<ShiftDTO> updateShiftStatus(@PathVariable Long id, @RequestParam String status) {
        return ApiResponse.success(schedulingService.updateShiftStatus(id, status));
    }

    // ==================== Smart Scheduling ====================

    @PostMapping("/generate")
    public ApiResponse<ScheduleResponse> generateSchedule(@Valid @RequestBody ScheduleRequest request) {
        return ApiResponse.success(schedulingService.generateSchedule(request));
    }

    // ==================== Conflict Management ====================

    @GetMapping("/conflicts")
    public ApiResponse<List<ConflictDTO>> getUnresolvedConflicts() {
        return ApiResponse.success(schedulingService.getUnresolvedConflicts());
    }

    @GetMapping("/conflicts/employee/{employeeId}")
    public ApiResponse<List<ConflictDTO>> getConflictsByEmployee(@PathVariable Long employeeId) {
        return ApiResponse.success(schedulingService.getConflictsByEmployee(employeeId));
    }

    @PostMapping("/conflicts/{id}/resolve")
    public ApiResponse<ConflictDTO> resolveConflict(@PathVariable Long id, @RequestParam String resolution) {
        return ApiResponse.success(schedulingService.resolveConflict(id, resolution));
    }

    // ==================== Statistics ====================
    @GetMapping("/statistics")
    public ApiResponse<Map<String, Object>> getStatistics(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(schedulingService.getScheduleStatistics(startDate, endDate));
    }

    // ==================== Bulk Operations ====================

    @PostMapping("/availability/bulk")
    public ApiResponse<List<AvailabilityDTO>> bulkCreateAvailability(
            @Valid @RequestBody List<AvailabilityRequest> requests) {
        return ApiResponse.success(schedulingService.bulkCreateAvailability(requests));
    }

    @DeleteMapping("/availability/employee/{employeeId}")
    public ApiResponse<Integer> deleteAvailabilityByEmployee(@PathVariable Long employeeId) {
        return ApiResponse.success(schedulingService.deleteAvailabilityByEmployee(employeeId));
    }

    @PostMapping("/shifts/bulk")
    public ApiResponse<List<ShiftDTO>> bulkCreateShifts(
            @Valid @RequestBody List<ShiftRequest> requests) {
        return ApiResponse.success(schedulingService.bulkCreateShifts(requests));
    }

    @PostMapping("/shifts/{id}/cancel")
    public ApiResponse<ShiftDTO> cancelShift(@PathVariable Long id) {
        return ApiResponse.success(schedulingService.cancelShift(id));
    }

    @GetMapping("/shifts/count-by-employee")
    public ApiResponse<Map<Long, Long>> countShiftsByEmployee(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {
        return ApiResponse.success(schedulingService.countShiftsByEmployee(startDate, endDate));
    }
}