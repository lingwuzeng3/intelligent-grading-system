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
import com.ruoyi.grading.domain.XdClass;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdClassService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 班级信息Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/class")
public class XdClassController extends BaseController
{
    @Autowired
    private IXdClassService xdClassService;

    @Autowired
    private GradingScopeService gradingScopeService;

    /**
     * 查询班级信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:class:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdClass xdClass)
    {
        gradingScopeService.applyClassScope(xdClass);
        startPage();
        List<XdClass> list = xdClassService.selectXdClassList(xdClass);
        return getDataTable(list);
    }

    /**
     * 导出班级信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:class:export')")
    @Log(title = "班级信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdClass xdClass)
    {
        gradingScopeService.applyClassScope(xdClass);
        List<XdClass> list = xdClassService.selectXdClassList(xdClass);
        ExcelUtil<XdClass> util = new ExcelUtil<XdClass>(XdClass.class);
        util.exportExcel(response, list, "班级信息数据");
    }

    /**
     * 获取班级信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:class:query')")
    @GetMapping(value = "/{classId}")
    public AjaxResult getInfo(@PathVariable("classId") Long classId)
    {
        gradingScopeService.assertMyClass(classId, "班级信息");
        return success(xdClassService.selectXdClassByClassId(classId));
    }

    /**
     * 新增班级信息
     */
    @PreAuthorize("@ss.hasPermi('grading:class:add')")
    @Log(title = "班级信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdClass xdClass)
    {
        return toAjax(xdClassService.insertXdClass(xdClass));
    }

    /**
     * 修改班级信息
     */
    @PreAuthorize("@ss.hasPermi('grading:class:edit')")
    @Log(title = "班级信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdClass xdClass)
    {
        return toAjax(xdClassService.updateXdClass(xdClass));
    }

    /**
     * 删除班级信息
     */
    @PreAuthorize("@ss.hasPermi('grading:class:remove')")
    @Log(title = "班级信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{classIds}")
    public AjaxResult remove(@PathVariable Long[] classIds)
    {
        return toAjax(xdClassService.deleteXdClassByClassIds(classIds));
    }
}
