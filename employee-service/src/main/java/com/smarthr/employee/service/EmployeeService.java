package com.smarthr.employee.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smarthr.employee.dto.EmployeeDTO;
import com.smarthr.employee.dto.EmployeeRequest;
import com.smarthr.employee.model.Employee;
import com.smarthr.employee.repository.EmployeeRepository;
import com.smarthr.common.dto.PageResponse;
import com.smarthr.common.exception.BusinessException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmployeeService {
    private final EmployeeRepository employeeRepository;

    private static final Map<String, String> STATUS_MAP = new HashMap<>();
    private static final Map<String, String> EMPLOYMENT_TYPE_MAP = new HashMap<>();
    
    static {
        STATUS_MAP.put("1", "active");
        STATUS_MAP.put("active", "active");
        STATUS_MAP.put("2", "on_leave");
        STATUS_MAP.put("on_leave", "on_leave");
        STATUS_MAP.put("3", "terminated");
        STATUS_MAP.put("terminated", "terminated");
        STATUS_MAP.put("4", "retired");
        STATUS_MAP.put("retired", "retired");
        
        EMPLOYMENT_TYPE_MAP.put("1", "full-time");
        EMPLOYMENT_TYPE_MAP.put("2", "part-time");
        EMPLOYMENT_TYPE_MAP.put("3", "contract");
        EMPLOYMENT_TYPE_MAP.put("4", "intern");
    }

    @Transactional
    public EmployeeDTO create(EmployeeRequest request) {
        Employee employee = new Employee();
        mapRequestToEntity(request, employee);
        employee.setEmployeeNumber(generateEmployeeNumber());
        employee.setFullName(request.getFirstName() + " " + request.getLastName());
        employee.setEmployeeStatus("active");
        employee.setTotalLeaveDays(20);
        employee.setUsedLeaveDays(0);
        
        employeeRepository.insert(employee);
        log.info("Created employee: {} ({})", employee.getFullName(), employee.getEmployeeNumber());
        return toDTO(employee);
    }

    @Transactional
    public EmployeeDTO update(Long id, EmployeeRequest request) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        
        mapRequestToEntity(request, employee);
        employee.setFullName(request.getFirstName() + " " + request.getLastName());
        employeeRepository.updateById(employee);
        log.info("Updated employee: {}", id);
        return toDTO(employee);
    }

    @Transactional
    public void delete(Long id) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        employeeRepository.deleteById(id);
        log.info("Deleted employee: {}", id);
    }

    public EmployeeDTO getById(Long id) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        return toDTO(employee);
    }

    public EmployeeDTO getByEmployeeNumber(String employeeNumber) {
        Employee employee = employeeRepository.selectOne(
            new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<Employee>()
                .eq(Employee::getEmployeeNumber, employeeNumber)
        );
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        return toDTO(employee);
    }

    public PageResponse<EmployeeDTO> list(int page, int size, String department, String status, 
                                          String position, LocalDate hireDateStart, LocalDate hireDateEnd) {
        Page<Employee> pageParam = new Page<>(page, size);
        IPage<Employee> result = employeeRepository.findByConditions(
            pageParam, department, normalizeStatus(status), position, hireDateStart, hireDateEnd);
        
        List<EmployeeDTO> records = result.getRecords().stream().map(this::toDTO).collect(Collectors.toList());
        return PageResponse.of(result.getTotal(), page, size, records);
    }

    public List<EmployeeDTO> getByDepartment(String department) {
        return employeeRepository.findByDepartment(department).stream().map(this::toDTO).collect(Collectors.toList());
    }

    public List<EmployeeDTO> getByStatus(String status) {
        return employeeRepository.findByStatus(normalizeStatus(status)).stream().map(this::toDTO).collect(Collectors.toList());
    }

    public List<EmployeeDTO> getByManagerId(Long managerId) {
        return employeeRepository.findByManagerId(managerId).stream().map(this::toDTO).collect(Collectors.toList());
    }

    public List<EmployeeDTO> getByPosition(String position) {
        return employeeRepository.findByPosition(position).stream().map(this::toDTO).collect(Collectors.toList());
    }

    public List<EmployeeDTO> getDirectReports(Long managerId) {
        return getByManagerId(managerId);
    }

    @Transactional
    public EmployeeDTO updateStatus(Long id, String status) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        employee.setEmployeeStatus(normalizeStatus(status));
        employeeRepository.updateById(employee);
        log.info("Updated employee {} status to {}", id, status);
        return toDTO(employee);
    }

    @Transactional
    public EmployeeDTO putOnLeave(Long id, int days) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        employee.setEmployeeStatus("on_leave");
        employee.setUsedLeaveDays(employee.getUsedLeaveDays() + days);
        employeeRepository.updateById(employee);
        log.info("Employee {} put on leave for {} days", id, days);
        return toDTO(employee);
    }

    @Transactional
    public EmployeeDTO returnFromLeave(Long id) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        employee.setEmployeeStatus("active");
        employeeRepository.updateById(employee);
        log.info("Employee {} returned from leave", id);
        return toDTO(employee);
    }

    @Transactional
    public EmployeeDTO terminate(Long id, String reason, String type) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        employee.setEmployeeStatus("terminated");
        employee.setTerminationDate(LocalDate.now());
        employee.setTerminationReason(reason);
        employee.setTerminationType(type);
        employeeRepository.updateById(employee);
        log.info("Employee {} terminated. Reason: {}, Type: {}", id, reason, type);
        return toDTO(employee);
    }

    @Transactional
    public EmployeeDTO promote(Long id, String newPosition, BigDecimal newSalary) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        employee.setPosition(newPosition);
        if (newSalary != null) {
            employee.setSalary(newSalary);
        }
        employee.setLastPromotionDate(LocalDateTime.now());
        employeeRepository.updateById(employee);
        log.info("Employee {} promoted to {}", id, newPosition);
        return toDTO(employee);
    }

    @Transactional
    public EmployeeDTO transfer(Long id, String newDepartment, String newPosition) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        if (newDepartment != null) {
            employee.setDepartment(newDepartment);
        }
        if (newPosition != null) {
            employee.setPosition(newPosition);
        }
        employeeRepository.updateById(employee);
        log.info("Employee {} transferred. Department: {}, Position: {}", id, newDepartment, newPosition);
        return toDTO(employee);
    }

    @Transactional
    public EmployeeDTO updatePerformance(Long id, Integer rating) {
        Employee employee = employeeRepository.selectById(id);
        if (employee == null) {
            throw new BusinessException(404, "Employee not found");
        }
        employee.setPerformanceRating(rating);
        employee.setLastReviewDate(LocalDateTime.now());
        employeeRepository.updateById(employee);
        log.info("Updated employee {} performance rating to {}", id, rating);
        return toDTO(employee);
    }

    public Long countByStatus(String status) {
        return employeeRepository.countByStatus(normalizeStatus(status));
    }

    public Long countByDepartment(String department) {
        return employeeRepository.countByDepartment(department);
    }

    public Long getTotalActiveCount() {
        return employeeRepository.countByStatus("active");
    }

    public List<EmployeeDTO> getOnLeave() {
        return employeeRepository.findOnLeave().stream().map(this::toDTO).collect(Collectors.toList());
    }

    public List<EmployeeDTO> getRecentlyHired(int days) {
        return employeeRepository.findRecentlyHired(days).stream().map(this::toDTO).collect(Collectors.toList());
    }

    public List<EmployeeDTO> getDueForReview(int daysFromNow) {
        return employeeRepository.findDueForReview(daysFromNow).stream().map(this::toDTO).collect(Collectors.toList());
    }

    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalActive", employeeRepository.countByStatus("active"));
        stats.put("totalOnLeave", employeeRepository.countByStatus("on_leave"));
        stats.put("totalTerminated", employeeRepository.countByStatus("terminated"));
        stats.put("totalRetired", employeeRepository.countByStatus("retired"));
        
        // Department breakdown
        List<String> departments = List.of("Engineering", "Sales", "Marketing", "HR", "Finance", "Operations");
        Map<String, Long> departmentCounts = new HashMap<>();
        for (String dept : departments) {
            departmentCounts.put(dept, employeeRepository.countByDepartment(dept));
        }
        stats.put("byDepartment", departmentCounts);
        
        return stats;
    }

    public Map<String, Object> getHeadcountTrend(int months) {
        Map<String, Object> trend = new HashMap<>();
        // This would normally query historical data
        // For now, return current counts
        trend.put("currentHeadcount", employeeRepository.countByStatus("active"));
        trend.put("periodMonths", months);
        return trend;
    }

    private String generateEmployeeNumber() {
        String prefix = "EMP";
        long count = employeeRepository.selectCount(null);
        return prefix + String.format("%05d", count + 1);
    }

    private String normalizeStatus(String status) {
        if (status == null) return null;
        return STATUS_MAP.getOrDefault(status, status);
    }

    private void mapRequestToEntity(EmployeeRequest request, Employee employee) {
        employee.setFirstName(request.getFirstName());
        employee.setLastName(request.getLastName());
        employee.setEmail(request.getEmail());
        employee.setPhone(request.getPhone());
        employee.setHireDate(request.getHireDate());
        employee.setDateOfBirth(request.getDateOfBirth());
        employee.setGender(request.getGender());
        employee.setMaritalStatus(request.getMaritalStatus());
        employee.setNationality(request.getNationality());
        employee.setIdNumber(request.getIdNumber());
        employee.setDepartment(request.getDepartment());
        employee.setPosition(request.getPosition());
        employee.setJobTitle(request.getJobTitle());
        employee.setEmploymentType(request.getEmploymentType() != null ? 
            EMPLOYMENT_TYPE_MAP.getOrDefault(request.getEmploymentType(), request.getEmploymentType()) : "full-time");
        employee.setWorkLocation(request.getWorkLocation());
        employee.setOfficeLocation(request.getOfficeLocation());
        employee.setSalary(request.getSalary());
        employee.setSalaryCurrency(request.getSalaryCurrency());
        employee.setPayFrequency(request.getPayFrequency());
        employee.setManagerId(request.getManagerId());
        employee.setDepartmentHeadId(request.getDepartmentHeadId());
        employee.setCostCenter(request.getCostCenter());
        employee.setBenefitsPackage(request.getBenefitsPackage());
        employee.setSocialSecurityNumber(request.getSocialSecurityNumber());
        employee.setBankAccountNumber(request.getBankAccountNumber());
        employee.setBankName(request.getBankName());
        employee.setEmergencyContactName(request.getEmergencyContactName());
        employee.setEmergencyContactPhone(request.getEmergencyContactPhone());
        employee.setEmergencyContactRelation(request.getEmergencyContactRelation());
    }

    public EmployeeDTO toDTO(Employee employee) {
        if (employee == null) return null;
        
        EmployeeDTO dto = new EmployeeDTO();
        dto.setId(employee.getId());
        dto.setEmployeeNumber(employee.getEmployeeNumber());
        dto.setFirstName(employee.getFirstName());
        dto.setLastName(employee.getLastName());
        dto.setFullName(employee.getFullName());
        dto.setEmail(employee.getEmail());
        dto.setPhone(employee.getPhone());
        dto.setHireDate(employee.getHireDate());
        dto.setDateOfBirth(employee.getDateOfBirth());
        dto.setGender(employee.getGender());
        dto.setMaritalStatus(employee.getMaritalStatus());
        dto.setNationality(employee.getNationality());
        dto.setIdNumber(employee.getIdNumber());
        dto.setDepartment(employee.getDepartment());
        dto.setPosition(employee.getPosition());
        dto.setJobTitle(employee.getJobTitle());
        dto.setEmploymentType(employee.getEmploymentType());
        dto.setEmployeeStatus(employee.getEmployeeStatus());
        dto.setWorkLocation(employee.getWorkLocation());
        dto.setOfficeLocation(employee.getOfficeLocation());
        dto.setSalary(employee.getSalary());
        dto.setSalaryCurrency(employee.getSalaryCurrency());
        dto.setPayFrequency(employee.getPayFrequency());
        dto.setManagerId(employee.getManagerId());
        dto.setDepartmentHeadId(employee.getDepartmentHeadId());
        dto.setCostCenter(employee.getCostCenter());
        dto.setBenefitsPackage(employee.getBenefitsPackage());
        dto.setSocialSecurityNumber(employee.getSocialSecurityNumber());
        dto.setBankAccountNumber(employee.getBankAccountNumber());
        dto.setBankName(employee.getBankName());
        dto.setEmergencyContactName(employee.getEmergencyContactName());
        dto.setEmergencyContactPhone(employee.getEmergencyContactPhone());
        dto.setEmergencyContactRelation(employee.getEmergencyContactRelation());
        dto.setPerformanceRating(employee.getPerformanceRating());
        dto.setLastPromotionDate(employee.getLastPromotionDate());
        dto.setLastReviewDate(employee.getLastReviewDate());
        dto.setTotalLeaveDays(employee.getTotalLeaveDays());
        dto.setUsedLeaveDays(employee.getUsedLeaveDays());
        dto.setRemainingLeaveDays(employee.getTotalLeaveDays() - employee.getUsedLeaveDays());
        dto.setTerminationDate(employee.getTerminationDate());
        dto.setTerminationReason(employee.getTerminationReason());
        dto.setTerminationType(employee.getTerminationType());
        dto.setCreateTime(employee.getCreateTime());
        dto.setUpdateTime(employee.getUpdateTime());
        
        return dto;
    }
}