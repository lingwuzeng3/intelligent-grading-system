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
import com.ruoyi.grading.domain.XdGrade;
import com.ruoyi.grading.service.IXdGradeService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 年级信息Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/grade")
public class XdGradeController extends BaseController
{
    @Autowired
    private IXdGradeService gradeService;

    /**
     * 查询年级信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:grade:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdGrade grade)
    {
        startPage();
        List<XdGrade> list = gradeService.selectXdGradeList(grade);
        return getDataTable(list);
    }

    /**
     * 导出年级信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:grade:export')")
    @Log(title = "年级信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdGrade grade)
    {
        List<XdGrade> list = gradeService.selectXdGradeList(grade);
        ExcelUtil<XdGrade> util = new ExcelUtil<XdGrade>(XdGrade.class);
        util.exportExcel(response, list, "年级信息数据");
    }

    /**
     * 获取年级信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:grade:query')")
    @GetMapping(value = "/{gradeId}")
    public AjaxResult getInfo(@PathVariable("gradeId") Long gradeId)
    {
        return success(gradeService.selectXdGradeByGradeId(gradeId));
    }

    /**
     * 新增年级信息
     */
    @PreAuthorize("@ss.hasPermi('grading:grade:add')")
    @Log(title = "年级信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdGrade grade)
    {
        return toAjax(gradeService.insertXdGrade(grade));
    }

    /**
     * 修改年级信息
     */
    @PreAuthorize("@ss.hasPermi('grading:grade:edit')")
    @Log(title = "年级信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdGrade grade)
    {
        return toAjax(gradeService.updateXdGrade(grade));
    }

    /**
     * 删除年级信息
     */
    @PreAuthorize("@ss.hasPermi('grading:grade:remove')")
    @Log(title = "年级信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{gradeIds}")
    public AjaxResult remove(@PathVariable Long[] gradeIds)
    {
        return toAjax(gradeService.deleteXdGradeByGradeIds(gradeIds));
    }
}
