package com.ruoyi.grading.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.grading.domain.XdQuestionOption;

/**
 * 题目选项Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdQuestionOptionMapper 
{
    /**
     * 查询题目选项
     * 
     * @param optionId 题目选项主键
     * @return 题目选项
     */
    public XdQuestionOption selectXdQuestionOptionByOptionId(Long optionId);

    /** 批量查询多道题的选项（组卷批量复制用） */
    public List<XdQuestionOption> selectOptionsByQuestionIds(@Param("questionIds") List<Long> questionIds);

    /**
     * 查询题目选项列表
     * 
     * @param questionOption 题目选项
     * @return 题目选项集合
     */
    public List<XdQuestionOption> selectXdQuestionOptionList(XdQuestionOption questionOption);

    /**
     * 新增题目选项
     * 
     * @param questionOption 题目选项
     * @return 结果
     */
    public int insertXdQuestionOption(XdQuestionOption questionOption);

    /** 批量新增题目选项，导入试卷时使用以减少数据库往返 */
    public int insertXdQuestionOptionBatch(List<XdQuestionOption> options);

    /**
     * 修改题目选项
     * 
     * @param questionOption 题目选项
     * @return 结果
     */
    public int updateXdQuestionOption(XdQuestionOption questionOption);

    /**
     * 删除题目选项
     * 
     * @param optionId 题目选项主键
     * @return 结果
     */
    public int deleteXdQuestionOptionByOptionId(Long optionId);

    /**
     * 批量删除题目选项
     * 
     * @param optionIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdQuestionOptionByOptionIds(Long[] optionIds);

    /**
     * 逻辑删除某份试卷下所有题目的选项
     *
     * @param paperId 试卷ID
     * @return 结果
     */
    public int deleteOptionsByPaperId(Long paperId);

    /**
     * 逻辑删除指定题目的所有选项
     *
     * @param questionIds 题目ID集合
     * @return 结果
     */
    public int deleteOptionsByQuestionIds(Long[] questionIds);
}
