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
import com.ruoyi.grading.domain.XdStudentExam;
import com.ruoyi.grading.service.IXdStudentExamService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 学生参考记录Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/studentExam")
public class XdStudentExamController extends BaseController
{
    @Autowired
    private IXdStudentExamService studentExamService;

    /**
     * 查询学生参考记录列表
     */
    @PreAuthorize("@ss.hasPermi('grading:studentExam:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdStudentExam studentExam)
    {
        startPage();
        List<XdStudentExam> list = studentExamService.selectXdStudentExamList(studentExam);
        return getDataTable(list);
    }

    /**
     * 导出学生参考记录列表
     */
    @PreAuthorize("@ss.hasPermi('grading:studentExam:export')")
    @Log(title = "学生参考记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdStudentExam studentExam)
    {
        List<XdStudentExam> list = studentExamService.selectXdStudentExamList(studentExam);
        ExcelUtil<XdStudentExam> util = new ExcelUtil<XdStudentExam>(XdStudentExam.class);
        util.exportExcel(response, list, "学生参考记录数据");
    }

    /**
     * 获取学生参考记录详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:studentExam:query')")
    @GetMapping(value = "/{stuExamId}")
    public AjaxResult getInfo(@PathVariable("stuExamId") Long stuExamId)
    {
        return success(studentExamService.selectXdStudentExamByStuExamId(stuExamId));
    }

    /**
     * 新增学生参考记录
     */
    @PreAuthorize("@ss.hasPermi('grading:studentExam:add')")
    @Log(title = "学生参考记录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdStudentExam studentExam)
    {
        return toAjax(studentExamService.insertXdStudentExam(studentExam));
    }

    /**
     * 修改学生参考记录
     */
    @PreAuthorize("@ss.hasPermi('grading:studentExam:edit')")
    @Log(title = "学生参考记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdStudentExam studentExam)
    {
        return toAjax(studentExamService.updateXdStudentExam(studentExam));
    }

    /**
     * 删除学生参考记录
     */
    @PreAuthorize("@ss.hasPermi('grading:studentExam:remove')")
    @Log(title = "学生参考记录", businessType = BusinessType.DELETE)
	@DeleteMapping("/{stuExamIds}")
    public AjaxResult remove(@PathVariable Long[] stuExamIds)
    {
        return toAjax(studentExamService.deleteXdStudentExamByStuExamIds(stuExamIds));
    }
}
