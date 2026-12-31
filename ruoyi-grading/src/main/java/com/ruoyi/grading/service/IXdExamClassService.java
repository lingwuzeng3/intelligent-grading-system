package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdExamClass;

/**
 * 参考班级Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdExamClassService 
{
    /**
     * 查询参考班级
     * 
     * @param examClassId 参考班级主键
     * @return 参考班级
     */
    public XdExamClass selectXdExamClassByExamClassId(Long examClassId);

    /**
     * 查询参考班级列表
     * 
     * @param examClass 参考班级
     * @return 参考班级集合
     */
    public List<XdExamClass> selectXdExamClassList(XdExamClass examClass);

    /**
     * 新增参考班级
     * 
     * @param examClass 参考班级
     * @return 结果
     */
    public int insertXdExamClass(XdExamClass examClass);

    /**
     * 修改参考班级
     * 
     * @param examClass 参考班级
     * @return 结果
     */
    public int updateXdExamClass(XdExamClass examClass);

    /**
     * 批量删除参考班级
     * 
     * @param examClassIds 需要删除的参考班级主键集合
     * @return 结果
     */
    public int deleteXdExamClassByExamClassIds(Long[] examClassIds);

    /**
     * 删除参考班级信息
     * 
     * @param examClassId 参考班级主键
     * @return 结果
     */
    public int deleteXdExamClassByExamClassId(Long examClassId);
}
