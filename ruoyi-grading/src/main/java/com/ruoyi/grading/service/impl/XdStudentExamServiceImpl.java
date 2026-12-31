package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdStudentExamMapper;
import com.ruoyi.grading.domain.XdStudentExam;
import com.ruoyi.grading.service.IXdStudentExamService;

/**
 * 学生参考记录Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdStudentExamServiceImpl implements IXdStudentExamService 
{
    @Autowired
    private XdStudentExamMapper studentExamMapper;

    /**
     * 查询学生参考记录
     * 
     * @param stuExamId 学生参考记录主键
     * @return 学生参考记录
     */
    @Override
    public XdStudentExam selectXdStudentExamByStuExamId(Long stuExamId)
    {
        return studentExamMapper.selectXdStudentExamByStuExamId(stuExamId);
    }

    /**
     * 查询学生参考记录列表
     * 
     * @param studentExam 学生参考记录
     * @return 学生参考记录
     */
    @Override
    public List<XdStudentExam> selectXdStudentExamList(XdStudentExam studentExam)
    {
        return studentExamMapper.selectXdStudentExamList(studentExam);
    }

    /**
     * 新增学生参考记录
     * 
     * @param studentExam 学生参考记录
     * @return 结果
     */
    @Override
    public int insertXdStudentExam(XdStudentExam studentExam)
    {
        studentExam.setCreateTime(DateUtils.getNowDate());
        return studentExamMapper.insertXdStudentExam(studentExam);
    }

    /**
     * 修改学生参考记录
     * 
     * @param studentExam 学生参考记录
     * @return 结果
     */
    @Override
    public int updateXdStudentExam(XdStudentExam studentExam)
    {
        studentExam.setUpdateTime(DateUtils.getNowDate());
        return studentExamMapper.updateXdStudentExam(studentExam);
    }

    /**
     * 批量删除学生参考记录
     * 
     * @param stuExamIds 需要删除的学生参考记录主键
     * @return 结果
     */
    @Override
    public int deleteXdStudentExamByStuExamIds(Long[] stuExamIds)
    {
        return studentExamMapper.deleteXdStudentExamByStuExamIds(stuExamIds);
    }

    /**
     * 删除学生参考记录信息
     * 
     * @param stuExamId 学生参考记录主键
     * @return 结果
     */
    @Override
    public int deleteXdStudentExamByStuExamId(Long stuExamId)
    {
        return studentExamMapper.deleteXdStudentExamByStuExamId(stuExamId);
    }
}
