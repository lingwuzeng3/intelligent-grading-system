package com.ruoyi.grading.ai;

import java.math.BigDecimal;

/**
 * 主观题 AI 预评客户端接口（可插拔）。
 *
 * 用于简答/作文等主观题的 AI 预评分：输入题目、参考答案、满分与学生作答文本，
 * 返回预评分与评语建议。实现类通过配置切换（OpenAI 兼容 / Mock / none）。
 *
 * @author swz
 * @date 2026-10-27
 */
public interface AiScoringClient
{
    /** 是否已配置可用（密钥已填写） */
    boolean isAvailable();

    /**
     * 对主观题作答进行 AI 预评。
     *
     * @param questionContent 题干
     * @param referenceAnswer 参考答案
     * @param fullScore 满分
     * @param studentAnswer 学生作答文本
     * @return 预评结果；未配置或调用失败返回 null
     */
    AiScoreResult score(String questionContent, String referenceAnswer, BigDecimal fullScore, String studentAnswer);

    /** 预评结果 */
    class AiScoreResult
    {
        /** 预评分 */
        public BigDecimal score;

        /** 评语建议 */
        public String suggest;

        public AiScoreResult(BigDecimal score, String suggest)
        {
            this.score = score;
            this.suggest = suggest;
        }
    }
}
