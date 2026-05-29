package com.smarthr.recruitment.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.recruitment.model.RecruitmentFunnel;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface RecruitmentFunnelRepository extends BaseMapper<RecruitmentFunnel> {
    List<RecruitmentFunnel> findByJobId(@Param("jobId") Long jobId);
    List<RecruitmentFunnel> findByCandidateId(@Param("candidateId") Long candidateId);
    List<RecruitmentFunnel> findByStage(@Param("stage") String stage);
    List<RecruitmentFunnel> findByJobIdAndStage(@Param("jobId") Long jobId, @Param("stage") String stage);
    List<RecruitmentFunnel> findBySource(@Param("source") String source);
    Long countByStage(@Param("stage") String stage);
    Long countByJobIdAndStage(@Param("jobId") Long jobId, @Param("stage") String stage);
    List<RecruitmentFunnel> findActive();
}