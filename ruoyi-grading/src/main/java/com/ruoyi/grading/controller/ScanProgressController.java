package com.ruoyi.grading.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.grading.mapper.XdScanProgressMapper;
import com.ruoyi.grading.service.GradingScopeService;

/**
 * 扫描进度看板与异常卷队列Controller
 *
 * @author swz
 * @date 2026-11-10
 */
@RestController
@RequestMapping("/grading/scan")
public class ScanProgressController extends BaseController
{
    @Autowired
    private XdScanProgressMapper scanProgressMapper;

    @Autowired
    private GradingScopeService gradingScopeService;

    /**
     * 考试科目维度扫描进度：计划 / 已上传 / 未上传 / 识别失败 / 异常卷
     */
    @PreAuthorize("@ss.hasPermi('grading:scan:list')")
    @GetMapping("/courseProgress")
    public AjaxResult courseProgress()
    {
        List<Map<String, Object>> courses = scanProgressMapper.selectCourseProgress(
                gradingScopeService.examCourseScope(), gradingScopeService.classScope(),
                gradingScopeService.limited() ? getUsername() : null);

        int planTotal = 0;
        int uploadedTotal = 0;
        int failedTotal = 0;
        int abnormalTotal = 0;
        for (Map<String, Object> row : courses)
        {
            int plan = toInt(row.get("planCount"));
            int uploaded = toInt(row.get("uploadedCount"));
            row.put("pendingCount", Math.max(plan - uploaded, 0));
            row.put("progress", ratio(uploaded, plan));
            planTotal += plan;
            uploadedTotal += uploaded;
            failedTotal += toInt(row.get("failedCount"));
            abnormalTotal += toInt(row.get("abnormalCount"));
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("planCount", planTotal);
        summary.put("uploadedCount", uploadedTotal);
        summary.put("pendingCount", Math.max(planTotal - uploadedTotal, 0));
        summary.put("failedCount", failedTotal);
        summary.put("abnormalCount", abnormalTotal);
        summary.put("progress", ratio(uploadedTotal, planTotal));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("courses", courses);
        return success(result);
    }

    /**
     * 某考试科目下按班级统计扫描进度
     */
    @PreAuthorize("@ss.hasPermi('grading:scan:list')")
    @GetMapping("/classProgress")
    public AjaxResult classProgress(@RequestParam Long examCourseId)
    {
        gradingScopeService.assertExamCourse(examCourseId, "考试科目");
        List<Map<String, Object>> classes = scanProgressMapper.selectClassProgress(examCourseId,
                gradingScopeService.classScope());
        for (Map<String, Object> row : classes)
        {
            int plan = toInt(row.get("planCount"));
            int uploaded = toInt(row.get("uploadedCount"));
            row.put("pendingCount", Math.max(plan - uploaded, 0));
            row.put("progress", ratio(uploaded, plan));
        }
        return success(classes);
    }

    /**
     * 某考试科目下按学生下钻：已上传 / 未上传 / 识别失败
     */
    @PreAuthorize("@ss.hasPermi('grading:scan:list')")
    @GetMapping("/studentProgress")
    public AjaxResult studentProgress(@RequestParam Long examCourseId,
            @RequestParam(required = false) Long classId,
            @RequestParam(required = false) String keyword)
    {
        gradingScopeService.assertExamCourse(examCourseId, "考试科目");
        List<Map<String, Object>> students = scanProgressMapper.selectStudentProgress(examCourseId, classId,
                keyword == null ? null : keyword.trim(), gradingScopeService.classScope());
        for (Map<String, Object> row : students)
        {
            int sheetCount = toInt(row.get("sheetCount"));
            int failed = toInt(row.get("failedCount"));
            String examStatus = row.get("examStatus") == null ? null : String.valueOf(row.get("examStatus"));
            String status;
            if (sheetCount == 0)
            {
                status = "2".equals(examStatus) || "3".equals(examStatus) ? "absent" : "pending";
            }
            else if (failed > 0)
            {
                status = "failed";
            }
            else
            {
                status = "uploaded";
            }
            row.put("status", status);
        }
        return success(students);
    }

    /**
     * 异常卷队列：未匹配考号 / 重号 / 识别失败
     */
    @PreAuthorize("@ss.hasPermi('grading:scan:list')")
    @GetMapping("/abnormal")
    public TableDataInfo abnormal(@RequestParam(required = false) Long examCourseId,
            @RequestParam(required = false, defaultValue = "all") String failedType)
    {
        if (examCourseId != null)
        {
            gradingScopeService.assertExamCourse(examCourseId, "考试科目");
        }
        startPage();
        List<Map<String, Object>> rows = scanProgressMapper.selectAbnormalSheets(examCourseId, failedType,
                gradingScopeService.classScope(), gradingScopeService.limited() ? getUsername() : null);
        return getDataTable(rows);
    }

    /** 百分比（保留一位小数） */
    private BigDecimal ratio(int part, int total)
    {
        if (total <= 0)
        {
            return BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(part * 100L).divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP);
    }

    private int toInt(Object value)
    {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }
}
