package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdExamClassMapper;
import com.ruoyi.grading.domain.XdExamClass;
import com.ruoyi.grading.service.IXdExamClassService;

/**
 * 参考班级Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdExamClassServiceImpl implements IXdExamClassService 
{
    @Autowired
    private XdExamClassMapper examClassMapper;

    /**
     * 查询参考班级
     * 
     * @param examClassId 参考班级主键
     * @return 参考班级
     */
    @Override
    public XdExamClass selectXdExamClassByExamClassId(Long examClassId)
    {
        return examClassMapper.selectXdExamClassByExamClassId(examClassId);
    }

    /**
     * 查询参考班级列表
     * 
     * @param examClass 参考班级
     * @return 参考班级
     */
    @Override
    public List<XdExamClass> selectXdExamClassList(XdExamClass examClass)
    {
        return examClassMapper.selectXdExamClassList(examClass);
    }

    /**
     * 新增参考班级
     * 
     * @param examClass 参考班级
     * @return 结果
     */
    @Override
    public int insertXdExamClass(XdExamClass examClass)
    {
        examClass.setCreateTime(DateUtils.getNowDate());
        return examClassMapper.insertXdExamClass(examClass);
    }

    /**
     * 修改参考班级
     * 
     * @param examClass 参考班级
     * @return 结果
     */
    @Override
    public int updateXdExamClass(XdExamClass examClass)
    {
        examClass.setUpdateTime(DateUtils.getNowDate());
        return examClassMapper.updateXdExamClass(examClass);
    }

    /**
     * 批量删除参考班级
     * 
     * @param examClassIds 需要删除的参考班级主键
     * @return 结果
     */
    @Override
    public int deleteXdExamClassByExamClassIds(Long[] examClassIds)
    {
        return examClassMapper.deleteXdExamClassByExamClassIds(examClassIds);
    }

    /**
     * 删除参考班级信息
     * 
     * @param examClassId 参考班级主键
     * @return 结果
     */
    @Override
    public int deleteXdExamClassByExamClassId(Long examClassId)
    {
        return examClassMapper.deleteXdExamClassByExamClassId(examClassId);
    }
}
