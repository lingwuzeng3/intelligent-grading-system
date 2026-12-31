package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdTeacher;

/**
 * 教师信息Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdTeacherMapper 
{
    /**
     * 查询教师信息
     * 
     * @param teacherId 教师信息主键
     * @return 教师信息
     */
    public XdTeacher selectXdTeacherByTeacherId(Long teacherId);

    /**
     * 查询教师信息列表
     * 
     * @param teacher 教师信息
     * @return 教师信息集合
     */
    public List<XdTeacher> selectXdTeacherList(XdTeacher teacher);

    /**
     * 查询教师信息列表（导出用，关联学校名称，不带ID列）
     * 
     * @param teacher 教师信息
     * @return 教师信息集合
     */
    public List<XdTeacher> selectXdTeacherExportList(XdTeacher teacher);

    /**
     * 按教师工号精确查询（导入时判断是否存在使用）
     * 
     * @param teacherNo 教师工号
     * @return 教师信息
     */
    public XdTeacher selectXdTeacherByTeacherNo(String teacherNo);

    /**
     * 新增教师信息
     * 
     * @param teacher 教师信息
     * @return 结果
     */
    public int insertXdTeacher(XdTeacher teacher);

    /**
     * 修改教师信息
     * 
     * @param teacher 教师信息
     * @return 结果
     */
    public int updateXdTeacher(XdTeacher teacher);

    /**
     * 删除教师信息
     * 
     * @param teacherId 教师信息主键
     * @return 结果
     */
    public int deleteXdTeacherByTeacherId(Long teacherId);

    /**
     * 批量删除教师信息
     * 
     * @param teacherIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdTeacherByTeacherIds(Long[] teacherIds);
}
