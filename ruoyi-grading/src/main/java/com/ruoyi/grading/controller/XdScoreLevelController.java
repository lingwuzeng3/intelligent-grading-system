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
import com.ruoyi.grading.domain.XdScoreLevel;
import com.ruoyi.grading.service.IXdScoreLevelService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 成绩等级配置Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/scoreLevel")
public class XdScoreLevelController extends BaseController
{
    @Autowired
    private IXdScoreLevelService scoreLevelService;

    /**
     * 查询成绩等级配置列表
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreLevel:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdScoreLevel scoreLevel)
    {
        startPage();
        List<XdScoreLevel> list = scoreLevelService.selectXdScoreLevelList(scoreLevel);
        return getDataTable(list);
    }

    /**
     * 导出成绩等级配置列表
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreLevel:export')")
    @Log(title = "成绩等级配置", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdScoreLevel scoreLevel)
    {
        List<XdScoreLevel> list = scoreLevelService.selectXdScoreLevelList(scoreLevel);
        ExcelUtil<XdScoreLevel> util = new ExcelUtil<XdScoreLevel>(XdScoreLevel.class);
        util.exportExcel(response, list, "成绩等级配置数据");
    }

    /**
     * 获取成绩等级配置详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreLevel:query')")
    @GetMapping(value = "/{levelId}")
    public AjaxResult getInfo(@PathVariable("levelId") Long levelId)
    {
        return success(scoreLevelService.selectXdScoreLevelByLevelId(levelId));
    }

    /**
     * 新增成绩等级配置
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreLevel:add')")
    @Log(title = "成绩等级配置", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdScoreLevel scoreLevel)
    {
        return toAjax(scoreLevelService.insertXdScoreLevel(scoreLevel));
    }

    /**
     * 修改成绩等级配置
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreLevel:edit')")
    @Log(title = "成绩等级配置", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdScoreLevel scoreLevel)
    {
        return toAjax(scoreLevelService.updateXdScoreLevel(scoreLevel));
    }

    /**
     * 删除成绩等级配置
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreLevel:remove')")
    @Log(title = "成绩等级配置", businessType = BusinessType.DELETE)
	@DeleteMapping("/{levelIds}")
    public AjaxResult remove(@PathVariable Long[] levelIds)
    {
        return toAjax(scoreLevelService.deleteXdScoreLevelByLevelIds(levelIds));
    }

    /**
     * 成绩等级分布统计（按考试科目/班级筛选）
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreLevel:list')")
    @GetMapping("/distribution")
    public AjaxResult distribution(@RequestParam(value = "examCourseId", required = false) Long examCourseId,
                                   @RequestParam(value = "classId", required = false) Long classId)
    {
        return success(scoreLevelService.distribution(examCourseId, classId));
    }
}
