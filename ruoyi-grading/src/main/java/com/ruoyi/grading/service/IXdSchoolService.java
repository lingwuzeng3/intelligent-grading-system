package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdSchool;

/**
 * 学校信息Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdSchoolService 
{
    /**
     * 查询学校信息
     * 
     * @param schoolId 学校信息主键
     * @return 学校信息
     */
    public XdSchool selectXdSchoolBySchoolId(Long schoolId);

    /**
     * 查询学校信息列表
     * 
     * @param xdSchool 学校信息
     * @return 学校信息集合
     */
    public List<XdSchool> selectXdSchoolList(XdSchool xdSchool);

    /**
     * 新增学校信息
     * 
     * @param xdSchool 学校信息
     * @return 结果
     */
    public int insertXdSchool(XdSchool xdSchool);

    /**
     * 修改学校信息
     * 
     * @param xdSchool 学校信息
     * @return 结果
     */
    public int updateXdSchool(XdSchool xdSchool);

    /**
     * 批量删除学校信息
     * 
     * @param schoolIds 需要删除的学校信息主键集合
     * @return 结果
     */
    public int deleteXdSchoolBySchoolIds(Long[] schoolIds);

    /**
     * 删除学校信息信息
     * 
     * @param schoolId 学校信息主键
     * @return 结果
     */
    public int deleteXdSchoolBySchoolId(Long schoolId);
}
