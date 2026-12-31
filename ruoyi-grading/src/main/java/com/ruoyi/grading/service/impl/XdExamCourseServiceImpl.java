package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdExamCourseMapper;
import com.ruoyi.grading.domain.XdExamCourse;
import com.ruoyi.grading.service.IXdExamCourseService;

/**
 * 考试科目Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdExamCourseServiceImpl implements IXdExamCourseService 
{
    @Autowired
    private XdExamCourseMapper examCourseMapper;

    /**
     * 查询考试科目
     * 
     * @param examCourseId 考试科目主键
     * @return 考试科目
     */
    @Override
    public XdExamCourse selectXdExamCourseByExamCourseId(Long examCourseId)
    {
        return examCourseMapper.selectXdExamCourseByExamCourseId(examCourseId);
    }

    /**
     * 查询考试科目列表
     * 
     * @param examCourse 考试科目
     * @return 考试科目
     */
    @Override
    public List<XdExamCourse> selectXdExamCourseList(XdExamCourse examCourse)
    {
        return examCourseMapper.selectXdExamCourseList(examCourse);
    }

    /**
     * 新增考试科目
     * 
     * @param examCourse 考试科目
     * @return 结果
     */
    @Override
    public int insertXdExamCourse(XdExamCourse examCourse)
    {
        examCourse.setCreateTime(DateUtils.getNowDate());
        return examCourseMapper.insertXdExamCourse(examCourse);
    }

    /**
     * 修改考试科目
     * 
     * @param examCourse 考试科目
     * @return 结果
     */
    @Override
    public int updateXdExamCourse(XdExamCourse examCourse)
    {
        examCourse.setUpdateTime(DateUtils.getNowDate());
        return examCourseMapper.updateXdExamCourse(examCourse);
    }

    /**
     * 批量删除考试科目
     * 
     * @param examCourseIds 需要删除的考试科目主键
     * @return 结果
     */
    @Override
    public int deleteXdExamCourseByExamCourseIds(Long[] examCourseIds)
    {
        return examCourseMapper.deleteXdExamCourseByExamCourseIds(examCourseIds);
    }

    /**
     * 删除考试科目信息
     * 
     * @param examCourseId 考试科目主键
     * @return 结果
     */
    @Override
    public int deleteXdExamCourseByExamCourseId(Long examCourseId)
    {
        return examCourseMapper.deleteXdExamCourseByExamCourseId(examCourseId);
    }
}
