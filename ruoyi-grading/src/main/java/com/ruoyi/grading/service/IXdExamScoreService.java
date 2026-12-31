package com.ruoyi.grading.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.XdExamScore;

/**
 * 成绩汇总Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdExamScoreService 
{
    /**
     * 查询成绩汇总
     * 
     * @param scoreId 成绩汇总主键
     * @return 成绩汇总
     */
    public XdExamScore selectXdExamScoreByScoreId(Long scoreId);

    /**
     * 查询成绩汇总列表
     * 
     * @param examScore 成绩汇总
     * @return 成绩汇总集合
     */
    public List<XdExamScore> selectXdExamScoreList(XdExamScore examScore);

    /**
     * 成绩统计分析：分数段分布、班级对比、排名分布与前十名
     *
     * @param examScore 已注入数据范围的查询条件（须含 examCourseId）
     * @param classId 班级筛选，可为空
     * @return 统计结果
     */
    public Map<String, Object> statistics(XdExamScore examScore, Long classId);

    /**
     * 新增成绩汇总
     * 
     * @param examScore 成绩汇总
     * @return 结果
     */
    public int insertXdExamScore(XdExamScore examScore);

    /**
     * 修改成绩汇总
     * 
     * @param examScore 成绩汇总
     * @return 结果
     */
    public int updateXdExamScore(XdExamScore examScore);

    /**
     * 批量删除成绩汇总
     * 
     * @param scoreIds 需要删除的成绩汇总主键集合
     * @return 结果
     */
    public int deleteXdExamScoreByScoreIds(Long[] scoreIds);

    /**
     * 删除成绩汇总信息
     * 
     * @param scoreId 成绩汇总主键
     * @return 结果
     */
    public int deleteXdExamScoreByScoreId(Long scoreId);
}
