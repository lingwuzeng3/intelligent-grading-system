package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdExamScore;

/**
 * 成绩汇总Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdExamScoreMapper 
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
     * 删除成绩汇总
     * 
     * @param scoreId 成绩汇总主键
     * @return 结果
     */
    public int deleteXdExamScoreByScoreId(Long scoreId);

    /**
     * 批量删除成绩汇总
     * 
     * @param scoreIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdExamScoreByScoreIds(Long[] scoreIds);
}
