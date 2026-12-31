package com.ruoyi.grading.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import com.ruoyi.common.core.domain.BaseEntity;
import com.ruoyi.common.core.domain.entity.SysRole;
import com.ruoyi.common.core.domain.model.LoginUser;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.grading.domain.XdAnswerDetail;
import com.ruoyi.grading.domain.XdAnswerSheet;
import com.ruoyi.grading.domain.XdClass;
import com.ruoyi.grading.domain.XdClassCourse;
import com.ruoyi.grading.domain.XdExamScore;
import com.ruoyi.grading.domain.XdScoreReview;
import com.ruoyi.grading.domain.XdStudent;
import com.ruoyi.grading.domain.XdSubjectiveScore;
import com.ruoyi.grading.domain.XdTeacher;
import com.ruoyi.grading.mapper.XdAnswerDetailMapper;
import com.ruoyi.grading.mapper.XdAnswerSheetMapper;
import com.ruoyi.grading.mapper.XdClassCourseMapper;
import com.ruoyi.grading.mapper.XdClassMapper;
import com.ruoyi.grading.mapper.XdExamScoreMapper;
import com.ruoyi.grading.mapper.XdReviewGroupMapper;
import com.ruoyi.grading.mapper.XdScoreReviewMapper;
import com.ruoyi.grading.mapper.XdStudentExamMapper;
import com.ruoyi.grading.mapper.XdStudentMapper;
import com.ruoyi.grading.mapper.XdSubjectiveScoreMapper;
import com.ruoyi.grading.mapper.XdTeacherMapper;

/**
 * 教师数据范围与归属校验
 *
 * 只有持有 teacher（阅卷教师）或 review_leader（复核组长）角色的账号才受限制；
 * 超级管理员、教务管理员不受影响。限制规则：
 *   - 阅卷教师：本人所带班级（班主任 or 任课）的数据才可查看/操作
 *   - 复核组长：本人负责的考试科目（题组仲裁人）及其学生班级数据
 *   - 本人创建的数据（如未匹配学生的答题卡）仍可见
 *
 * @author swz
 * @date 2026-11-02
 */
@Component
public class GradingScopeService
{
    /** 阅卷教师角色标识 */
    public static final String ROLE_TEACHER = "teacher";

    /** 复核组长角色标识 */
    public static final String ROLE_LEADER = "review_leader";

    /** 数据范围参数名：班级ID */
    public static final String PARAM_CLASS_IDS = "limitClassIds";

    /** 数据范围参数名：考试科目ID */
    public static final String PARAM_EXAM_COURSE_IDS = "limitExamCourseIds";

    /** 数据范围参数名：当前用户名（用于本人创建的未匹配答题卡） */
    public static final String PARAM_SCOPE_USERNAME = "scopeUsername";

    @Autowired
    private XdTeacherMapper teacherMapper;

    @Autowired
    private XdClassMapper classMapper;

    @Autowired
    private XdClassCourseMapper classCourseMapper;

    @Autowired
    private XdReviewGroupMapper reviewGroupMapper;

    @Autowired
    private XdStudentExamMapper studentExamMapper;

    @Autowired
    private XdStudentMapper studentMapper;

    @Autowired
    private XdAnswerSheetMapper answerSheetMapper;

    @Autowired
    private XdAnswerDetailMapper answerDetailMapper;

    @Autowired
    private XdSubjectiveScoreMapper subjectiveScoreMapper;

    @Autowired
    private XdScoreReviewMapper scoreReviewMapper;

    @Autowired
    private XdExamScoreMapper examScoreMapper;

    /** 当前账号是否受数据范围限制 */
    public boolean limited()
    {
        return isTeacher() || isLeader();
    }

    /** 当前账号是否阅卷教师 */
    public boolean isTeacher()
    {
        return hasRole(ROLE_TEACHER);
    }

    /** 当前账号是否复核组长 */
    public boolean isLeader()
    {
        return hasRole(ROLE_LEADER);
    }

    private boolean hasRole(String roleKey)
    {
        try
        {
            Long userId = SecurityUtils.getUserId();
            if (userId == null || userId == 1L)
            {
                return false;
            }
            LoginUser loginUser = SecurityUtils.getLoginUser();
            List<SysRole> roles = loginUser.getUser() == null ? null : loginUser.getUser().getRoles();
            if (roles == null)
            {
                return false;
            }
            for (SysRole role : roles)
            {
                if (role != null && roleKey.equals(role.getRoleKey()))
                {
                    return true;
                }
            }
            return false;
        }
        catch (Exception e)
        {
            return false;
        }
    }

    /** 当前登录账号对应的教师ID，没有教师档案则为 null */
    public Long teacherId()
    {
        Long userId = SecurityUtils.getUserId();
        if (userId == null)
        {
            return null;
        }
        XdTeacher cond = new XdTeacher();
        cond.setUserId(userId);
        List<XdTeacher> list = teacherMapper.selectXdTeacherList(cond);
        if (list == null || list.isEmpty())
        {
            return null;
        }
        return list.get(0).getTeacherId();
    }

    /** 当前教师所带的班级ID（班主任 + 任课；组长额外包含负责考试科目的学生班级） */
    public Set<Long> myClassIds()
    {
        Set<Long> ids = new HashSet<>();
        Long tid = teacherId();
        if (tid == null)
        {
            return ids;
        }
        if (isTeacher())
        {
            ids.addAll(teacherClassIds(tid));
        }
        if (isLeader())
        {
            List<Long> examCourseIds = leaderExamCourseIds(tid);
            if (!examCourseIds.isEmpty())
            {
                ids.addAll(studentExamMapper.selectClassIdsByExamCourseIds(examCourseIds));
            }
        }
        return ids;
    }

    /** 当前账号负责的考试科目ID（教师取所带班级参与的考试科目，组长取担任仲裁人的考试科目） */
    public Set<Long> myExamCourseIds()
    {
        Set<Long> ids = new HashSet<>();
        Long tid = teacherId();
        if (tid == null)
        {
            return ids;
        }
        if (isTeacher())
        {
            Set<Long> classIds = teacherClassIds(tid);
            if (!classIds.isEmpty())
            {
                ids.addAll(studentExamMapper.selectExamCourseIdsByClassIds(new ArrayList<>(classIds)));
            }
        }
        if (isLeader())
        {
            ids.addAll(leaderExamCourseIds(tid));
        }
        return ids;
    }

    /** 列表查询的班级范围；返回 null 表示不限制，空范围用 -1 占位 */
    public List<Long> classScope()
    {
        if (!limited())
        {
            return null;
        }
        Set<Long> ids = myClassIds();
        if (ids.isEmpty())
        {
            return List.of(-1L);
        }
        return new ArrayList<>(ids);
    }

    /** 列表查询的考试科目范围；返回 null 表示不限制，空范围用 -1 占位 */
    public List<Long> examCourseScope()
    {
        if (!limited())
        {
            return null;
        }
        Set<Long> ids = myExamCourseIds();
        if (ids.isEmpty())
        {
            return List.of(-1L);
        }
        return new ArrayList<>(ids);
    }

    /** 给列表查询注入班级数据范围（答题卡、作答明细、主观题、复核、成绩、班级/学生） */
    public void applyClassScope(BaseEntity query)
    {
        if (!limited() || query == null)
        {
            return;
        }
        query.getParams().put(PARAM_CLASS_IDS, classScope());
        query.getParams().put(PARAM_SCOPE_USERNAME, SecurityUtils.getUsername());
    }

    /** 给列表查询注入班级数据范围，并与指定班级取交集（范围外直接置空） */
    @SuppressWarnings("unchecked")
    public void applyClassScope(BaseEntity query, Long classId)
    {
        applyClassScope(query);
        if (classId == null || query == null)
        {
            return;
        }
        Object exist = query.getParams().get(PARAM_CLASS_IDS);
        if (exist instanceof Collection)
        {
            Collection<Long> scope = (Collection<Long>) exist;
            if (!scope.contains(classId))
            {
                query.getParams().put(PARAM_CLASS_IDS, List.of(-1L));
                return;
            }
        }
        query.getParams().put(PARAM_CLASS_IDS, new ArrayList<>(List.of(classId)));
    }

    /** 给列表查询注入考试科目数据范围（阅卷题组） */
    public void applyExamCourseScope(BaseEntity query)
    {
        if (!limited() || query == null)
        {
            return;
        }
        query.getParams().put(PARAM_EXAM_COURSE_IDS, examCourseScope());
    }

    /** 是否本人创建 */
    public boolean isCreator(String createBy)
    {
        if (!limited())
        {
            return true;
        }
        String me = SecurityUtils.getUsername();
        return StringUtils.isNotEmpty(createBy) && createBy.equals(me);
    }

    /** 校验：只能操作本人创建的数据 */
    public void assertCreator(String createBy, String what)
    {
        if (!isCreator(createBy))
        {
            throw new ServiceException("只能操作自己创建的" + what);
        }
    }

    /** 校验：只能操作自己所带班级的数据 */
    public void assertMyClass(Long classId, String what)
    {
        if (!limited())
        {
            return;
        }
        if (classId == null || !myClassIds().contains(classId))
        {
            throw new ServiceException("只能操作自己所带班级的" + what);
        }
    }

    /** 批量校验：只能操作自己所带班级的数据 */
    public void assertMyClasses(Collection<Long> classIds, String what)
    {
        if (!limited())
        {
            return;
        }
        Set<Long> mine = myClassIds();
        for (Long classId : classIds)
        {
            if (classId == null || !mine.contains(classId))
            {
                throw new ServiceException("只能操作自己所带班级的" + what);
            }
        }
    }

    /** 校验：只能操作本人负责的考试科目 */
    public void assertExamCourse(Long examCourseId, String what)
    {
        if (!limited())
        {
            return;
        }
        if (examCourseId == null || !myExamCourseIds().contains(examCourseId))
        {
            throw new ServiceException("只能操作本人负责的" + what);
        }
    }

    /** 校验：只能操作本人/本人班级学生的数据 */
    public void assertStudent(Long studentId, String what)
    {
        if (!limited())
        {
            return;
        }
        assertMyClass(studentClassId(studentId), what);
    }

    /** 校验：只能操作本人班级学生的答题卡 */
    public void assertSheet(Long sheetId)
    {
        if (!limited())
        {
            return;
        }
        if (sheetId == null)
        {
            throw new ServiceException("缺少答题卡信息");
        }
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null)
        {
            throw new ServiceException("答题卡不存在或已删除");
        }
        // 扫描上传的未匹配答题卡按创建人放行
        if (isCreator(sheet.getCreateBy()))
        {
            return;
        }
        assertMyClass(studentClassId(sheet.getStudentId()), "答题卡");
    }

    /** 校验：只能操作本人班级学生的作答明细 */
    public void assertAnswerDetail(Long detailId)
    {
        if (!limited())
        {
            return;
        }
        if (detailId == null)
        {
            throw new ServiceException("缺少作答明细信息");
        }
        XdAnswerDetail detail = answerDetailMapper.selectXdAnswerDetailByDetailId(detailId);
        if (detail == null)
        {
            throw new ServiceException("作答明细不存在或已删除");
        }
        assertSheet(detail.getSheetId());
    }

    /** 校验：只能操作本人班级学生的主观题评分 */
    public void assertSubjective(Long subjectiveId)
    {
        if (!limited())
        {
            return;
        }
        if (subjectiveId == null)
        {
            throw new ServiceException("缺少主观题评分信息");
        }
        XdSubjectiveScore score = subjectiveScoreMapper.selectXdSubjectiveScoreBySubjectiveId(subjectiveId);
        if (score == null)
        {
            throw new ServiceException("主观题评分记录不存在或已删除");
        }
        assertSheet(score.getSheetId());
    }

    /** 校验：只能操作本人班级学生的评分复核记录 */
    public void assertScoreReview(Long reviewId)
    {
        if (!limited())
        {
            return;
        }
        if (reviewId == null)
        {
            throw new ServiceException("缺少评分复核记录信息");
        }
        XdScoreReview review = scoreReviewMapper.selectXdScoreReviewByReviewId(reviewId);
        if (review == null)
        {
            throw new ServiceException("评分复核记录不存在或已删除");
        }
        assertSubjective(review.getSubjectiveId());
    }

    /** 校验：只能操作本人班级学生的成绩 */
    public void assertExamScore(Long scoreId)
    {
        if (!limited())
        {
            return;
        }
        if (scoreId == null)
        {
            throw new ServiceException("缺少成绩信息");
        }
        XdExamScore score = examScoreMapper.selectXdExamScoreByScoreId(scoreId);
        if (score == null)
        {
            throw new ServiceException("成绩记录不存在或已删除");
        }
        assertMyClass(studentClassId(score.getStudentId()), "成绩");
    }

    /** 校验：只能操作本人创建的数据；创建人为空时视为无主数据，同样不允许 */
    public void assertOwned(String createBy, String what)
    {
        if (!limited())
        {
            return;
        }
        if (!isCreator(createBy))
        {
            throw new ServiceException("只能操作自己创建的" + what + "（该数据创建人：" + (StringUtils.isEmpty(createBy) ? "未知" : createBy) + "）");
        }
    }

    /** 教师本人所带班级 */
    private Set<Long> teacherClassIds(Long tid)
    {
        Set<Long> ids = new HashSet<>();
        XdClass classCond = new XdClass();
        classCond.setHeadteacherId(tid);
        List<XdClass> classes = classMapper.selectXdClassList(classCond);
        if (classes != null)
        {
            for (XdClass one : classes)
            {
                if (one.getClassId() != null)
                {
                    ids.add(one.getClassId());
                }
            }
        }
        XdClassCourse ccCond = new XdClassCourse();
        ccCond.setTeacherId(tid);
        List<XdClassCourse> courses = classCourseMapper.selectXdClassCourseList(ccCond);
        if (courses != null)
        {
            for (XdClassCourse one : courses)
            {
                if (one.getClassId() != null)
                {
                    ids.add(one.getClassId());
                }
            }
        }
        return ids;
    }

    /** 组长负责的考试科目（题组仲裁人） */
    private List<Long> leaderExamCourseIds(Long tid)
    {
        List<Long> ids = reviewGroupMapper.selectExamCourseIdsByArbiter(tid);
        return ids == null ? new ArrayList<>() : ids;
    }

    /** 学生所属班级ID */
    private Long studentClassId(Long studentId)
    {
        if (studentId == null)
        {
            return null;
        }
        XdStudent student = studentMapper.selectXdStudentByStudentId(studentId);
        return student == null ? null : student.getClassId();
    }
}
