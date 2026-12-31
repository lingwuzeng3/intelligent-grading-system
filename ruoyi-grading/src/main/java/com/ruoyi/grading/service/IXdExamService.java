package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdExam;

/**
 * 考试信息Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdExamService 
{
    /**
     * 查询考试信息
     * 
     * @param examId 考试信息主键
     * @return 考试信息
     */
    public XdExam selectXdExamByExamId(Long examId);

    /**
     * 查询考试信息列表
     * 
     * @param exam 考试信息
     * @return 考试信息集合
     */
    public List<XdExam> selectXdExamList(XdExam exam);

    /**
     * 新增考试信息
     * 
     * @param exam 考试信息
     * @return 结果
     */
    public int insertXdExam(XdExam exam);

    /**
     * 修改考试信息
     * 
     * @param exam 考试信息
     * @return 结果
     */
    public int updateXdExam(XdExam exam);

    /**
     * 批量删除考试信息
     * 
     * @param examIds 需要删除的考试信息主键集合
     * @return 结果
     */
    public int deleteXdExamByExamIds(Long[] examIds);

    /**
     * 删除考试信息信息
     * 
     * @param examId 考试信息主键
     * @return 结果
     */
    public int deleteXdExamByExamId(Long examId);
}
