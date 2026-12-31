package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdSheetBlockImage;

/**
 * 答题卡题块切割图 数据层
 *
 * @author swz
 * @date 2026-10-30
 */
public interface XdSheetBlockImageMapper
{
    /**
     * 查询题块切割图
     */
    public XdSheetBlockImage selectXdSheetBlockImageByBlockId(Long blockId);

    /**
     * 查询题块切割图列表
     */
    public List<XdSheetBlockImage> selectXdSheetBlockImageList(XdSheetBlockImage xdSheetBlockImage);

    /**
     * 新增题块切割图
     */
    public int insertXdSheetBlockImage(XdSheetBlockImage xdSheetBlockImage);

    /**
     * 修改题块切割图
     */
    public int updateXdSheetBlockImage(XdSheetBlockImage xdSheetBlockImage);

    /**
     * 批量删除题块切割图
     */
    public int deleteXdSheetBlockImageByBlockIds(Long[] blockIds);

    /**
     * 按答题卡删除切割图（重新切割前清理）
     */
    public int deleteXdSheetBlockImageBySheetId(Long sheetId);
}
