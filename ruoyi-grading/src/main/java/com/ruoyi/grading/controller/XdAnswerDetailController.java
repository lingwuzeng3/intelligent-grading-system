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
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.grading.domain.XdAnswerDetail;
import com.ruoyi.grading.domain.XdAnswerRateStat;
import com.ruoyi.grading.domain.XdAnswerSummary;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdAnswerDetailService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 作答明细Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/answerDetail")
public class XdAnswerDetailController extends BaseController
{
    @Autowired
    private IXdAnswerDetailService answerDetailService;

    @Autowired
    private GradingScopeService gradingScopeService;

    /**
     * 查询作答明细列表
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdAnswerDetail answerDetail)
    {
        gradingScopeService.applyClassScope(answerDetail);
        startPage();
        List<XdAnswerDetail> list = answerDetailService.selectXdAnswerDetailList(answerDetail);
        return getDataTable(list);
    }

    /**
     * 正答率报表：按题号统计作答人数、答对人数、正答率与选项分布
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:list')")
    @GetMapping("/rate")
    public AjaxResult rate(@RequestParam(required = false) Long examCourseId,
                           @RequestParam(required = false) Long classId)
    {
        XdAnswerDetail cond = new XdAnswerDetail();
        gradingScopeService.applyClassScope(cond, classId);
        cond.getParams().put("examCourseId", examCourseId);
        return success(answerDetailService.questionRateReport(cond));
    }

    /**
     * 导出正答率报表
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:export')")
    @Log(title = "正答率报表", businessType = BusinessType.EXPORT)
    @PostMapping("/rate/export")
    public void rateExport(HttpServletResponse response,
                           @RequestParam(required = false) Long examCourseId,
                           @RequestParam(required = false) Long classId)
    {
        XdAnswerDetail cond = new XdAnswerDetail();
        gradingScopeService.applyClassScope(cond, classId);
        cond.getParams().put("examCourseId", examCourseId);
        List<XdAnswerRateStat> list = answerDetailService.questionRateList(cond);
        ExcelUtil<XdAnswerRateStat> util = new ExcelUtil<XdAnswerRateStat>(XdAnswerRateStat.class);
        util.exportExcel(response, list, "正答率报表");
    }

    /**
     * 学生作答汇总：一个学生一张答题卡一行，展示该科目的全部答案
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:list')")
    @GetMapping("/summary")
    public TableDataInfo summary(XdAnswerDetail answerDetail)
    {
        gradingScopeService.applyClassScope(answerDetail);
        startPage();
        List<XdAnswerSummary> list = answerDetailService.selectStudentAnswerSummary(answerDetail);
        return getDataTable(list);
    }

    /**
     * 导出学生作答汇总
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:export')")
    @Log(title = "学生作答汇总", businessType = BusinessType.EXPORT)
    @PostMapping("/summary/export")
    public void summaryExport(HttpServletResponse response, XdAnswerDetail answerDetail)
    {
        gradingScopeService.applyClassScope(answerDetail);
        List<XdAnswerSummary> list = answerDetailService.selectStudentAnswerSummary(answerDetail);
        ExcelUtil<XdAnswerSummary> util = new ExcelUtil<XdAnswerSummary>(XdAnswerSummary.class);
        util.exportExcel(response, list, "学生作答汇总");
    }

    /**
     * 导出作答明细列表
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:export')")
    @Log(title = "作答明细", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdAnswerDetail answerDetail)
    {
        gradingScopeService.applyClassScope(answerDetail);
        List<XdAnswerDetail> list = answerDetailService.selectXdAnswerDetailList(answerDetail);
        ExcelUtil<XdAnswerDetail> util = new ExcelUtil<XdAnswerDetail>(XdAnswerDetail.class);
        util.exportExcel(response, list, "作答明细数据");
    }

    /**
     * 获取作答明细详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:query')")
    @GetMapping(value = "/{detailId}")
    public AjaxResult getInfo(@PathVariable("detailId") Long detailId)
    {
        gradingScopeService.assertAnswerDetail(detailId);
        return success(answerDetailService.selectXdAnswerDetailByDetailId(detailId));
    }

    /**
     * 新增作答明细
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:add')")
    @Log(title = "作答明细", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdAnswerDetail answerDetail)
    {
        gradingScopeService.assertSheet(answerDetail.getSheetId());
        return toAjax(answerDetailService.insertXdAnswerDetail(answerDetail));
    }

    /**
     * 修改作答明细
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:edit')")
    @Log(title = "作答明细", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdAnswerDetail answerDetail)
    {
        gradingScopeService.assertAnswerDetail(answerDetail.getDetailId());
        return toAjax(answerDetailService.updateXdAnswerDetail(answerDetail));
    }

    /**
     * 删除作答明细
     */
    @PreAuthorize("@ss.hasPermi('grading:answerDetail:remove')")
    @Log(title = "作答明细", businessType = BusinessType.DELETE)
	@DeleteMapping("/{detailIds}")
    public AjaxResult remove(@PathVariable Long[] detailIds)
    {
        for (Long detailId : detailIds)
        {
            gradingScopeService.assertAnswerDetail(detailId);
        }
        return toAjax(answerDetailService.deleteXdAnswerDetailByDetailIds(detailIds));
    }
}
