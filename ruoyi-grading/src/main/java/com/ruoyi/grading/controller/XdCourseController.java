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
import com.ruoyi.grading.domain.XdCourse;
import com.ruoyi.grading.service.IXdCourseService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 科目信息Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/course")
public class XdCourseController extends BaseController
{
    @Autowired
    private IXdCourseService courseService;

    /**
     * 查询科目信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:course:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdCourse course)
    {
        startPage();
        List<XdCourse> list = courseService.selectXdCourseList(course);
        return getDataTable(list);
    }

    /**
     * 导出科目信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:course:export')")
    @Log(title = "科目信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdCourse course)
    {
        List<XdCourse> list = courseService.selectXdCourseList(course);
        ExcelUtil<XdCourse> util = new ExcelUtil<XdCourse>(XdCourse.class);
        util.exportExcel(response, list, "科目信息数据");
    }

    /**
     * 获取科目信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:course:query')")
    @GetMapping(value = "/{courseId}")
    public AjaxResult getInfo(@PathVariable("courseId") Long courseId)
    {
        return success(courseService.selectXdCourseByCourseId(courseId));
    }

    /**
     * 新增科目信息
     */
    @PreAuthorize("@ss.hasPermi('grading:course:add')")
    @Log(title = "科目信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdCourse course)
    {
        return toAjax(courseService.insertXdCourse(course));
    }

    /**
     * 修改科目信息
     */
    @PreAuthorize("@ss.hasPermi('grading:course:edit')")
    @Log(title = "科目信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdCourse course)
    {
        return toAjax(courseService.updateXdCourse(course));
    }

    /**
     * 删除科目信息
     */
    @PreAuthorize("@ss.hasPermi('grading:course:remove')")
    @Log(title = "科目信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{courseIds}")
    public AjaxResult remove(@PathVariable Long[] courseIds)
    {
        return toAjax(courseService.deleteXdCourseByCourseIds(courseIds));
    }
}
