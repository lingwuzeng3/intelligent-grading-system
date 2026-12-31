package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import com.ruoyi.common.annotation.Excel;

/**
 * 学生作答汇总（一个学生一张答题卡对应一行，展示该科目的全部答案）
 *
 * @author swz
 * @date 2026-11-11
 */
public class XdAnswerSummary
{
    /** 答题卡ID */
    private Long sheetId;

    /** 学生ID */
    private Long studentId;

    /** 学号 */
    @Excel(name = "学号")
    private String studentNo;

    /** 学生姓名 */
    @Excel(name = "姓名")
    private String studentName;

    /** 班级名称 */
    @Excel(name = "班级")
    private String className;

    /** 考试科目ID */
    private Long examCourseId;

    /** 考试名称 */
    @Excel(name = "考试")
    private String examName;

    /** 科目名称 */
    @Excel(name = "科目")
    private String courseName;

    /** 作答内容（题号:答案，按题号排序拼接） */
    @Excel(name = "作答内容", width = 60)
    private String answerSummary;

    /** 题目数 */
    @Excel(name = "题数")
    private Integer answerCount;

    /** 答对题数 */
    @Excel(name = "答对题数")
    private Integer correctCount;

    /** 得分合计 */
    @Excel(name = "得分")
    private BigDecimal totalScore;

    public Long getSheetId()
    {
        return sheetId;
    }

    public void setSheetId(Long sheetId)
    {
        this.sheetId = sheetId;
    }

    public Long getStudentId()
    {
        return studentId;
    }

    public void setStudentId(Long studentId)
    {
        this.studentId = studentId;
    }

    public String getStudentNo()
    {
        return studentNo;
    }

    public void setStudentNo(String studentNo)
    {
        this.studentNo = studentNo;
    }

    public String getStudentName()
    {
        return studentName;
    }

    public void setStudentName(String studentName)
    {
        this.studentName = studentName;
    }

    public String getClassName()
    {
        return className;
    }

    public void setClassName(String className)
    {
        this.className = className;
    }

    public Long getExamCourseId()
    {
        return examCourseId;
    }

    public void setExamCourseId(Long examCourseId)
    {
        this.examCourseId = examCourseId;
    }

    public String getExamName()
    {
        return examName;
    }

    public void setExamName(String examName)
    {
        this.examName = examName;
    }

    public String getCourseName()
    {
        return courseName;
    }

    public void setCourseName(String courseName)
    {
        this.courseName = courseName;
    }

    public String getAnswerSummary()
    {
        return answerSummary;
    }

    public void setAnswerSummary(String answerSummary)
    {
        this.answerSummary = answerSummary;
    }

    public Integer getAnswerCount()
    {
        return answerCount;
    }

    public void setAnswerCount(Integer answerCount)
    {
        this.answerCount = answerCount;
    }

    public Integer getCorrectCount()
    {
        return correctCount;
    }

    public void setCorrectCount(Integer correctCount)
    {
        this.correctCount = correctCount;
    }

    public BigDecimal getTotalScore()
    {
        return totalScore;
    }

    public void setTotalScore(BigDecimal totalScore)
    {
        this.totalScore = totalScore;
    }
}
