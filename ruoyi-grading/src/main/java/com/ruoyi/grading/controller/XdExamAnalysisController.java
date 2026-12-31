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
import com.ruoyi.grading.domain.XdExamAnalysis;
import com.ruoyi.grading.service.IXdExamAnalysisService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 考试分析Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/examAnalysis")
public class XdExamAnalysisController extends BaseController
{
    @Autowired
    private IXdExamAnalysisService examAnalysisService;

    /**
     * 查询考试分析列表
     */
    @PreAuthorize("@ss.hasPermi('grading:examAnalysis:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdExamAnalysis examAnalysis)
    {
        startPage();
        List<XdExamAnalysis> list = examAnalysisService.selectXdExamAnalysisList(examAnalysis);
        return getDataTable(list);
    }

    /**
     * 导出考试分析列表
     */
    @PreAuthorize("@ss.hasPermi('grading:examAnalysis:export')")
    @Log(title = "考试分析", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdExamAnalysis examAnalysis)
    {
        List<XdExamAnalysis> list = examAnalysisService.selectXdExamAnalysisList(examAnalysis);
        ExcelUtil<XdExamAnalysis> util = new ExcelUtil<XdExamAnalysis>(XdExamAnalysis.class);
        util.exportExcel(response, list, "考试分析数据");
    }

    /**
     * 获取考试分析详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:examAnalysis:query')")
    @GetMapping(value = "/{analysisId}")
    public AjaxResult getInfo(@PathVariable("analysisId") Long analysisId)
    {
        return success(examAnalysisService.selectXdExamAnalysisByAnalysisId(analysisId));
    }

    /**
     * 新增考试分析
     */
    @PreAuthorize("@ss.hasPermi('grading:examAnalysis:add')")
    @Log(title = "考试分析", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdExamAnalysis examAnalysis)
    {
        return toAjax(examAnalysisService.insertXdExamAnalysis(examAnalysis));
    }

    /**
     * 修改考试分析
     */
    @PreAuthorize("@ss.hasPermi('grading:examAnalysis:edit')")
    @Log(title = "考试分析", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdExamAnalysis examAnalysis)
    {
        return toAjax(examAnalysisService.updateXdExamAnalysis(examAnalysis));
    }

    /**
     * 删除考试分析
     */
    @PreAuthorize("@ss.hasPermi('grading:examAnalysis:remove')")
    @Log(title = "考试分析", businessType = BusinessType.DELETE)
	@DeleteMapping("/{analysisIds}")
    public AjaxResult remove(@PathVariable Long[] analysisIds)
    {
        return toAjax(examAnalysisService.deleteXdExamAnalysisByAnalysisIds(analysisIds));
    }

    /**
     * 按考试科目从成绩汇总生成各班级成绩分析
     */
    @PreAuthorize("@ss.hasPermi('grading:examAnalysis:edit')")
    @Log(title = "班级成绩分析生成", businessType = BusinessType.UPDATE)
    @PostMapping("/generate/{examCourseId}")
    public AjaxResult generate(@PathVariable("examCourseId") Long examCourseId)
    {
        int count = examAnalysisService.generateByExamCourse(examCourseId);
        return success("已生成 " + count + " 个班级的分析数据");
    }
}
