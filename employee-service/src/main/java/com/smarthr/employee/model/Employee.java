package com.smarthr.employee.model;

import com.smarthr.common.model.BaseEntity;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@EqualsAndHashCode(callSuper = true)
@TableName("employee")
public class Employee extends BaseEntity {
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
    
    // Employment details
    private String department;
    private String position;
    private String jobTitle;
    private String employmentType; // full-time, part-time, contract, intern
    private String employeeStatus; // active, on_leave, terminated, retired
    private String workLocation;
    private String officeLocation;
    
    // Compensation
    private BigDecimal salary;
    private String salaryCurrency;
    private String payFrequency; // monthly, bi-weekly, weekly
    
    // Reporting
    private Long managerId;
    private Long departmentHeadId;
    private String costCenter;
    
    // Benefits
    private String benefitsPackage;
    private String socialSecurityNumber;
    private String bankAccountNumber;
    private String bankName;
    
    // Emergency contact
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String emergencyContactRelation;
    
    // Performance
    private Integer performanceRating; // 1-5
    private LocalDateTime lastPromotionDate;
    private LocalDateTime lastReviewDate;
    private Integer totalLeaveDays;
    private Integer usedLeaveDays;
    
    // Status tracking
    private LocalDate terminationDate;
    private String terminationReason;
    private String terminationType; // voluntary, involuntary
}