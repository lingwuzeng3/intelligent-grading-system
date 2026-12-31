package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdExam;

/**
 * 考试信息Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdExamMapper 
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
     * 删除考试信息
     * 
     * @param examId 考试信息主键
     * @return 结果
     */
    public int deleteXdExamByExamId(Long examId);

    /**
     * 批量删除考试信息
     * 
     * @param examIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdExamByExamIds(Long[] examIds);
}
