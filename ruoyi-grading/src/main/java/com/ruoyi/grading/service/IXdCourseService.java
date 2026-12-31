package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdCourse;

/**
 * 科目信息Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdCourseService 
{
    /**
     * 查询科目信息
     * 
     * @param courseId 科目信息主键
     * @return 科目信息
     */
    public XdCourse selectXdCourseByCourseId(Long courseId);

    /**
     * 查询科目信息列表
     * 
     * @param course 科目信息
     * @return 科目信息集合
     */
    public List<XdCourse> selectXdCourseList(XdCourse course);

    /**
     * 新增科目信息
     * 
     * @param course 科目信息
     * @return 结果
     */
    public int insertXdCourse(XdCourse course);

    /**
     * 修改科目信息
     * 
     * @param course 科目信息
     * @return 结果
     */
    public int updateXdCourse(XdCourse course);

    /**
     * 批量删除科目信息
     * 
     * @param courseIds 需要删除的科目信息主键集合
     * @return 结果
     */
    public int deleteXdCourseByCourseIds(Long[] courseIds);

    /**
     * 删除科目信息
     * 
     * @param courseId 科目信息主键
     * @return 结果
     */
    public int deleteXdCourseByCourseId(Long courseId);
}
