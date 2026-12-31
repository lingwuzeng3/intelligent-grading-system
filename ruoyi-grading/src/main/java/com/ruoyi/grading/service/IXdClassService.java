package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdClass;

/**
 * 班级信息Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdClassService 
{
    /**
     * 查询班级信息
     * 
     * @param classId 班级信息主键
     * @return 班级信息
     */
    public XdClass selectXdClassByClassId(Long classId);

    /**
     * 查询班级信息列表
     * 
     * @param xdClass 班级信息
     * @return 班级信息集合
     */
    public List<XdClass> selectXdClassList(XdClass xdClass);

    /**
     * 新增班级信息
     * 
     * @param xdClass 班级信息
     * @return 结果
     */
    public int insertXdClass(XdClass xdClass);

    /**
     * 修改班级信息
     * 
     * @param xdClass 班级信息
     * @return 结果
     */
    public int updateXdClass(XdClass xdClass);

    /**
     * 批量删除班级信息
     * 
     * @param classIds 需要删除的班级信息主键集合
     * @return 结果
     */
    public int deleteXdClassByClassIds(Long[] classIds);

    /**
     * 删除班级信息信息
     * 
     * @param classId 班级信息主键
     * @return 结果
     */
    public int deleteXdClassByClassId(Long classId);
}
