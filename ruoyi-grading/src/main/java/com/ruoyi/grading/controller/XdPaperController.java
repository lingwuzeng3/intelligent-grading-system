package com.ruoyi.grading.controller;

import java.util.List;
import java.util.Map;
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
import com.ruoyi.grading.doc.PaperFileImportService;
import com.ruoyi.grading.domain.XdPaper;
import com.ruoyi.grading.service.IXdPaperService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 试卷模板Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/paper")
public class XdPaperController extends BaseController
{
    @Autowired
    private IXdPaperService paperService;

    @Autowired
    private PaperFileImportService paperFileImportService;

    /**
     * 导入试卷文件（PDF/Word）：新建试卷、写入题目与答案，并生成原卷预览图
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:add')")
    @Log(title = "试卷模板", businessType = BusinessType.INSERT)
    @PostMapping("/importFile")
    public AjaxResult importFile(@RequestParam("file") MultipartFile file,
                                 @RequestParam(value = "examCourseId", required = false) Long examCourseId,
                                 @RequestParam(value = "paperId", required = false) Long paperId,
                                 @RequestParam(value = "paperName", required = false) String paperName,
                                 @RequestParam(value = "schoolName", required = false) String schoolName)
    {
        try
        {
            return success(paperFileImportService.importPaper(file, examCourseId, paperId, paperName, schoolName));
        }
        catch (Exception e)
        {
            // 详细原因只写后台日志，前台统一提示
            logger.error("试卷文件导入失败", e);
            return error("导入错误，请联系管理员");
        }
    }

    /**
     * 原卷预览图列表（PDF按原页渲染，Word先转为PDF；旧试卷首次打开时补生成）
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/previewPages/{paperId}")
    public AjaxResult previewPages(@PathVariable("paperId") Long paperId)
    {
        return success(paperFileImportService.previewPages(paperId));
    }

    /**
     * 查询试卷模板列表
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdPaper paper)
    {
        startPage();
        List<XdPaper> list = paperService.selectXdPaperList(paper);
        return getDataTable(list);
    }

    /**
     * 导出试卷模板列表
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:export')")
    @Log(title = "试卷模板", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdPaper paper)
    {
        List<XdPaper> list = paperService.selectXdPaperList(paper);
        ExcelUtil<XdPaper> util = new ExcelUtil<XdPaper>(XdPaper.class);
        util.exportExcel(response, list, "试卷模板数据");
    }

    /**
     * 题库统计（智能组卷弹窗）
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/bankStats")
    public AjaxResult bankStats(@RequestParam(value = "paperId", required = false) Long paperId,
                                @RequestParam(value = "category", required = false) String category,
                                @RequestParam(value = "tag", required = false) String tag)
    {
        return success(paperService.getBankStats(paperId, category, tag));
    }

    /**
     * 可选考试安排（含本科目的考试科目ID），用于卷头设置
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/examOptions/{paperId}")
    public AjaxResult examOptions(@PathVariable("paperId") Long paperId)
    {
        return success(paperService.getExamOptions(paperId));
    }

    /**
     * 智能组卷
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "智能组卷", businessType = BusinessType.UPDATE)
    @PostMapping("/autoCompose/{paperId}")
    public AjaxResult autoCompose(@PathVariable("paperId") Long paperId, @RequestBody Map<String, Object> params)
    {
        return success(paperService.autoCompose(paperId, params));
    }

    /**
     * 预览试卷
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/preview/{paperId}")
    public AjaxResult preview(@PathVariable("paperId") Long paperId)
    {
        return success(paperService.previewPaper(paperId));
    }

    /**
     * 组卷题库列表（组卷工作台左侧选题面板）
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/bankList")
    public TableDataInfo bankList(@RequestParam(value = "paperId", required = false) Long paperId,
                                  com.ruoyi.grading.domain.XdQuestion question)
    {
        startPage();
        List<com.ruoyi.grading.domain.XdQuestion> list = paperService.selectBankQuestionList(paperId, question);
        return getDataTable(list);
    }

    /**
     * 查询组卷结构（卷头、大题、题目、选项）
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/structure/{paperId}")
    public AjaxResult structure(@PathVariable("paperId") Long paperId)
    {
        return success(paperService.getPaperStructure(paperId));
    }

    /**
     * 查询试卷自定义排版（HTML 映射 JSON）
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/customLayout/{paperId}")
    public AjaxResult customLayout(@PathVariable("paperId") Long paperId)
    {
        String json = paperService.selectCustomLayout(paperId);
        return success(json == null || json.trim().isEmpty() ? "{}" : json);
    }

    /**
     * 保存试卷自定义排版（预览页全局编辑后的 HTML）
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "试卷排版", businessType = BusinessType.UPDATE)
    @PutMapping("/customLayout/{paperId}")
    public AjaxResult saveCustomLayout(@PathVariable("paperId") Long paperId,
            @RequestBody Map<String, Object> body)
    {
        String json = com.alibaba.fastjson2.JSON.toJSONString(body);
        paperService.saveCustomLayout(paperId, json);
        return success();
    }

    /**
     * 从题库手动添加题目到试卷
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "组卷选题", businessType = BusinessType.UPDATE)
    @PostMapping("/bankQuestions/{paperId}")
    public AjaxResult addBankQuestions(@PathVariable("paperId") Long paperId, @RequestBody Map<String, Object> body)
    {
        return success(paperService.addBankQuestions(paperId, body));
    }

    /**
     * 保存组卷结构（卷头、大题、题目顺序）
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "保存组卷", businessType = BusinessType.UPDATE)
    @PutMapping("/structure/{paperId}")
    public AjaxResult saveStructure(@PathVariable("paperId") Long paperId, @RequestBody Map<String, Object> body)
    {
        return success(paperService.savePaperStructure(paperId, body));
    }

    /**
     * 从试卷移除单题
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "组卷移除题目", businessType = BusinessType.UPDATE)
    @DeleteMapping("/question/{paperId}/{questionId}")
    public AjaxResult removeQuestion(@PathVariable("paperId") Long paperId, @PathVariable("questionId") Long questionId)
    {
        return toAjax(paperService.removePaperQuestion(paperId, questionId));
    }

    /**
     * 修改试卷中单题分值
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "组卷修改分值", businessType = BusinessType.UPDATE)
    @PutMapping("/score/{paperId}/{questionId}")
    public AjaxResult updateScore(@PathVariable("paperId") Long paperId, @PathVariable("questionId") Long questionId,
                                  @RequestBody Map<String, Object> body)
    {
        Object scoreObj = body.get("score");
        java.math.BigDecimal score = scoreObj == null ? null : new java.math.BigDecimal(String.valueOf(scoreObj));
        return toAjax(paperService.updatePaperQuestionScore(paperId, questionId, score));
    }

    /**
     * 清空试卷全部题目与大题
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "清空组卷题目", businessType = BusinessType.UPDATE)
    @DeleteMapping("/questions/{paperId}")
    public AjaxResult clearQuestions(@PathVariable("paperId") Long paperId)
    {
        return toAjax(paperService.clearPaperQuestions(paperId));
    }

    /**
     * 查询试卷绑定的年级
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping("/grades/{paperId}")
    public AjaxResult grades(@PathVariable("paperId") Long paperId)
    {
        return success(paperService.selectBoundGradeIds(paperId));
    }

    /**
     * 保存试卷绑定的年级
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "试卷绑定年级", businessType = BusinessType.UPDATE)
    @PostMapping("/bindGrades/{paperId}")
    public AjaxResult bindGrades(@PathVariable("paperId") Long paperId, @RequestBody Map<String, Object> body)
    {
        Object idsObj = body.get("gradeIds");
        Long[] gradeIds = null;
        if (idsObj instanceof List)
        {
            List<?> list = (List<?>) idsObj;
            gradeIds = list.stream()
                    .filter(v -> v != null && !String.valueOf(v).trim().isEmpty())
                    .map(v -> Long.valueOf(String.valueOf(v).trim()))
                    .toArray(Long[]::new);
        }
        paperService.bindGrades(paperId, gradeIds);
        // 全量覆盖语义：取消全部绑定属于合法操作，返回 0 行时也应视为成功
        return success();
    }

    /**
     * 获取试卷模板详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:query')")
    @GetMapping(value = "/{paperId}")
    public AjaxResult getInfo(@PathVariable("paperId") Long paperId)
    {
        return success(paperService.selectXdPaperByPaperId(paperId));
    }

    /**
     * 一键组卷聚合流程：一次提交考试、科目、考试科目、试卷，返回试卷ID
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:add')")
    @Log(title = "一键组卷", businessType = BusinessType.INSERT)
    @PostMapping("/composeFlow")
    public AjaxResult composeFlow(@RequestBody com.ruoyi.grading.domain.PaperComposeFlow flow)
    {
        return success(paperService.composeFlow(flow));
    }

    /**
     * 新增试卷模板
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:add')")
    @Log(title = "试卷模板", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdPaper paper)
    {
        return toAjax(paperService.insertXdPaper(paper));
    }

    /**
     * 修改试卷模板
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:edit')")
    @Log(title = "试卷模板", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdPaper paper)
    {
        return toAjax(paperService.updateXdPaper(paper));
    }

    /**
     * 删除试卷模板
     */
    @PreAuthorize("@ss.hasPermi('grading:paper:remove')")
    @Log(title = "试卷模板", businessType = BusinessType.DELETE)
	@DeleteMapping("/{paperIds}")
    public AjaxResult remove(@PathVariable Long[] paperIds)
    {
        return toAjax(paperService.deleteXdPaperByPaperIds(paperIds));
    }
}
