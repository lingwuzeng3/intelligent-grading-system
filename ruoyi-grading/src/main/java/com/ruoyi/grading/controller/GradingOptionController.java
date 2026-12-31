package com.ruoyi.grading.controller;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.grading.domain.XdTeacher;
import com.ruoyi.grading.service.IXdTeacherService;
import com.ruoyi.system.service.ISysUserService;

/**
 * 阅卷业务下拉选项
 */
@RestController
@RequestMapping("/grading/options")
public class GradingOptionController extends BaseController
{
    @Autowired
    private ISysUserService userService;

    @Autowired
    private IXdTeacherService teacherService;

    /**
     * 复核人选项（仅返回用户ID与昵称，避免依赖系统用户管理权限）
     */
    @PreAuthorize("@ss.hasAnyPermi('grading:subjectiveScore:list,grading:scoreReview:list,grading:reviewGroup:list')")
    @GetMapping("/reviewers")
    public AjaxResult reviewers()
    {
        SysUser query = new SysUser();
        query.setStatus("0");
        List<SysUser> users = userService.selectUserList(query);
        List<Map<String, Object>> options = new ArrayList<>(users.size());
        for (SysUser user : users)
        {
            Map<String, Object> option = new LinkedHashMap<>(2);
            option.put("userId", user.getUserId());
            option.put("nickName", user.getNickName());
            options.add(option);
        }
        return success(options);
    }

    /**
     * 阅卷/仲裁教师选项（取教师表 xd_teacher，返回教师ID与姓名）
     */
    @PreAuthorize("@ss.hasAnyPermi('grading:reviewGroup:list,grading:reviewGroup:add,grading:reviewGroup:edit')")
    @GetMapping("/teachers")
    public AjaxResult teachers()
    {
        XdTeacher query = new XdTeacher();
        query.setStatus("0");
        List<XdTeacher> teachers = teacherService.selectXdTeacherList(query);
        List<Map<String, Object>> options = new ArrayList<>(teachers.size());
        for (XdTeacher teacher : teachers)
        {
            Map<String, Object> option = new LinkedHashMap<>(4);
            option.put("teacherId", teacher.getTeacherId());
            option.put("teacherNo", teacher.getTeacherNo());
            option.put("realName", teacher.getRealName());
            options.add(option);
        }
        return success(options);
    }
}
