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
import com.ruoyi.grading.domain.XdClassCourse;
import com.ruoyi.grading.service.IXdClassCourseService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 授课关系Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/classCourse")
public class XdClassCourseController extends BaseController
{
    @Autowired
    private IXdClassCourseService classCourseService;

    /**
     * 查询授课关系列表
     */
    @PreAuthorize("@ss.hasPermi('grading:classCourse:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdClassCourse classCourse)
    {
        startPage();
        List<XdClassCourse> list = classCourseService.selectXdClassCourseList(classCourse);
        return getDataTable(list);
    }

    /**
     * 导出授课关系列表
     */
    @PreAuthorize("@ss.hasPermi('grading:classCourse:export')")
    @Log(title = "授课关系", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdClassCourse classCourse)
    {
        List<XdClassCourse> list = classCourseService.selectXdClassCourseList(classCourse);
        ExcelUtil<XdClassCourse> util = new ExcelUtil<XdClassCourse>(XdClassCourse.class);
        util.exportExcel(response, list, "授课关系数据");
    }

    /**
     * 获取授课关系详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:classCourse:query')")
    @GetMapping(value = "/{id}")
    public AjaxResult getInfo(@PathVariable("id") Long id)
    {
        return success(classCourseService.selectXdClassCourseById(id));
    }

    /**
     * 新增授课关系
     */
    @PreAuthorize("@ss.hasPermi('grading:classCourse:add')")
    @Log(title = "授课关系", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdClassCourse classCourse)
    {
        return toAjax(classCourseService.insertXdClassCourse(classCourse));
    }

    /**
     * 修改授课关系
     */
    @PreAuthorize("@ss.hasPermi('grading:classCourse:edit')")
    @Log(title = "授课关系", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdClassCourse classCourse)
    {
        return toAjax(classCourseService.updateXdClassCourse(classCourse));
    }

    /**
     * 删除授课关系
     */
    @PreAuthorize("@ss.hasPermi('grading:classCourse:remove')")
    @Log(title = "授课关系", businessType = BusinessType.DELETE)
	@DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids)
    {
        return toAjax(classCourseService.deleteXdClassCourseByIds(ids));
    }
}
