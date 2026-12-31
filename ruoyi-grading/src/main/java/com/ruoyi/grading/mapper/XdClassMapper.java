package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdClass;

/**
 * 班级信息Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdClassMapper 
{
    /**
     * 查询班级信息
     * 
     * @param classId 班级信息主键
     * @return 班级信息
     */
    public XdClass selectXdClassByClassId(Long classId);

    /**
     * 按班级名称精确查询（导入时"班级名称"转班级ID使用）
     * 
     * @param className 班级名称
     * @return 班级信息
     */
    public XdClass selectXdClassByClassName(String className);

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
     * 删除班级信息
     * 
     * @param classId 班级信息主键
     * @return 结果
     */
    public int deleteXdClassByClassId(Long classId);

    /**
     * 批量删除班级信息
     * 
     * @param classIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdClassByClassIds(Long[] classIds);
}
