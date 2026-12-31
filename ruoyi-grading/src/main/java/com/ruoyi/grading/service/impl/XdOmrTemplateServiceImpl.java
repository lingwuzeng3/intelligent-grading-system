package com.ruoyi.grading.service.impl;

import java.util.List;
import com.ruoyi.common.utils.DateUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdOmrTemplateMapper;
import com.ruoyi.grading.domain.XdOmrTemplate;
import com.ruoyi.grading.service.IXdOmrTemplateService;

/**
 * 答题卡模板Service业务层处理
 * 
 * @author swz
 * @date 2026-10-27
 */
@Service
public class XdOmrTemplateServiceImpl implements IXdOmrTemplateService 
{
    @Autowired
    private XdOmrTemplateMapper omrTemplateMapper;

    /**
     * 查询答题卡模板
     * 
     * @param templateId 答题卡模板主键
     * @return 答题卡模板
     */
    @Override
    public XdOmrTemplate selectXdOmrTemplateByTemplateId(Long templateId)
    {
        return omrTemplateMapper.selectXdOmrTemplateByTemplateId(templateId);
    }

    /**
     * 查询答题卡模板列表
     * 
     * @param omrTemplate 答题卡模板
     * @return 答题卡模板
     */
    @Override
    public List<XdOmrTemplate> selectXdOmrTemplateList(XdOmrTemplate omrTemplate)
    {
        return omrTemplateMapper.selectXdOmrTemplateList(omrTemplate);
    }

    /**
     * 新增答题卡模板
     * 
     * @param omrTemplate 答题卡模板
     * @return 结果
     */
    @Override
    public int insertXdOmrTemplate(XdOmrTemplate omrTemplate)
    {
        omrTemplate.setCreateTime(DateUtils.getNowDate());
        return omrTemplateMapper.insertXdOmrTemplate(omrTemplate);
    }

    /**
     * 修改答题卡模板
     * 
     * @param omrTemplate 答题卡模板
     * @return 结果
     */
    @Override
    public int updateXdOmrTemplate(XdOmrTemplate omrTemplate)
    {
        omrTemplate.setUpdateTime(DateUtils.getNowDate());
        return omrTemplateMapper.updateXdOmrTemplate(omrTemplate);
    }

    /**
     * 批量删除答题卡模板
     * 
     * @param templateIds 需要删除的答题卡模板主键
     * @return 结果
     */
    @Override
    public int deleteXdOmrTemplateByTemplateIds(Long[] templateIds)
    {
        return omrTemplateMapper.deleteXdOmrTemplateByTemplateIds(templateIds);
    }

    /**
     * 删除答题卡模板信息
     * 
     * @param templateId 答题卡模板主键
     * @return 结果
     */
    @Override
    public int deleteXdOmrTemplateByTemplateId(Long templateId)
    {
        return omrTemplateMapper.deleteXdOmrTemplateByTemplateId(templateId);
    }
}
