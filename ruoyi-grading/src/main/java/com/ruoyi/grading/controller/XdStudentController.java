package com.ruoyi.grading.controller;

import java.util.List;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.multipart.MultipartFile;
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
import com.ruoyi.grading.domain.XdStudent;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdStudentService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 学生信息Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/student")
public class XdStudentController extends BaseController
{
    @Autowired
    private IXdStudentService studentService;

    @Autowired
    private GradingScopeService gradingScopeService;

    /**
     * 查询学生信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:student:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdStudent student)
    {
        gradingScopeService.applyClassScope(student);
        startPage();
        List<XdStudent> list = studentService.selectXdStudentList(student);
        return getDataTable(list);
    }

    /**
     * 导出学生信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:student:export')")
    @Log(title = "学生信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdStudent student)
    {
        gradingScopeService.applyClassScope(student);
        List<XdStudent> list = studentService.selectXdStudentExportList(student);
        ExcelUtil<XdStudent> util = new ExcelUtil<XdStudent>(XdStudent.class);
        util.exportExcel(response, list, "学生信息数据");
    }

    /**
     * 下载学生导入模板
     */
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        ExcelUtil<XdStudent> util = new ExcelUtil<XdStudent>(XdStudent.class);
        util.importTemplateExcel(response, "学生信息数据");
    }

    /**
     * 导入学生数据
     */
    @PreAuthorize("@ss.hasPermi('grading:student:import')")
    @Log(title = "学生信息", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file, boolean updateSupport) throws Exception
    {
        try
        {
            ExcelUtil<XdStudent> util = new ExcelUtil<XdStudent>(XdStudent.class);
            List<XdStudent> studentList = util.importExcel(file.getInputStream());
            String operName = getUsername();
            String message = studentService.importStudent(studentList, updateSupport, operName);
            return success(message);
        }
        catch (Exception e)
        {
            // 详细原因只写后台日志，前台统一提示
            logger.error("学生信息导入失败", e);
            return error("导入错误，请联系管理员");
        }
    }

    /**
     * 获取学生信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:student:query')")
    @GetMapping(value = "/{studentId}")
    public AjaxResult getInfo(@PathVariable("studentId") Long studentId)
    {
        gradingScopeService.assertStudent(studentId, "学生信息");
        return success(studentService.selectXdStudentByStudentId(studentId));
    }

    /**
     * 新增学生信息
     */
    @PreAuthorize("@ss.hasPermi('grading:student:add')")
    @Log(title = "学生信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdStudent student)
    {
        return toAjax(studentService.insertXdStudent(student));
    }

    /**
     * 修改学生信息
     */
    @PreAuthorize("@ss.hasPermi('grading:student:edit')")
    @Log(title = "学生信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdStudent student)
    {
        return toAjax(studentService.updateXdStudent(student));
    }

    /**
     * 删除学生信息
     */
    @PreAuthorize("@ss.hasPermi('grading:student:remove')")
    @Log(title = "学生信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{studentIds}")
    public AjaxResult remove(@PathVariable Long[] studentIds)
    {
        return toAjax(studentService.deleteXdStudentByStudentIds(studentIds));
    }
}
