package com.ruoyi.grading.controller;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.grading.domain.XdQuestionOption;
import com.ruoyi.grading.service.IXdQuestionOptionService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 题目选项Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/questionOption")
public class XdQuestionOptionController extends BaseController
{
    @Autowired
    private IXdQuestionOptionService questionOptionService;

    /**
     * 查询题目选项列表
     */
    @PreAuthorize("@ss.hasPermi('grading:questionOption:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdQuestionOption questionOption)
    {
        startPage();
        List<XdQuestionOption> list = questionOptionService.selectXdQuestionOptionList(questionOption);
        return getDataTable(list);
    }

    /**
     * 导出题目选项列表
     */
    @PreAuthorize("@ss.hasPermi('grading:questionOption:export')")
    @Log(title = "题目选项", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdQuestionOption questionOption)
    {
        List<XdQuestionOption> list = questionOptionService.selectXdQuestionOptionList(questionOption);
        ExcelUtil<XdQuestionOption> util = new ExcelUtil<XdQuestionOption>(XdQuestionOption.class);
        util.exportExcel(response, list, "题目选项数据");
    }

    /**
     * 获取题目选项详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:questionOption:query')")
    @GetMapping(value = "/{optionId}")
    public AjaxResult getInfo(@PathVariable("optionId") Long optionId)
    {
        return success(questionOptionService.selectXdQuestionOptionByOptionId(optionId));
    }

    /**
     * 新增题目选项
     */
    @PreAuthorize("@ss.hasPermi('grading:questionOption:add')")
    @Log(title = "题目选项", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdQuestionOption questionOption)
    {
        return toAjax(questionOptionService.insertXdQuestionOption(questionOption));
    }

    /**
     * 修改题目选项
     */
    @PreAuthorize("@ss.hasPermi('grading:questionOption:edit')")
    @Log(title = "题目选项", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdQuestionOption questionOption)
    {
        return toAjax(questionOptionService.updateXdQuestionOption(questionOption));
    }

    /**
     * 删除题目选项
     */
    @PreAuthorize("@ss.hasPermi('grading:questionOption:remove')")
    @Log(title = "题目选项", businessType = BusinessType.DELETE)
	@DeleteMapping("/{optionIds}")
    public AjaxResult remove(@PathVariable Long[] optionIds)
    {
        return toAjax(questionOptionService.deleteXdQuestionOptionByOptionIds(optionIds));
    }
}
