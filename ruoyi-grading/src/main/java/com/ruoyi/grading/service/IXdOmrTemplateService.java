package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdOmrTemplate;

/**
 * 答题卡模板Service接口
 * 
 * @author swz
 * @date 2026-10-27
 */
public interface IXdOmrTemplateService 
{
    /**
     * 查询答题卡模板
     * 
     * @param templateId 答题卡模板主键
     * @return 答题卡模板
     */
    public XdOmrTemplate selectXdOmrTemplateByTemplateId(Long templateId);

    /**
     * 查询答题卡模板列表
     * 
     * @param omrTemplate 答题卡模板
     * @return 答题卡模板集合
     */
    public List<XdOmrTemplate> selectXdOmrTemplateList(XdOmrTemplate omrTemplate);

    /**
     * 新增答题卡模板
     * 
     * @param omrTemplate 答题卡模板
     * @return 结果
     */
    public int insertXdOmrTemplate(XdOmrTemplate omrTemplate);

    /**
     * 修改答题卡模板
     * 
     * @param omrTemplate 答题卡模板
     * @return 结果
     */
    public int updateXdOmrTemplate(XdOmrTemplate omrTemplate);

    /**
     * 批量删除答题卡模板
     * 
     * @param templateIds 需要删除的答题卡模板主键集合
     * @return 结果
     */
    public int deleteXdOmrTemplateByTemplateIds(Long[] templateIds);

    /**
     * 删除答题卡模板信息
     * 
     * @param templateId 答题卡模板主键
     * @return 结果
     */
    public int deleteXdOmrTemplateByTemplateId(Long templateId);
}
