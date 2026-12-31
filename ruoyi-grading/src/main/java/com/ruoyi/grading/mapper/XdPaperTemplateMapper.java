package com.ruoyi.grading.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.grading.domain.XdPaperTemplate;
import com.ruoyi.grading.domain.XdPaperTemplateItem;

/**
 * 试卷结构模板Mapper接口
 *
 * @author swz
 * @date 2026-10-28
 */
public interface XdPaperTemplateMapper
{
    /**
     * 查询模板列表
     *
     * @param query 查询条件
     * @return 模板集合
     */
    public List<XdPaperTemplate> selectXdPaperTemplateList(XdPaperTemplate query);

    /**
     * 按主键查询模板
     *
     * @param templateId 模板ID
     * @return 模板
     */
    public XdPaperTemplate selectXdPaperTemplateById(Long templateId);

    /**
     * 按「学段 + 科目」查询启用的模板，优先返回已核对真题的模板
     *
     * @param stage 学段
     * @param courseName 科目
     * @return 模板
     */
    public XdPaperTemplate selectTemplateBySubject(@Param("stage") String stage, @Param("courseName") String courseName);

    /**
     * 查询模板下的大题
     *
     * @param templateId 模板ID
     * @return 大题集合
     */
    public List<XdPaperTemplateItem> selectItemsByTemplateId(Long templateId);

    /**
     * 新增模板
     *
     * @param template 模板
     * @return 结果
     */
    public int insertXdPaperTemplate(XdPaperTemplate template);

    /**
     * 修改模板
     *
     * @param template 模板
     * @return 结果
     */
    public int updateXdPaperTemplate(XdPaperTemplate template);

    /**
     * 删除模板
     *
     * @param templateId 模板ID
     * @return 结果
     */
    public int deleteXdPaperTemplateById(Long templateId);

    /**
     * 删除模板下所有大题
     *
     * @param templateId 模板ID
     * @return 结果
     */
    public int deleteItemsByTemplateId(Long templateId);

    /**
     * 新增模板大题
     *
     * @param item 大题
     * @return 结果
     */
    public int insertItem(XdPaperTemplateItem item);
}
