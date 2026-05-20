package com.smarthr.employee.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
public class EmployeeDTO {
    private Long id;
    private String employeeNumber;
    private String firstName;
    private String lastName;
    private String fullName;
    private String email;
    private String phone;
    private LocalDate hireDate;
    private LocalDate dateOfBirth;
    private String gender;
    private String maritalStatus;
    private String nationality;
    private String idNumber;
    private String department;
    private String position;
    private String jobTitle;
    private String employmentType;
    private String employeeStatus;
    private String workLocation;
    private String officeLocation;
    private BigDecimal salary;
    private String salaryCurrency;
    private String payFrequency;
    private Long managerId;
    private String managerName;
    private Long departmentHeadId;
    private String departmentHeadName;
    private String costCenter;
    private String benefitsPackage;
    private String socialSecurityNumber;
    private String bankAccountNumber;
    private String bankName;
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String emergencyContactRelation;
    private Integer performanceRating;
    private LocalDateTime lastPromotionDate;
    private LocalDateTime lastReviewDate;
    private Integer totalLeaveDays;
    private Integer usedLeaveDays;
    private Integer remainingLeaveDays;
    private LocalDate terminationDate;
    private String terminationReason;
    private String terminationType;
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}