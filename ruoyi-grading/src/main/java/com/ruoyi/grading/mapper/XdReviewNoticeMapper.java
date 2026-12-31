package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;

/**
 * 阅卷任务分配通知 Mapper
 */
public interface XdReviewNoticeMapper
{
    /**
     * 写入一条教师阅卷任务分配通知
     */
    int insertNotice(@Param("teacherId") Long teacherId, @Param("groupId") Long groupId,
                     @Param("title") String title, @Param("content") String content);

    /**
     * 查询教师最近的任务分配通知
     */
    List<Map<String, Object>> selectNoticesByTeacher(@Param("teacherId") Long teacherId);

    /**
     * 按通知ID查询本人的任务分配通知
     */
    Map<String, Object> selectNoticeById(@Param("noticeId") Long noticeId, @Param("teacherId") Long teacherId);

    /**
     * 删除本人的任务分配通知（软删除）
     */
    int deleteNotice(@Param("noticeId") Long noticeId, @Param("teacherId") Long teacherId);
}
