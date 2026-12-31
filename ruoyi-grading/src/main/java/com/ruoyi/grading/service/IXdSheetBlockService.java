package com.ruoyi.grading.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.grading.domain.XdSheetBlockImage;

/**
 * 答题卡题块切割Service接口
 *
 * 主观题扫描进系统后，按答题卡模板标注的题块坐标把整页图裁成一个个单题图，
 * 供阅卷教师「按题评阅」。切割图不携带考生信息，配合匿名密号实现背靠背阅卷。
 *
 * @author swz
 * @date 2026-10-30
 */
public interface IXdSheetBlockService
{
    /**
     * 查询题块切割图列表
     */
    public List<XdSheetBlockImage> selectBlockImageList(XdSheetBlockImage query);

    /**
     * 切割单张答题卡的主观题题块
     *
     * @param sheetId 答题卡ID
     * @return 切割结果（含切割数量与告警）
     */
    public Map<String, Object> cutSheet(Long sheetId);

    /**
     * 批量切割某考试科目下的全部有效答题卡
     *
     * @param examCourseId 考试科目ID
     * @return 汇总结果
     */
    public Map<String, Object> cutExamCourse(Long examCourseId);

    /**
     * 生成匿名密号（阅卷环节唯一标识，屏蔽考生身份）
     *
     * @param sheetId 答题卡ID
     * @return 密号
     */
    public String generateAnonNo(Long sheetId);
}
