package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdStudent;

/**
 * 学生信息Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdStudentMapper 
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
     * 查询学生信息列表（导出用，关联学校/班级名称，不带ID列）
     * 
     * @param student 学生信息
     * @return 学生信息集合
     */
    public List<XdStudent> selectXdStudentExportList(XdStudent student);

    /**
     * 按学号精确查询（导入时判断是否存在使用）
     * 
     * @param studentNo 学号
     * @return 学生信息
     */
    public XdStudent selectXdStudentByStudentNo(String studentNo);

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
     * 删除学生信息
     * 
     * @param studentId 学生信息主键
     * @return 结果
     */
    public int deleteXdStudentByStudentId(Long studentId);

    /**
     * 批量删除学生信息
     * 
     * @param studentIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdStudentByStudentIds(Long[] studentIds);
}
