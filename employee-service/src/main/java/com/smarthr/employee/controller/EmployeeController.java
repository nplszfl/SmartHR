package com.smarthr.employee.controller;

import com.smarthr.employee.dto.EmployeeDTO;
import com.smarthr.employee.dto.EmployeeRequest;
import com.smarthr.employee.service.EmployeeService;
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
@RequestMapping("/employees")
@RequiredArgsConstructor
public class EmployeeController {
    private final EmployeeService employeeService;

    @PostMapping
    public ApiResponse<EmployeeDTO> create(@Valid @RequestBody EmployeeRequest request) {
        return ApiResponse.success(employeeService.create(request));
    }

    @PutMapping("/{id}")
    public ApiResponse<EmployeeDTO> update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return ApiResponse.success(employeeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        employeeService.delete(id);
        return ApiResponse.success("Employee deleted successfully", null);
    }

    @GetMapping("/{id}")
    public ApiResponse<EmployeeDTO> getById(@PathVariable Long id) {
        return ApiResponse.success(employeeService.getById(id));
    }

    @GetMapping("/number/{employeeNumber}")
    public ApiResponse<EmployeeDTO> getByEmployeeNumber(@PathVariable String employeeNumber) {
        return ApiResponse.success(employeeService.getByEmployeeNumber(employeeNumber));
    }

    @GetMapping
    public ApiResponse<PageResponse<EmployeeDTO>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String department,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String position,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hireDateStart,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hireDateEnd) {
        return ApiResponse.success(employeeService.list(page, size, department, status, position, hireDateStart, hireDateEnd));
    }

    @GetMapping("/department/{department}")
    public ApiResponse<List<EmployeeDTO>> getByDepartment(@PathVariable String department) {
        return ApiResponse.success(employeeService.getByDepartment(department));
    }

    @GetMapping("/search")
    public ApiResponse<List<EmployeeDTO>> searchEmployees(@RequestParam String keyword) {
        return ApiResponse.success(employeeService.searchEmployees(keyword));
    }

    @GetMapping("/status/{status}")
    public ApiResponse<List<EmployeeDTO>> getByStatus(@PathVariable String status) {
        return ApiResponse.success(employeeService.getByStatus(status));
    }

    @GetMapping("/manager/{managerId}")
    public ApiResponse<List<EmployeeDTO>> getByManager(@PathVariable Long managerId) {
        return ApiResponse.success(employeeService.getByManagerId(managerId));
    }

    @GetMapping("/position/{position}")
    public ApiResponse<List<EmployeeDTO>> getByPosition(@PathVariable String position) {
        return ApiResponse.success(employeeService.getByPosition(position));
    }

    @GetMapping("/direct-reports/{managerId}")
    public ApiResponse<List<EmployeeDTO>> getDirectReports(@PathVariable Long managerId) {
        return ApiResponse.success(employeeService.getDirectReports(managerId));
    }

    @PatchMapping("/{id}/status")
    public ApiResponse<EmployeeDTO> updateStatus(@PathVariable Long id, @RequestParam String status) {
        return ApiResponse.success(employeeService.updateStatus(id, status));
    }

    @PostMapping("/{id}/leave")
    public ApiResponse<EmployeeDTO> putOnLeave(@PathVariable Long id, @RequestParam int days) {
        return ApiResponse.success(employeeService.putOnLeave(id, days));
    }

    @PostMapping("/{id}/return")
    public ApiResponse<EmployeeDTO> returnFromLeave(@PathVariable Long id) {
        return ApiResponse.success(employeeService.returnFromLeave(id));
    }

    @PostMapping("/{id}/terminate")
    public ApiResponse<EmployeeDTO> terminate(@PathVariable Long id, 
                                              @RequestParam String reason,
                                              @RequestParam(required = false) String type) {
        return ApiResponse.success(employeeService.terminate(id, reason, type));
    }

    @PostMapping("/{id}/promote")
    public ApiResponse<EmployeeDTO> promote(@PathVariable Long id,
                                             @RequestParam String position,
                                             @RequestParam(required = false) java.math.BigDecimal salary) {
        return ApiResponse.success(employeeService.promote(id, position, salary));
    }

    @PostMapping("/{id}/transfer")
    public ApiResponse<EmployeeDTO> transfer(@PathVariable Long id,
                                              @RequestParam(required = false) String department,
                                              @RequestParam(required = false) String position) {
        return ApiResponse.success(employeeService.transfer(id, department, position));
    }

    @PatchMapping("/{id}/performance")
    public ApiResponse<EmployeeDTO> updatePerformance(@PathVariable Long id, @RequestParam Integer rating) {
        return ApiResponse.success(employeeService.updatePerformance(id, rating));
    }

    @GetMapping("/count/status/{status}")
    public ApiResponse<Long> countByStatus(@PathVariable String status) {
        return ApiResponse.success(employeeService.countByStatus(status));
    }

    @GetMapping("/count/department/{department}")
    public ApiResponse<Long> countByDepartment(@PathVariable String department) {
        return ApiResponse.success(employeeService.countByDepartment(department));
    }

    @GetMapping("/count/active")
    public ApiResponse<Long> getTotalActiveCount() {
        return ApiResponse.success(employeeService.getTotalActiveCount());
    }

    @GetMapping("/on-leave")
    public ApiResponse<List<EmployeeDTO>> getOnLeave() {
        return ApiResponse.success(employeeService.getOnLeave());
    }

    @GetMapping("/recently-hired")
    public ApiResponse<List<EmployeeDTO>> getRecentlyHired(@RequestParam(defaultValue = "30") int days) {
        return ApiResponse.success(employeeService.getRecentlyHired(days));
    }

    @GetMapping("/due-for-review")
    public ApiResponse<List<EmployeeDTO>> getDueForReview(@RequestParam(defaultValue = "365") int days) {
        return ApiResponse.success(employeeService.getDueForReview(days));
    }

    @GetMapping("/statistics")
    public ApiResponse<Map<String, Object>> getStatistics() {
        return ApiResponse.success(employeeService.getStatistics());
    }

    @GetMapping("/headcount-trend")
    public ApiResponse<Map<String, Object>> getHeadcountTrend(@RequestParam(defaultValue = "12") int months) {
        return ApiResponse.success(employeeService.getHeadcountTrend(months));
    }
}