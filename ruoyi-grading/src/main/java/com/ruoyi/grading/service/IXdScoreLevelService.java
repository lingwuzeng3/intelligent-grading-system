package com.ruoyi.grading.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.XdScoreLevel;

/**
 * 成绩等级配置Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdScoreLevelService 
{
    /**
     * 查询成绩等级配置
     * 
     * @param levelId 成绩等级配置主键
     * @return 成绩等级配置
     */
    public XdScoreLevel selectXdScoreLevelByLevelId(Long levelId);

    /**
     * 查询成绩等级配置列表
     * 
     * @param scoreLevel 成绩等级配置
     * @return 成绩等级配置集合
     */
    public List<XdScoreLevel> selectXdScoreLevelList(XdScoreLevel scoreLevel);

    /**
     * 新增成绩等级配置
     * 
     * @param scoreLevel 成绩等级配置
     * @return 结果
     */
    public int insertXdScoreLevel(XdScoreLevel scoreLevel);

    /**
     * 修改成绩等级配置
     * 
     * @param scoreLevel 成绩等级配置
     * @return 结果
     */
    public int updateXdScoreLevel(XdScoreLevel scoreLevel);

    /**
     * 批量删除成绩等级配置
     * 
     * @param levelIds 需要删除的成绩等级配置主键集合
     * @return 结果
     */
    public int deleteXdScoreLevelByLevelIds(Long[] levelIds);

    /**
     * 删除成绩等级配置信息
     * 
     * @param levelId 成绩等级配置主键
     * @return 结果
     */
    public int deleteXdScoreLevelByLevelId(Long levelId);

    /**
     * 成绩等级分布统计
     *
     * @param examCourseId 考试科目ID（可选）
     * @param classId      班级ID（可选）
     * @return 总人数与各等级人数、占比、平均分
     */
    public Map<String, Object> distribution(Long examCourseId, Long classId);
}
