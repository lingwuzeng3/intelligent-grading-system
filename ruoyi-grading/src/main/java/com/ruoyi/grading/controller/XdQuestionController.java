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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.grading.doc.PaperDocumentImportService;
import com.ruoyi.grading.domain.PaperImportRequest;
import com.ruoyi.grading.domain.XdQuestion;
import com.ruoyi.grading.service.IXdQuestionService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 题目信息Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/question")
public class XdQuestionController extends BaseController
{
    @Autowired
    private IXdQuestionService questionService;

    @Autowired
    private PaperDocumentImportService documentImportService;

    /**
     * 查询题目信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:question:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdQuestion question)
    {
        startPage();
        List<XdQuestion> list = questionService.selectXdQuestionList(question);
        return getDataTable(list);
    }

    /**
     * 导出题目信息列表
     */
    @PreAuthorize("@ss.hasPermi('grading:question:export')")
    @Log(title = "题目信息", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdQuestion question)
    {
        List<XdQuestion> list = questionService.selectXdQuestionList(question);
        ExcelUtil<XdQuestion> util = new ExcelUtil<XdQuestion>(XdQuestion.class);
        util.exportExcel(response, list, "题目信息数据");
    }

    /**
     * 获取题目信息详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:question:query')")
    @GetMapping(value = "/{questionId}")
    public AjaxResult getInfo(@PathVariable("questionId") Long questionId)
    {
        return success(questionService.selectXdQuestionByQuestionId(questionId));
    }

    /**
     * 录入阅读理解：一篇文章 + 多道小题一次保存
     */
    @PreAuthorize("@ss.hasPermi('grading:question:add')")
    @Log(title = "阅读理解录入", businessType = BusinessType.INSERT)
    @PostMapping("/composeReading")
    public AjaxResult composeReading(@RequestBody com.ruoyi.grading.domain.ReadingCompose dto)
    {
        return toAjax(questionService.composeReading(dto));
    }

    /**
     * 解析试卷文件（.docx / .pdf），返回题目初稿供教师确认，不入库。
     * 扫描件 PDF 无文字层时按智能阅卷开关决定是否走 OCR 兜底。
     */
    @PreAuthorize("@ss.hasPermi('grading:question:add')")
    @PostMapping("/parseDocument")
    public AjaxResult parseDocument(@RequestParam("file") MultipartFile file)
    {
        try
        {
            return success(documentImportService.parse(file));
        }
        catch (Exception e)
        {
            // 详细原因只写后台日志，前台统一提示
            logger.error("试卷文件解析失败", e);
            return error("导入错误，请联系管理员");
        }
    }

    /**
     * 导入试卷文件：把确认后的题目初稿批量写入指定试卷
     */
    @PreAuthorize("@ss.hasPermi('grading:question:add')")
    @Log(title = "试卷文件导入", businessType = BusinessType.IMPORT)
    @PostMapping("/importDocument")
    public AjaxResult importDocument(@RequestBody PaperImportRequest request)
    {
        try
        {
            return success(questionService.importFromDocument(request));
        }
        catch (Exception e)
        {
            // 详细原因只写后台日志，前台统一提示
            logger.error("试卷文件导入失败", e);
            return error("导入错误，请联系管理员");
        }
    }

    /**
     * 新增题目信息
     */
    @PreAuthorize("@ss.hasPermi('grading:question:add')")
    @Log(title = "题目信息", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdQuestion question)
    {
        return toAjax(questionService.insertXdQuestion(question));
    }

    /**
     * 修改题目信息
     */
    @PreAuthorize("@ss.hasPermi('grading:question:edit')")
    @Log(title = "题目信息", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdQuestion question)
    {
        return toAjax(questionService.updateXdQuestion(question));
    }

    /**
     * 直接配置题目答案：客观题同步选项的正确标记，扫描判分只认这个
     */
    @PreAuthorize("@ss.hasPermi('grading:question:edit')")
    @Log(title = "题目答案", businessType = BusinessType.UPDATE)
    @PutMapping("/answer")
    public AjaxResult saveAnswer(@RequestBody XdQuestion question)
    {
        int marked = questionService.saveAnswer(question.getQuestionId(), question.getAnswer());
        return AjaxResult.success("答案已保存", marked);
    }

    /**
     * 删除题目信息
     */
    @PreAuthorize("@ss.hasPermi('grading:question:remove')")
    @Log(title = "题目信息", businessType = BusinessType.DELETE)
	@DeleteMapping("/{questionIds}")
    public AjaxResult remove(@PathVariable Long[] questionIds)
    {
        return toAjax(questionService.deleteXdQuestionByQuestionIds(questionIds));
    }
}
