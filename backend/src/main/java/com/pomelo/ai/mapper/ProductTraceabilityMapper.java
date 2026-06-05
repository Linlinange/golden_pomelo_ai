package com.pomelo.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pomelo.ai.entity.ProductTraceability;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ProductTraceabilityMapper extends BaseMapper<ProductTraceability> {

    @Select("SELECT * FROM product_traceability WHERE product_id = #{productId} AND is_deleted = 0 LIMIT 1")
    ProductTraceability findByProductId(@Param("productId") Long productId);

    @Select("SELECT * FROM product_traceability WHERE product_code = #{productCode} AND is_deleted = 0 LIMIT 1")
    ProductTraceability findByProductCode(@Param("productCode") String productCode);
}
