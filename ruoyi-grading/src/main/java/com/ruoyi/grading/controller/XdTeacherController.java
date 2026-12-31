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
import com.ruoyi.grading.domain.XdTeacher;
import com.ruoyi.grading.service.IXdTeacherService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 教师信息Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/teacher")
public class XdTeacherController extends BaseController
{
    @Autowired
    private IXdTeacherService teacherService;

    /**
     * 查询教师信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:teacher:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdTeacher teacher)
    {
        startPage();
        List<XdTeacher> list = teacherService.selectXdTeacherList(teacher);
        return getDataTable(list);
    }

    /**
     * 导出教师信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:teacher:export')")
    @Log(title = "教师信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdTeacher teacher)
    {
        List<XdTeacher> list = teacherService.selectXdTeacherExportList(teacher);
        ExcelUtil<XdTeacher> util = new ExcelUtil<XdTeacher>(XdTeacher.class);
        util.exportExcel(response, list, "教师信息数据");
    }

    /**
     * 下载教师导入模板
     */
    @PostMapping("/importTemplate")
    public void importTemplate(HttpServletResponse response)
    {
        ExcelUtil<XdTeacher> util = new ExcelUtil<XdTeacher>(XdTeacher.class);
        util.importTemplateExcel(response, "教师信息数据");
    }

    /**
     * 导入教师数据
     */
    @PreAuthorize("@ss.hasPermi('grading:teacher:import')")
    @Log(title = "教师信息", businessType = BusinessType.IMPORT)
    @PostMapping("/importData")
    public AjaxResult importData(MultipartFile file, boolean updateSupport) throws Exception
    {
        try
        {
            ExcelUtil<XdTeacher> util = new ExcelUtil<XdTeacher>(XdTeacher.class);
            List<XdTeacher> teacherList = util.importExcel(file.getInputStream());
            String operName = getUsername();
            String message = teacherService.importTeacher(teacherList, updateSupport, operName);
            return success(message);
        }
        catch (Exception e)
        {
            // 详细原因只写后台日志，前台统一提示
            logger.error("教师信息导入失败", e);
            return error("导入错误，请联系管理员");
        }
    }

    /**
     * 批量开通教师登录账号
     */
    @PreAuthorize("@ss.hasPermi('grading:teacher:edit')")
    @Log(title = "教师信息", businessType = BusinessType.UPDATE)
    @PostMapping("/openAccount")
    public AjaxResult openAccount(@RequestBody Long[] teacherIds)
    {
        return success(teacherService.openTeacherAccounts(teacherIds, getUsername()));
    }

    /**
     * 获取教师信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:teacher:query')")
    @GetMapping(value = "/{teacherId}")
    public AjaxResult getInfo(@PathVariable("teacherId") Long teacherId)
    {
        return success(teacherService.selectXdTeacherByTeacherId(teacherId));
    }

    /**
     * 新增教师信息
     */
    @PreAuthorize("@ss.hasPermi('grading:teacher:add')")
    @Log(title = "教师信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdTeacher teacher)
    {
        return toAjax(teacherService.insertXdTeacher(teacher));
    }

    /**
     * 修改教师信息
     */
    @PreAuthorize("@ss.hasPermi('grading:teacher:edit')")
    @Log(title = "教师信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdTeacher teacher)
    {
        return toAjax(teacherService.updateXdTeacher(teacher));
    }

    /**
     * 删除教师信息
     */
    @PreAuthorize("@ss.hasPermi('grading:teacher:remove')")
    @Log(title = "教师信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{teacherIds}")
    public AjaxResult remove(@PathVariable Long[] teacherIds)
    {
        return toAjax(teacherService.deleteXdTeacherByTeacherIds(teacherIds));
    }
}
