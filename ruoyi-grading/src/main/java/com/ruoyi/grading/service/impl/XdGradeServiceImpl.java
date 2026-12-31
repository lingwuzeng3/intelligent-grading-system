package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdGradeMapper;
import com.ruoyi.grading.domain.XdGrade;
import com.ruoyi.grading.service.IXdGradeService;

/**
 * 年级信息Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdGradeServiceImpl implements IXdGradeService 
{
    @Autowired
    private XdGradeMapper gradeMapper;

    /**
     * 查询年级信息
     * 
     * @param gradeId 年级信息主键
     * @return 年级信息
     */
    @Override
    public XdGrade selectXdGradeByGradeId(Long gradeId)
    {
        return gradeMapper.selectXdGradeByGradeId(gradeId);
    }

    /**
     * 查询年级信息列表
     * 
     * @param grade 年级信息
     * @return 年级信息
     */
    @Override
    public List<XdGrade> selectXdGradeList(XdGrade grade)
    {
        return gradeMapper.selectXdGradeList(grade);
    }

    /**
     * 新增年级信息
     * 
     * @param grade 年级信息
     * @return 结果
     */
    @Override
    public int insertXdGrade(XdGrade grade)
    {
        grade.setCreateTime(DateUtils.getNowDate());
        return gradeMapper.insertXdGrade(grade);
    }

    /**
     * 修改年级信息
     * 
     * @param grade 年级信息
     * @return 结果
     */
    @Override
    public int updateXdGrade(XdGrade grade)
    {
        grade.setUpdateTime(DateUtils.getNowDate());
        return gradeMapper.updateXdGrade(grade);
    }

    /**
     * 批量删除年级信息
     * 
     * @param gradeIds 需要删除的年级信息主键
     * @return 结果
     */
    @Override
    public int deleteXdGradeByGradeIds(Long[] gradeIds)
    {
        return gradeMapper.deleteXdGradeByGradeIds(gradeIds);
    }

    /**
     * 删除年级信息信息
     * 
     * @param gradeId 年级信息主键
     * @return 结果
     */
    @Override
    public int deleteXdGradeByGradeId(Long gradeId)
    {
        return gradeMapper.deleteXdGradeByGradeId(gradeId);
    }
}
