package com.pomelo.ai.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

/** 农户上传记录表 */
@Data
@TableName("farmer_upload_record")
public class FarmerUploadRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 上传农户用户 ID */
    private Long farmerId;

    /** 产品名称（OCR/用户指定） */
    private String productName;

    /** 图片文件 URL（MinIO 路径） */
    private String imageUrl;

    /** 音频文件 URL（MinIO 路径） */
    private String audioUrl;

    /** OCR 提取文本 */
    private String ocrText;

    /** 语音转写文本 */
    private String transcription;

    /** AI 生成文案 JSON */
    private String generatedCopies;

    /** 知识图谱标签 JSON */
    private String kgTags;

    /** 状态：0-处理中 1-完成 2-失败 */
    private Integer status;

    /** 失败原因 */
    private String errorMsg;

    @TableLogic
    private Integer isDeleted;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
