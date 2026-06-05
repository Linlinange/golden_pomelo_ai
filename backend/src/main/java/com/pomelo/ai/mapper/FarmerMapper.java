package com.pomelo.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pomelo.ai.entity.Farmer;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface FarmerMapper extends BaseMapper<Farmer> {
}
