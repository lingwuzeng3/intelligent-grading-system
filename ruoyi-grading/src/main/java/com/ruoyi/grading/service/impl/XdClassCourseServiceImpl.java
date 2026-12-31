package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdClassCourseMapper;
import com.ruoyi.grading.domain.XdClassCourse;
import com.ruoyi.grading.service.IXdClassCourseService;

/**
 * 授课关系Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdClassCourseServiceImpl implements IXdClassCourseService 
{
    @Autowired
    private XdClassCourseMapper classCourseMapper;

    /**
     * 查询授课关系
     * 
     * @param id 授课关系主键
     * @return 授课关系
     */
    @Override
    public XdClassCourse selectXdClassCourseById(Long id)
    {
        return classCourseMapper.selectXdClassCourseById(id);
    }

    /**
     * 查询授课关系列表
     * 
     * @param classCourse 授课关系
     * @return 授课关系
     */
    @Override
    public List<XdClassCourse> selectXdClassCourseList(XdClassCourse classCourse)
    {
        return classCourseMapper.selectXdClassCourseList(classCourse);
    }

    /**
     * 新增授课关系
     * 
     * @param classCourse 授课关系
     * @return 结果
     */
    @Override
    public int insertXdClassCourse(XdClassCourse classCourse)
    {
        classCourse.setCreateTime(DateUtils.getNowDate());
        return classCourseMapper.insertXdClassCourse(classCourse);
    }

    /**
     * 修改授课关系
     * 
     * @param classCourse 授课关系
     * @return 结果
     */
    @Override
    public int updateXdClassCourse(XdClassCourse classCourse)
    {
        classCourse.setUpdateTime(DateUtils.getNowDate());
        return classCourseMapper.updateXdClassCourse(classCourse);
    }

    /**
     * 批量删除授课关系
     * 
     * @param ids 需要删除的授课关系主键
     * @return 结果
     */
    @Override
    public int deleteXdClassCourseByIds(Long[] ids)
    {
        return classCourseMapper.deleteXdClassCourseByIds(ids);
    }

    /**
     * 删除授课关系信息
     * 
     * @param id 授课关系主键
     * @return 结果
     */
    @Override
    public int deleteXdClassCourseById(Long id)
    {
        return classCourseMapper.deleteXdClassCourseById(id);
    }
}
