package com.smarthr.analytics.service;

import com.smarthr.analytics.client.CandidateClient;
import com.smarthr.analytics.client.EmployeeClient;
import com.smarthr.analytics.client.InterviewClient;
import com.smarthr.analytics.client.JobClient;
import com.smarthr.analytics.dto.HiringReportDto;
import com.smarthr.analytics.dto.HrDashboardDto;
import com.smarthr.common.dto.ApiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/**
 * Unit tests for AnalyticsService.
 *
 * Tests the HR analytics business logic that aggregates data from
 * employee, candidate, job, and interview microservices.
 */
@ExtendWith(MockitoExtension.class)
class AnalyticsServiceTest {

    @Mock private EmployeeClient employeeClient;
    @Mock private CandidateClient candidateClient;
    @Mock private InterviewClient interviewClient;
    @Mock private JobClient jobClient;

    private AnalyticsService service;

    @BeforeEach
    void setUp() {
        service = new AnalyticsService(employeeClient, candidateClient, interviewClient, jobClient);
    }

    private static <T> ApiResponse<T> resp(T data) {
        return ApiResponse.success(data);
    }

    @Nested
    @DisplayName("getDashboard")
    class DashboardTests {

        @Test
        @DisplayName("aggregates headcount, hiring, job, and interview metrics from all clients")
        void aggregatesMetricsFromAllClients() {
            // Arrange
            when(employeeClient.getTotalActiveCount()).thenReturn(resp(80L));
            when(employeeClient.countByStatus("on_leave")).thenReturn(resp(5L));
            when(employeeClient.countByStatus("terminated")).thenReturn(resp(3L));
            when(candidateClient.countTotal()).thenReturn(resp(50L));
            when(candidateClient.countByStatus(1)).thenReturn(resp(10L));
            when(candidateClient.countByStatus(2)).thenReturn(resp(8L));
            when(candidateClient.countByStatus(5)).thenReturn(resp(7L));
            when(candidateClient.countByStatus(4)).thenReturn(resp(15L));
            when(jobClient.countByStatus(1)).thenReturn(resp(4L));
            when(jobClient.countTotal()).thenReturn(resp(6L));
            when(interviewClient.countTotal()).thenReturn(resp(20L));
            when(interviewClient.countByStatus(3)).thenReturn(resp(12L));
            when(interviewClient.countByStatus(1)).thenReturn(resp(5L));
            when(interviewClient.countByStatus(6)).thenReturn(resp(2L));
            when(employeeClient.countByDepartment("Engineering")).thenReturn(resp(20L));
            when(employeeClient.countByDepartment("Sales")).thenReturn(resp(15L));
            when(employeeClient.countByDepartment("Marketing")).thenReturn(resp(8L));
            when(employeeClient.countByDepartment("HR")).thenReturn(resp(4L));
            when(employeeClient.countByDepartment("Finance")).thenReturn(resp(5L));
            when(employeeClient.countByDepartment("Operations")).thenReturn(resp(6L));
            when(employeeClient.countByDepartment("Product")).thenReturn(resp(12L));
            when(employeeClient.countByDepartment("Support")).thenReturn(resp(5L));

            // Act
            HrDashboardDto dashboard = service.getDashboard();

            // Assert
            assertThat(dashboard).isNotNull();
            assertThat(dashboard.getTotalEmployees()).isEqualTo(88L);
            assertThat(dashboard.getActiveEmployees()).isEqualTo(80L);
            assertThat(dashboard.getOnLeaveEmployees()).isEqualTo(5L);
            assertThat(dashboard.getTerminatedEmployees()).isEqualTo(3L);
            assertThat(dashboard.getTotalCandidates()).isEqualTo(50L);
            assertThat(dashboard.getCandidatesInPipeline()).isEqualTo(18L);
            assertThat(dashboard.getHiredCandidates()).isEqualTo(7L);
            assertThat(dashboard.getRejectedCandidates()).isEqualTo(15L);
            // hiring conversion = 7/50*100 = 14.00
            assertThat(dashboard.getHiringConversionRate())
                    .isEqualByComparingTo(new BigDecimal("14.0000"));
            assertThat(dashboard.getOpenPositions()).isEqualTo(4L);
            // appsPerOpening = 50/4 = 12.50
            assertThat(dashboard.getApplicationPerOpening())
                    .isEqualByComparingTo(new BigDecimal("12.50"));
            assertThat(dashboard.getTotalInterviews()).isEqualTo(20L);
            assertThat(dashboard.getCompletedInterviews()).isEqualTo(12L);
            assertThat(dashboard.getUpcomingInterviews()).isEqualTo(5L);
            // noShowRate = 2/20*100 = 10.0000
            assertThat(dashboard.getInterviewNoShowRate())
                    .isEqualByComparingTo(new BigDecimal("10.0000"));
            // Department breakdown
            assertThat(dashboard.getEmployeesByDepartment()).containsEntry("Engineering", 20L);
            assertThat(dashboard.getEmployeesByDepartment()).containsEntry("Sales", 15L);
        }

        @Test
        @DisplayName("returns zeroed dashboard when Feign clients throw")
        void handlesClientFailuresGracefully() {
            when(employeeClient.getTotalActiveCount()).thenThrow(new RuntimeException("down"));

            HrDashboardDto dashboard = service.getDashboard();

            // Fallback: counts should default to zero, dashboard should not throw
            assertThat(dashboard).isNotNull();
            assertThat(dashboard.getActiveEmployees()).isEqualTo(0L);
            assertThat(dashboard.getTotalCandidates()).isEqualTo(0L);
            assertThat(dashboard.getHiringConversionRate()).isEqualByComparingTo(BigDecimal.ZERO);
            // Diversity metrics are produced locally without remote calls
            assertThat(dashboard.getDiversityMetrics()).isNotNull();
            // Department headcount catches per-department errors and returns 0
            assertThat(dashboard.getEmployeesByDepartment()).isNotNull();
            assertThat(dashboard.getEmployeesByDepartment()).containsKey("Engineering");
        }

        @Test
        @DisplayName("handles null ApiResponse data from clients without throwing")
        void handlesNullApiResponseData() {
            when(employeeClient.getTotalActiveCount()).thenReturn(ApiResponse.success(null));
            when(employeeClient.countByStatus("on_leave")).thenReturn(ApiResponse.success(null));
            when(employeeClient.countByStatus("terminated")).thenReturn(ApiResponse.success(null));

            HrDashboardDto dashboard = service.getDashboard();

            assertThat(dashboard.getActiveEmployees()).isEqualTo(0L);
            assertThat(dashboard.getTotalEmployees()).isEqualTo(0L);
        }
    }

    @Nested
    @DisplayName("getHiringReport")
    class HiringReportTests {

        @Test
        @DisplayName("computes conversion rates from candidate + interview counts")
        void computesConversionRates() {
            when(candidateClient.countTotal()).thenReturn(resp(100L));
            when(candidateClient.countByStatus(5)).thenReturn(resp(20L));
            when(candidateClient.countByStatus(4)).thenReturn(resp(30L));
            when(candidateClient.countByStatus(1)).thenReturn(resp(25L));
            when(interviewClient.countTotal()).thenReturn(resp(40L));
            when(candidateClient.countAllBySource()).thenReturn(resp(Map.of(
                    "Website", 30L, "LinkedIn", 40L, "Referral", 30L)));

            HiringReportDto report = service.getHiringReport(
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));

            assertThat(report.getTotalCandidates()).isEqualTo(100L);
            assertThat(report.getTotalHired()).isEqualTo(20L);
            assertThat(report.getTotalRejected()).isEqualTo(30L);
            assertThat(report.getTotalInPipeline()).isEqualTo(25L);
            // applicationToInterview = 25/100*100 = 25.0000
            assertThat(report.getApplicationToInterviewRate())
                    .isEqualByComparingTo(new BigDecimal("25.0000"));
            // overall = 20/100*100 = 20.0000
            assertThat(report.getOverallConversionRate())
                    .isEqualByComparingTo(new BigDecimal("20.0000"));
            // interviewToOffer = 20/40*100 = 50.0000
            assertThat(report.getInterviewToOfferRate())
                    .isEqualByComparingTo(new BigDecimal("50.0000"));
            assertThat(report.getCandidatesBySource())
                    .containsEntry("LinkedIn", 40L)
                    .containsEntry("Referral", 30L);
            assertThat(report.getStartDate()).isEqualTo(LocalDate.of(2025, 1, 1));
            assertThat(report.getEndDate()).isEqualTo(LocalDate.of(2025, 12, 31));
        }

        @Test
        @DisplayName("returns zeroed rates when no candidates exist")
        void zeroedRatesWhenNoCandidates() {
            when(candidateClient.countTotal()).thenReturn(resp(0L));
            when(candidateClient.countByStatus(5)).thenReturn(resp(0L));
            when(candidateClient.countByStatus(4)).thenReturn(resp(0L));
            when(candidateClient.countByStatus(1)).thenReturn(resp(0L));
            when(interviewClient.countTotal()).thenReturn(resp(0L));
            when(candidateClient.countAllBySource())
                    .thenThrow(new RuntimeException("down"));

            HiringReportDto report = service.getHiringReport(
                    LocalDate.now(), LocalDate.now());

            assertThat(report.getTotalCandidates()).isEqualTo(0L);
            assertThat(report.getOverallConversionRate()).isNull();
            assertThat(report.getCandidatesBySource())
                    .containsKeys("Website", "LinkedIn", "Referral", "Job Board", "Agency", "Campus", "Other");
        }
    }

    @Nested
    @DisplayName("getDepartmentHeadcount")
    class DepartmentHeadcountTests {

        @Test
        @DisplayName("returns counts for the 8 standard departments")
        void returnsEightStandardDepartments() {
            when(employeeClient.countByDepartment("Engineering")).thenReturn(resp(10L));
            when(employeeClient.countByDepartment("Sales")).thenReturn(resp(8L));
            when(employeeClient.countByDepartment("Marketing")).thenReturn(resp(4L));
            when(employeeClient.countByDepartment("HR")).thenReturn(resp(2L));
            when(employeeClient.countByDepartment("Finance")).thenReturn(resp(3L));
            when(employeeClient.countByDepartment("Operations")).thenReturn(resp(5L));
            when(employeeClient.countByDepartment("Product")).thenReturn(resp(6L));
            when(employeeClient.countByDepartment("Support")).thenReturn(resp(7L));

            Map<String, Long> result = service.getDepartmentHeadcount();

            assertThat(result).hasSize(8);
            assertThat(result.get("Engineering")).isEqualTo(10L);
            assertThat(result.get("Sales")).isEqualTo(8L);
            assertThat(result.get("Support")).isEqualTo(7L);
        }

        @Test
        @DisplayName("returns zeros for departments that error out")
        void zerosOnDepartmentError() {
            when(employeeClient.countByDepartment("Engineering")).thenThrow(new RuntimeException("down"));
            when(employeeClient.countByDepartment("Sales")).thenReturn(resp(5L));
            when(employeeClient.countByDepartment("Marketing")).thenReturn(resp(2L));
            when(employeeClient.countByDepartment("HR")).thenReturn(resp(1L));
            when(employeeClient.countByDepartment("Finance")).thenReturn(resp(3L));
            when(employeeClient.countByDepartment("Operations")).thenReturn(resp(4L));
            when(employeeClient.countByDepartment("Product")).thenReturn(resp(6L));
            when(employeeClient.countByDepartment("Support")).thenReturn(resp(7L));

            Map<String, Long> result = service.getDepartmentHeadcount();

            assertThat(result.get("Engineering")).isEqualTo(0L);
            assertThat(result.get("Sales")).isEqualTo(5L);
        }
    }

    @Nested
    @DisplayName("getHiringFunnel")
    class HiringFunnelTests {

        @Test
        @DisplayName("returns funnel stage counts and conversion rates")
        void returnsFunnelStagesAndRates() {
            when(candidateClient.countTotal()).thenReturn(resp(100L));
            when(candidateClient.countByStatus(2)).thenReturn(resp(40L));
            when(interviewClient.countTotal()).thenReturn(resp(25L));
            when(candidateClient.countByStatus(5)).thenReturn(resp(10L));
            when(candidateClient.countByStatus(4)).thenReturn(resp(15L));

            Map<String, Object> funnel = service.getHiringFunnel(
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));

            assertThat(funnel.get("applications")).isEqualTo(100L);
            assertThat(funnel.get("screening")).isEqualTo(40L);
            assertThat(funnel.get("interviews")).isEqualTo(25L);
            assertThat(funnel.get("offers")).isEqualTo(10L);
            assertThat(funnel.get("accepts")).isEqualTo(10L);
            assertThat(funnel.get("rejections")).isEqualTo(15L);

            @SuppressWarnings("unchecked")
            Map<String, BigDecimal> rates = (Map<String, BigDecimal>) funnel.get("stageConversionRates");
            assertThat(rates.get("applicationToScreening")).isEqualByComparingTo(new BigDecimal("40.00"));
            assertThat(rates.get("screeningToInterview")).isEqualByComparingTo(new BigDecimal("62.50"));
            assertThat(rates.get("interviewToOffer")).isEqualByComparingTo(new BigDecimal("40.00"));
        }

        @Test
        @DisplayName("returns all zeros when Feign clients fail")
        void zeroedFunnelOnError() {
            when(candidateClient.countTotal()).thenThrow(new RuntimeException("down"));

            Map<String, Object> funnel = service.getHiringFunnel(
                    LocalDate.now(), LocalDate.now());

            assertThat(funnel.get("applications")).isEqualTo(0L);
            assertThat(funnel.get("screening")).isEqualTo(0L);
            assertThat(funnel.get("interviews")).isEqualTo(0L);
        }
    }

    @Nested
    @DisplayName("getTimeToHireMetrics")
    class TimeToHireTests {

        @Test
        @DisplayName("returns the standard set of time-to-hire keys")
        void returnsExpectedKeys() {
            Map<String, Double> metrics = service.getTimeToHireMetrics(
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));

            assertThat(metrics).containsKeys(
                    "averageTimeToHire", "averageTimeToScreening",
                    "averageTimeToInterview", "averageTimeToOffer",
                    "averageTimeToAccept", "medianTimeToHire");
            assertThat(metrics.get("averageTimeToHire")).isPositive();
        }
    }

    @Nested
    @DisplayName("getDiversityMetrics")
    class DiversityTests {

        @Test
        @DisplayName("returns gender, age, department, and leadership diversity")
        void returnsAllDiversityBuckets() {
            Map<String, Object> diversity = service.getDiversityMetrics();

            assertThat(diversity).containsKeys("genderDistribution", "ageDistribution",
                    "departmentDiversity", "leadershipDiversity");
            @SuppressWarnings("unchecked")
            Map<String, Integer> gender = (Map<String, Integer>) diversity.get("genderDistribution");
            assertThat(gender.values().stream().mapToInt(Integer::intValue).sum()).isEqualTo(100);
        }
    }

    @Nested
    @DisplayName("getTurnoverAnalytics")
    class TurnoverTests {

        @Test
        @DisplayName("calculates voluntary/involuntary split and turnover rate")
        void calculatesTurnoverBreakdown() {
            when(employeeClient.getTotalActiveCount()).thenReturn(resp(80L));
            when(employeeClient.countByStatus("terminated")).thenReturn(resp(20L));
            when(employeeClient.countByStatus("active")).thenReturn(resp(100L));

            Map<String, Object> turnover = service.getTurnoverAnalytics(
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 12, 31));

            assertThat(turnover.get("totalTurnover")).isEqualTo(20L);
            assertThat(turnover.get("voluntaryTurnover")).isEqualTo(12L); // 60% of 20
            assertThat(turnover.get("involuntaryTurnover")).isEqualTo(8L);  // 40% of 20
            // rate = 20/100*100 = 20.00
            assertThat((BigDecimal) turnover.get("turnoverRate"))
                    .isEqualByComparingTo(new BigDecimal("20.00"));
        }

        @Test
        @DisplayName("returns safe defaults when employee data unavailable")
        void safeDefaultsOnError() {
            when(employeeClient.getTotalActiveCount()).thenThrow(new RuntimeException("down"));

            Map<String, Object> turnover = service.getTurnoverAnalytics(
                    LocalDate.now(), LocalDate.now());

            assertThat(turnover.get("totalTurnover")).isEqualTo(0L);
            assertThat((BigDecimal) turnover.get("turnoverRate"))
                    .isEqualByComparingTo(BigDecimal.ZERO);
            assertThat((BigDecimal) turnover.get("retentionRate"))
                    .isEqualByComparingTo(new BigDecimal("100"));
        }
    }

    @Nested
    @DisplayName("getCompensationAnalytics")
    class CompensationTests {

        @Test
        @DisplayName("returns average/median salary and per-department breakdown")
        void returnsCompensationBreakdown() {
            Map<String, Object> comp = service.getCompensationAnalytics();

            assertThat(comp).containsKeys("averageSalary", "medianSalary",
                    "salaryByDepartment", "payEquityRatio", "budgetUtilization");
            BigDecimal average = (BigDecimal) comp.get("averageSalary");
            assertThat(average).isPositive();
            @SuppressWarnings("unchecked")
            Map<String, BigDecimal> byDept = (Map<String, BigDecimal>) comp.get("salaryByDepartment");
            assertThat(byDept).containsKey("Engineering");
        }
    }

    @Nested
    @DisplayName("getInterviewAnalytics")
    class InterviewAnalyticsTests {

        @Test
        @DisplayName("aggregates interview counts and computed rates")
        void returnsInterviewMetrics() {
            when(interviewClient.countTotal()).thenReturn(resp(50L));
            when(interviewClient.countByStatus(3)).thenReturn(resp(30L));
            when(interviewClient.countByStatus(1)).thenReturn(resp(10L));
            when(interviewClient.countByStatus(6)).thenReturn(resp(3L));

            Map<String, Object> interviews = service.getInterviewAnalytics(
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));

            assertThat(interviews.get("totalInterviews")).isEqualTo(50L);
            assertThat(interviews.get("completedInterviews")).isEqualTo(30L);
            assertThat(interviews.get("upcomingInterviews")).isEqualTo(10L);
            assertThat((BigDecimal) interviews.get("noShowRate"))
                    .isEqualByComparingTo(new BigDecimal("5"));
            assertThat((BigDecimal) interviews.get("feedbackCompletionRate"))
                    .isEqualByComparingTo(new BigDecimal("92"));
        }
    }

    @Nested
    @DisplayName("getPipelineHealth")
    class PipelineHealthTests {

        @Test
        @DisplayName("marks pipeline HEALTHY when open positions exist")
        void healthyWhenOpenPositions() {
            when(jobClient.countByStatus(1)).thenReturn(resp(5L));

            Map<String, Object> health = service.getPipelineHealth();

            assertThat(health.get("overallHealth")).isEqualTo("HEALTHY");
            assertThat(health.get("openPositions")).isEqualTo(5L);
        }

        @Test
        @DisplayName("marks pipeline NEEDS_ATTENTION when no open positions")
        void needsAttentionWhenNoOpen() {
            when(jobClient.countByStatus(1)).thenReturn(resp(0L));

            Map<String, Object> health = service.getPipelineHealth();

            assertThat(health.get("overallHealth")).isEqualTo("NEEDS_ATTENTION");
        }

        @Test
        @DisplayName("returns UNKNOWN status when job client fails")
        void unknownOnError() {
            when(jobClient.countByStatus(1)).thenThrow(new RuntimeException("down"));

            Map<String, Object> health = service.getPipelineHealth();

            assertThat(health.get("overallHealth")).isEqualTo("UNKNOWN");
        }
    }

    @Nested
    @DisplayName("getOfferMetrics")
    class OfferMetricsTests {

        @Test
        @DisplayName("computes offer acceptance rate from hired vs rejected candidates")
        void computesAcceptanceFromHiredAndRejected() {
            when(candidateClient.countByStatus(5)).thenReturn(resp(20L));   // hired
            when(candidateClient.countByStatus(4)).thenReturn(resp(5L));    // rejected
            when(candidateClient.countTotal()).thenReturn(resp(100L));
            when(interviewClient.countTotal()).thenReturn(resp(50L));

            Map<String, Object> offers = service.getOfferMetrics(
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));

            assertThat(offers.get("totalOffers")).isEqualTo(25L);
            assertThat(offers.get("acceptedOffers")).isEqualTo(20L);
            assertThat(offers.get("rejectedOffers")).isEqualTo(5L);
            // 20 / 25 * 100 = 80.00
            assertThat((BigDecimal) offers.get("offerAcceptanceRate"))
                    .isEqualByComparingTo(new BigDecimal("80.00"));
            // 5 / 25 * 100 = 20.00
            assertThat((BigDecimal) offers.get("offerDeclineRate"))
                    .isEqualByComparingTo(new BigDecimal("20.00"));
            assertThat(offers.get("interviewsConducted")).isEqualTo(50L);
            assertThat(offers.get("totalCandidatesConsidered")).isEqualTo(100L);
        }

        @Test
        @DisplayName("returns zeroed offer metrics when clients fail")
        void zeroedOnError() {
            when(candidateClient.countByStatus(5)).thenThrow(new RuntimeException("down"));

            Map<String, Object> offers = service.getOfferMetrics(
                    LocalDate.now(), LocalDate.now());

            assertThat(offers.get("totalOffers")).isEqualTo(0L);
            assertThat((BigDecimal) offers.get("offerAcceptanceRate"))
                    .isEqualByComparingTo(BigDecimal.ZERO);
        }
    }

    @Nested
    @DisplayName("getGrowthMetrics")
    class GrowthMetricsTests {

        @Test
        @DisplayName("computes positive percentage change for active_employees")
        void positiveGrowthForActiveEmployees() {
            when(employeeClient.getTotalActiveCount()).thenReturn(resp(120L));
            when(employeeClient.countByStatus("active")).thenReturn(resp(100L));

            Map<String, BigDecimal> growth = service.getGrowthMetrics(
                    "active_employees",
                    LocalDate.of(2025, 7, 1), LocalDate.of(2025, 12, 31),
                    LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));

            assertThat(growth.get("currentValue")).isEqualByComparingTo(new BigDecimal("120"));
            assertThat(growth.get("previousValue")).isEqualByComparingTo(new BigDecimal("100"));
            assertThat(growth.get("absoluteChange")).isEqualByComparingTo(new BigDecimal("20"));
            // 20 / 100 * 100 = 20.00
            assertThat(growth.get("percentageChange")).isEqualByComparingTo(new BigDecimal("20.00"));
        }

        @Test
        @DisplayName("returns zero percentage when previous value is zero and current is zero")
        void zeroGrowthWhenBothZero() {
            when(employeeClient.getTotalActiveCount()).thenReturn(resp(0L));
            when(employeeClient.countByStatus("active")).thenReturn(resp(0L));

            Map<String, BigDecimal> growth = service.getGrowthMetrics(
                    "active_employees",
                    LocalDate.now(), LocalDate.now(), LocalDate.now(), LocalDate.now());

            assertThat(growth.get("percentageChange")).isEqualByComparingTo(BigDecimal.ZERO);
        }

        @Test
        @DisplayName("returns sentinel percentage when growing from zero to positive")
        void sentinelForFromZeroGrowth() {
            when(employeeClient.getTotalActiveCount()).thenReturn(resp(5L));
            when(employeeClient.countByStatus("active")).thenReturn(resp(0L));

            Map<String, BigDecimal> growth = service.getGrowthMetrics(
                    "active_employees",
                    LocalDate.now(), LocalDate.now(), LocalDate.now(), LocalDate.now());

            assertThat(growth.get("percentageChange"))
                    .isEqualByComparingTo(new BigDecimal("9999.99"));
        }

        @Test
        @DisplayName("throws IllegalArgumentException when metric is null or blank")
        void rejectsBlankMetric() {
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                    () -> service.getGrowthMetrics("",
                            LocalDate.now(), LocalDate.now(),
                            LocalDate.now(), LocalDate.now()));
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                    () -> service.getGrowthMetrics(null,
                            LocalDate.now(), LocalDate.now(),
                            LocalDate.now(), LocalDate.now()));
        }

        @Test
        @DisplayName("computes open_positions growth")
        void openPositionsGrowth() {
            when(jobClient.countByStatus(1)).thenReturn(resp(8L));
            when(jobClient.countTotal()).thenReturn(resp(10L));

            Map<String, BigDecimal> growth = service.getGrowthMetrics(
                    "open_positions",
                    LocalDate.now(), LocalDate.now(), LocalDate.now(), LocalDate.now());

            assertThat(growth.get("currentValue")).isEqualByComparingTo(new BigDecimal("8"));
            assertThat(growth.get("previousValue")).isEqualByComparingTo(new BigDecimal("10"));
            assertThat(growth.get("absoluteChange")).isEqualByComparingTo(new BigDecimal("-2"));
            // -2 / 10 * 100 = -20.00
            assertThat(growth.get("percentageChange")).isEqualByComparingTo(new BigDecimal("-20.00"));
        }
    }

    @Nested
    @DisplayName("getRecruiterPerformance")
    class RecruiterPerformanceTests {

        @Test
        @DisplayName("derives recruiter KPIs from candidate and interview counts")
        void derivesRecruiterKpis() {
            when(candidateClient.countTotal()).thenReturn(resp(50L));
            when(candidateClient.countByStatus(5)).thenReturn(resp(10L));
            when(candidateClient.countByStatus(4)).thenReturn(resp(5L));
            when(candidateClient.countByStatus(1)).thenReturn(resp(15L));
            when(candidateClient.countByStatus(2)).thenReturn(resp(8L));
            when(interviewClient.countTotal()).thenReturn(resp(40L));
            when(interviewClient.countByStatus(3)).thenReturn(resp(30L));
            when(interviewClient.countByStatus(1)).thenReturn(resp(7L));

            Map<String, Object> perf = service.getRecruiterPerformance(
                    7L, LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30));

            assertThat(perf.get("recruiterId")).isEqualTo(7L);
            assertThat(perf.get("candidatesSourced")).isEqualTo(50L);
            assertThat(perf.get("candidatesHired")).isEqualTo(10L);
            // 15 + 8 = 23
            assertThat(perf.get("candidatesInPipeline")).isEqualTo(23L);
            assertThat(perf.get("interviewsScheduled")).isEqualTo(7L);
            assertThat(perf.get("interviewsCompleted")).isEqualTo(30L);
            assertThat(perf.get("interviewsTotal")).isEqualTo(40L);
            // 10 / (10+5) * 100 = 66.67
            assertThat((BigDecimal) perf.get("offerAcceptanceRate"))
                    .isEqualByComparingTo(new BigDecimal("66.67"));
            // 10 / 40 * 100 = 25.00
            assertThat((BigDecimal) perf.get("interviewToHireRate"))
                    .isEqualByComparingTo(new BigDecimal("25.00"));
            // 30 / 40 * 100 = 75.00
            assertThat((BigDecimal) perf.get("interviewCompletionRate"))
                    .isEqualByComparingTo(new BigDecimal("75.00"));
        }

        @Test
        @DisplayName("returns zeroed recruiter KPIs when clients fail")
        void zeroedOnError() {
            when(candidateClient.countTotal()).thenThrow(new RuntimeException("down"));

            Map<String, Object> perf = service.getRecruiterPerformance(
                    7L, LocalDate.now(), LocalDate.now());

            assertThat(perf.get("recruiterId")).isEqualTo(7L);
            assertThat(perf.get("candidatesSourced")).isEqualTo(0L);
            assertThat((BigDecimal) perf.get("offerAcceptanceRate"))
                    .isEqualByComparingTo(BigDecimal.ZERO);
        }
    }
}
