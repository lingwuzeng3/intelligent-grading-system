package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.XdAnswerDetail;
import com.ruoyi.grading.domain.XdAnswerRateStat;
import com.ruoyi.grading.domain.XdAnswerSummary;

/**
 * 作答明细Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdAnswerDetailMapper 
{
    /**
     * 查询作答明细
     * 
     * @param detailId 作答明细主键
     * @return 作答明细
     */
    public XdAnswerDetail selectXdAnswerDetailByDetailId(Long detailId);

    /**
     * 查询作答明细列表
     * 
     * @param answerDetail 作答明细
     * @return 作答明细集合
     */
    public List<XdAnswerDetail> selectXdAnswerDetailList(XdAnswerDetail answerDetail);

    /**
     * 新增作答明细
     * 
     * @param answerDetail 作答明细
     * @return 结果
     */
    public int insertXdAnswerDetail(XdAnswerDetail answerDetail);

    /**
     * 修改作答明细
     * 
     * @param answerDetail 作答明细
     * @return 结果
     */
    public int updateXdAnswerDetail(XdAnswerDetail answerDetail);

    /**
     * 删除作答明细
     * 
     * @param detailId 作答明细主键
     * @return 结果
     */
    public int deleteXdAnswerDetailByDetailId(Long detailId);

    /**
     * 批量删除作答明细
     * 
     * @param detailIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdAnswerDetailByDetailIds(Long[] detailIds);

    /**
     * 按考试科目统计各题正答情况（题号、题型、参考答案、作答人数、答对人数）
     *
     * @param answerDetail 查询条件（params.examCourseId、params.limitClassIds）
     * @return 各题正答统计
     */
    public List<XdAnswerRateStat> selectQuestionRateList(XdAnswerDetail answerDetail);

    /**
     * 按考试科目统计各题选项分布
     *
     * @param answerDetail 查询条件（params.examCourseId、params.limitClassIds）
     * @return 每题的选项作答数量
     */
    public List<Map<String, Object>> selectOptionDistribution(XdAnswerDetail answerDetail);

    /**
     * 统计某考试科目已产生作答明细的学生数
     *
     * @param answerDetail 查询条件（params.examCourseId、params.limitClassIds）
     * @return 学生数
     */
    public int countAnsweredStudents(XdAnswerDetail answerDetail);

    /**
     * 按学生+考试科目汇总作答，一行展示该科目的全部答案
     *
     * @param answerDetail 查询条件（examCourseId、studentNo、params.limitClassIds）
     * @return 学生作答汇总
     */
    public List<XdAnswerSummary> selectStudentAnswerSummary(XdAnswerDetail answerDetail);
}
