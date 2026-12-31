package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.XdReviewTask;

/**
 * 阅卷任务 Mapper
 *
 * @author swz
 * @date 2026-10-28
 */
public interface XdReviewTaskMapper
{
    public List<XdReviewTask> selectXdReviewTaskList(XdReviewTask task);

    public XdReviewTask selectXdReviewTaskByTaskId(Long taskId);

    public int insertXdReviewTask(XdReviewTask task);

    public int updateXdReviewTask(XdReviewTask task);

    public int deleteXdReviewTaskByGroupId(Long groupId);

    public int deleteXdReviewTaskByTaskIds(Long[] taskIds);

    /**
     * 统计题组阅卷进度
     *
     * @param groupId 题组ID
     * @return 总数/已评/待评/待仲裁/已结算答题卡数（snake_case 键）
     */
    public Map<String, Object> selectGroupProgress(Long groupId);
}
