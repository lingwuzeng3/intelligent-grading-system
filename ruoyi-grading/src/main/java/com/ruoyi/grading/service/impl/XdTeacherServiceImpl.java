package com.ruoyi.grading.service.impl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.common.core.domain.entity.SysDept;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.entity.SysUser;
import com.ruoyi.system.service.ISysDeptService;
import com.ruoyi.system.service.ISysRoleService;
import com.ruoyi.system.service.ISysUserService;
import com.ruoyi.grading.mapper.XdTeacherMapper;
import com.ruoyi.grading.mapper.XdSchoolMapper;
import com.ruoyi.grading.domain.XdTeacher;
import com.ruoyi.grading.domain.XdSchool;
import com.ruoyi.grading.service.IXdTeacherService;

/**
 * 教师信息Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdTeacherServiceImpl implements IXdTeacherService 
{
    private static final Logger log = LoggerFactory.getLogger(XdTeacherServiceImpl.class);

    @Autowired
    private XdTeacherMapper teacherMapper;

    @Autowired
    private XdSchoolMapper schoolMapper;

    @Autowired
    private ISysUserService userService;

    @Autowired
    private ISysRoleService roleService;

    @Autowired
    private ISysDeptService deptService;

    /**
     * 查询教师信息
     * 
     * @param teacherId 教师信息主键
     * @return 教师信息
     */
    @Override
    public XdTeacher selectXdTeacherByTeacherId(Long teacherId)
    {
        return teacherMapper.selectXdTeacherByTeacherId(teacherId);
    }

    /**
     * 查询教师信息列表
     * 
     * @param teacher 教师信息
     * @return 教师信息
     */
    @Override
    public List<XdTeacher> selectXdTeacherList(XdTeacher teacher)
    {
        return teacherMapper.selectXdTeacherList(teacher);
    }

    /**
     * 查询教师信息列表（导出用，含学校名称）
     */
    @Override
    public List<XdTeacher> selectXdTeacherExportList(XdTeacher teacher)
    {
        return teacherMapper.selectXdTeacherExportList(teacher);
    }

    /**
     * 新增教师信息
     * 
     * @param teacher 教师信息
     * @return 结果
     */
    @Override
    public int insertXdTeacher(XdTeacher teacher)
    {
        teacher.setCreateTime(DateUtils.getNowDate());
        return teacherMapper.insertXdTeacher(teacher);
    }

    /**
     * 修改教师信息
     * 
     * @param teacher 教师信息
     * @return 结果
     */
    @Override
    public int updateXdTeacher(XdTeacher teacher)
    {
        teacher.setUpdateTime(DateUtils.getNowDate());
        return teacherMapper.updateXdTeacher(teacher);
    }

    /**
     * 批量删除教师信息
     * 
     * @param teacherIds 需要删除的教师信息主键
     * @return 结果
     */
    @Override
    public int deleteXdTeacherByTeacherIds(Long[] teacherIds)
    {
        return teacherMapper.deleteXdTeacherByTeacherIds(teacherIds);
    }

    /**
     * 删除教师信息信息
     * 
     * @param teacherId 教师信息主键
     * @return 结果
     */
    @Override
    public int deleteXdTeacherByTeacherId(Long teacherId)
    {
        return teacherMapper.deleteXdTeacherByTeacherId(teacherId);
    }

    /**
     * 导入教师数据
     * 
     * @param teacherList 教师数据列表
     * @param updateSupport 是否更新已存在（按教师工号判断）的数据
     * @param operName 操作人
     * @return 导入结果提示
     */
    @Override
    public String importTeacher(List<XdTeacher> teacherList, boolean updateSupport, String operName)
    {
        if (StringUtils.isNull(teacherList) || teacherList.size() == 0)
        {
            throw new ServiceException("导入教师数据不能为空！");
        }
        int successNum = 0;
        int failureNum = 0;
        StringBuilder successMsg = new StringBuilder();
        StringBuilder failureMsg = new StringBuilder();
        for (XdTeacher teacher : teacherList)
        {
            try
            {
                if (StringUtils.isBlank(teacher.getTeacherNo()) || StringUtils.isBlank(teacher.getRealName()))
                {
                    failureNum++;
                    failureMsg.append("<br/>").append(failureNum).append("、教师工号或姓名为空，已跳过");
                    continue;
                }
                // 学校名称转学校ID
                if (StringUtils.isNotBlank(teacher.getSchoolName()))
                {
                    XdSchool school = schoolMapper.selectXdSchoolBySchoolName(teacher.getSchoolName().trim());
                    if (StringUtils.isNull(school))
                    {
                        failureNum++;
                        failureMsg.append("<br/>").append(failureNum).append("、学校名称“").append(teacher.getSchoolName()).append("”在系统中不存在，已跳过");
                        continue;
                    }
                    teacher.setSchoolId(school.getSchoolId());
                }
                // 按教师工号判断是否已存在
                XdTeacher exist = teacherMapper.selectXdTeacherByTeacherNo(teacher.getTeacherNo());
                if (StringUtils.isNull(exist))
                {
                    teacher.setCreateBy(operName);
                    teacher.setDelFlag("0");
                    if (StringUtils.isBlank(teacher.getStatus()))
                    {
                        teacher.setStatus("0");
                    }
                    this.insertXdTeacher(teacher);
                    successNum++;
                    successMsg.append("<br/>").append(successNum).append("、教师工号 ").append(teacher.getTeacherNo()).append(" 导入成功");
                }
                else if (updateSupport)
                {
                    teacher.setTeacherId(exist.getTeacherId());
                    teacher.setUpdateBy(operName);
                    this.updateXdTeacher(teacher);
                    successNum++;
                    successMsg.append("<br/>").append(successNum).append("、教师工号 ").append(teacher.getTeacherNo()).append(" 更新成功");
                }
                else
                {
                    failureNum++;
                    failureMsg.append("<br/>").append(failureNum).append("、教师工号 ").append(teacher.getTeacherNo()).append(" 已存在，未做修改");
                }
            }
            catch (Exception e)
            {
                failureNum++;
                String msg = "<br/>" + failureNum + "、教师工号 " + teacher.getTeacherNo() + " 导入失败：";
                failureMsg.append(msg).append(e.getMessage());
                log.error(msg, e);
            }
        }
        if (failureNum > 0)
        {
            failureMsg.insert(0, "导入失败 " + failureNum + " 条，部分数据如下：");
            throw new ServiceException(failureMsg.toString());
        }
        successMsg.insert(0, "恭喜您，全部数据导入成功！共 " + successNum + " 条，数据如下：");
        return successMsg.toString();
    }

    /**
     * 批量开通教师登录账号（账号为教师工号，初始密码为工号后六位）
     * 
     * @param teacherIds 教师信息主键集合
     * @param operName 操作人
     * @return 开通结果（成功、跳过、失败数量及明细）
     */
    @Override
    public Map<String, Object> openTeacherAccounts(Long[] teacherIds, String operName)
    {
        if (StringUtils.isNull(teacherIds) || teacherIds.length == 0)
        {
            throw new ServiceException("请选择需要开通账号的教师");
        }
        // 教师角色（role_key = teacher），找不到时不分配角色
        SysRole roleQuery = new SysRole();
        roleQuery.setRoleKey("teacher");
        roleQuery.setStatus("0");
        List<SysRole> teacherRoles = roleService.selectRoleList(roleQuery);
        Long teacherRoleId = teacherRoles.isEmpty() ? null : teacherRoles.get(0).getRoleId();

        int successNum = 0;
        int skipNum = 0;
        int failNum = 0;
        List<String> messages = new ArrayList<>();
        Map<Long, Long> deptCache = new HashMap<>();

        for (Long teacherId : teacherIds)
        {
            XdTeacher teacher = teacherMapper.selectXdTeacherByTeacherId(teacherId);
            if (StringUtils.isNull(teacher) || "2".equals(teacher.getDelFlag()))
            {
                failNum++;
                messages.add("教师ID " + teacherId + " 不存在，已跳过");
                continue;
            }
            String label = teacher.getRealName() + "（" + teacher.getTeacherNo() + "）";
            // 已关联且用户存在的视为已开通
            if (teacher.getUserId() != null && userService.selectUserById(teacher.getUserId()) != null)
            {
                skipNum++;
                messages.add(label + " 已开通账号，未重复开通");
                continue;
            }
            String userName = StringUtils.trimToEmpty(teacher.getTeacherNo());
            if (StringUtils.isBlank(userName))
            {
                failNum++;
                messages.add(teacher.getRealName() + " 教师工号为空，无法开通");
                continue;
            }
            if (userService.selectUserByUserName(userName) != null)
            {
                skipNum++;
                messages.add(label + " 账号 " + userName + " 已被占用，未开通");
                continue;
            }
            try
            {
                // 初始密码默认为工号后六位
                String initPassword = userName.length() > 6 ? userName.substring(userName.length() - 6) : userName;
                SysUser user = new SysUser();
                user.setUserName(userName);
                user.setNickName(StringUtils.isBlank(teacher.getRealName()) ? userName : teacher.getRealName());
                user.setPassword(SecurityUtils.encryptPassword(initPassword));
                user.setDeptId(resolveDeptId(teacher.getSchoolId(), deptCache));
                user.setPhonenumber(teacher.getPhone());
                user.setEmail(teacher.getEmail());
                user.setSex(teacher.getGender());
                user.setStatus("0");
                user.setCreateBy(operName);
                user.setRemark("教师管理批量开通");
                if (teacherRoleId != null)
                {
                    user.setRoleIds(new Long[] { teacherRoleId });
                }
                userService.insertUser(user);

                XdTeacher update = new XdTeacher();
                update.setTeacherId(teacher.getTeacherId());
                update.setUserId(user.getUserId());
                update.setUpdateBy(operName);
                teacherMapper.updateXdTeacher(update);
                successNum++;
                messages.add(label + " 已开通，账号 " + userName + "，密码 " + initPassword);
            }
            catch (Exception e)
            {
                failNum++;
                log.error("教师账号开通失败：" + label, e);
                messages.add(label + " 开通失败：" + e.getMessage());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("successCount", successNum);
        result.put("skipCount", skipNum);
        result.put("failCount", failNum);
        result.put("messages", messages);
        return result;
    }

    /**
     * 按学校名称匹配系统部门，匹配不到时返回 null（用户不归属部门）
     */
    private Long resolveDeptId(Long schoolId, Map<Long, Long> cache)
    {
        if (schoolId == null)
        {
            return null;
        }
        if (cache.containsKey(schoolId))
        {
            return cache.get(schoolId);
        }
        Long deptId = null;
        XdSchool school = schoolMapper.selectXdSchoolBySchoolId(schoolId);
        if (StringUtils.isNotNull(school) && StringUtils.isNotBlank(school.getSchoolName()))
        {
            String schoolName = school.getSchoolName().trim();
            SysDept query = new SysDept();
            query.setDeptName(schoolName);
            List<SysDept> depts = deptService.selectDeptList(query);
            for (SysDept dept : depts)
            {
                if (schoolName.equals(dept.getDeptName()))
                {
                    deptId = dept.getDeptId();
                    break;
                }
            }
        }
        cache.put(schoolId, deptId);
        return deptId;
    }
}
