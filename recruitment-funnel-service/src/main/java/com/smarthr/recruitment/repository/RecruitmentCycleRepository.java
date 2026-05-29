package com.smarthr.recruitment.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.recruitment.model.RecruitmentCycle;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface RecruitmentCycleRepository extends BaseMapper<RecruitmentCycle> {
    List<RecruitmentCycle> findByJobId(@Param("jobId") Long jobId);
    List<RecruitmentCycle> findByDepartment(@Param("department") String department);
    List<RecruitmentCycle> findByStatus(@Param("status") String status);
    List<RecruitmentCycle> findOpenCycles();
    Long countByStatus(@Param("status") String status);
}