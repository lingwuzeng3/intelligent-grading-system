package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.List;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 阅卷任务对象 xd_review_task
 *
 * 一张答题卡在一个题组上的一轮评阅任务；双评/多评会生成多轮任务，分差超限转仲裁。
 *
 * @author swz
 * @date 2026-10-28
 */
public class XdReviewTask extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 任务ID */
    private Long taskId;

    /** 题组ID */
    private Long groupId;

    /** 考试科目ID */
    private Long examCourseId;

    /** 答题卡ID */
    private Long sheetId;

    /** 学生ID */
    private Long studentId;

    /** 匿名密号（阅卷环节展示用，屏蔽考生身份） */
    private String anonNo;

    /** 学生姓名（展示用，阅卷环节会脱敏为密号，成绩合成阶段才可见） */
    private String studentName;

    /** 阅卷教师ID */
    private Long teacherId;

    /** 阅卷教师名称（展示用） */
    private String teacherName;

    /** 评阅轮次 */
    private Integer reviewRound;

    /** 评分 */
    private BigDecimal score;

    /** 状态（0待评 1已评 2仲裁中 3已结算） */
    private String status;

    /** 状态集合（移动端「已完成」同时包含已评与已结算） */
    private List<String> statusList;

    /** 是否仲裁任务（0否 1是） */
    private String isArbiter;

    /** 分差 */
    private BigDecimal scoreDiff;

    /** 题组起始题号（展示用） */
    private Integer startNo;

    /** 题组结束题号（展示用） */
    private Integer endNo;

    /** 题组包含的题目ID，逗号分隔（展示用） */
    private String questionIds;

    /** 题组满分（展示用） */
    private BigDecimal groupFullScore;

    /** 考试科目名称（展示用） */
    private String examCourseName;

    /** 删除标志 */
    private String delFlag;

    public Long getTaskId()
    {
        return taskId;
    }

    public void setTaskId(Long taskId)
    {
        this.taskId = taskId;
    }

    public Long getGroupId()
    {
        return groupId;
    }

    public void setGroupId(Long groupId)
    {
        this.groupId = groupId;
    }

    public Long getExamCourseId()
    {
        return examCourseId;
    }

    public void setExamCourseId(Long examCourseId)
    {
        this.examCourseId = examCourseId;
    }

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

    public String getStudentName()
    {
        return studentName;
    }

    public void setAnonNo(String anonNo)
    {
        this.anonNo = anonNo;
    }

    public String getAnonNo()
    {
        return anonNo;
    }

    public void setStudentName(String studentName)
    {
        this.studentName = studentName;
    }

    public Long getTeacherId()
    {
        return teacherId;
    }

    public void setTeacherId(Long teacherId)
    {
        this.teacherId = teacherId;
    }

    public String getTeacherName()
    {
        return teacherName;
    }

    public void setTeacherName(String teacherName)
    {
        this.teacherName = teacherName;
    }

    public Integer getReviewRound()
    {
        return reviewRound;
    }

    public void setReviewRound(Integer reviewRound)
    {
        this.reviewRound = reviewRound;
    }

    public BigDecimal getScore()
    {
        return score;
    }

    public void setScore(BigDecimal score)
    {
        this.score = score;
    }

    public String getStatus()
    {
        return status;
    }

    public void setStatus(String status)
    {
        this.status = status;
    }

    public List<String> getStatusList()
    {
        return statusList;
    }

    public void setStatusList(List<String> statusList)
    {
        this.statusList = statusList;
    }

    public String getIsArbiter()
    {
        return isArbiter;
    }

    public void setIsArbiter(String isArbiter)
    {
        this.isArbiter = isArbiter;
    }

    public BigDecimal getScoreDiff()
    {
        return scoreDiff;
    }

    public void setScoreDiff(BigDecimal scoreDiff)
    {
        this.scoreDiff = scoreDiff;
    }

    public Integer getStartNo()
    {
        return startNo;
    }

    public void setStartNo(Integer startNo)
    {
        this.startNo = startNo;
    }

    public Integer getEndNo()
    {
        return endNo;
    }

    public void setEndNo(Integer endNo)
    {
        this.endNo = endNo;
    }

    public String getQuestionIds()
    {
        return questionIds;
    }

    public void setQuestionIds(String questionIds)
    {
        this.questionIds = questionIds;
    }

    public BigDecimal getGroupFullScore()
    {
        return groupFullScore;
    }

    public void setGroupFullScore(BigDecimal groupFullScore)
    {
        this.groupFullScore = groupFullScore;
    }

    public String getExamCourseName()
    {
        return examCourseName;
    }

    public void setExamCourseName(String examCourseName)
    {
        this.examCourseName = examCourseName;
    }

    public String getDelFlag()
    {
        return delFlag;
    }

    public void setDelFlag(String delFlag)
    {
        this.delFlag = delFlag;
    }
}
