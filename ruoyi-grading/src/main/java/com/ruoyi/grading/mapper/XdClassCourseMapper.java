package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdClassCourse;

/**
 * 授课关系Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdClassCourseMapper 
{
    /**
     * 查询授课关系
     * 
     * @param id 授课关系主键
     * @return 授课关系
     */
    public XdClassCourse selectXdClassCourseById(Long id);

    /**
     * 查询授课关系列表
     * 
     * @param classCourse 授课关系
     * @return 授课关系集合
     */
    public List<XdClassCourse> selectXdClassCourseList(XdClassCourse classCourse);

    /**
     * 新增授课关系
     * 
     * @param classCourse 授课关系
     * @return 结果
     */
    public int insertXdClassCourse(XdClassCourse classCourse);

    /**
     * 修改授课关系
     * 
     * @param classCourse 授课关系
     * @return 结果
     */
    public int updateXdClassCourse(XdClassCourse classCourse);

    /**
     * 删除授课关系
     * 
     * @param id 授课关系主键
     * @return 结果
     */
    public int deleteXdClassCourseById(Long id);

    /**
     * 批量删除授课关系
     * 
     * @param ids 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdClassCourseByIds(Long[] ids);
}
