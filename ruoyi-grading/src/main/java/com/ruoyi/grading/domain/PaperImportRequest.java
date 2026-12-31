package com.ruoyi.grading.domain;

import java.util.List;

import com.ruoyi.grading.doc.PaperDocumentParser;

/**
 * 试卷文件导入请求：把解析出的题目初稿写入指定试卷。
 *
 * 前端「题目管理 → 导入试卷文件」先调用解析接口拿到题目初稿供教师确认，
 * 确认后再用本对象提交入库，避免解析不准的题目直接落库。
 *
 * @author swz
 * @date 2026-11-03
 */
public class PaperImportRequest
{
    /** 目标试卷 */
    private Long paperId;

    /** 试题分类（可选，写入每道题） */
    private String category;

    /** 学段（可选，写入每道题） */
    private String stage;

    /** 教师确认后的题目列表 */
    private List<PaperDocumentParser.ParsedQuestion> questions;

    public Long getPaperId()
    {
        return paperId;
    }

    public void setPaperId(Long paperId)
    {
        this.paperId = paperId;
    }

    public String getCategory()
    {
        return category;
    }

    public void setCategory(String category)
    {
        this.category = category;
    }

    public String getStage()
    {
        return stage;
    }

    public void setStage(String stage)
    {
        this.stage = stage;
    }

    public List<PaperDocumentParser.ParsedQuestion> getQuestions()
    {
        return questions;
    }

    public void setQuestions(List<PaperDocumentParser.ParsedQuestion> questions)
    {
        this.questions = questions;
    }
}
