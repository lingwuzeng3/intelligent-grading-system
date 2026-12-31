package com.ruoyi.grading.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.PaperComposeFlow;
import com.ruoyi.grading.domain.XdPaper;
import com.ruoyi.grading.domain.XdQuestion;

/**
 * 试卷模板Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdPaperService 
{
    /**
     * 查询试卷模板
     * 
     * @param paperId 试卷模板主键
     * @return 试卷模板
     */
    public XdPaper selectXdPaperByPaperId(Long paperId);

    /**
     * 查询试卷模板列表
     * 
     * @param paper 试卷模板
     * @return 试卷模板集合
     */
    public List<XdPaper> selectXdPaperList(XdPaper paper);

    /**
     * 题库统计（限定试卷所属科目，按分类/标签筛选，返回分类、标签及各题型、各难度可用数量）
     * 
     * @param paperId 试卷ID（用于限定科目）
     * @param category 试题分类（可空）
     * @param tag 试题标签（可空）
     * @return 统计结果
     */
    public Map<String, Object> getBankStats(Long paperId, String category, String tag);

    /**
     * 智能组卷：按题型数量与难度分布从题库抽题复制到试卷
     * 
     * @param paperId 试卷ID
     * @param params {category, tag, typeCounts:{题型:数量}, diffCounts:{难度:数量}}
     * @return 组卷结果
     */
    public Map<String, Object> autoCompose(Long paperId, Map<String, Object> params);

    /**
     * 预览试卷：查询试卷信息与题目列表
     * 
     * @param paperId 试卷ID
     * @return 试卷与题目
     */
    public Map<String, Object> previewPaper(Long paperId);

    /**
     * 查询组卷题库题目（paper_id = 0），按试卷所属科目限定
     *
     * @param paperId 试卷ID（用于限定科目，可空）
     * @param question 筛选条件
     * @return 题目集合
     */
    public List<XdQuestion> selectBankQuestionList(Long paperId, XdQuestion question);

    /**
     * 查询组卷结构（卷头、大题、题目、选项）
     *
     * @param paperId 试卷ID
     * @return 组卷结构
     */
    public Map<String, Object> getPaperStructure(Long paperId);

    /**
     * 从题库手动添加题目到试卷（支持批量、去重、子题复制）
     *
     * @param paperId 试卷ID
     * @param body {questionIds:[], sectionId: 可空}
     * @return 添加结果
     */
    public Map<String, Object> addBankQuestions(Long paperId, Map<String, Object> body);

    /**
     * 保存组卷结构（卷头、大题、题目顺序）
     *
     * @param paperId 试卷ID
     * @param body {paper:{}, sections:[], questions:[]}
     * @return 保存结果
     */
    public Map<String, Object> savePaperStructure(Long paperId, Map<String, Object> body);

    /** 查询试卷自定义排版（HTML 映射，JSON 字符串） */
    public String selectCustomLayout(Long paperId);

    /** 保存试卷自定义排版 */
    public int saveCustomLayout(Long paperId, String layoutJson);

    /**
     * 从试卷移除单题
     *
     * @param paperId 试卷ID
     * @param questionId 题目ID
     * @return 结果
     */
    public int removePaperQuestion(Long paperId, Long questionId);

    /**
     * 修改试卷中单题分值
     *
     * @param paperId 试卷ID
     * @param questionId 题目ID
     * @param score 分值
     * @return 结果
     */
    public int updatePaperQuestionScore(Long paperId, Long questionId, BigDecimal score);

    /**
     * 清空试卷全部题目与大题
     *
     * @param paperId 试卷ID
     * @return 结果
     */
    public int clearPaperQuestions(Long paperId);

    /**
     * 查询可选考试安排（仅保留包含该试卷科目的考试，每项带对应考试科目ID）
     *
     * @param paperId 试卷ID
     * @return 考试安排选项
     */
    public List<Map<String, Object>> getExamOptions(Long paperId);

    /**
     * 查询试卷绑定的年级ID
     * 
     * @param paperId 试卷ID
     * @return 年级ID集合
     */
    public List<Long> selectBoundGradeIds(Long paperId);

    /**
     * 保存试卷绑定的年级（全量覆盖）
     * 
     * @param paperId 试卷ID
     * @param gradeIds 年级ID集合
     * @return 结果
     */
    public int bindGrades(Long paperId, Long[] gradeIds);

    /**
     * 一键组卷聚合流程：一次提交考试、科目、考试科目、试卷，
     * 缺失的科目/考试科目自动补建，返回试卷ID。
     * 
     * @param flow 聚合入参
     * @return {paperId, examId, courseId, examCourseId}
     */
    public Map<String, Object> composeFlow(PaperComposeFlow flow);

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
     * 批量删除试卷模板
     * 
     * @param paperIds 需要删除的试卷模板主键集合
     * @return 结果
     */
    public int deleteXdPaperByPaperIds(Long[] paperIds);

    /**
     * 删除试卷模板信息
     * 
     * @param paperId 试卷模板主键
     * @return 结果
     */
    public int deleteXdPaperByPaperId(Long paperId);
}
