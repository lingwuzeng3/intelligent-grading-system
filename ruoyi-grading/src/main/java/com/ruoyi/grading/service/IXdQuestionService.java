package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.PaperImportRequest;
import com.ruoyi.grading.domain.ReadingCompose;
import com.ruoyi.grading.domain.XdQuestion;

/**
 * 题目信息Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdQuestionService 
{
    /**
     * 查询题目信息
     * 
     * @param questionId 题目信息主键
     * @return 题目信息
     */
    public XdQuestion selectXdQuestionByQuestionId(Long questionId);

    /**
     * 查询题目信息列表
     * 
     * @param question 题目信息
     * @return 题目信息集合
     */
    public List<XdQuestion> selectXdQuestionList(XdQuestion question);

    /**
     * 录入阅读理解：一次保存文章父题 + 多道小题（含选项），自动建立父子关系
     * 
     * @param dto 阅读理解录入入参
     * @return 保存的小题数量
     */
    public int composeReading(ReadingCompose dto);

    /**
     * 试卷文件导入：把解析并确认后的题目（含选项）批量写入指定试卷
     *
     * @param request 导入入参
     * @return 写入的题目数量
     */
    public int importFromDocument(PaperImportRequest request);

    /**
     * 直接配置题目答案：客观题把答案字母同步到选项的正确标记，其它题型只存参考答案
     *
     * @param questionId 题目ID
     * @param answer     答案（客观题为选项字母，如 A / AC，可带逗号空格）
     * @return 被标记为正确的选项数量
     */
    public int saveAnswer(Long questionId, String answer);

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
     * 批量删除题目信息
     * 
     * @param questionIds 需要删除的题目信息主键集合
     * @return 结果
     */
    public int deleteXdQuestionByQuestionIds(Long[] questionIds);

    /**
     * 删除题目信息信息
     * 
     * @param questionId 题目信息主键
     * @return 结果
     */
    public int deleteXdQuestionByQuestionId(Long questionId);
}
