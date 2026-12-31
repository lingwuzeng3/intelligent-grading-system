package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdExamCourse;

/**
 * 考试科目Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdExamCourseService 
{
    /**
     * 查询考试科目
     * 
     * @param examCourseId 考试科目主键
     * @return 考试科目
     */
    public XdExamCourse selectXdExamCourseByExamCourseId(Long examCourseId);

    /**
     * 查询考试科目列表
     * 
     * @param examCourse 考试科目
     * @return 考试科目集合
     */
    public List<XdExamCourse> selectXdExamCourseList(XdExamCourse examCourse);

    /**
     * 新增考试科目
     * 
     * @param examCourse 考试科目
     * @return 结果
     */
    public int insertXdExamCourse(XdExamCourse examCourse);

    /**
     * 修改考试科目
     * 
     * @param examCourse 考试科目
     * @return 结果
     */
    public int updateXdExamCourse(XdExamCourse examCourse);

    /**
     * 批量删除考试科目
     * 
     * @param examCourseIds 需要删除的考试科目主键集合
     * @return 结果
     */
    public int deleteXdExamCourseByExamCourseIds(Long[] examCourseIds);

    /**
     * 删除考试科目信息
     * 
     * @param examCourseId 考试科目主键
     * @return 结果
     */
    public int deleteXdExamCourseByExamCourseId(Long examCourseId);
}
