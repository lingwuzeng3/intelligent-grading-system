package com.ruoyi.grading.controller;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.grading.domain.XdReviewGroup;
import com.ruoyi.grading.domain.XdReviewTask;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdReviewService;

/**
 * 阅卷分工与评分Controller
 *
 * @author swz
 * @date 2026-10-28
 */
@RestController
@RequestMapping("/grading/review")
public class XdReviewController extends BaseController
{
    @Autowired
    private IXdReviewService reviewService;

    @Autowired
    private GradingScopeService gradingScopeService;

    /**
     * 查询阅卷题组列表
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewGroup:list')")
    @GetMapping("/group/list")
    public TableDataInfo groupList(XdReviewGroup group)
    {
        gradingScopeService.applyExamCourseScope(group);
        startPage();
        List<XdReviewGroup> list = reviewService.selectGroupList(group);
        return getDataTable(list);
    }

    /**
     * 获取阅卷题组详细信息
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewGroup:query')")
    @GetMapping("/group/{groupId}")
    public AjaxResult getGroup(@PathVariable("groupId") Long groupId)
    {
        XdReviewGroup group = reviewService.selectGroupById(groupId);
        gradingScopeService.assertExamCourse(group == null ? null : group.getExamCourseId(), "阅卷题组");
        return success(group);
    }

    /**
     * 新增阅卷题组
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewGroup:add')")
    @Log(title = "阅卷题组", businessType = BusinessType.INSERT)
    @PostMapping("/group")
    public AjaxResult addGroup(@RequestBody XdReviewGroup group)
    {
        gradingScopeService.assertExamCourse(group.getExamCourseId(), "阅卷题组");
        return toAjax(reviewService.insertGroup(group));
    }

    /**
     * 修改阅卷题组
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewGroup:edit')")
    @Log(title = "阅卷题组", businessType = BusinessType.UPDATE)
    @PutMapping("/group")
    public AjaxResult editGroup(@RequestBody XdReviewGroup group)
    {
        XdReviewGroup old = reviewService.selectGroupById(group.getGroupId());
        gradingScopeService.assertExamCourse(old == null ? null : old.getExamCourseId(), "阅卷题组");
        gradingScopeService.assertExamCourse(group.getExamCourseId(), "阅卷题组");
        return toAjax(reviewService.updateGroup(group));
    }

    /**
     * 删除阅卷题组（同时删除其阅卷任务）
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewGroup:remove')")
    @Log(title = "阅卷题组", businessType = BusinessType.DELETE)
    @DeleteMapping("/group/{groupIds}")
    public AjaxResult removeGroup(@PathVariable Long[] groupIds)
    {
        for (Long groupId : groupIds)
        {
            XdReviewGroup group = reviewService.selectGroupById(groupId);
            gradingScopeService.assertExamCourse(group == null ? null : group.getExamCourseId(), "阅卷题组");
        }
        return toAjax(reviewService.deleteGroups(groupIds));
    }

    /**
     * 按题组配置生成阅卷任务
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewGroup:generate')")
    @Log(title = "阅卷任务生成", businessType = BusinessType.INSERT)
    @PostMapping("/group/generate/{groupId}")
    public AjaxResult generateTasks(@PathVariable("groupId") Long groupId)
    {
        XdReviewGroup group = reviewService.selectGroupById(groupId);
        gradingScopeService.assertExamCourse(group == null ? null : group.getExamCourseId(), "阅卷题组");
        int count = reviewService.generateTasks(groupId);
        return AjaxResult.success("已生成 " + count + " 条阅卷任务", count);
    }

    /**
     * 查询阅卷任务列表
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewTask:list')")
    @GetMapping("/task/list")
    public TableDataInfo taskList(XdReviewTask task)
    {
        startPage();
        List<XdReviewTask> list = reviewService.selectTaskList(task);
        return getDataTable(list);
    }

    /**
     * 提交阅卷分数
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewTask:submit')")
    @Log(title = "阅卷评分", businessType = BusinessType.UPDATE)
    @PostMapping("/task/submit")
    public AjaxResult submitScore(@RequestBody XdReviewTask task)
    {
        if (task == null || task.getTaskId() == null)
        {
            throw new ServiceException("请选择阅卷任务");
        }
        Map<String, Object> result = reviewService.submitScore(task.getTaskId(), task.getScore());
        return AjaxResult.success(result);
    }

    /**
     * 仲裁打分
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewTask:arbitrate')")
    @Log(title = "阅卷仲裁", businessType = BusinessType.UPDATE)
    @PostMapping("/task/arbitrate")
    public AjaxResult arbitrate(@RequestBody XdReviewTask task)
    {
        if (task == null || task.getTaskId() == null)
        {
            throw new ServiceException("请选择仲裁任务");
        }
        Map<String, Object> result = reviewService.arbitrate(task.getTaskId(), task.getScore(), task.getRemark());
        return AjaxResult.success(result);
    }

    /**
     * 题组阅卷进度
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewTask:list')")
    @GetMapping("/progress/{groupId}")
    public AjaxResult groupProgress(@PathVariable("groupId") Long groupId)
    {
        XdReviewGroup group = reviewService.selectGroupById(groupId);
        gradingScopeService.assertExamCourse(group == null ? null : group.getExamCourseId(), "阅卷题组");
        return success(reviewService.groupProgress(groupId));
    }
}
