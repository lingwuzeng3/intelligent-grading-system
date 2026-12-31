package com.ruoyi.grading.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.XdAnswerDetail;
import com.ruoyi.grading.domain.XdAnswerRateStat;
import com.ruoyi.grading.domain.XdAnswerSummary;

/**
 * 作答明细Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdAnswerDetailService 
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
     * 批量删除作答明细
     * 
     * @param detailIds 需要删除的作答明细主键集合
     * @return 结果
     */
    public int deleteXdAnswerDetailByDetailIds(Long[] detailIds);

    /**
     * 删除作答明细信息
     * 
     * @param detailId 作答明细主键
     * @return 结果
     */
    public int deleteXdAnswerDetailByDetailId(Long detailId);

    /**
     * 正答率报表：按题号统计作答人数、答对人数、正答率与选项分布
     *
     * @param answerDetail 查询条件（params.examCourseId、params.limitClassIds）
     * @return 报表数据（含参考人数、题目正答明细）
     */
    public Map<String, Object> questionRateReport(XdAnswerDetail answerDetail);

    /**
     * 正答率报表导出数据
     *
     * @param answerDetail 查询条件（params.examCourseId、params.limitClassIds）
     * @return 各题正答统计
     */
    public List<XdAnswerRateStat> questionRateList(XdAnswerDetail answerDetail);

    /**
     * 学生作答汇总：一个学生一张答题卡一行，展示该科目的全部答案
     *
     * @param answerDetail 查询条件（examCourseId、studentNo、params.limitClassIds）
     * @return 学生作答汇总
     */
    public List<XdAnswerSummary> selectStudentAnswerSummary(XdAnswerDetail answerDetail);
}
