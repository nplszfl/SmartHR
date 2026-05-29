package com.smarthr.recruitment.repository;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smarthr.recruitment.model.RecruitmentChannel;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface RecruitmentChannelRepository extends BaseMapper<RecruitmentChannel> {
    List<RecruitmentChannel> findByType(@Param("channelType") String channelType);
    List<RecruitmentChannel> findActive();
    Long sumApplicationsByChannel(@Param("channelName") String channelName);
}