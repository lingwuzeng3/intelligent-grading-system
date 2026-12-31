package com.ruoyi.grading.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.grading.domain.XdSubjectiveScore;

/**
 * 主观题评分Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdSubjectiveScoreMapper 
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
     * 删除主观题评分
     * 
     * @param subjectiveId 主观题评分主键
     * @return 结果
     */
    public int deleteXdSubjectiveScoreBySubjectiveId(Long subjectiveId);

    /**
     * 批量删除主观题评分
     * 
     * @param subjectiveIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdSubjectiveScoreBySubjectiveIds(Long[] subjectiveIds);

    /**
     * 统计待教师确认的主观题数（AI 已给建议分但尚未确认最终分）
     *
     * @param limitClassIds 教师所带班级ID（为空表示不限制）
     * @return 待确认数量
     */
    public int countPendingConfirm(@Param("limitClassIds") List<Long> limitClassIds);
}
