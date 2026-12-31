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
import com.ruoyi.grading.domain.XdExamScore;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdExamScoreService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 成绩汇总Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/examScore")
public class XdExamScoreController extends BaseController
{
    @Autowired
    private IXdExamScoreService examScoreService;

    @Autowired
    private com.ruoyi.grading.service.impl.XdScoreCalcService scoreCalcService;

    @Autowired
    private GradingScopeService gradingScopeService;

    /**
     * 查询成绩汇总列表
     */
    @PreAuthorize("@ss.hasPermi('grading:examScore:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdExamScore examScore)
    {
        gradingScopeService.applyClassScope(examScore);
        startPage();
        List<XdExamScore> list = examScoreService.selectXdExamScoreList(examScore);
        return getDataTable(list);
    }

    /**
     * 成绩统计分析：分数段分布、班级对比、年级排名分布与前十名
     */
    @PreAuthorize("@ss.hasPermi('grading:examScore:list')")
    @GetMapping("/statistics")
    public AjaxResult statistics(@RequestParam(required = false) Long examCourseId,
                                 @RequestParam(required = false) Long classId)
    {
        XdExamScore cond = new XdExamScore();
        cond.setExamCourseId(examCourseId);
        gradingScopeService.applyClassScope(cond);
        return success(examScoreService.statistics(cond, classId));
    }

    /**
     * 导出成绩汇总列表
     */
    @PreAuthorize("@ss.hasPermi('grading:examScore:export')")
    @Log(title = "成绩汇总", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdExamScore examScore)
    {
        gradingScopeService.applyClassScope(examScore);
        List<XdExamScore> list = examScoreService.selectXdExamScoreList(examScore);
        ExcelUtil<XdExamScore> util = new ExcelUtil<XdExamScore>(XdExamScore.class);
        util.exportExcel(response, list, "成绩汇总数据");
    }

    /**
     * 获取成绩汇总详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:examScore:query')")
    @GetMapping(value = "/{scoreId}")
    public AjaxResult getInfo(@PathVariable("scoreId") Long scoreId)
    {
        gradingScopeService.assertExamScore(scoreId);
        return success(examScoreService.selectXdExamScoreByScoreId(scoreId));
    }

    /**
     * 新增成绩汇总
     */
    @PreAuthorize("@ss.hasPermi('grading:examScore:add')")
    @Log(title = "成绩汇总", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdExamScore examScore)
    {
        gradingScopeService.assertStudent(examScore.getStudentId(), "成绩");
        return toAjax(examScoreService.insertXdExamScore(examScore));
    }

    /**
     * 按考试科目重算全部学生成绩（汇聚识别明细与主观题评分）
     */
    @PreAuthorize("@ss.hasPermi('grading:examScore:edit')")
    @Log(title = "成绩重算", businessType = BusinessType.UPDATE)
    @PostMapping("/recalc/{examCourseId}")
    public AjaxResult recalc(@PathVariable("examCourseId") Long examCourseId)
    {
        gradingScopeService.assertExamCourse(examCourseId, "考试科目成绩");
        int count = scoreCalcService.recalcByExamCourse(examCourseId);
        return success("已重算 " + count + " 名学生的成绩");
    }

    /**
     * 修改成绩汇总
     */
    @PreAuthorize("@ss.hasPermi('grading:examScore:edit')")
    @Log(title = "成绩汇总", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdExamScore examScore)
    {
        gradingScopeService.assertExamScore(examScore.getScoreId());
        return toAjax(examScoreService.updateXdExamScore(examScore));
    }

    /**
     * 删除成绩汇总
     */
    @PreAuthorize("@ss.hasPermi('grading:examScore:remove')")
    @Log(title = "成绩汇总", businessType = BusinessType.DELETE)
	@DeleteMapping("/{scoreIds}")
    public AjaxResult remove(@PathVariable Long[] scoreIds)
    {
        for (Long scoreId : scoreIds)
        {
            gradingScopeService.assertExamScore(scoreId);
        }
        return toAjax(examScoreService.deleteXdExamScoreByScoreIds(scoreIds));
    }
}
