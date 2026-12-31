package com.ruoyi.grading.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.XdTeacher;

/**
 * 教师信息Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdTeacherService 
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
     * 查询教师信息列表（导出用，含学校名称）
     * 
     * @param teacher 教师信息
     * @return 教师信息集合
     */
    public List<XdTeacher> selectXdTeacherExportList(XdTeacher teacher);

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
     * 批量删除教师信息
     * 
     * @param teacherIds 需要删除的教师信息主键集合
     * @return 结果
     */
    public int deleteXdTeacherByTeacherIds(Long[] teacherIds);

    /**
     * 删除教师信息信息
     * 
     * @param teacherId 教师信息主键
     * @return 结果
     */
    public int deleteXdTeacherByTeacherId(Long teacherId);

    /**
     * 导入教师数据
     * 
     * @param teacherList 教师数据列表
     * @param updateSupport 是否更新已存在（按教师工号判断）的数据
     * @param operName 操作人
     * @return 导入结果提示
     */
    public String importTeacher(List<XdTeacher> teacherList, boolean updateSupport, String operName);

    /**
     * 批量开通教师登录账号（账号为教师工号，初始密码为工号后六位）
     * 
     * @param teacherIds 教师信息主键集合
     * @param operName 操作人
     * @return 开通结果（成功、跳过、失败数量及明细）
     */
    public Map<String, Object> openTeacherAccounts(Long[] teacherIds, String operName);
}
