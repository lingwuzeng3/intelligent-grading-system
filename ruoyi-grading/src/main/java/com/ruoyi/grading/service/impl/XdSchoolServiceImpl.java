package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdSchoolMapper;
import com.ruoyi.grading.domain.XdSchool;
import com.ruoyi.grading.service.IXdSchoolService;

/**
 * 学校信息Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdSchoolServiceImpl implements IXdSchoolService 
{
    @Autowired
    private XdSchoolMapper xdSchoolMapper;

    /**
     * 查询学校信息
     * 
     * @param schoolId 学校信息主键
     * @return 学校信息
     */
    @Override
    public XdSchool selectXdSchoolBySchoolId(Long schoolId)
    {
        return xdSchoolMapper.selectXdSchoolBySchoolId(schoolId);
    }

    /**
     * 查询学校信息列表
     * 
     * @param xdSchool 学校信息
     * @return 学校信息
     */
    @Override
    public List<XdSchool> selectXdSchoolList(XdSchool xdSchool)
    {
        return xdSchoolMapper.selectXdSchoolList(xdSchool);
    }

    /**
     * 新增学校信息
     * 
     * @param xdSchool 学校信息
     * @return 结果
     */
    @Override
    public int insertXdSchool(XdSchool xdSchool)
    {
        xdSchool.setCreateTime(DateUtils.getNowDate());
        return xdSchoolMapper.insertXdSchool(xdSchool);
    }

    /**
     * 修改学校信息
     * 
     * @param xdSchool 学校信息
     * @return 结果
     */
    @Override
    public int updateXdSchool(XdSchool xdSchool)
    {
        xdSchool.setUpdateTime(DateUtils.getNowDate());
        return xdSchoolMapper.updateXdSchool(xdSchool);
    }

    /**
     * 批量删除学校信息
     * 
     * @param schoolIds 需要删除的学校信息主键
     * @return 结果
     */
    @Override
    public int deleteXdSchoolBySchoolIds(Long[] schoolIds)
    {
        return xdSchoolMapper.deleteXdSchoolBySchoolIds(schoolIds);
    }

    /**
     * 删除学校信息信息
     * 
     * @param schoolId 学校信息主键
     * @return 结果
     */
    @Override
    public int deleteXdSchoolBySchoolId(Long schoolId)
    {
        return xdSchoolMapper.deleteXdSchoolBySchoolId(schoolId);
    }
}
