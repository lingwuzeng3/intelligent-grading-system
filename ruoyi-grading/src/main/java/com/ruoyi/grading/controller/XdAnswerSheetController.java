package com.ruoyi.grading.controller;

import java.util.ArrayList;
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
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.grading.domain.XdAnswerSheet;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdAnswerSheetService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 答题卡Controller
 * 
 * @author swz
 * @date 2026-10-23
 */
@RestController
@RequestMapping("/grading/answerSheet")
public class XdAnswerSheetController extends BaseController
{
    @Autowired
    private IXdAnswerSheetService answerSheetService;

    @Autowired
    private GradingScopeService gradingScopeService;

    /**
     * 查询答题卡列表
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdAnswerSheet answerSheet)
    {
        gradingScopeService.applyClassScope(answerSheet);
        startPage();
        List<XdAnswerSheet> list = answerSheetService.selectXdAnswerSheetList(answerSheet);
        return getDataTable(list);
    }

    /**
     * 导出答题卡列表
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:export')")
    @Log(title = "答题卡", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdAnswerSheet answerSheet)
    {
        gradingScopeService.applyClassScope(answerSheet);
        List<XdAnswerSheet> list = answerSheetService.selectXdAnswerSheetList(answerSheet);
        ExcelUtil<XdAnswerSheet> util = new ExcelUtil<XdAnswerSheet>(XdAnswerSheet.class);
        util.exportExcel(response, list, "答题卡数据");
    }

    /**
     * 获取答题卡详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:query')")
    @GetMapping(value = "/{sheetId}")
    public AjaxResult getInfo(@PathVariable("sheetId") Long sheetId)
    {
        gradingScopeService.assertSheet(sheetId);
        return success(answerSheetService.selectXdAnswerSheetBySheetId(sheetId));
    }

    /**
     * 新增答题卡
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:add')")
    @Log(title = "答题卡", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdAnswerSheet answerSheet)
    {
        gradingScopeService.assertStudent(answerSheet.getStudentId(), "答题卡");
        int rows = answerSheetService.insertXdAnswerSheet(answerSheet);
        // 返回主键，便于前端上传后立即按考号自动匹配学生
        AjaxResult ajax = rows > 0 ? AjaxResult.success() : AjaxResult.error();
        ajax.put("sheetId", answerSheet.getSheetId());
        return ajax;
    }

    /**
     * 修改答题卡
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:edit')")
    @Log(title = "答题卡", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdAnswerSheet answerSheet)
    {
        gradingScopeService.assertSheet(answerSheet.getSheetId());
        return toAjax(answerSheetService.updateXdAnswerSheet(answerSheet));
    }

    /**
     * 删除答题卡
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:remove')")
    @Log(title = "答题卡", businessType = BusinessType.DELETE)
	@DeleteMapping("/{sheetIds}")
    public AjaxResult remove(@PathVariable Long[] sheetIds)
    {
        for (Long sheetId : sheetIds)
        {
            gradingScopeService.assertSheet(sheetId);
        }
        return toAjax(answerSheetService.deleteXdAnswerSheetBySheetIds(sheetIds));
    }

    /**
     * 批量标记异常卷：0正常 1缺考 2空白 3多涂 4错页 5重复卷 6模糊
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:edit')")
    @Log(title = "答题卡异常标记", businessType = BusinessType.UPDATE)
    @PutMapping("/abnormal")
    public AjaxResult abnormal(@RequestBody Map<String, Object> body)
    {
        List<Long> ids = new ArrayList<>();
        Object idsObj = body.get("sheetIds");
        if (idsObj instanceof List)
        {
            for (Object o : (List<?>) idsObj)
            {
                if (o != null)
                {
                    ids.add(Long.valueOf(String.valueOf(o)));
                }
            }
        }
        String type = body.get("abnormalType") == null ? "0" : String.valueOf(body.get("abnormalType"));
        String remark = body.get("remark") == null ? null : String.valueOf(body.get("remark"));
        for (Long sheetId : ids)
        {
            gradingScopeService.assertSheet(sheetId);
        }
        return toAjax(answerSheetService.updateAbnormal(ids.toArray(new Long[0]), type, remark));
    }
}
