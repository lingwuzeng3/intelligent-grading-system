package com.ruoyi.grading.service;

import java.util.List;
import com.ruoyi.grading.domain.XdAnswerSheet;

/**
 * 答题卡Service接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface IXdAnswerSheetService 
{
    /**
     * 查询答题卡
     * 
     * @param sheetId 答题卡主键
     * @return 答题卡
     */
    public XdAnswerSheet selectXdAnswerSheetBySheetId(Long sheetId);

    /**
     * 查询答题卡列表
     * 
     * @param answerSheet 答题卡
     * @return 答题卡集合
     */
    public List<XdAnswerSheet> selectXdAnswerSheetList(XdAnswerSheet answerSheet);

    /**
     * 新增答题卡
     * 
     * @param answerSheet 答题卡
     * @return 结果
     */
    public int insertXdAnswerSheet(XdAnswerSheet answerSheet);

    /**
     * 修改答题卡
     * 
     * @param answerSheet 答题卡
     * @return 结果
     */
    public int updateXdAnswerSheet(XdAnswerSheet answerSheet);

    /**
     * 批量删除答题卡
     * 
     * @param sheetIds 需要删除的答题卡主键集合
     * @return 结果
     */
    public int deleteXdAnswerSheetBySheetIds(Long[] sheetIds);

    /**
     * 批量标记答题卡异常类型；标记为异常（非正常）时清除该卡的识别明细与主观题评分，
     * 并按异常卷规则重算成绩（缺考/空白按 0 分）。
     *
     * @param sheetIds 答题卡ID集合
     * @param abnormalType 异常类型（0正常 1缺考 2空白 3多涂 4错页 5重复卷 6模糊）
     * @param remark 异常说明
     * @return 处理条数
     */
    public int updateAbnormal(Long[] sheetIds, String abnormalType, String remark);

    /**
     * 删除答题卡信息
     * 
     * @param sheetId 答题卡主键
     * @return 结果
     */
    public int deleteXdAnswerSheetBySheetId(Long sheetId);
}
