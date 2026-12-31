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
import com.ruoyi.grading.domain.XdSubjectiveScore;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdSubjectiveScoreService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 主观题评分Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/subjectiveScore")
public class XdSubjectiveScoreController extends BaseController
{
    @Autowired
    private IXdSubjectiveScoreService subjectiveScoreService;

    @Autowired
    private GradingScopeService gradingScopeService;

    /**
     * 查询主观题评分列表
     */
    @PreAuthorize("@ss.hasPermi('grading:subjectiveScore:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdSubjectiveScore subjectiveScore)
    {
        gradingScopeService.applyClassScope(subjectiveScore);
        startPage();
        List<XdSubjectiveScore> list = subjectiveScoreService.selectXdSubjectiveScoreList(subjectiveScore);
        return getDataTable(list);
    }

    /**
     * 导出主观题评分列表
     */
    @PreAuthorize("@ss.hasPermi('grading:subjectiveScore:export')")
    @Log(title = "主观题评分", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdSubjectiveScore subjectiveScore)
    {
        gradingScopeService.applyClassScope(subjectiveScore);
        List<XdSubjectiveScore> list = subjectiveScoreService.selectXdSubjectiveScoreList(subjectiveScore);
        ExcelUtil<XdSubjectiveScore> util = new ExcelUtil<XdSubjectiveScore>(XdSubjectiveScore.class);
        util.exportExcel(response, list, "主观题评分数据");
    }

    /**
     * 获取主观题评分详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:subjectiveScore:query')")
    @GetMapping(value = "/{subjectiveId}")
    public AjaxResult getInfo(@PathVariable("subjectiveId") Long subjectiveId)
    {
        gradingScopeService.assertSubjective(subjectiveId);
        return success(subjectiveScoreService.selectXdSubjectiveScoreBySubjectiveId(subjectiveId));
    }

    /**
     * 新增主观题评分
     */
    @PreAuthorize("@ss.hasPermi('grading:subjectiveScore:add')")
    @Log(title = "主观题评分", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdSubjectiveScore subjectiveScore)
    {
        gradingScopeService.assertSheet(subjectiveScore.getSheetId());
        return toAjax(subjectiveScoreService.insertXdSubjectiveScore(subjectiveScore));
    }

    /**
     * 修改主观题评分
     */
    @PreAuthorize("@ss.hasPermi('grading:subjectiveScore:edit')")
    @Log(title = "主观题评分", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdSubjectiveScore subjectiveScore)
    {
        gradingScopeService.assertSubjective(subjectiveScore.getSubjectiveId());
        return toAjax(subjectiveScoreService.updateXdSubjectiveScore(subjectiveScore));
    }

    /**
     * 删除主观题评分
     */
    @PreAuthorize("@ss.hasPermi('grading:subjectiveScore:remove')")
    @Log(title = "主观题评分", businessType = BusinessType.DELETE)
	@DeleteMapping("/{subjectiveIds}")
    public AjaxResult remove(@PathVariable Long[] subjectiveIds)
    {
        for (Long subjectiveId : subjectiveIds)
        {
            gradingScopeService.assertSubjective(subjectiveId);
        }
        return toAjax(subjectiveScoreService.deleteXdSubjectiveScoreBySubjectiveIds(subjectiveIds));
    }

    /**
     * 对指定主观题记录重新执行 AI 评阅
     */
    @PreAuthorize("@ss.hasPermi('grading:subjectiveScore:edit')")
    @Log(title = "主观题AI评阅", businessType = BusinessType.UPDATE)
    @PostMapping("/aiScore/{subjectiveId}")
    public AjaxResult aiScore(@PathVariable("subjectiveId") Long subjectiveId)
    {
        gradingScopeService.assertSubjective(subjectiveId);
        return success(subjectiveScoreService.aiScore(subjectiveId));
    }
}
