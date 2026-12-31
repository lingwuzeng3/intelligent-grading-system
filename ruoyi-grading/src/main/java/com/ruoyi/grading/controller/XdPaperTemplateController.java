package com.ruoyi.grading.controller;

import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.grading.domain.XdPaperTemplate;
import com.ruoyi.grading.service.IXdPaperTemplateService;

/**
 * 试卷结构模板Controller
 *
 * 维护「学段 + 科目」的固定卷面结构，组卷时按模板预填大题与题量。
 *
 * @author swz
 * @date 2026-10-28
 */
@RestController
@RequestMapping("/grading/paperTemplate")
public class XdPaperTemplateController extends BaseController
{
    @Autowired
    private IXdPaperTemplateService templateService;

    /**
     * 查询模板列表
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdPaperTemplate query)
    {
        startPage();
        List<XdPaperTemplate> list = templateService.selectXdPaperTemplateList(query);
        return getDataTable(list);
    }

    /**
     * 查询模板详情（含大题明细）
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/{templateId}")
    public AjaxResult getInfo(@PathVariable("templateId") Long templateId)
    {
        return success(templateService.selectXdPaperTemplateById(templateId));
    }

    /**
     * 按「学段 + 科目」查询模板（组卷弹窗使用）
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/bySubject")
    public AjaxResult bySubject(@RequestParam("stage") String stage, @RequestParam("courseName") String courseName)
    {
        return success(templateService.selectTemplateBySubject(stage, courseName));
    }

    /**
     * 新增模板
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:add')")
    @Log(title = "试卷结构模板", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdPaperTemplate template)
    {
        return toAjax(templateService.insertXdPaperTemplate(template));
    }

    /**
     * 修改模板
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "试卷结构模板", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdPaperTemplate template)
    {
        return toAjax(templateService.updateXdPaperTemplate(template));
    }

    /**
     * 删除模板
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:remove')")
    @Log(title = "试卷结构模板", businessType = BusinessType.DELETE)
    @DeleteMapping("/{templateIds}")
    public AjaxResult remove(@PathVariable Long[] templateIds)
    {
        return toAjax(templateService.deleteXdPaperTemplateByIds(templateIds));
    }
}
