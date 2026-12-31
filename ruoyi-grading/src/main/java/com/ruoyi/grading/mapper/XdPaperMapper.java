package com.ruoyi.grading.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.grading.domain.XdPaper;
import com.ruoyi.grading.domain.XdPaperGrade;

/**
 * 试卷模板Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdPaperMapper 
{
    /**
     * 查询试卷模板
     * 
     * @param paperId 试卷模板主键
     * @return 试卷模板
     */
    public XdPaper selectXdPaperByPaperId(Long paperId);

    /** 查询试卷的自定义排版（按试卷/答案卷、A3/A4 存的 HTML） */
    public String selectCustomLayout(Long paperId);

    /** 保存试卷的自定义排版 */
    public int updateCustomLayout(@Param("paperId") Long paperId, @Param("layoutJson") String layoutJson);

    /**
     * 查询试卷模板列表
     * 
     * @param paper 试卷模板
     * @return 试卷模板集合
     */
    public List<XdPaper> selectXdPaperList(XdPaper paper);

    /**
     * 查询试卷绑定的年级ID
     * 
     * @param paperId 试卷ID
     * @return 年级ID集合
     */
    public List<Long> selectGradeIdsByPaperId(Long paperId);

    /**
     * 查询试卷绑定的年级名称（用于判定学段：初中/高中）
     * 
     * @param paperId 试卷ID
     * @return 年级名称集合
     */
    public List<String> selectGradeNamesByPaperId(Long paperId);

    /**
     * 新增试卷年级绑定
     * 
     * @param paperGrade 绑定关系
     * @return 结果
     */
    public int insertPaperGrade(XdPaperGrade paperGrade);

    /**
     * 删除试卷的年级绑定
     * 
     * @param paperId 试卷ID
     * @return 结果
     */
    public int deletePaperGradeByPaperId(Long paperId);

    /**
     * 新增试卷模板
     * 
     * @param paper 试卷模板
     * @return 结果
     */
    public int insertXdPaper(XdPaper paper);

    /**
     * 修改试卷模板
     * 
     * @param paper 试卷模板
     * @return 结果
     */
    public int updateXdPaper(XdPaper paper);

    /**
     * 删除试卷模板
     * 
     * @param paperId 试卷模板主键
     * @return 结果
     */
    public int deleteXdPaperByPaperId(Long paperId);

    /**
     * 批量删除试卷模板
     * 
     * @param paperIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdPaperByPaperIds(Long[] paperIds);
}
