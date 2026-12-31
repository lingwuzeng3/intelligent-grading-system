package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdClassMapper;
import com.ruoyi.grading.domain.XdClass;
import com.ruoyi.grading.service.IXdClassService;

/**
 * 班级信息Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdClassServiceImpl implements IXdClassService 
{
    @Autowired
    private XdClassMapper xdClassMapper;

    /**
     * 查询班级信息
     * 
     * @param classId 班级信息主键
     * @return 班级信息
     */
    @Override
    public XdClass selectXdClassByClassId(Long classId)
    {
        return xdClassMapper.selectXdClassByClassId(classId);
    }

    /**
     * 查询班级信息列表
     * 
     * @param xdClass 班级信息
     * @return 班级信息
     */
    @Override
    public List<XdClass> selectXdClassList(XdClass xdClass)
    {
        return xdClassMapper.selectXdClassList(xdClass);
    }

    /**
     * 新增班级信息
     * 
     * @param xdClass 班级信息
     * @return 结果
     */
    @Override
    public int insertXdClass(XdClass xdClass)
    {
        xdClass.setCreateTime(DateUtils.getNowDate());
        return xdClassMapper.insertXdClass(xdClass);
    }

    /**
     * 修改班级信息
     * 
     * @param xdClass 班级信息
     * @return 结果
     */
    @Override
    public int updateXdClass(XdClass xdClass)
    {
        xdClass.setUpdateTime(DateUtils.getNowDate());
        return xdClassMapper.updateXdClass(xdClass);
    }

    /**
     * 批量删除班级信息
     * 
     * @param classIds 需要删除的班级信息主键
     * @return 结果
     */
    @Override
    public int deleteXdClassByClassIds(Long[] classIds)
    {
        return xdClassMapper.deleteXdClassByClassIds(classIds);
    }

    /**
     * 删除班级信息信息
     * 
     * @param classId 班级信息主键
     * @return 结果
     */
    @Override
    public int deleteXdClassByClassId(Long classId)
    {
        return xdClassMapper.deleteXdClassByClassId(classId);
    }
}
