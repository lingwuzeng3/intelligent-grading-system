package com.ruoyi.grading.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.grading.domain.XdAnswerSheet;

/**
 * 答题卡Mapper接口
 * 
 * @author swz
 * @date 2026-10-23
 */
public interface XdAnswerSheetMapper 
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
     * 删除答题卡
     * 
     * @param sheetId 答题卡主键
     * @return 结果
     */
    public int deleteXdAnswerSheetBySheetId(Long sheetId);

    /**
     * 批量删除答题卡
     * 
     * @param sheetIds 需要删除的数据主键集合
     * @return 结果
     */
    public int deleteXdAnswerSheetBySheetIds(Long[] sheetIds);

    /**
     * 查询某考试科目下可参与阅卷的答题卡（已扫描且无异常）
     *
     * @param examCourseId 考试科目ID
     * @return 答题卡集合
     */
    public List<XdAnswerSheet> selectReviewableSheetsByExamCourseId(Long examCourseId);

    /**
     * 查询异常答题卡（未匹配学生 或 有异常标记）
     *
     * @param examCourseId 考试科目ID（可选）
     * @param failedType   all / unmatched / abnormal
     * @param limitClassIds 教师所带班级ID（为空表示不限制）
     * @param scopeUsername 当前账号用户名（允许查看本人录入的答题卡）
     * @return 答题卡集合
     */
    public List<XdAnswerSheet> selectFailedSheets(@Param("examCourseId") Long examCourseId,
            @Param("failedType") String failedType,
            @Param("limitClassIds") List<Long> limitClassIds,
            @Param("scopeUsername") String scopeUsername);

    /**
     * 工作台统计：待识别 / 识别失败 / 未匹配学生
     *
     * @param limitClassIds 教师所带班级ID（为空表示不限制）
     * @return pendingRecognize / recognizeFailed / unmatched
     */
    public Map<String, Object> selectWorkbenchSheetStats(@Param("limitClassIds") List<Long> limitClassIds);
}
