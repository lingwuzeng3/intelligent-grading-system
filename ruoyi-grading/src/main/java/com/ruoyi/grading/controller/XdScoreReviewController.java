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
import com.ruoyi.grading.domain.XdScoreReview;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdScoreReviewService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 评分复核记录Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/scoreReview")
public class XdScoreReviewController extends BaseController
{
    @Autowired
    private IXdScoreReviewService scoreReviewService;

    @Autowired
    private GradingScopeService gradingScopeService;

    /**
     * 查询评分复核记录列表
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreReview:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdScoreReview scoreReview)
    {
        gradingScopeService.applyClassScope(scoreReview);
        startPage();
        List<XdScoreReview> list = scoreReviewService.selectXdScoreReviewList(scoreReview);
        return getDataTable(list);
    }

    /**
     * 导出评分复核记录列表
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreReview:export')")
    @Log(title = "评分复核记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdScoreReview scoreReview)
    {
        gradingScopeService.applyClassScope(scoreReview);
        List<XdScoreReview> list = scoreReviewService.selectXdScoreReviewList(scoreReview);
        ExcelUtil<XdScoreReview> util = new ExcelUtil<XdScoreReview>(XdScoreReview.class);
        util.exportExcel(response, list, "评分复核记录数据");
    }

    /**
     * 获取评分复核记录详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreReview:query')")
    @GetMapping(value = "/{reviewId}")
    public AjaxResult getInfo(@PathVariable("reviewId") Long reviewId)
    {
        gradingScopeService.assertScoreReview(reviewId);
        return success(scoreReviewService.selectXdScoreReviewByReviewId(reviewId));
    }

    /**
     * 新增评分复核记录
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreReview:add')")
    @Log(title = "评分复核记录", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdScoreReview scoreReview)
    {
        gradingScopeService.assertSubjective(scoreReview.getSubjectiveId());
        return toAjax(scoreReviewService.insertXdScoreReview(scoreReview));
    }

    /**
     * 修改评分复核记录
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreReview:edit')")
    @Log(title = "评分复核记录", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdScoreReview scoreReview)
    {
        gradingScopeService.assertScoreReview(scoreReview.getReviewId());
        return toAjax(scoreReviewService.updateXdScoreReview(scoreReview));
    }

    /**
     * 删除评分复核记录
     */
    @PreAuthorize("@ss.hasPermi('grading:scoreReview:remove')")
    @Log(title = "评分复核记录", businessType = BusinessType.DELETE)
	@DeleteMapping("/{reviewIds}")
    public AjaxResult remove(@PathVariable Long[] reviewIds)
    {
        for (Long reviewId : reviewIds)
        {
            gradingScopeService.assertScoreReview(reviewId);
        }
        return toAjax(scoreReviewService.deleteXdScoreReviewByReviewIds(reviewIds));
    }
}
