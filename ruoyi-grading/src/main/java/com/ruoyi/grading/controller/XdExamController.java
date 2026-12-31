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
import com.ruoyi.grading.domain.XdExam;
import com.ruoyi.grading.service.IXdExamService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 考试信息Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/exam")
public class XdExamController extends BaseController
{
    @Autowired
    private IXdExamService examService;

    /**
     * 查询考试信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:exam:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdExam exam)
    {
        startPage();
        List<XdExam> list = examService.selectXdExamList(exam);
        return getDataTable(list);
    }

    /**
     * 导出考试信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:exam:export')")
    @Log(title = "考试信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdExam exam)
    {
        List<XdExam> list = examService.selectXdExamList(exam);
        ExcelUtil<XdExam> util = new ExcelUtil<XdExam>(XdExam.class);
        util.exportExcel(response, list, "考试信息数据");
    }

    /**
     * 获取考试信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:exam:query')")
    @GetMapping(value = "/{examId}")
    public AjaxResult getInfo(@PathVariable("examId") Long examId)
    {
        return success(examService.selectXdExamByExamId(examId));
    }

    /**
     * 新增考试信息
     */
    @PreAuthorize("@ss.hasPermi('grading:exam:add')")
    @Log(title = "考试信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdExam exam)
    {
        return toAjax(examService.insertXdExam(exam));
    }

    /**
     * 修改考试信息
     */
    @PreAuthorize("@ss.hasPermi('grading:exam:edit')")
    @Log(title = "考试信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdExam exam)
    {
        return toAjax(examService.updateXdExam(exam));
    }

    /**
     * 删除考试信息
     */
    @PreAuthorize("@ss.hasPermi('grading:exam:remove')")
    @Log(title = "考试信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{examIds}")
    public AjaxResult remove(@PathVariable Long[] examIds)
    {
        return toAjax(examService.deleteXdExamByExamIds(examIds));
    }
}
