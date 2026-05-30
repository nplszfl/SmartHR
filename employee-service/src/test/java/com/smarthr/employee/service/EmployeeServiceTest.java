package com.smarthr.employee.service;

import com.smarthr.common.exception.BusinessException;
import com.smarthr.employee.dto.EmployeeRequest;
import com.smarthr.employee.dto.EmployeeDTO;
import com.smarthr.employee.model.Employee;
import com.smarthr.employee.repository.EmployeeRepository;
import com.smarthr.common.dto.PageResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests for EmployeeService.
 * Tests employee CRUD operations and HR-specific business logic.
 */
@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {

    @Mock
    private EmployeeRepository employeeRepository;

    private EmployeeService employeeService;

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeService(employeeRepository);
    }

    @Test
    void create_withValidRequest_generatesEmployeeNumber() {
        // Arrange
        EmployeeRequest request = new EmployeeRequest();
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setEmail("john.doe@company.com");
        request.setDepartment("Engineering");
        request.setPosition("Software Engineer");
        request.setHireDate(LocalDate.now());

        when(employeeRepository.insert(any(Employee.class))).thenReturn(1);

        // Act
        EmployeeDTO result = employeeService.create(request);

        // Assert
        assertThat(result.getFullName()).isEqualTo("John Doe");
        assertThat(result.getEmployeeNumber()).isNotNull();
        assertThat(result.getEmployeeStatus()).isEqualTo("active");
        verify(employeeRepository).insert(any(Employee.class));
    }

    @Test
    void getById_whenExists_returnsEmployee() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setFullName("John Doe");
        employee.setEmail("john@company.com");
        employee.setEmployeeStatus("active");

        when(employeeRepository.selectById(empId)).thenReturn(employee);

        // Act
        EmployeeDTO result = employeeService.getById(empId);

        // Assert
        assertThat(result.getFullName()).isEqualTo("John Doe");
    }

    @Test
    void getById_whenNotExists_throwsBusinessException() {
        // Arrange
        Long empId = 999L;
        when(employeeRepository.selectById(empId)).thenReturn(null);

        // Act & Assert
        assertThatThrownBy(() -> employeeService.getById(empId))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Employee not found");
    }

    @Test
    void getByEmployeeNumber_whenExists_returnsEmployee() {
        // Arrange
        String empNumber = "EMP-001";
        Employee employee = new Employee();
        employee.setId(1L);
        employee.setEmployeeNumber(empNumber);
        employee.setFullName("John Doe");

        when(employeeRepository.selectOne(any())).thenReturn(employee);

        // Act
        EmployeeDTO result = employeeService.getByEmployeeNumber(empNumber);

        // Assert
        assertThat(result.getEmployeeNumber()).isEqualTo(empNumber);
    }

    @Test
    void update_updatesFields() {
        // Arrange
        Long empId = 1L;
        Employee existing = new Employee();
        existing.setId(empId);
        existing.setFullName("John Doe");
        existing.setDepartment("Engineering");

        EmployeeRequest request = new EmployeeRequest();
        request.setFirstName("John");
        request.setLastName("Smith");
        request.setEmail("john@company.com");
        request.setDepartment("Product");
        request.setPosition("Product Manager");
        request.setHireDate(LocalDate.now());

        when(employeeRepository.selectById(empId)).thenReturn(existing);
        when(employeeRepository.updateById(any(Employee.class))).thenReturn(1);

        // Act
        EmployeeDTO result = employeeService.update(empId, request);

        // Assert
        assertThat(result.getFullName()).isEqualTo("John Smith");
    }

    @Test
    void updateStatus_updatesEmployeeStatus() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setEmployeeStatus("active");

        when(employeeRepository.selectById(empId)).thenReturn(employee);
        when(employeeRepository.updateById(any(Employee.class))).thenReturn(1);

        // Act
        employeeService.updateStatus(empId, "on_leave");

        // Assert
        verify(employeeRepository).updateById(argThat(emp -> 
                "on_leave".equals(emp.getEmployeeStatus())));
    }

    @Test
    void putOnLeave_updatesLeaveBalance() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setEmployeeStatus("active");
        employee.setUsedLeaveDays(5);

        when(employeeRepository.selectById(empId)).thenReturn(employee);
        when(employeeRepository.updateById(any(Employee.class))).thenReturn(1);

        // Act
        EmployeeDTO result = employeeService.putOnLeave(empId, 3);

        // Assert
        verify(employeeRepository).updateById(argThat(emp -> 
                emp.getUsedLeaveDays() == 8));
    }

    @Test
    void terminate_setsTerminatedStatus() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setEmployeeStatus("active");

        when(employeeRepository.selectById(empId)).thenReturn(employee);
        when(employeeRepository.updateById(any(Employee.class))).thenReturn(1);

        // Act
        EmployeeDTO result = employeeService.terminate(empId, "Resignation", "voluntary");

        // Assert
        verify(employeeRepository).updateById(argThat(emp -> 
                "terminated".equals(emp.getEmployeeStatus())));
    }

    @Test
    void promote_updatesPositionAndSalary() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setPosition("Senior Engineer");
        employee.setSalary(new BigDecimal("5000"));

        when(employeeRepository.selectById(empId)).thenReturn(employee);
        when(employeeRepository.updateById(any(Employee.class))).thenReturn(1);

        // Act
        EmployeeDTO result = employeeService.promote(empId, "Staff Engineer", new BigDecimal("8000"));

        // Assert
        verify(employeeRepository).updateById(argThat(emp -> 
                "Staff Engineer".equals(emp.getPosition())));
    }

    @Test
    void transfer_updatesDepartmentAndPosition() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setDepartment("Engineering");

        when(employeeRepository.selectById(empId)).thenReturn(employee);
        when(employeeRepository.updateById(any(Employee.class))).thenReturn(1);

        // Act
        EmployeeDTO result = employeeService.transfer(empId, "Product", "Product Manager");

        // Assert
        verify(employeeRepository).updateById(argThat(emp -> 
                "Product".equals(emp.getDepartment())));
    }

    @Test
    void getByDepartment_returnsDepartmentEmployees() {
        // Arrange
        String dept = "Engineering";
        Employee emp = new Employee();
        emp.setId(1L);
        emp.setDepartment(dept);

        when(employeeRepository.findByDepartment(dept)).thenReturn(List.of(emp));

        // Act
        List<EmployeeDTO> result = employeeService.getByDepartment(dept);

        // Assert
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getDepartment()).isEqualTo(dept);
    }

    @Test
    void countByStatus_returnsCorrectCount() {
        // Arrange
        when(employeeRepository.countByStatus("active")).thenReturn(25L);

        // Act
        Long count = employeeService.countByStatus("active");

        // Assert
        assertThat(count).isEqualTo(25L);
    }

    @Test
    void returnFromLeave_setsStatusToActive() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setEmployeeStatus("on_leave");

        when(employeeRepository.selectById(empId)).thenReturn(employee);
        when(employeeRepository.updateById(any(Employee.class))).thenReturn(1);

        // Act
        EmployeeDTO result = employeeService.returnFromLeave(empId);

        // Assert
        verify(employeeRepository).updateById(argThat(emp -> 
                "active".equals(emp.getEmployeeStatus())));
    }

    @Test
    void putOnLeave_withInsufficientLeaveDays_throwsException() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setEmployeeStatus("active");
        employee.setTotalLeaveDays(20);
        employee.setUsedLeaveDays(18); // Only 2 days remaining

        when(employeeRepository.selectById(empId)).thenReturn(employee);

        // Act & Assert
        assertThatThrownBy(() -> employeeService.putOnLeave(empId, 5))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient leave days");
    }

    @Test
    void putOnLeave_whenAlreadyOnLeave_throwsException() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setEmployeeStatus("on_leave");
        employee.setTotalLeaveDays(20);
        employee.setUsedLeaveDays(5);

        when(employeeRepository.selectById(empId)).thenReturn(employee);

        // Act & Assert
        assertThatThrownBy(() -> employeeService.putOnLeave(empId, 3))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("already on leave");
    }

    @Test
    void updatePerformance_withInvalidRating_throwsException() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setEmployeeStatus("active");

        when(employeeRepository.selectById(empId)).thenReturn(employee);

        // Act & Assert
        assertThatThrownBy(() -> employeeService.updatePerformance(empId, 6))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Performance rating must be between 1 and 5");
    }

    @Test
    void promote_withSalaryBelowMinimum_throwsException() {
        // Arrange
        Long empId = 1L;
        Employee employee = new Employee();
        employee.setId(empId);
        employee.setPosition("Engineer");
        employee.setSalary(new BigDecimal("5000"));

        when(employeeRepository.selectById(empId)).thenReturn(employee);

        // Act & Assert
        assertThatThrownBy(() -> employeeService.promote(empId, "Senior Engineer", new BigDecimal("5100")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("at least 5% higher");
    }

    @Test
    void create_withDuplicateEmail_throwsException() {
        // Arrange
        EmployeeRequest request = new EmployeeRequest();
        request.setFirstName("John");
        request.setLastName("Doe");
        request.setEmail("existing@company.com");
        request.setDepartment("Engineering");
        request.setPosition("Engineer");
        request.setHireDate(LocalDate.now());

        Employee existing = new Employee();
        existing.setEmail("existing@company.com");

        when(employeeRepository.selectOne(any())).thenReturn(existing);

        // Act & Assert
        assertThatThrownBy(() -> employeeService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("email already exists");
    }

    @Test
    void searchEmployees_findsByKeyword() {
        // Arrange
        Employee emp = new Employee();
        emp.setId(1L);
        emp.setFullName("John Doe");
        emp.setDepartment("Engineering");

        when(employeeRepository.selectList(any())).thenReturn(List.of(emp));

        // Act
        var result = employeeService.searchEmployees("John");

        // Assert
        assertThat(result).hasSize(1);
        verify(employeeRepository).selectList(any());
    }
}
