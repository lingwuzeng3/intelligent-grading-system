package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdGrade;

/**
 * 年级信息Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdGradeMapper 
{
    /**
     * 查询年级信息
     * 
     * @param gradeId 年级信息主键
     * @return 年级信息
     */
    public XdGrade selectXdGradeByGradeId(Long gradeId);

    /**
     * 查询年级信息列表
     * 
     * @param grade 年级信息
     * @return 年级信息集合
     */
    public List<XdGrade> selectXdGradeList(XdGrade grade);

    /**
     * 新增年级信息
     * 
     * @param grade 年级信息
     * @return 结果
     */
    public int insertXdGrade(XdGrade grade);

    /**
     * 修改年级信息
     * 
     * @param grade 年级信息
     * @return 结果
     */
    public int updateXdGrade(XdGrade grade);

    /**
     * 删除年级信息
     * 
     * @param gradeId 年级信息主键
     * @return 结果
     */
    public int deleteXdGradeByGradeId(Long gradeId);

    /**
     * 批量删除年级信息
     * 
     * @param gradeIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdGradeByGradeIds(Long[] gradeIds);
}
