package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdExamMapper;
import com.ruoyi.grading.domain.XdExam;
import com.ruoyi.grading.service.IXdExamService;

/**
 * 考试信息Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdExamServiceImpl implements IXdExamService 
{
    @Autowired
    private XdExamMapper examMapper;

    /**
     * 查询考试信息
     * 
     * @param examId 考试信息主键
     * @return 考试信息
     */
    @Override
    public XdExam selectXdExamByExamId(Long examId)
    {
        return examMapper.selectXdExamByExamId(examId);
    }

    /**
     * 查询考试信息列表
     * 
     * @param exam 考试信息
     * @return 考试信息
     */
    @Override
    public List<XdExam> selectXdExamList(XdExam exam)
    {
        return examMapper.selectXdExamList(exam);
    }

    /**
     * 新增考试信息
     * 
     * @param exam 考试信息
     * @return 结果
     */
    @Override
    public int insertXdExam(XdExam exam)
    {
        exam.setCreateTime(DateUtils.getNowDate());
        return examMapper.insertXdExam(exam);
    }

    /**
     * 修改考试信息
     * 
     * @param exam 考试信息
     * @return 结果
     */
    @Override
    public int updateXdExam(XdExam exam)
    {
        exam.setUpdateTime(DateUtils.getNowDate());
        return examMapper.updateXdExam(exam);
    }

    /**
     * 批量删除考试信息
     * 
     * @param examIds 需要删除的考试信息主键
     * @return 结果
     */
    @Override
    public int deleteXdExamByExamIds(Long[] examIds)
    {
        return examMapper.deleteXdExamByExamIds(examIds);
    }

    /**
     * 删除考试信息信息
     * 
     * @param examId 考试信息主键
     * @return 结果
     */
    @Override
    public int deleteXdExamByExamId(Long examId)
    {
        return examMapper.deleteXdExamByExamId(examId);
    }
}
