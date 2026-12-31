package com.ruoyi.grading.omr;

import java.util.ArrayList;
import java.util.List;

import com.ruoyi.grading.domain.XdOmrTemplate;

/**
 * 答题卡模板的「一页」规格。
 *
 * 一个模板可以同时装正面和反面：模板的 imageUrl 按逗号顺序存各页空白样图，
 * 定位点/题块/区域各自带 page 字段区分属于哪一页。
 * 旧数据（单张样图、标注不带 page）会被视为「所有页共用同一套坐标」，行为不变。
 *
 * @author swz
 * @date 2026-10-30
 */
public class OmrPage
{
    /** 所属模板 */
    private final XdOmrTemplate template;

    /** 模板内的页号（1 基） */
    private final int pageNo;

    /** 该页的空白样图（可能为空，为空时按原图尺寸换算） */
    private final String imageUrl;

    public OmrPage(XdOmrTemplate template, int pageNo, String imageUrl)
    {
        this.template = template;
        this.pageNo = pageNo;
        this.imageUrl = imageUrl;
    }

    public XdOmrTemplate getTemplate()
    {
        return template;
    }

    public int getPageNo()
    {
        return pageNo;
    }

    public String getImageUrl()
    {
        return imageUrl;
    }

    public Long getTemplateId()
    {
        return template == null ? null : template.getTemplateId();
    }

    /**
     * 把模板（可能多条，也可能一条含多页样图）摊平成按页排列的规格列表。
     *
     * - 一个模板配了多张样图 → 每张样图算一页（新版：正反面在同一个模板里）
     * - 每个模板只有一张样图 → 一个模板算一页（旧版：一页一个模板）
     *
     * @param templates 同一份试卷下的模板，需已按 templateId 升序
     */
    public static List<OmrPage> split(List<XdOmrTemplate> templates)
    {
        List<OmrPage> pages = new ArrayList<>();
        if (templates == null)
        {
            return pages;
        }
        for (XdOmrTemplate t : templates)
        {
            List<String> urls = splitUrls(t.getImageUrl());
            if (urls.size() <= 1)
            {
                pages.add(new OmrPage(t, 1, urls.isEmpty() ? null : urls.get(0)));
                continue;
            }
            for (int i = 0; i < urls.size(); i++)
            {
                pages.add(new OmrPage(t, i + 1, urls.get(i)));
            }
        }
        return pages;
    }

    /**
     * 取第 index 页（0 基）的规格。
     *
     * 扫描照片比模板页多时沿用最后一页（旧版一页一模板的行为即如此）；
     * 模板为空返回 null，由调用方决定兜底。
     */
    public static OmrPage pick(List<OmrPage> pages, int index)
    {
        if (pages == null || pages.isEmpty())
        {
            return null;
        }
        int i = Math.max(0, Math.min(index, pages.size() - 1));
        return pages.get(i);
    }

    /** 拆分多页样图地址（兼容中英文逗号与分号） */
    public static List<String> splitUrls(String urls)
    {
        List<String> list = new ArrayList<>();
        if (urls == null || urls.trim().isEmpty())
        {
            return list;
        }
        for (String s : urls.split("[,，;；]"))
        {
            String t = s.trim();
            if (!t.isEmpty())
            {
                list.add(t);
            }
        }
        return list;
    }
}
