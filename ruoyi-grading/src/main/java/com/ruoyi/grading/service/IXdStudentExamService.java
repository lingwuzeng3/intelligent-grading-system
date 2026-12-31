package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdStudentExam;

/**
 * 学生参考记录Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdStudentExamService 
{
    /**
     * 查询学生参考记录
     * 
     * @param stuExamId 学生参考记录主键
     * @return 学生参考记录
     */
    public XdStudentExam selectXdStudentExamByStuExamId(Long stuExamId);

    /**
     * 查询学生参考记录列表
     * 
     * @param studentExam 学生参考记录
     * @return 学生参考记录集合
     */
    public List<XdStudentExam> selectXdStudentExamList(XdStudentExam studentExam);

    /**
     * 新增学生参考记录
     * 
     * @param studentExam 学生参考记录
     * @return 结果
     */
    public int insertXdStudentExam(XdStudentExam studentExam);

    /**
     * 修改学生参考记录
     * 
     * @param studentExam 学生参考记录
     * @return 结果
     */
    public int updateXdStudentExam(XdStudentExam studentExam);

    /**
     * 批量删除学生参考记录
     * 
     * @param stuExamIds 需要删除的学生参考记录主键集合
     * @return 结果
     */
    public int deleteXdStudentExamByStuExamIds(Long[] stuExamIds);

    /**
     * 删除学生参考记录信息
     * 
     * @param stuExamId 学生参考记录主键
     * @return 结果
     */
    public int deleteXdStudentExamByStuExamId(Long stuExamId);
}
