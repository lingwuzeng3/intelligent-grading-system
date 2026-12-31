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
import com.ruoyi.grading.domain.XdExamClass;
import com.ruoyi.grading.service.IXdExamClassService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 参考班级Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/examClass")
public class XdExamClassController extends BaseController
{
    @Autowired
    private IXdExamClassService examClassService;

    /**
     * 查询参考班级列表
     */
    @PreAuthorize("@ss.hasPermi('grading:examClass:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdExamClass examClass)
    {
        startPage();
        List<XdExamClass> list = examClassService.selectXdExamClassList(examClass);
        return getDataTable(list);
    }

    /**
     * 导出参考班级列表
     */
    @PreAuthorize("@ss.hasPermi('grading:examClass:export')")
    @Log(title = "参考班级", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdExamClass examClass)
    {
        List<XdExamClass> list = examClassService.selectXdExamClassList(examClass);
        ExcelUtil<XdExamClass> util = new ExcelUtil<XdExamClass>(XdExamClass.class);
        util.exportExcel(response, list, "参考班级数据");
    }

    /**
     * 获取参考班级详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:examClass:query')")
    @GetMapping(value = "/{examClassId}")
    public AjaxResult getInfo(@PathVariable("examClassId") Long examClassId)
    {
        return success(examClassService.selectXdExamClassByExamClassId(examClassId));
    }

    /**
     * 新增参考班级
     */
    @PreAuthorize("@ss.hasPermi('grading:examClass:add')")
    @Log(title = "参考班级", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdExamClass examClass)
    {
        return toAjax(examClassService.insertXdExamClass(examClass));
    }

    /**
     * 修改参考班级
     */
    @PreAuthorize("@ss.hasPermi('grading:examClass:edit')")
    @Log(title = "参考班级", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdExamClass examClass)
    {
        return toAjax(examClassService.updateXdExamClass(examClass));
    }

    /**
     * 删除参考班级
     */
    @PreAuthorize("@ss.hasPermi('grading:examClass:remove')")
    @Log(title = "参考班级", businessType = BusinessType.DELETE)
	@DeleteMapping("/{examClassIds}")
    public AjaxResult remove(@PathVariable Long[] examClassIds)
    {
        return toAjax(examClassService.deleteXdExamClassByExamClassIds(examClassIds));
    }
}
