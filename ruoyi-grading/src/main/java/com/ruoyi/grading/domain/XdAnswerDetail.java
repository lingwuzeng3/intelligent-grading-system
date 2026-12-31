package com.ruoyi.grading.domain;

import java.math.BigDecimal;
import java.util.Date;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import com.ruoyi.common.annotation.Excel;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 作答明细对象 xd_answer_detail
 * 
 * @author swz
 * @date 2026-10-23
 */
public class XdAnswerDetail extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** 明细ID */
    private Long detailId;

    /** 答题卡ID */
    private Long sheetId;

    /** 学号（导出展示用，非数据库字段） */
    @Excel(name = "学号")
    private String studentNo;

    public void setStudentNo(String studentNo) 
    {
        this.studentNo = studentNo;
    }

    public String getStudentNo() 
    {
        return studentNo;
    }

    /** 学生姓名（非数据库字段） */
    @Excel(name = "姓名")
    private String studentName;

    /** 班级名称（非数据库字段） */
    @Excel(name = "班级")
    private String className;

    /** 考试科目ID（查询条件，非数据库字段） */
    private Long examCourseId;

    /** 考试名称（非数据库字段） */
    @Excel(name = "考试")
    private String examName;

    /** 科目名称（非数据库字段） */
    @Excel(name = "科目")
    private String courseName;

    public void setStudentName(String studentName)
    {
        this.studentName = studentName;
    }

    public String getStudentName()
    {
        return studentName;
    }

    public void setClassName(String className)
    {
        this.className = className;
    }

    public String getClassName()
    {
        return className;
    }

    public void setExamCourseId(Long examCourseId)
    {
        this.examCourseId = examCourseId;
    }

    public Long getExamCourseId()
    {
        return examCourseId;
    }

    public void setExamName(String examName)
    {
        this.examName = examName;
    }

    public String getExamName()
    {
        return examName;
    }

    public void setCourseName(String courseName)
    {
        this.courseName = courseName;
    }

    public String getCourseName()
    {
        return courseName;
    }

    /** 题目ID */
    private Long questionId;

    /** 题号（导出展示用，非数据库字段） */
    @Excel(name = "题号")
    private String questionNo;

    public void setQuestionNo(String questionNo) 
    {
        this.questionNo = questionNo;
    }

    public String getQuestionNo() 
    {
        return questionNo;
    }

    /** 学生答案 */
    @Excel(name = "学生答案")
    private String answer;

    /** 标准答案（非数据库字段） */
    @Excel(name = "正确答案")
    private String standardAnswer;

    public void setStandardAnswer(String standardAnswer)
    {
        this.standardAnswer = standardAnswer;
    }

    public String getStandardAnswer()
    {
        return standardAnswer;
    }

    /** 是否正确 */
    @Excel(name = "是否正确", dictType = "xd_yes_no", comboReadDict = true)
    private String isCorrect;

    /** 本题得分 */
    @Excel(name = "本题得分")
    private BigDecimal score;

    /** 识别置信度 */
    @Excel(name = "识别置信度")
    private BigDecimal confidence;

    /** 删除标志 */
    private String delFlag;

    /** 创建者 */
    @Excel(name = "创建者")
    private String createBy;

    /** 创建时间 */
    @Excel(name = "创建时间")
    private Date createTime;

    /** 更新者 */
    @Excel(name = "更新者")
    private String updateBy;

    /** 更新时间 */
    @Excel(name = "更新时间")
    private Date updateTime;

    public void setDetailId(Long detailId) 
    {
        this.detailId = detailId;
    }

    public Long getDetailId() 
    {
        return detailId;
    }

    public void setSheetId(Long sheetId) 
    {
        this.sheetId = sheetId;
    }

    public Long getSheetId() 
    {
        return sheetId;
    }

    public void setQuestionId(Long questionId) 
    {
        this.questionId = questionId;
    }

    public Long getQuestionId() 
    {
        return questionId;
    }

    public void setAnswer(String answer) 
    {
        this.answer = answer;
    }

    public String getAnswer() 
    {
        return answer;
    }

    public void setIsCorrect(String isCorrect) 
    {
        this.isCorrect = isCorrect;
    }

    public String getIsCorrect() 
    {
        return isCorrect;
    }

    public void setScore(BigDecimal score) 
    {
        this.score = score;
    }

    public BigDecimal getScore() 
    {
        return score;
    }

    public void setConfidence(BigDecimal confidence) 
    {
        this.confidence = confidence;
    }

    public BigDecimal getConfidence() 
    {
        return confidence;
    }

    public void setDelFlag(String delFlag) 
    {
        this.delFlag = delFlag;
    }

    public String getDelFlag() 
    {
        return delFlag;
    }

    public void setCreateBy(String createBy) 
    {
        this.createBy = createBy;
    }

    public String getCreateBy() 
    {
        return createBy;
    }

    public void setCreateTime(Date createTime) 
    {
        this.createTime = createTime;
    }

    public Date getCreateTime() 
    {
        return createTime;
    }

    public void setUpdateBy(String updateBy) 
    {
        this.updateBy = updateBy;
    }

    public String getUpdateBy() 
    {
        return updateBy;
    }

    public void setUpdateTime(Date updateTime) 
    {
        this.updateTime = updateTime;
    }

    public Date getUpdateTime() 
    {
        return updateTime;
    }

    @Override
    public String toString() {
        return new ToStringBuilder(this,ToStringStyle.MULTI_LINE_STYLE)
            .append("detailId", getDetailId())
            .append("sheetId", getSheetId())
            .append("questionId", getQuestionId())
            .append("answer", getAnswer())
            .append("isCorrect", getIsCorrect())
            .append("score", getScore())
            .append("confidence", getConfidence())
            .append("delFlag", getDelFlag())
            .append("createBy", getCreateBy())
            .append("createTime", getCreateTime())
            .append("updateBy", getUpdateBy())
            .append("updateTime", getUpdateTime())
            .toString();
    }
}
