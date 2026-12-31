package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;

/**
 * 移动端消息中心：读取若依已发布的系统通知
 *
 * @author swz
 * @date 2026-10-28
 */
public interface XdNoticeMapper
{
    /**
     * 查询已发布的系统通知（按发布时间倒序）
     *
     * @return 通知列表
     */
    public List<Map<String, Object>> selectPublishedNotices();

    /**
     * 按主键查询已发布的系统通知详情
     *
     * @param noticeId 通知ID
     * @return 通知详情
     */
    public Map<String, Object> selectPublishedNoticeById(Long noticeId);

    /**
     * 删除系统公告（仅管理员）
     */
    public int deletePublishedNotice(Long noticeId);

    /**
     * 删除公告的已读记录，避免残留
     */
    public int deleteNoticeRead(Long noticeId);
}
