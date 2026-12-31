package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdQuestionOptionMapper;
import com.ruoyi.grading.domain.XdQuestionOption;
import com.ruoyi.grading.service.IXdQuestionOptionService;

/**
 * 题目选项Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdQuestionOptionServiceImpl implements IXdQuestionOptionService 
{
    @Autowired
    private XdQuestionOptionMapper questionOptionMapper;

    /**
     * 查询题目选项
     * 
     * @param optionId 题目选项主键
     * @return 题目选项
     */
    @Override
    public XdQuestionOption selectXdQuestionOptionByOptionId(Long optionId)
    {
        return questionOptionMapper.selectXdQuestionOptionByOptionId(optionId);
    }

    /**
     * 查询题目选项列表
     * 
     * @param questionOption 题目选项
     * @return 题目选项
     */
    @Override
    public List<XdQuestionOption> selectXdQuestionOptionList(XdQuestionOption questionOption)
    {
        return questionOptionMapper.selectXdQuestionOptionList(questionOption);
    }

    /**
     * 新增题目选项
     * 
     * @param questionOption 题目选项
     * @return 结果
     */
    @Override
    public int insertXdQuestionOption(XdQuestionOption questionOption)
    {
        questionOption.setCreateTime(DateUtils.getNowDate());
        return questionOptionMapper.insertXdQuestionOption(questionOption);
    }

    /**
     * 修改题目选项
     * 
     * @param questionOption 题目选项
     * @return 结果
     */
    @Override
    public int updateXdQuestionOption(XdQuestionOption questionOption)
    {
        questionOption.setUpdateTime(DateUtils.getNowDate());
        return questionOptionMapper.updateXdQuestionOption(questionOption);
    }

    /**
     * 批量删除题目选项
     * 
     * @param optionIds 需要删除的题目选项主键
     * @return 结果
     */
    @Override
    public int deleteXdQuestionOptionByOptionIds(Long[] optionIds)
    {
        return questionOptionMapper.deleteXdQuestionOptionByOptionIds(optionIds);
    }

    /**
     * 删除题目选项信息
     * 
     * @param optionId 题目选项主键
     * @return 结果
     */
    @Override
    public int deleteXdQuestionOptionByOptionId(Long optionId)
    {
        return questionOptionMapper.deleteXdQuestionOptionByOptionId(optionId);
    }
}
