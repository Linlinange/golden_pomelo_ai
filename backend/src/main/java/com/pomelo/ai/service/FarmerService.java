package com.pomelo.ai.service;

import com.pomelo.ai.dto.FarmerUploadVO;
import org.springframework.web.multipart.MultipartFile;

public interface FarmerService {

    /**
     * 农户上传图片/语音 → 存储 MinIO → 调用文案引擎 → 返回文案。
     *
     * @param farmerId    农户用户 ID
     * @param image       图片文件（可选）
     * @param audio       音频文件（可选）
     * @param productName 产品名称（可选）
     * @return 包含 3 种风格文案的 VO
     */
    FarmerUploadVO uploadAndGenerate(Long farmerId,
                                     MultipartFile image,
                                     MultipartFile audio,
                                     String productName);
}
