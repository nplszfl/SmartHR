package com.smarthr.employee.dto;

import lombok.Data;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class EmployeeRequest {
    private Long id;
    
    @NotBlank(message = "First name is required")
    private String firstName;
    
    @NotBlank(message = "Last name is required")
    private String lastName;
    
    @NotBlank(message = "Email is required")
    private String email;
    
    private String phone;
    
    @NotNull(message = "Hire date is required")
    private LocalDate hireDate;
    
    private LocalDate dateOfBirth;
    private String gender;
    private String maritalStatus;
    private String nationality;
    private String idNumber;
    
    @NotBlank(message = "Department is required")
    private String department;
    
    @NotBlank(message = "Position is required")
    private String position;
    
    private String jobTitle;
    private String employmentType = "full-time";
    private String workLocation;
    private String officeLocation;
    
    private BigDecimal salary;
    private String salaryCurrency = "USD";
    private String payFrequency = "monthly";
    
    private Long managerId;
    private Long departmentHeadId;
    private String costCenter;
    
    private String benefitsPackage;
    private String socialSecurityNumber;
    private String bankAccountNumber;
    private String bankName;
    
    private String emergencyContactName;
    private String emergencyContactPhone;
    private String emergencyContactRelation;
}