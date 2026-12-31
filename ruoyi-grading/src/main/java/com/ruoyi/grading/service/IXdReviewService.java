package com.ruoyi.grading.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.XdReviewGroup;
import com.ruoyi.grading.domain.XdReviewTask;

/**
 * 阅卷分工与评分服务
 *
 * @author swz
 * @date 2026-10-28
 */
public interface IXdReviewService
{
    public List<XdReviewGroup> selectGroupList(XdReviewGroup group);

    public XdReviewGroup selectGroupById(Long groupId);

    public int insertGroup(XdReviewGroup group);

    public int updateGroup(XdReviewGroup group);

    public int deleteGroups(Long[] groupIds);

    /**
     * 按题组配置生成阅卷任务（每张有效答题卡 × 评阅轮次）
     *
     * @param groupId 题组ID
     * @return 新生成的任务数
     */
    public int generateTasks(Long groupId);

    public List<XdReviewTask> selectTaskList(XdReviewTask task);

    /**
     * 提交阅卷分数；所有轮次完成后自动结算（分差超限转仲裁）
     *
     * @param taskId 任务ID
     * @param score 分数
     * @return 结算结果说明
     */
    public Map<String, Object> submitScore(Long taskId, BigDecimal score);

    /**
     * 仲裁打分，直接作为最终分
     *
     * @param taskId 仲裁任务ID
     * @param score 分数
     * @param reason 仲裁理由（留痕到任务备注，可为空）
     * @return 结算结果说明
     */
    public Map<String, Object> arbitrate(Long taskId, BigDecimal score, String reason);

    /**
     * 题组进度：已评/总数、待仲裁数
     */
    public Map<String, Object> groupProgress(Long groupId);
}
