package com.ruoyi.grading.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.grading.domain.XdReviewGroup;

/**
 * 阅卷题组 Mapper
 *
 * @author swz
 * @date 2026-10-28
 */
public interface XdReviewGroupMapper
{
    public List<XdReviewGroup> selectXdReviewGroupList(XdReviewGroup group);

    public XdReviewGroup selectXdReviewGroupByGroupId(Long groupId);

    public int insertXdReviewGroup(XdReviewGroup group);

    public int updateXdReviewGroup(XdReviewGroup group);

    public int deleteXdReviewGroupByGroupIds(Long[] groupIds);

    /**
     * 查询教师担任仲裁人的考试科目ID
     *
     * @param teacherId 教师ID
     * @return 考试科目ID集合
     */
    public List<Long> selectExamCourseIdsByArbiter(@Param("teacherId") Long teacherId);
}
