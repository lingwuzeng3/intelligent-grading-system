package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.XdExamAnalysis;

/**
 * 考试分析Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdExamAnalysisMapper 
{
    /**
     * 查询考试分析
     * 
     * @param analysisId 考试分析主键
     * @return 考试分析
     */
    public XdExamAnalysis selectXdExamAnalysisByAnalysisId(Long analysisId);

    /**
     * 查询考试分析列表
     * 
     * @param examAnalysis 考试分析
     * @return 考试分析集合
     */
    public List<XdExamAnalysis> selectXdExamAnalysisList(XdExamAnalysis examAnalysis);

    /**
     * 新增考试分析
     * 
     * @param examAnalysis 考试分析
     * @return 结果
     */
    public int insertXdExamAnalysis(XdExamAnalysis examAnalysis);

    /**
     * 修改考试分析
     * 
     * @param examAnalysis 考试分析
     * @return 结果
     */
    public int updateXdExamAnalysis(XdExamAnalysis examAnalysis);

    /**
     * 删除考试分析
     * 
     * @param analysisId 考试分析主键
     * @return 结果
     */
    public int deleteXdExamAnalysisByAnalysisId(Long analysisId);

    /**
     * 批量删除考试分析
     * 
     * @param analysisIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdExamAnalysisByAnalysisIds(Long[] analysisIds);

    /**
     * 按考试科目统计各班级成绩指标（平均分/最高分/最低分/及格数/优秀数）
     *
     * @param examCourseId 考试科目ID
     * @return 按班级分组的统计结果
     */
    public List<Map<String, Object>> selectClassStats(Long examCourseId);
}
