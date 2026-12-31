package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdCourseMapper;
import com.ruoyi.grading.domain.XdCourse;
import com.ruoyi.grading.service.IXdCourseService;

/**
 * 科目信息Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdCourseServiceImpl implements IXdCourseService 
{
    @Autowired
    private XdCourseMapper courseMapper;

    /**
     * 查询科目信息
     * 
     * @param courseId 科目信息主键
     * @return 科目信息
     */
    @Override
    public XdCourse selectXdCourseByCourseId(Long courseId)
    {
        return courseMapper.selectXdCourseByCourseId(courseId);
    }

    /**
     * 查询科目信息列表
     * 
     * @param course 科目信息
     * @return 科目信息
     */
    @Override
    public List<XdCourse> selectXdCourseList(XdCourse course)
    {
        return courseMapper.selectXdCourseList(course);
    }

    /**
     * 新增科目信息
     * 
     * @param course 科目信息
     * @return 结果
     */
    @Override
    public int insertXdCourse(XdCourse course)
    {
        course.setCreateTime(DateUtils.getNowDate());
        return courseMapper.insertXdCourse(course);
    }

    /**
     * 修改科目信息
     * 
     * @param course 科目信息
     * @return 结果
     */
    @Override
    public int updateXdCourse(XdCourse course)
    {
        course.setUpdateTime(DateUtils.getNowDate());
        return courseMapper.updateXdCourse(course);
    }

    /**
     * 批量删除科目信息
     * 
     * @param courseIds 需要删除的科目信息主键
     * @return 结果
     */
    @Override
    public int deleteXdCourseByCourseIds(Long[] courseIds)
    {
        return courseMapper.deleteXdCourseByCourseIds(courseIds);
    }

    /**
     * 删除科目信息
     * 
     * @param courseId 科目信息主键
     * @return 结果
     */
    @Override
    public int deleteXdCourseByCourseId(Long courseId)
    {
        return courseMapper.deleteXdCourseByCourseId(courseId);
    }
}
