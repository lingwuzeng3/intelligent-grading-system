package com.ruoyi.grading.mapper;

import java.util.List;
import com.ruoyi.grading.domain.XdPaperSection;

/**
 * 试卷大题分组Mapper接口
 *
 * @author swz
 * @date 2026-10-26
 */
public interface XdPaperSectionMapper
{
    /**
     * 查询某份试卷的大题列表
     *
     * @param paperId 试卷ID
     * @return 大题集合
     */
    public List<XdPaperSection> selectXdPaperSectionByPaperId(Long paperId);

    /**
     * 新增大题
     *
     * @param section 大题
     * @return 结果
     */
    public int insertXdPaperSection(XdPaperSection section);

    /**
     * 修改大题
     *
     * @param section 大题
     * @return 结果
     */
    public int updateXdPaperSection(XdPaperSection section);

    /**
     * 删除大题
     *
     * @param sectionId 大题ID
     * @return 结果
     */
    public int deleteXdPaperSectionById(Long sectionId);

    /**
     * 删除某份试卷下不在指定ID集合中的大题
     *
     * @param paperId 试卷ID
     * @param sectionIds 需要保留的大题ID集合
     * @return 结果
     */
    public int deleteXdPaperSectionByPaperId(java.util.Map<String, Object> params);
}
