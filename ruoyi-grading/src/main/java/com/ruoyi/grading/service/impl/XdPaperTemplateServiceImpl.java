package com.ruoyi.grading.service.impl;

import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.grading.domain.XdPaperTemplate;
import com.ruoyi.grading.domain.XdPaperTemplateItem;
import com.ruoyi.grading.mapper.XdPaperTemplateMapper;
import com.ruoyi.grading.service.IXdPaperTemplateService;

/**
 * 试卷结构模板Service业务层处理
 *
 * @author swz
 * @date 2026-10-28
 */
@Service
public class XdPaperTemplateServiceImpl implements IXdPaperTemplateService
{
    @Autowired
    private XdPaperTemplateMapper templateMapper;

    @Override
    public List<XdPaperTemplate> selectXdPaperTemplateList(XdPaperTemplate query)
    {
        XdPaperTemplate cond = query == null ? new XdPaperTemplate() : query;
        return templateMapper.selectXdPaperTemplateList(cond);
    }

    @Override
    public XdPaperTemplate selectXdPaperTemplateById(Long templateId)
    {
        XdPaperTemplate template = templateMapper.selectXdPaperTemplateById(templateId);
        if (template != null && !"2".equals(template.getDelFlag()))
        {
            template.setItems(templateMapper.selectItemsByTemplateId(templateId));
        }
        return template;
    }

    @Override
    public XdPaperTemplate selectTemplateBySubject(String stage, String courseName)
    {
        if (StringUtils.isEmpty(stage) || StringUtils.isEmpty(courseName))
        {
            return null;
        }
        XdPaperTemplate template = templateMapper.selectTemplateBySubject(stage.trim(), courseName.trim());
        if (template != null)
        {
            template.setItems(templateMapper.selectItemsByTemplateId(template.getTemplateId()));
        }
        return template;
    }

    @Override
    public List<XdPaperTemplateItem> selectItemsByTemplateId(Long templateId)
    {
        return templateMapper.selectItemsByTemplateId(templateId);
    }

    @Override
    @Transactional
    public int insertXdPaperTemplate(XdPaperTemplate template)
    {
        if (StringUtils.isEmpty(template.getTemplateCode()))
        {
            throw new ServiceException("模板编码不能为空");
        }
        if (StringUtils.isEmpty(template.getStage()) || StringUtils.isEmpty(template.getCourseName()))
        {
            throw new ServiceException("学段与科目不能为空");
        }
        template.setCreateBy(SecurityUtils.getUsername());
        template.setCreateTime(DateUtils.getNowDate());
        if (StringUtils.isEmpty(template.getStatus()))
        {
            template.setStatus("0");
        }
        if (StringUtils.isEmpty(template.getDelFlag()))
        {
            template.setDelFlag("0");
        }
        int rows = templateMapper.insertXdPaperTemplate(template);
        saveItems(template);
        return rows;
    }

    @Override
    @Transactional
    public int updateXdPaperTemplate(XdPaperTemplate template)
    {
        if (template.getTemplateId() == null)
        {
            throw new ServiceException("模板ID不能为空");
        }
        template.setUpdateBy(SecurityUtils.getUsername());
        template.setUpdateTime(DateUtils.getNowDate());
        int rows = templateMapper.updateXdPaperTemplate(template);
        // 传入大题明细时整体覆盖，未传时保留原结构
        if (template.getItems() != null)
        {
            templateMapper.deleteItemsByTemplateId(template.getTemplateId());
            saveItems(template);
        }
        return rows;
    }

    @Override
    @Transactional
    public int deleteXdPaperTemplateByIds(Long[] templateIds)
    {
        int rows = 0;
        for (Long templateId : templateIds)
        {
            if (templateId == null)
            {
                continue;
            }
            rows += templateMapper.deleteXdPaperTemplateById(templateId);
        }
        return rows;
    }

    /**
     * 保存模板大题明细，并回填小题数与总分
     */
    private void saveItems(XdPaperTemplate template)
    {
        List<XdPaperTemplateItem> items = template.getItems();
        if (items == null || items.isEmpty())
        {
            return;
        }
        int order = 0;
        int questionCount = 0;
        BigDecimal scoreSum = BigDecimal.ZERO;
        for (XdPaperTemplateItem item : items)
        {
            if (item == null || StringUtils.isEmpty(item.getSectionName()))
            {
                continue;
            }
            order++;
            item.setTemplateId(template.getTemplateId());
            item.setOrderNum(item.getOrderNum() == null ? order : item.getOrderNum());
            item.setQuestionType(StringUtils.isEmpty(item.getQuestionType()) ? "6" : item.getQuestionType());
            item.setAnswerSpace(item.getAnswerSpace() == null ? 0 : item.getAnswerSpace());
            item.setCreateBy(SecurityUtils.getUsername());
            item.setCreateTime(DateUtils.getNowDate());
            templateMapper.insertItem(item);
            questionCount += item.getQuestionCount() == null ? 0 : item.getQuestionCount();
            scoreSum = scoreSum.add(item.getSectionScore() == null ? BigDecimal.ZERO : item.getSectionScore());
        }
        XdPaperTemplate upd = new XdPaperTemplate();
        upd.setTemplateId(template.getTemplateId());
        upd.setQuestionCount(questionCount);
        if (template.getTotalScore() == null)
        {
            upd.setTotalScore(scoreSum);
        }
        upd.setUpdateTime(DateUtils.getNowDate());
        templateMapper.updateXdPaperTemplate(upd);
    }
}
