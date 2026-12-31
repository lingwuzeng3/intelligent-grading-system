package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.grading.domain.XdScoreLevel;

/**
 * 成绩等级配置Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdScoreLevelMapper 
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
     * 删除成绩等级配置
     * 
     * @param levelId 成绩等级配置主键
     * @return 结果
     */
    public int deleteXdScoreLevelByLevelId(Long levelId);

    /**
     * 批量删除成绩等级配置
     * 
     * @param levelIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdScoreLevelByLevelIds(Long[] levelIds);

    /**
     * 统计各等级的人数与分数情况
     *
     * @param examCourseId 考试科目ID（可选）
     * @param classId      班级ID（可选）
     * @return 按等级分组的统计结果
     */
    public List<Map<String, Object>> selectLevelDistribution(@Param("examCourseId") Long examCourseId,
            @Param("classId") Long classId);
}
