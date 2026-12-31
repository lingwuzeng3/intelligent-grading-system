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
import com.ruoyi.grading.domain.XdExamCourse;
import com.ruoyi.grading.service.IXdExamCourseService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 考试科目Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/examCourse")
public class XdExamCourseController extends BaseController
{
    @Autowired
    private IXdExamCourseService examCourseService;

    /**
     * 查询考试科目列表
     */
    @PreAuthorize("@ss.hasPermi('grading:examCourse:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdExamCourse examCourse)
    {
        startPage();
        List<XdExamCourse> list = examCourseService.selectXdExamCourseList(examCourse);
        return getDataTable(list);
    }

    /**
     * 导出考试科目列表
     */
    @PreAuthorize("@ss.hasPermi('grading:examCourse:export')")
    @Log(title = "考试科目", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdExamCourse examCourse)
    {
        List<XdExamCourse> list = examCourseService.selectXdExamCourseList(examCourse);
        ExcelUtil<XdExamCourse> util = new ExcelUtil<XdExamCourse>(XdExamCourse.class);
        util.exportExcel(response, list, "考试科目数据");
    }

    /**
     * 获取考试科目详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:examCourse:query')")
    @GetMapping(value = "/{examCourseId}")
    public AjaxResult getInfo(@PathVariable("examCourseId") Long examCourseId)
    {
        return success(examCourseService.selectXdExamCourseByExamCourseId(examCourseId));
    }

    /**
     * 新增考试科目
     */
    @PreAuthorize("@ss.hasPermi('grading:examCourse:add')")
    @Log(title = "考试科目", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdExamCourse examCourse)
    {
        return toAjax(examCourseService.insertXdExamCourse(examCourse));
    }

    /**
     * 修改考试科目
     */
    @PreAuthorize("@ss.hasPermi('grading:examCourse:edit')")
    @Log(title = "考试科目", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdExamCourse examCourse)
    {
        return toAjax(examCourseService.updateXdExamCourse(examCourse));
    }

    /**
     * 删除考试科目
     */
    @PreAuthorize("@ss.hasPermi('grading:examCourse:remove')")
    @Log(title = "考试科目", businessType = BusinessType.DELETE)
	@DeleteMapping("/{examCourseIds}")
    public AjaxResult remove(@PathVariable Long[] examCourseIds)
    {
        return toAjax(examCourseService.deleteXdExamCourseByExamCourseIds(examCourseIds));
    }
}
