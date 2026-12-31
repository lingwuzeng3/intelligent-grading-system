package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdQuestionOption;

/**
 * 题目选项Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdQuestionOptionService 
{
    /**
     * 查询题目选项
     * 
     * @param optionId 题目选项主键
     * @return 题目选项
     */
    public XdQuestionOption selectXdQuestionOptionByOptionId(Long optionId);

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

    /**
     * 修改题目选项
     * 
     * @param questionOption 题目选项
     * @return 结果
     */
    public int updateXdQuestionOption(XdQuestionOption questionOption);

    /**
     * 批量删除题目选项
     * 
     * @param optionIds 需要删除的题目选项主键集合
     * @return 结果
     */
    public int deleteXdQuestionOptionByOptionIds(Long[] optionIds);

    /**
     * 删除题目选项信息
     * 
     * @param optionId 题目选项主键
     * @return 结果
     */
    public int deleteXdQuestionOptionByOptionId(Long optionId);
}
