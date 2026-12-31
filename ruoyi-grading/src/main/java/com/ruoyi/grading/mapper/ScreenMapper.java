package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;

/**
 * 数字大屏统计
 *
 * @author swz
 * @date 2026-11-04
 */
public interface ScreenMapper
{
    /** 核心指标：考试/学生/教师/班级/科目/试卷/题目/答题卡/成绩等总量 */
    Map<String, Object> selectSummary();

    /** 成绩等级分布（A~E） */
    List<Map<String, Object>> selectLevelDistribution();

    /** 各班级平均分（Top N） */
    List<Map<String, Object>> selectClassAvg();

    /** 各科目平均分 */
    List<Map<String, Object>> selectCourseAvg();

    /** 主观题复核状态分布（0 待评 / 1 已评） */
    List<Map<String, Object>> selectReviewStatus();

    /** 考试类型分布 */
    List<Map<String, Object>> selectExamType();

    /** 最近考试 */
    List<Map<String, Object>> selectRecentExams();

    /** 答题卡扫描状态分布 */
    List<Map<String, Object>> selectScanStatus();

    /** 最近扫描/识别记录 */
    List<Map<String, Object>> selectRecentSheets();

    /** 阅卷教师工作量 */
    List<Map<String, Object>> selectTeacherWorkload();

    /** 近 N 场考试的平均分与参考人数趋势 */
    List<Map<String, Object>> selectExamTrend();
}
