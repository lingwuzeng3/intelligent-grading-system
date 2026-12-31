package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdSubjectiveScore;

/**
 * 主观题评分Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdSubjectiveScoreService 
{
    /**
     * 查询主观题评分
     * 
     * @param subjectiveId 主观题评分主键
     * @return 主观题评分
     */
    public XdSubjectiveScore selectXdSubjectiveScoreBySubjectiveId(Long subjectiveId);

    /**
     * 查询主观题评分列表
     * 
     * @param subjectiveScore 主观题评分
     * @return 主观题评分集合
     */
    public List<XdSubjectiveScore> selectXdSubjectiveScoreList(XdSubjectiveScore subjectiveScore);

    /**
     * 新增主观题评分
     * 
     * @param subjectiveScore 主观题评分
     * @return 结果
     */
    public int insertXdSubjectiveScore(XdSubjectiveScore subjectiveScore);

    /**
     * 修改主观题评分
     * 
     * @param subjectiveScore 主观题评分
     * @return 结果
     */
    public int updateXdSubjectiveScore(XdSubjectiveScore subjectiveScore);

    /**
     * 批量删除主观题评分
     * 
     * @param subjectiveIds 需要删除的主观题评分主键集合
     * @return 结果
     */
    public int deleteXdSubjectiveScoreBySubjectiveIds(Long[] subjectiveIds);

    /**
     * 删除主观题评分信息
     * 
     * @param subjectiveId 主观题评分主键
     * @return 结果
     */
    public int deleteXdSubjectiveScoreBySubjectiveId(Long subjectiveId);

    /**
     * 对已保存评分的主观题重新执行 AI 评阅（读取已保存的学生作答文本）
     *
     * @param subjectiveId 主观题评分ID
     * @return 新的 AI 评分与评语建议
     */
    public java.util.Map<String, Object> aiScore(Long subjectiveId);
}
