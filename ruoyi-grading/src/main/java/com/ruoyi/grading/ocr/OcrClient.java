package com.ruoyi.grading.ocr;

import java.util.List;

/**
 * OCR 识别客户端接口（可插拔）
 *
 * 用于手写姓名、考号、填空题等手写内容的识别，配合云端 OCR 服务（腾讯云/百度）使用。
 * 实现类通过配置项切换：ocr.provider = tencent / baidu / none
 *
 * @author swz
 * @date 2026-10-27
 */
public interface OcrClient
{
    /**
     * 是否已配置可用（密钥已填写）
     */
    boolean isAvailable();

    /**
     * 手写体文字识别（用于姓名、考号、填空题作答内容）
     *
     * @param imageBytes 图片二进制
     * @return 识别出的文字内容，识别失败或未配置时返回空字符串
     */
    String recognizeHandwriting(byte[] imageBytes);

    /**
     * 通用文字识别（印刷体，用于印刷考号、条码区域等）
     *
     * @param imageBytes 图片二进制
     * @return 识别出的文字内容，识别失败或未配置时返回空字符串
     */
    String recognizeGeneral(byte[] imageBytes);

    /**
     * 通用文字识别，按行返回（用于整页 PDF 渲染后的题目文本提取）
     *
     * @param imageBytes 图片二进制
     * @return 识别出的文字行，识别失败或未配置时返回空集合
     */
    List<String> recognizeGeneralLines(byte[] imageBytes);
}
