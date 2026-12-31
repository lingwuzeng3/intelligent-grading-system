package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.grading.domain.XdQuestion;

/**
 * 题目信息Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdQuestionMapper 
{
    /**
     * 查询题目信息
     * 
     * @param questionId 题目信息主键
     * @return 题目信息
     */
    public XdQuestion selectXdQuestionByQuestionId(Long questionId);

    /**
     * 按题目ID列表批量查询题目信息
     *
     * @param questionIds 题目ID列表
     * @return 题目信息集合
     */
    public List<XdQuestion> selectXdQuestionByQuestionIds(@Param("questionIds") List<Long> questionIds);

    /**
     * 查询题目信息列表
     * 
     * @param question 题目信息
     * @return 题目信息集合
     */
    public List<XdQuestion> selectXdQuestionList(XdQuestion question);

    /**
     * 查询题库题目列表（paper_id = 0 的题目为题库）
     * 
     * @param question 筛选条件（questionType/difficulty/category/tag）
     * @return 题目集合
     */
    public List<XdQuestion> selectQuestionBankList(XdQuestion question);

    /**
     * 按大题统计题库可用「小题」数：复合题（一篇材料带多个小题）按子题数计入
     *
     * @param category 科目（可为空）
     * @param stage 学段（可为空）
     * @return 每行含 tag、units
     */
    public List<Map<String, Object>> selectBankSectionUnits(@Param("category") String category, @Param("stage") String stage);

    /**
     * 统计题库中相同题干（同科目、同学段）的题目数量，用于导入去重
     *
     * @param category 科目
     * @param stage 学段
     * @param content 题干
     * @return 已存在的题目数量
     */
    public int countBankQuestionByContent(@Param("category") String category, @Param("stage") String stage,
            @Param("content") String content);

    /** 题库中已有题干（导入时一次性载入，避免逐题查库） */
    public List<String> selectBankContents(@Param("category") String category, @Param("stage") String stage);

    /** 批量新增题目，导入试卷时使用以减少数据库往返 */
    public int insertXdQuestionBatch(List<XdQuestion> questions);

    /** 试卷内已复制的题库题ID（组卷去重用，避免逐题查询） */
    public List<Long> selectSourceIdsByPaperId(Long paperId);

    /** 批量查询多个父题下的子题（组卷批量复制用） */
    public List<XdQuestion> selectChildrenByParentIds(@Param("paperId") Long paperId,
            @Param("parentIds") List<Long> parentIds);

    /** 题库各顶层题的小题数，一次查出（远程库下逐题统计太慢） */
    public List<Map<String, Object>> selectChildCounts(@Param("category") String category,
            @Param("stage") String stage);

    /** 批量更新题目的所属大题、排序号与题号 */
    public int updateQuestionLayoutBatch(List<XdQuestion> questions);

    /** 批量更新题目分值（组卷保存时用） */
    public int updateQuestionScoreBatch(@Param("list") List<XdQuestion> questions,
            @Param("updateBy") String updateBy, @Param("updateTime") java.util.Date updateTime);

    /**
     * 新增题目信息
     * 
     * @param question 题目信息
     * @return 结果
     */
    public int insertXdQuestion(XdQuestion question);

    /**
     * 修改题目信息
     * 
     * @param question 题目信息
     * @return 结果
     */
    public int updateXdQuestion(XdQuestion question);

    /**
     * 删除题目信息
     * 
     * @param questionId 题目信息主键
     * @return 结果
     */
    public int deleteXdQuestionByQuestionId(Long questionId);

    /**
     * 批量删除题目信息
     * 
     * @param questionIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdQuestionByQuestionIds(Long[] questionIds);

    /**
     * 查询某份试卷中指定父题的子女题目
     *
     * @param paperId 试卷ID
     * @param parentId 父题ID
     * @return 题目集合
     */
    public List<XdQuestion> selectChildrenByParentId(@Param("paperId") Long paperId, @Param("parentId") Long parentId);

    /**
     * 按题库来源题目查询试卷中的副本（用于组卷去重）
     *
     * @param paperId 试卷ID
     * @param sourceQuestionId 题库题目ID
     * @return 题目
     */
    public XdQuestion selectByPaperIdAndSourceId(@Param("paperId") Long paperId, @Param("sourceQuestionId") Long sourceQuestionId);

    /**
     * 更新题目所属大题、顺序与题号
     *
     * @param questionId 题目ID
     * @param sectionId 大题ID
     * @param orderNum 顺序
     * @param questionNo 题号
     * @return 结果
     */
    public int updateQuestionLayout(@Param("questionId") Long questionId, @Param("sectionId") Long sectionId,
                                    @Param("orderNum") Integer orderNum, @Param("questionNo") String questionNo);

    /**
     * 清空某份试卷所有题目的大题归属
     *
     * @param paperId 试卷ID
     * @return 结果
     */
    public int clearSectionByPaperId(Long paperId);

    /**
     * 逻辑删除某份试卷的全部题目
     *
     * @param paperId 试卷ID
     * @return 结果
     */
    public int deleteXdQuestionByPaperId(Long paperId);
}
