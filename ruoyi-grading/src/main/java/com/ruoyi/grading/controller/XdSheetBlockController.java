package com.ruoyi.grading.controller;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.grading.domain.XdSheetBlockImage;
import com.ruoyi.grading.service.IXdSheetBlockService;

/**
 * 答题卡题块切割 信息操作处理
 *
 * 主观题扫描后按题块切割成单题图，阅卷教师按题评阅。
 *
 * @author swz
 * @date 2026-10-30
 */
@RestController
@RequestMapping("/grading/sheetBlock")
public class XdSheetBlockController extends BaseController
{
    @Autowired
    private IXdSheetBlockService sheetBlockService;

    /**
     * 查询题块切割图列表
     */
    @GetMapping("/list")
    public TableDataInfo list(XdSheetBlockImage query)
    {
        startPage();
        List<XdSheetBlockImage> list = sheetBlockService.selectBlockImageList(query);
        return getDataTable(list);
    }

    /**
     * 切割单张答题卡的主观题题块
     */
    @Log(title = "题块切割", businessType = BusinessType.UPDATE)
    @PostMapping("/cut/{sheetId}")
    public AjaxResult cut(@PathVariable("sheetId") Long sheetId)
    {
        Map<String, Object> result = sheetBlockService.cutSheet(sheetId);
        return AjaxResult.success("切割完成", result);
    }

    /**
     * 批量切割某考试科目下的全部有效答题卡
     */
    @Log(title = "题块切割", businessType = BusinessType.UPDATE)
    @PostMapping("/cutCourse/{examCourseId}")
    public AjaxResult cutCourse(@PathVariable("examCourseId") Long examCourseId)
    {
        Map<String, Object> result = sheetBlockService.cutExamCourse(examCourseId);
        return AjaxResult.success("批量切割完成", result);
    }

    /**
     * 为答题卡生成匿名密号
     */
    @Log(title = "匿名密号", businessType = BusinessType.UPDATE)
    @PostMapping("/anon/{sheetId}")
    public AjaxResult generateAnon(@PathVariable("sheetId") Long sheetId)
    {
        String anonNo = sheetBlockService.generateAnonNo(sheetId);
        return AjaxResult.success("密号已生成", anonNo);
    }
}
