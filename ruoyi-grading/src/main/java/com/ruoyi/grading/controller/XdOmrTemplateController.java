package com.ruoyi.grading.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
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
import com.ruoyi.grading.domain.XdOmrTemplate;
import com.ruoyi.grading.omr.OmrBlockCropper;
import com.ruoyi.grading.omr.OmrTemplateAligner;
import com.ruoyi.grading.service.IXdOmrTemplateService;
import com.ruoyi.common.utils.poi.ExcelUtil;
import com.ruoyi.common.core.page.TableDataInfo;

/**
 * 答题卡模板Controller
 * 
 * @author swz
 * @date 2026-10-27
 */
@RestController
@RequestMapping("/grading/omrTemplate")
public class XdOmrTemplateController extends BaseController
{
    @Autowired
    private IXdOmrTemplateService omrTemplateService;

    /**
     * 查询答题卡模板列表
     */
    @PreAuthorize("@ss.hasPermi('grading:omrTemplate:list')")
    @GetMapping("/list")
    public TableDataInfo list(XdOmrTemplate omrTemplate)
    {
        startPage();
        List<XdOmrTemplate> list = omrTemplateService.selectXdOmrTemplateList(omrTemplate);
        return getDataTable(list);
    }

    /**
     * 导出答题卡模板列表
     */
    @PreAuthorize("@ss.hasPermi('grading:omrTemplate:export')")
    @Log(title = "答题卡模板", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(HttpServletResponse response, XdOmrTemplate omrTemplate)
    {
        List<XdOmrTemplate> list = omrTemplateService.selectXdOmrTemplateList(omrTemplate);
        ExcelUtil<XdOmrTemplate> util = new ExcelUtil<XdOmrTemplate>(XdOmrTemplate.class);
        util.exportExcel(response, list, "答题卡模板数据");
    }

    /**
     * 获取答题卡模板详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:omrTemplate:query')")
    @GetMapping(value = "/{templateId}")
    public AjaxResult getInfo(@PathVariable("templateId") Long templateId)
    {
        return success(omrTemplateService.selectXdOmrTemplateByTemplateId(templateId));
    }

    /**
     * 新增答题卡模板
     */
    @PreAuthorize("@ss.hasPermi('grading:omrTemplate:add')")
    @Log(title = "答题卡模板", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@RequestBody XdOmrTemplate omrTemplate)
    {
        return toAjax(omrTemplateService.insertXdOmrTemplate(omrTemplate));
    }

    /**
     * 修改答题卡模板
     */
    @PreAuthorize("@ss.hasPermi('grading:omrTemplate:edit')")
    @Log(title = "答题卡模板", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@RequestBody XdOmrTemplate omrTemplate)
    {
        return toAjax(omrTemplateService.updateXdOmrTemplate(omrTemplate));
    }

    /**
     * 删除答题卡模板
     */
    @PreAuthorize("@ss.hasPermi('grading:omrTemplate:remove')")
    @Log(title = "答题卡模板", businessType = BusinessType.DELETE)
	@DeleteMapping("/{templateIds}")
    public AjaxResult remove(@PathVariable Long[] templateIds)
    {
        return toAjax(omrTemplateService.deleteXdOmrTemplateByTemplateIds(templateIds));
    }

    /**
     * 批量标定辅助：自动量大样图上每个题块的选项区，返回收紧后的坐标。
     *
     * 前端「批量生成」按行列等分出来的格子通常比选项区宽出题号、窄进行距，
     * 这里统一收紧到「第一个选项框 ~ 最后一个选项框」，题号被排除在外，
     * 于是生成的题块一律是「纯选项」，不必再逐个点「含题号 / 纯选项」开关。
     */
    @PreAuthorize("@ss.hasPermi('grading:omrTemplate:edit')")
    @PostMapping("/detectOptions")
    public AjaxResult detectOptions(@RequestBody Map<String, Object> body)
    {
        String imageUrl = body.get("imageUrl") == null ? null : String.valueOf(body.get("imageUrl"));
        if (imageUrl == null || imageUrl.trim().isEmpty())
        {
            return AjaxResult.error("缺少空白样图地址，无法自动识别选项");
        }
        Object raw = body.get("blocks");
        if (!(raw instanceof List))
        {
            return AjaxResult.error("缺少题块列表");
        }
        List<Map<String, Object>> blocks = new ArrayList<>();
        for (Object o : (List<?>) raw)
        {
            if (o instanceof Map)
            {
                @SuppressWarnings("unchecked")
                Map<String, Object> m = (Map<String, Object>) o;
                blocks.add(m);
            }
        }
        if (blocks.isEmpty())
        {
            return AjaxResult.error("题块列表为空");
        }
        OmrBlockCropper.LoadResult load = OmrBlockCropper.loadImageDetail(imageUrl);
        if (load.image == null)
        {
            return AjaxResult.error("样图读取失败（" + load.reason + "），无法自动识别选项");
        }
        List<OmrTemplateAligner.Result> items = OmrTemplateAligner.align(load.image, blocks);
        int aligned = 0;
        for (OmrTemplateAligner.Result item : items)
        {
            if (item.aligned)
            {
                aligned++;
            }
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("items", items);
        data.put("total", items.size());
        data.put("aligned", aligned);
        return AjaxResult.success(data);
    }
}
