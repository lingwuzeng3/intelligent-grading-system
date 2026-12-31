package com.ruoyi.grading.service.impl;

import java.util.Calendar;
import java.util.Date;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.exception.ServiceException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.grading.mapper.XdStudentMapper;
import com.ruoyi.grading.mapper.XdSchoolMapper;
import com.ruoyi.grading.mapper.XdClassMapper;
import com.ruoyi.grading.domain.XdStudent;
import com.ruoyi.grading.domain.XdSchool;
import com.ruoyi.grading.domain.XdClass;
import com.ruoyi.grading.service.IXdStudentService;

/**
 * 学生信息Service业务层处理
 * 
 * @author swz
 * @date 2026-10-23
 */
@Service
public class XdStudentServiceImpl implements IXdStudentService 
{
    private static final Logger log = LoggerFactory.getLogger(XdStudentServiceImpl.class);

    @Autowired
    private XdStudentMapper studentMapper;

    @Autowired
    private XdSchoolMapper schoolMapper;

    @Autowired
    private XdClassMapper classMapper;

    /**
     * 查询学生信息
     * 
     * @param studentId 学生信息主键
     * @return 学生信息
     */
    @Override
    public XdStudent selectXdStudentByStudentId(Long studentId)
    {
        return studentMapper.selectXdStudentByStudentId(studentId);
    }

    /**
     * 查询学生信息列表
     * 
     * @param student 学生信息
     * @return 学生信息
     */
    @Override
    public List<XdStudent> selectXdStudentList(XdStudent student)
    {
        return studentMapper.selectXdStudentList(student);
    }

    /**
     * 查询学生信息列表（导出用，含学校名称、班级名称）
     */
    @Override
    public List<XdStudent> selectXdStudentExportList(XdStudent student)
    {
        return studentMapper.selectXdStudentExportList(student);
    }

    /**
     * 新增学生信息
     * 
     * @param student 学生信息
     * @return 结果
     */
    @Override
    public int insertXdStudent(XdStudent student)
    {
        student.setCreateTime(DateUtils.getNowDate());
        return studentMapper.insertXdStudent(student);
    }

    /**
     * 修改学生信息
     * 
     * @param student 学生信息
     * @return 结果
     */
    @Override
    public int updateXdStudent(XdStudent student)
    {
        student.setUpdateTime(DateUtils.getNowDate());
        return studentMapper.updateXdStudent(student);
    }

    /**
     * 批量删除学生信息
     * 
     * @param studentIds 需要删除的学生信息主键
     * @return 结果
     */
    @Override
    public int deleteXdStudentByStudentIds(Long[] studentIds)
    {
        return studentMapper.deleteXdStudentByStudentIds(studentIds);
    }

    /**
     * 删除学生信息信息
     * 
     * @param studentId 学生信息主键
     * @return 结果
     */
    @Override
    public int deleteXdStudentByStudentId(Long studentId)
    {
        return studentMapper.deleteXdStudentByStudentId(studentId);
    }

    /**
     * 导入学生数据
     * 
     * @param studentList 学生数据列表
     * @param updateSupport 是否更新已存在（按学号判断）的数据
     * @param operName 操作人
     * @return 导入结果提示
     */
    @Override
    public String importStudent(List<XdStudent> studentList, boolean updateSupport, String operName)
    {
        if (StringUtils.isNull(studentList) || studentList.size() == 0)
        {
            throw new ServiceException("导入学生数据不能为空！");
        }
        int successNum = 0;
        int failureNum = 0;
        StringBuilder successMsg = new StringBuilder();
        StringBuilder failureMsg = new StringBuilder();
        for (XdStudent student : studentList)
        {
            try
            {
                if (StringUtils.isBlank(student.getStudentNo()) || StringUtils.isBlank(student.getRealName()))
                {
                    failureNum++;
                    failureMsg.append("<br/>").append(failureNum).append("、学号或姓名为空，已跳过");
                    continue;
                }
                // 学校名称转学校ID
                if (StringUtils.isNotBlank(student.getSchoolName()))
                {
                    XdSchool school = schoolMapper.selectXdSchoolBySchoolName(student.getSchoolName().trim());
                    if (StringUtils.isNull(school))
                    {
                        failureNum++;
                        failureMsg.append("<br/>").append(failureNum).append("、学校名称“").append(student.getSchoolName()).append("”在系统中不存在，已跳过");
                        continue;
                    }
                    student.setSchoolId(school.getSchoolId());
                }
                // 班级名称转班级ID
                if (StringUtils.isNotBlank(student.getClassName()))
                {
                    XdClass clazz = classMapper.selectXdClassByClassName(student.getClassName().trim());
                    if (StringUtils.isNull(clazz))
                    {
                        failureNum++;
                        failureMsg.append("<br/>").append(failureNum).append("、班级名称“").append(student.getClassName()).append("”在系统中不存在，已跳过");
                        continue;
                    }
                    student.setClassId(clazz.getClassId());
                }
                // 学校/班级为数据库必填字段，缺失时给出明确提示，避免直接抛 SQL 异常
                if (StringUtils.isNull(student.getSchoolId()))
                {
                    failureNum++;
                    failureMsg.append("<br/>").append(failureNum).append("、学号 ").append(student.getStudentNo()).append(" 导入失败：学校名称不能为空");
                    continue;
                }
                if (StringUtils.isNull(student.getClassId()))
                {
                    failureNum++;
                    failureMsg.append("<br/>").append(failureNum).append("、学号 ").append(student.getStudentNo()).append(" 导入失败：班级名称不能为空");
                    continue;
                }
                // 入学年份未填写时，按学号前 4 位年份推导（如 20260415006 → 2026-09-01）
                if (StringUtils.isNull(student.getEnrollYear()))
                {
                    Date enrollYear = resolveEnrollYear(student.getStudentNo());
                    if (StringUtils.isNull(enrollYear))
                    {
                        failureNum++;
                        failureMsg.append("<br/>").append(failureNum).append("、学号 ").append(student.getStudentNo())
                                .append(" 导入失败：缺少入学年份（请填写入学年份，或使用以 4 位年份开头的学号）");
                        continue;
                    }
                    student.setEnrollYear(enrollYear);
                }
                // 按学号判断是否已存在
                XdStudent exist = studentMapper.selectXdStudentByStudentNo(student.getStudentNo());
                if (StringUtils.isNull(exist))
                {
                    student.setCreateBy(operName);
                    student.setDelFlag("0");
                    if (StringUtils.isBlank(student.getStatus()))
                    {
                        student.setStatus("0");
                    }
                    this.insertXdStudent(student);
                    successNum++;
                    successMsg.append("<br/>").append(successNum).append("、学号 ").append(student.getStudentNo()).append(" 导入成功");
                }
                else if (updateSupport)
                {
                    student.setStudentId(exist.getStudentId());
                    student.setUpdateBy(operName);
                    this.updateXdStudent(student);
                    successNum++;
                    successMsg.append("<br/>").append(successNum).append("、学号 ").append(student.getStudentNo()).append(" 更新成功");
                }
                else
                {
                    failureNum++;
                    failureMsg.append("<br/>").append(failureNum).append("、学号 ").append(student.getStudentNo()).append(" 已存在，未做修改");
                }
            }
            catch (Exception e)
            {
                failureNum++;
                // 技术细节仅记录后台日志，前台只提示简短原因
                log.error("学号 " + student.getStudentNo() + " 导入失败", e);
                failureMsg.append("<br/>").append(failureNum).append("、学号 ").append(student.getStudentNo())
                        .append(" 导入失败：数据格式不正确或缺少必填项");
            }
        }
        if (failureNum > 0)
        {
            failureMsg.insert(0, "导入失败 " + failureNum + " 条，请联系管理员！");
            throw new ServiceException(failureMsg.toString());
        }
        successMsg.insert(0, "恭喜您，全部数据导入成功！共 " + successNum + " 条，数据如下：");
        return successMsg.toString();
    }

    /**
     * 按学号前 4 位推导入学年份（默认 9 月 1 日入学），无法识别时返回 null
     */
    private Date resolveEnrollYear(String studentNo)
    {
        if (StringUtils.isBlank(studentNo) || studentNo.length() < 4)
        {
            return null;
        }
        String prefix = studentNo.substring(0, 4);
        if (!prefix.matches("\\d{4}"))
        {
            return null;
        }
        int year = Integer.parseInt(prefix);
        int currentYear = Calendar.getInstance().get(Calendar.YEAR);
        if (year < 1900 || year > currentYear + 1)
        {
            return null;
        }
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, Calendar.SEPTEMBER, 1);
        return calendar.getTime();
    }
}
