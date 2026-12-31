package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdStudent;

/**
 * 学生信息Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdStudentService 
{
    /**
     * 查询学生信息
     * 
     * @param studentId 学生信息主键
     * @return 学生信息
     */
    public XdStudent selectXdStudentByStudentId(Long studentId);

    /**
     * 查询学生信息列表
     * 
     * @param student 学生信息
     * @return 学生信息集合
     */
    public List<XdStudent> selectXdStudentList(XdStudent student);

    /**
     * 查询学生信息列表（导出用，含学校名称、班级名称）
     * 
     * @param student 学生信息
     * @return 学生信息集合
     */
    public List<XdStudent> selectXdStudentExportList(XdStudent student);

    /**
     * 新增学生信息
     * 
     * @param student 学生信息
     * @return 结果
     */
    public int insertXdStudent(XdStudent student);

    /**
     * 修改学生信息
     * 
     * @param student 学生信息
     * @return 结果
     */
    public int updateXdStudent(XdStudent student);

    /**
     * 批量删除学生信息
     * 
     * @param studentIds 需要删除的学生信息主键集合
     * @return 结果
     */
    public int deleteXdStudentByStudentIds(Long[] studentIds);

    /**
     * 删除学生信息信息
     * 
     * @param studentId 学生信息主键
     * @return 结果
     */
    public int deleteXdStudentByStudentId(Long studentId);

    /**
     * 导入学生数据
     * 
     * @param studentList 学生数据列表
     * @param updateSupport 是否更新已存在（按学号判断）的数据
     * @param operName 操作人
     * @return 导入结果提示
     */
    public String importStudent(List<XdStudent> studentList, boolean updateSupport, String operName);
}
