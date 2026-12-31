package com.ruoyi.grading.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.grading.domain.XdStudentExam;

/**
 * 学生参考记录Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdStudentExamMapper 
{
    /**
     * 查询学生参考记录
     * 
     * @param stuExamId 学生参考记录主键
     * @return 学生参考记录
     */
    public XdStudentExam selectXdStudentExamByStuExamId(Long stuExamId);

    /**
     * 查询学生参考记录列表
     * 
     * @param studentExam 学生参考记录
     * @return 学生参考记录集合
     */
    public List<XdStudentExam> selectXdStudentExamList(XdStudentExam studentExam);

    /**
     * 新增学生参考记录
     * 
     * @param studentExam 学生参考记录
     * @return 结果
     */
    public int insertXdStudentExam(XdStudentExam studentExam);

    /**
     * 修改学生参考记录
     * 
     * @param studentExam 学生参考记录
     * @return 结果
     */
    public int updateXdStudentExam(XdStudentExam studentExam);

    /**
     * 删除学生参考记录
     * 
     * @param stuExamId 学生参考记录主键
     * @return 结果
     */
    public int deleteXdStudentExamByStuExamId(Long stuExamId);

    /**
     * 批量删除学生参考记录
     * 
     * @param stuExamIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdStudentExamByStuExamIds(Long[] stuExamIds);

    /**
     * 查询某考试科目下已登记的学生（含逻辑删除记录，用于组卷时判重与恢复）
     * 
     * @param examCourseId 考试科目ID
     * @return 学生参考记录集合
     */
    public List<XdStudentExam> selectAllByExamCourseId(Long examCourseId);

    /**
     * 查询考试科目下的学生所属班级ID
     *
     * @param examCourseIds 考试科目ID集合
     * @return 班级ID集合
     */
    public List<Long> selectClassIdsByExamCourseIds(@Param("examCourseIds") List<Long> examCourseIds);

    /**
     * 查询班级学生参与的考试科目ID
     *
     * @param classIds 班级ID集合
     * @return 考试科目ID集合
     */
    public List<Long> selectExamCourseIdsByClassIds(@Param("classIds") List<Long> classIds);
}
