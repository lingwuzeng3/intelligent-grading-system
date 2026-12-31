package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 扫描进度与异常卷看板Mapper
 *
 * @author swz
 * @date 2026-11-10
 */
public interface XdScanProgressMapper
{
    /**
     * 考试科目维度扫描进度
     *
     * @param limitExamCourseIds 可见考试科目范围（null 不限制）
     * @param limitClassIds      可见班级范围（null 不限制）
     * @param scopeUsername      当前账号（用于统计本人上传的未匹配答题卡）
     * @return 各考试科目计划数、已上传数、识别失败数等
     */
    List<Map<String, Object>> selectCourseProgress(@Param("limitExamCourseIds") List<Long> limitExamCourseIds,
            @Param("limitClassIds") List<Long> limitClassIds,
            @Param("scopeUsername") String scopeUsername);

    /**
     * 考试科目下按班级统计扫描进度
     *
     * @param examCourseId  考试科目ID
     * @param limitClassIds 可见班级范围（null 不限制）
     * @return 各班级计划数、已上传数、未上传数、识别失败数
     */
    List<Map<String, Object>> selectClassProgress(@Param("examCourseId") Long examCourseId,
            @Param("limitClassIds") List<Long> limitClassIds);

    /**
     * 考试科目下按学生统计扫描进度
     *
     * @param examCourseId  考试科目ID
     * @param classId       班级ID（可选）
     * @param keyword       学号/姓名关键字（可选）
     * @param limitClassIds 可见班级范围（null 不限制）
     * @return 学生扫描状态明细
     */
    List<Map<String, Object>> selectStudentProgress(@Param("examCourseId") Long examCourseId,
            @Param("classId") Long classId,
            @Param("keyword") String keyword,
            @Param("limitClassIds") List<Long> limitClassIds);

    /**
     * 异常答题卡队列
     *
     * @param examCourseId  考试科目ID（可选）
     * @param failedType    unmatched 未匹配考号 / duplicate 重号 / failed 识别失败
     * @param limitClassIds 可见班级范围（null 不限制）
     * @param scopeUsername 当前账号（可查看本人上传的未匹配答题卡）
     * @return 异常答题卡明细
     */
    List<Map<String, Object>> selectAbnormalSheets(@Param("examCourseId") Long examCourseId,
            @Param("failedType") String failedType,
            @Param("limitClassIds") List<Long> limitClassIds,
            @Param("scopeUsername") String scopeUsername);
}
