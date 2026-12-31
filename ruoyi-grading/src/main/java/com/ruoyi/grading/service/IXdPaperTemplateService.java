package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdPaperTemplate;
import com.ruoyi.grading.domain.XdPaperTemplateItem;

/**
 * 试卷结构模板Service接口
 *
 * @author swz
 * @date 2026-10-28
 */
public interface IXdPaperTemplateService
{
    /**
     * 查询模板列表
     *
     * @param query 查询条件
     * @return 模板集合
     */
    public List<XdPaperTemplate> selectXdPaperTemplateList(XdPaperTemplate query);

    /**
     * 按主键查询模板（含大题明细）
     *
     * @param templateId 模板ID
     * @return 模板
     */
    public XdPaperTemplate selectXdPaperTemplateById(Long templateId);

    /**
     * 按「学段 + 科目」查询模板（含大题明细）
     *
     * @param stage 学段
     * @param courseName 科目
     * @return 模板，未配置时返回 null
     */
    public XdPaperTemplate selectTemplateBySubject(String stage, String courseName);

    /**
     * 查询模板大题明细
     *
     * @param templateId 模板ID
     * @return 大题集合
     */
    public List<XdPaperTemplateItem> selectItemsByTemplateId(Long templateId);

    /**
     * 新增模板（含大题明细）
     *
     * @param template 模板
     * @return 结果
     */
    public int insertXdPaperTemplate(XdPaperTemplate template);

    /**
     * 修改模板（含大题明细，整体覆盖）
     *
     * @param template 模板
     * @return 结果
     */
    public int updateXdPaperTemplate(XdPaperTemplate template);

    /**
     * 批量删除模板
     *
     * @param templateIds 模板ID数组
     * @return 结果
     */
    public int deleteXdPaperTemplateByIds(Long[] templateIds);
}
