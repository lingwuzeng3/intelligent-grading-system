package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdExamAnalysis;

/**
 * 考试分析Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdExamAnalysisService 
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
     * 批量删除考试分析
     * 
     * @param analysisIds 需要删除的考试分析主键集合
     * @return 结果
     */
    public int deleteXdExamAnalysisByAnalysisIds(Long[] analysisIds);

    /**
     * 删除考试分析信息
     * 
     * @param analysisId 考试分析主键
     * @return 结果
     */
    public int deleteXdExamAnalysisByAnalysisId(Long analysisId);

    /**
     * 按考试科目从成绩汇总表生成各班级分析数据（覆盖已有记录）
     *
     * @param examCourseId 考试科目ID
     * @return 生成的分析记录数
     */
    public int generateByExamCourse(Long examCourseId);
}
