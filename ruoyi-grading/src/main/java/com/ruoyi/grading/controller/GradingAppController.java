package com.ruoyi.grading.controller;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.github.pagehelper.PageInfo;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.grading.domain.XdAnswerDetail;
import com.ruoyi.grading.domain.XdAnswerSheet;
import com.ruoyi.grading.domain.XdClass;
import com.ruoyi.grading.domain.XdCourse;
import com.ruoyi.grading.domain.XdExam;
import com.ruoyi.grading.domain.XdExamCourse;
import com.ruoyi.grading.domain.XdExamScore;
import com.ruoyi.grading.domain.XdReviewGroup;
import com.ruoyi.grading.domain.XdReviewTask;
import com.ruoyi.grading.domain.XdSheetBlockImage;
import com.ruoyi.grading.domain.XdStudent;
import com.ruoyi.grading.domain.XdStudentExam;
import com.ruoyi.grading.domain.XdSubjectiveScore;
import com.ruoyi.grading.mapper.XdAnswerDetailMapper;
import com.ruoyi.grading.mapper.XdAnswerSheetMapper;
import com.ruoyi.grading.mapper.XdClassMapper;
import com.ruoyi.grading.mapper.XdCourseMapper;
import com.ruoyi.grading.mapper.XdExamCourseMapper;
import com.ruoyi.grading.mapper.XdExamMapper;
import com.ruoyi.grading.mapper.XdExamScoreMapper;
import com.ruoyi.grading.mapper.XdNoticeMapper;
import com.ruoyi.grading.mapper.XdReviewGroupMapper;
import com.ruoyi.grading.mapper.XdReviewNoticeMapper;
import com.ruoyi.grading.mapper.XdReviewTaskMapper;
import com.ruoyi.grading.mapper.XdSheetBlockImageMapper;
import com.ruoyi.grading.mapper.XdStudentExamMapper;
import com.ruoyi.grading.mapper.XdStudentMapper;
import com.ruoyi.grading.mapper.XdSubjectiveScoreMapper;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdAnswerSheetService;
import com.ruoyi.grading.service.IXdReviewService;
import com.ruoyi.grading.service.impl.OmrRecognitionService;

/**
 * 移动端接口。
 *
 * 对应 RuoYi-App 端的 /grading/app/* 调用：工作台、成绩分析、复核仲裁、答题卡异常认领。
 * 成绩分析数据取自成绩汇总表 xd_exam_score，与 PC 端「成绩录入与汇总」保持同一口径；
 * 复核仲裁数据取自 xd_review_task，与 PC 端「阅卷任务池」共用同一套结算逻辑。
 *
 * @author swz
 * @date 2026-10-28
 */
@RestController
@RequestMapping("/grading/app")
public class   GradingAppController extends BaseController
{
    @Autowired
    private XdExamScoreMapper examScoreMapper;

    @Autowired
    private XdExamCourseMapper examCourseMapper;

    @Autowired
    private XdClassMapper classMapper;

    @Autowired
    private XdStudentMapper studentMapper;

    @Autowired
    private XdAnswerSheetMapper answerSheetMapper;

    @Autowired
    private XdStudentExamMapper studentExamMapper;

    @Autowired
    private XdSubjectiveScoreMapper subjectiveScoreMapper;

    @Autowired
    private XdExamMapper examMapper;

    @Autowired
    private XdCourseMapper courseMapper;

    @Autowired
    private XdNoticeMapper noticeMapper;

    @Autowired
    private IXdReviewService reviewService;

    @Autowired
    private XdReviewGroupMapper reviewGroupMapper;

    @Autowired
    private XdReviewTaskMapper reviewTaskMapper;

    @Autowired
    private XdReviewNoticeMapper reviewNoticeMapper;

    @Autowired
    private XdSheetBlockImageMapper sheetBlockImageMapper;

    @Autowired
    private IXdAnswerSheetService answerSheetService;

    @Autowired
    private XdAnswerDetailMapper answerDetailMapper;

    @Autowired
    private OmrRecognitionService omrRecognitionService;

    @Autowired
    private GradingScopeService scopeService;

    /**
     * 教师工作台：KPI + 待处理阅卷任务 + 动态
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:list')")
    @GetMapping("/home")
    public AjaxResult home()
    {
        List<XdAnswerSheet> sheets = answerSheetMapper.selectXdAnswerSheetList(new XdAnswerSheet());
        // 已识别答题卡对应的学生考试ID，避免在与考试科目的双层循环里反复比较
        Set<Long> scannedStuExamIds = new HashSet<>();
        if (sheets != null)
        {
            for (XdAnswerSheet s : sheets)
            {
                if (s.getStuExamId() != null && "1".equals(s.getScanStatus()))
                {
                    scannedStuExamIds.add(s.getStuExamId());
                }
            }
        }

        // 教师只看本人所带班级的答题卡统计，管理员不限
        List<Long> limitClassIds = limitClassIds();
        Map<String, Object> sheetStats = answerSheetMapper.selectWorkbenchSheetStats(limitClassIds);
        int pendingRecognize = toInt(sheetStats == null ? null : sheetStats.get("pendingRecognize"));
        int recognizeFailed = toInt(sheetStats == null ? null : sheetStats.get("recognizeFailed"));
        int unmatched = toInt(sheetStats == null ? null : sheetStats.get("unmatched"));

        // 待评 / 待仲裁都取 status='0' 的任务，再按是否仲裁任务拆分（任务列表已按本人过滤）
        XdReviewTask taskCond = new XdReviewTask();
        taskCond.setStatus("0");
        List<XdReviewTask> pendingTasks = reviewService.selectTaskList(taskCond);
        int pendingReview = 0;
        int pendingArbitrate = 0;
        if (pendingTasks != null)
        {
            for (XdReviewTask task : pendingTasks)
            {
                if ("1".equals(task.getIsArbiter()))
                {
                    pendingArbitrate++;
                }
                else
                {
                    pendingReview++;
                }
            }
        }

        // 待确认主观题：AI 已出建议分但教师尚未确认终分
        int pendingRecheck = subjectiveScoreMapper.countPendingConfirm(limitClassIds);

        List<XdClass> classes = classMapper.selectXdClassList(new XdClass());

        // 一次性加载学生考试、学生班级、考试与科目名称，避免逐条查库导致工作台接口过慢
        Map<Long, List<XdStudentExam>> seByCourse = new HashMap<>();
        for (XdStudentExam se : studentExamMapper.selectXdStudentExamList(new XdStudentExam()))
        {
            seByCourse.computeIfAbsent(se.getExamCourseId(), k -> new ArrayList<>()).add(se);
        }
        Map<Long, Long> studentClassMap = new HashMap<>();
        for (XdStudent stu : studentMapper.selectXdStudentList(new XdStudent()))
        {
            if (stu.getStudentId() != null)
            {
                studentClassMap.put(stu.getStudentId(), stu.getClassId());
            }
        }
        Map<Long, String> examNameMap = new HashMap<>();
        for (XdExam exam : examMapper.selectXdExamList(new XdExam()))
        {
            examNameMap.put(exam.getExamId(), exam.getExamName());
        }
        Map<Long, String> courseNameMap = new HashMap<>();
        for (XdCourse course : courseMapper.selectXdCourseList(new XdCourse()))
        {
            courseNameMap.put(course.getCourseId(), course.getCourseName());
        }

        // 按考试科目聚合待阅任务（已识别份数 / 参考人数）
        List<Map<String, Object>> tasks = new ArrayList<>();
        for (XdExamCourse ec : examCourseMapper.selectXdExamCourseList(new XdExamCourse()))
        {
            List<XdStudentExam> seList = seByCourse.getOrDefault(ec.getExamCourseId(), new ArrayList<>());
            int total = seList.size();
            int done = 0;
            Set<Long> classIds = new HashSet<>();
            for (XdStudentExam se : seList)
            {
                if (se.getStuExamId() != null && scannedStuExamIds.contains(se.getStuExamId()))
                {
                    done++;
                }
                Long classId = se.getStudentId() == null ? null : studentClassMap.get(se.getStudentId());
                if (classId != null)
                {
                    classIds.add(classId);
                }
            }

            Map<String, Object> task = new LinkedHashMap<>();
            task.put("id", ec.getExamCourseId());
            task.put("sheetId", ec.getExamCourseId());
            task.put("examCourseId", ec.getExamCourseId());
            task.put("examName", examNameMap.getOrDefault(ec.getExamId(), ""));
            task.put("courseName", courseNameMap.getOrDefault(ec.getCourseId(), ""));
            task.put("className", classIds.isEmpty() ? "" : classIds.size() + " 个班级");
            task.put("done", done);
            task.put("total", total);
            tasks.add(task);
            if (tasks.size() >= 5)
            {
                break;
            }
        }

        List<Map<String, Object>> notices = buildNotices(pendingRecheck, unmatched, recognizeFailed);

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("pendingRecognize", pendingRecognize);
        data.put("recognizeFailed", recognizeFailed);
        data.put("unmatched", unmatched);
        data.put("pendingReview", pendingReview);
        data.put("pendingArbitrate", pendingArbitrate);
        data.put("pendingRecheck", pendingRecheck);
        data.put("classCount", classes.size());
        data.put("unreadNotice", notices.size());
        data.put("tasks", tasks);
        data.put("notices", notices);
        return success(data);
    }

    /** 组装消息中心数据：待复核提醒 + 识别失败 + 未匹配学生答题卡 + 系统公告 */
    private List<Map<String, Object>> buildNotices(int pendingRecheck, int unmatched, int recognizeFailed)
    {
        List<Map<String, Object>> notices = new ArrayList<>();
        SimpleDateFormat fmt = new SimpleDateFormat("MM-dd HH:mm");

        if (pendingRecheck > 0)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", "recheck");
            item.put("category", "recheck");
            item.put("icon", "checkbox-filled");
            item.put("tone", "warning");
            item.put("read", false);
            item.put("title", "有 " + pendingRecheck + " 份主观题待复核");
            item.put("desc", "点击进入复核队列处理");
            item.put("time", "现在");
            item.put("path", "/pages/review/recheck");
            item.put("tab", false);
            notices.add(item);
        }

        if (recognizeFailed > 0)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", "recognizeFailed");
            item.put("category", "abnormal");
            item.put("icon", "info-filled");
            item.put("tone", "danger");
            item.put("read", false);
            item.put("title", "有 " + recognizeFailed + " 张答题卡识别失败");
            item.put("desc", "请重新识别或人工核对答题卡");
            item.put("time", "现在");
            item.put("path", "/pages/scan/result?status=abnormal");
            item.put("tab", false);
            notices.add(item);
        }

        if (unmatched > 0)
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", "unmatched");
            item.put("category", "abnormal");
            item.put("icon", "camera-filled");
            item.put("tone", "warning");
            item.put("read", false);
            item.put("title", "有 " + unmatched + " 张答题卡未匹配学生");
            item.put("desc", "请核对考号识别结果或手工认领");
            item.put("time", "现在");
            item.put("path", "/pages/scan/result?status=unmatched");
            item.put("tab", false);
            notices.add(item);
        }

        // 管理员生成阅卷任务时按教师写入的分配通知
        for (Map<String, Object> row : reviewNoticeMapper.selectNoticesByTeacher(SecurityUtils.getUserId()))
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", "tasknotice-" + row.get("noticeId"));
            item.put("category", "task");
            item.put("icon", "compose");
            item.put("tone", "primary");
            item.put("read", false);
            item.put("title", row.get("title"));
            item.put("desc", row.get("content") == null ? "" : String.valueOf(row.get("content")));
            Object createTime = row.get("createTime");
            item.put("time", createTime instanceof Date ? fmt.format((Date) createTime) : "");
            item.put("path", "/pages/review/task");
            // 阅卷任务是 tabBar 页面，必须用 switchTab 打开
            item.put("tab", true);
            notices.add(item);
        }

        for (Map<String, Object> row : noticeMapper.selectPublishedNotices())
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", "notice-" + row.get("noticeId"));
            item.put("category", "notice");
            item.put("icon", "notification-filled");
            item.put("tone", "info");
            item.put("read", false);
            item.put("title", row.get("title"));
            item.put("desc", stripHtml(row.get("content")));
            Object createTime = row.get("createTime");
            item.put("time", createTime instanceof Date ? fmt.format((Date) createTime) : "");
            item.put("path", "/pages/notice/detail?noticeId=notice-" + row.get("noticeId"));
            item.put("tab", false);
            notices.add(item);
        }
        return notices;
    }

    /** 公告内容是富文本，列表只展示纯文本摘要 */
    private String stripHtml(Object html)
    {
        if (html == null)
        {
            return "";
        }
        // sys_notice.notice_content 为 longblob，MyBatis 返回 byte[]，需按 UTF-8 解码
        String text = html instanceof byte[] ? new String((byte[]) html, StandardCharsets.UTF_8) : String.valueOf(html);
        text = text.replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return text.length() > 80 ? text.substring(0, 80) + "..." : text;
    }

    /**
     * 消息详情：系统公告返回富文本，阅卷任务分配通知返回纯文本
     */
    @GetMapping("/notice/{noticeId}")
    public AjaxResult noticeDetail(@PathVariable String noticeId)
    {
        Long userId = SecurityUtils.getUserId();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        Map<String, Object> data = new LinkedHashMap<>();
        if (noticeId.startsWith("notice-"))
        {
            Long id = parseNoticeId(noticeId.substring("notice-".length()));
            Map<String, Object> row = id == null ? null : noticeMapper.selectPublishedNoticeById(id);
            if (row == null)
            {
                return AjaxResult.error("通知不存在或已撤回");
            }
            data.put("title", row.get("title"));
            Object content = row.get("content");
            data.put("content", content instanceof byte[]
                    ? new String((byte[]) content, StandardCharsets.UTF_8)
                    : (content == null ? "" : String.valueOf(content)));
            data.put("time", row.get("createTime") instanceof Date ? fmt.format((Date) row.get("createTime")) : "");
            data.put("category", "notice");
        }
        else if (noticeId.startsWith("tasknotice-"))
        {
            Long id = parseNoticeId(noticeId.substring("tasknotice-".length()));
            Map<String, Object> row = id == null ? null : reviewNoticeMapper.selectNoticeById(id, userId);
            if (row == null)
            {
                return AjaxResult.error("通知不存在或已删除");
            }
            data.put("title", row.get("title"));
            data.put("content", row.get("content") == null ? "" : String.valueOf(row.get("content")));
            data.put("time", row.get("createTime") instanceof Date ? fmt.format((Date) row.get("createTime")) : "");
            data.put("category", "task");
        }
        else
        {
            return AjaxResult.error("该消息为待办提醒，没有详情内容");
        }
        return AjaxResult.success(data);
    }

    /**
     * 删除通知：阅卷任务分配通知仅删除本人记录；系统公告仅管理员可删除
     */
    @DeleteMapping("/notice/{noticeId}")
    public AjaxResult deleteNoticeMessage(@PathVariable String noticeId)
    {
        Long userId = SecurityUtils.getUserId();
        if (noticeId.startsWith("tasknotice-"))
        {
            Long id = parseNoticeId(noticeId.substring("tasknotice-".length()));
            if (id == null)
            {
                return AjaxResult.error("通知不存在");
            }
            return reviewNoticeMapper.deleteNotice(id, userId) > 0
                    ? AjaxResult.success("已删除") : AjaxResult.error("通知不存在或已删除");
        }
        if (noticeId.startsWith("notice-"))
        {
            if (!SecurityUtils.getLoginUser().getUser().isAdmin())
            {
                return AjaxResult.error("仅管理员可删除系统公告");
            }
            Long id = parseNoticeId(noticeId.substring("notice-".length()));
            if (id == null)
            {
                return AjaxResult.error("通知不存在");
            }
            noticeMapper.deletePublishedNotice(id);
            noticeMapper.deleteNoticeRead(id);
            return AjaxResult.success("已删除");
        }
        return AjaxResult.error("该消息不可删除");
    }

    private Long parseNoticeId(String text)
    {
        try
        {
            return Long.valueOf(text);
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    /**
     * 成绩分析筛选项：考试科目与班级
     */
    @PreAuthorize("@ss.hasPermi('grading:examAnalysis:query')")
    @GetMapping("/analysis/classes")
    public AjaxResult classes()
    {
        List<Long> classScope = scopeService.classScope();
        List<Long> examCourseScope = scopeService.examCourseScope();
        List<Map<String, Object>> examCourses = new ArrayList<>();
        for (XdExamCourse ec : examCourseMapper.selectXdExamCourseList(new XdExamCourse()))
        {
            if (examCourseScope != null && !examCourseScope.contains(ec.getExamCourseId()))
            {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("examCourseId", ec.getExamCourseId());
            item.put("examCourseName", buildExamCourseName(ec));
            item.put("fullScore", ec.getFullScore());
            examCourses.add(item);
        }

        List<Map<String, Object>> classes = new ArrayList<>();
        for (XdClass c : classMapper.selectXdClassList(new XdClass()))
        {
            if (classScope != null && !classScope.contains(c.getClassId()))
            {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("classId", c.getClassId());
            item.put("className", c.getClassName());
            item.put("gradeId", c.getGradeId());
            classes.add(item);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("examCourses", examCourses);
        data.put("classes", classes);
        return success(data);
    }

    /**
     * 成绩分析详情：概览 + 等级分段 + 排名
     *
     * @param examCourseId 考试科目ID（可选）
     * @param classId      班级ID（可选）
     */
    @PreAuthorize("@ss.hasPermi('grading:examAnalysis:query')")
    @GetMapping("/analysis/detail")
    public AjaxResult detail(@RequestParam(value = "examCourseId", required = false) Long examCourseId,
                             @RequestParam(value = "classId", required = false) Long classId)
    {
        XdExamScore cond = new XdExamScore();
        cond.setExamCourseId(examCourseId);
        if (classId != null)
        {
            scopeService.assertMyClass(classId, "班级成绩");
        }
        scopeService.applyClassScope(cond);
        List<XdExamScore> scores = examScoreMapper.selectXdExamScoreList(cond);

        // 等级分段固定 A~E 顺序，缺失补 0
        Map<String, Integer> buckets = new LinkedHashMap<>();
        for (String level : new String[] {"A", "B", "C", "D", "E"})
        {
            buckets.put(level, 0);
        }

        List<Map<String, Object>> ranking = new ArrayList<>();
        int total = 0;
        int passCount = 0;
        int excellentCount = 0;
        BigDecimal sum = BigDecimal.ZERO;
        BigDecimal max = null;
        BigDecimal min = null;

        for (XdExamScore s : scores)
        {
            XdStudent student = s.getStudentId() == null ? null
                    : studentMapper.selectXdStudentByStudentId(s.getStudentId());
            if (classId != null && (student == null || !classId.equals(student.getClassId())))
            {
                continue;
            }
            total++;
            BigDecimal score = s.getTotalScore() == null ? BigDecimal.ZERO : s.getTotalScore();
            sum = sum.add(score);
            max = max == null || score.compareTo(max) > 0 ? score : max;
            min = min == null || score.compareTo(min) < 0 ? score : min;

            String level = s.getLevel() == null || s.getLevel().trim().isEmpty() ? "E" : s.getLevel().trim();
            buckets.merge(level, 1, Integer::sum);
            if (!"E".equals(level))
            {
                passCount++;
            }
            if ("A".equals(level))
            {
                excellentCount++;
            }

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("scoreId", s.getScoreId());
            row.put("studentId", s.getStudentId());
            row.put("studentNo", student == null ? null : student.getStudentNo());
            row.put("studentName", student == null ? null : student.getRealName());
            row.put("className", student == null ? null : student.getClassName());
            row.put("totalScore", score);
            row.put("classRank", s.getClassRank());
            row.put("level", level);
            ranking.add(row);
        }

        ranking.sort(Comparator.comparing(
                (Map<String, Object> r) -> (BigDecimal) r.get("totalScore")).reversed());
        for (int i = 0; i < ranking.size(); i++)
        {
            ranking.get(i).put("rank", i + 1);
        }
        if (ranking.size() > 50)
        {
            ranking = new ArrayList<>(ranking.subList(0, 50));
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("total", total);
        data.put("avgScore", total > 0 ? sum.divide(BigDecimal.valueOf(total), 1, RoundingMode.HALF_UP) : BigDecimal.ZERO);
        data.put("maxScore", max == null ? BigDecimal.ZERO : max);
        data.put("minScore", min == null ? BigDecimal.ZERO : min);
        data.put("passRate", rate(passCount, total));
        data.put("excellentRate", rate(excellentCount, total));

        List<Map<String, Object>> levelList = new ArrayList<>();
        for (Map.Entry<String, Integer> e : buckets.entrySet())
        {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("level", e.getKey());
            item.put("count", e.getValue());
            item.put("rate", rate(e.getValue(), total));
            levelList.add(item);
        }
        data.put("buckets", levelList);
        data.put("ranking", ranking);
        return success(data);
    }

    /** 教师数据范围：未带班教师返回 -1 占位，避免统计到全校数据 */
    private List<Long> limitClassIds()
    {
        if (!scopeService.limited())
        {
            return null;
        }
        List<Long> ids = new ArrayList<>(scopeService.myClassIds());
        if (ids.isEmpty())
        {
            ids.add(-1L);
        }
        return ids;
    }

    /** 统计值统一转为 int，避免数据库返回 Long/Decimal 差异 */
    private int toInt(Object value)
    {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private BigDecimal rate(int part, int total)
    {
        if (total <= 0)
        {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(part).divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP);
    }

    private String examName(Long examId)
    {
        if (examId == null)
        {
            return "";
        }
        XdExam exam = examMapper.selectXdExamByExamId(examId);
        return exam == null ? "" : exam.getExamName();
    }

    private String courseName(Long courseId)
    {
        if (courseId == null)
        {
            return "";
        }
        XdCourse course = courseMapper.selectXdCourseByCourseId(courseId);
        return course == null ? "" : course.getCourseName();
    }

    /** 该考试科目的参考班级概览（用于工作台任务副标题） */
    private String classCountOfExamCourse(List<XdStudentExam> seList)
    {
        Set<Long> classIds = new HashSet<>();
        for (XdStudentExam se : seList)
        {
            if (se.getStudentId() == null)
            {
                continue;
            }
            XdStudent stu = studentMapper.selectXdStudentByStudentId(se.getStudentId());
            if (stu != null && stu.getClassId() != null)
            {
                classIds.add(stu.getClassId());
            }
        }
        return classIds.isEmpty() ? "" : classIds.size() + " 个班级";
    }

    /** 考试科目显示名：考试名称 · 科目名称（XdExamCourse 本身没有 examCourseName 字段） */
    private String buildExamCourseName(XdExamCourse ec)
    {
        StringBuilder sb = new StringBuilder();
        if (ec.getExamName() != null && !ec.getExamName().trim().isEmpty())
        {
            sb.append(ec.getExamName().trim());
        }
        if (ec.getCourseName() != null && !ec.getCourseName().trim().isEmpty())
        {
            if (sb.length() > 0)
            {
                sb.append(" · ");
            }
            sb.append(ec.getCourseName().trim());
        }
        return sb.length() == 0 ? "考试科目 " + ec.getExamCourseId() : sb.toString();
    }

    /* ------------------------------------------------------------------
     * 复核与仲裁（数据源 xd_review_task，与 PC 端任务池同一套结算逻辑）
     * ------------------------------------------------------------------ */

    /**
     * 复核队列
     *
     * @param type arbiter=待仲裁任务；diff=双评分差超限（未生成仲裁任务）
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewTask:list')")
    @GetMapping("/review/recheck")
    public TableDataInfo recheck(@RequestParam(value = "type", required = false, defaultValue = "arbiter") String type)
    {
        startPage();
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<Long, XdReviewGroup> groupCache = new HashMap<>();
        List<XdReviewTask> source;

        if ("diff".equals(type))
        {
            XdReviewTask query = new XdReviewTask();
            query.setStatus("2");
            Set<String> seen = new HashSet<>();
            source = reviewService.selectTaskList(query);
            for (XdReviewTask task : source)
            {
                String key = task.getGroupId() + "-" + task.getSheetId();
                if (!seen.add(key))
                {
                    continue;
                }
                // 已经生成仲裁任务的不在「分差超限」里重复出现
                XdReviewTask arbiterQuery = new XdReviewTask();
                arbiterQuery.setGroupId(task.getGroupId());
                arbiterQuery.setSheetId(task.getSheetId());
                arbiterQuery.setIsArbiter("1");
                arbiterQuery.setStatus("0");
                if (!reviewService.selectTaskList(arbiterQuery).isEmpty())
                {
                    continue;
                }
                rows.add(recheckRow(task, null, groupCache, false));
            }
        }
        else
        {
            XdReviewTask query = new XdReviewTask();
            query.setIsArbiter("1");
            query.setStatus("0");
            source = reviewService.selectTaskList(query);
            for (XdReviewTask task : source)
            {
                rows.add(recheckRow(task, task.getTaskId(), groupCache, true));
            }
        }
        TableDataInfo table = getDataTable(rows);
        // rows 是二次组装的结果，总条数取自分页后的原始查询
        table.setTotal(new PageInfo<>(source).getTotal());
        return table;
    }

    /**
     * 移动端仲裁打分（必须填写理由）
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewTask:arbitrate')")
    @PostMapping("/review/arbitrate")
    public AjaxResult arbitrate(@RequestBody Map<String, Object> body)
    {
        Long taskId = toLong(body == null ? null : body.get("taskId"));
        BigDecimal score = toDecimal(body == null ? null : body.get("score"));
        String reason = body == null || body.get("reason") == null ? "" : String.valueOf(body.get("reason")).trim();
        if (taskId == null)
        {
            return error("请选择仲裁任务");
        }
        if (reason.isEmpty())
        {
            return error("请填写仲裁理由");
        }
        return success(reviewService.arbitrate(taskId, score, reason));
    }

    /**
     * 移动端待阅卷任务：仅本人、仅普通评卷任务，按匿名密号展示
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewTask:list')")
    @GetMapping("/review/tasks")
    public TableDataInfo reviewTasks(@RequestParam(value = "status", required = false, defaultValue = "0") String status)
    {
        startPage();
        XdReviewTask query = new XdReviewTask();
        if ("1".equals(status))
        {
            // 已完成：已评（多轮未结算）与已结算都算完成
            query.setStatusList(Arrays.asList("1", "3"));
        }
        else
        {
            query.setStatus(status);
        }
        // 仲裁任务在「复核与仲裁」中处理，普通阅卷列表只取非仲裁任务
        query.setIsArbiter("0");
        List<XdReviewTask> tasks = reviewService.selectTaskList(query);

        List<Map<String, Object>> rows = new ArrayList<>();
        Map<Long, XdReviewGroup> groupCache = new HashMap<>();
        if (tasks != null)
        {
            for (XdReviewTask task : tasks)
            {
                if ("1".equals(task.getIsArbiter()))
                {
                    continue;
                }
                XdReviewGroup group = groupCache.get(task.getGroupId());
                if (group == null)
                {
                    group = reviewGroupMapper.selectXdReviewGroupByGroupId(task.getGroupId());
                    if (group != null)
                    {
                        groupCache.put(group.getGroupId(), group);
                    }
                }
                Map<String, Object> row = new HashMap<>();
                row.put("taskId", task.getTaskId());
                row.put("groupId", task.getGroupId());
                row.put("sheetId", task.getSheetId());
                row.put("anonNo", task.getAnonNo());
                row.put("reviewRound", task.getReviewRound());
                row.put("score", task.getScore());
                row.put("groupName", group == null ? "未命名题组" : group.getGroupName());
                row.put("fullScore", resolveFullScore(group, task.getSheetId()));
                rows.add(row);
            }
        }
        TableDataInfo table = getDataTable(rows);
        table.setTotal(new PageInfo<>(tasks).getTotal());
        return table;
    }

    /**
     * 移动端阅卷题块：按任务只返回该题组对应的切割图，教师看不到整张答题卡
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewTask:list')")
    @GetMapping("/review/blocks")
    public AjaxResult reviewBlocks(@RequestParam("taskId") Long taskId)
    {
        XdReviewTask task = reviewTaskMapper.selectXdReviewTaskByTaskId(taskId);
        if (task == null)
        {
            return error("阅卷任务不存在");
        }
        Long userId = SecurityUtils.getUserId();
        if (!SecurityUtils.isAdmin(userId) && !userId.equals(task.getTeacherId()))
        {
            return error("无权查看该阅卷任务");
        }
        XdReviewGroup group = reviewGroupMapper.selectXdReviewGroupByGroupId(task.getGroupId());
        return success(listTaskBlocks(group, task.getSheetId()));
    }

    /**
     * 取任务对应的切割图：优先按题组题号过滤，其次按起始/结束题号过滤。
     * 题组未配置任何范围时退回该答题卡全部切割图，避免教师端空白无法评阅。
     */
    private List<XdSheetBlockImage> listTaskBlocks(XdReviewGroup group, Long sheetId)
    {
        XdSheetBlockImage blockQuery = new XdSheetBlockImage();
        blockQuery.setSheetId(sheetId);
        List<XdSheetBlockImage> blocks = sheetBlockImageMapper.selectXdSheetBlockImageList(blockQuery);
        List<XdSheetBlockImage> result = new ArrayList<>();
        if (blocks == null)
        {
            return result;
        }
        Set<Long> questionIds = new HashSet<>();
        if (group != null && group.getQuestionIds() != null)
        {
            for (String part : group.getQuestionIds().split("[^0-9]+"))
            {
                if (!part.isEmpty())
                {
                    questionIds.add(Long.valueOf(part));
                }
            }
        }
        // 起始/结束题号为 0 或空视为未配置
        boolean useRange = questionIds.isEmpty() && group != null
                && group.getStartNo() != null && group.getEndNo() != null
                && group.getStartNo() > 0 && group.getEndNo() >= group.getStartNo();
        for (XdSheetBlockImage block : blocks)
        {
            if (!questionIds.isEmpty())
            {
                if (questionIds.contains(block.getQuestionId()))
                {
                    result.add(block);
                }
            }
            else if (useRange)
            {
                int no = block.getBlockNo() == null ? 0 : block.getBlockNo();
                if (no >= group.getStartNo() && no <= group.getEndNo())
                {
                    result.add(block);
                }
            }
            else
            {
                result.add(block);
            }
        }
        // 配置的题号范围内没有切割图时退回全部题块，避免教师端空白无法评阅
        if (result.isEmpty())
        {
            return blocks;
        }
        return result;
    }

    /**
     * 题组满分：已配置时直接用；未配置（空或 0）时按本题块满分汇总，
     * 保证移动端能显示满分并正常提交，避免题组漏填满分导致阅卷卡住。
     */
    private BigDecimal resolveFullScore(XdReviewGroup group, Long sheetId)
    {
        if (group == null)
        {
            return null;
        }
        if (group.getFullScore() != null && group.getFullScore().compareTo(BigDecimal.ZERO) > 0)
        {
            return group.getFullScore();
        }
        BigDecimal total = BigDecimal.ZERO;
        for (XdSheetBlockImage block : listTaskBlocks(group, sheetId))
        {
            if (block.getFullScore() != null)
            {
                total = total.add(block.getFullScore());
            }
        }
        return total.compareTo(BigDecimal.ZERO) > 0 ? total : group.getFullScore();
    }

    /**
     * 移动端提交阅卷分数
     */
    @PreAuthorize("@ss.hasPermi('grading:reviewTask:submit')")
    @PostMapping("/review/submit")
    public AjaxResult reviewSubmit(@RequestBody Map<String, Object> body)
    {
        Long taskId = toLong(body == null ? null : body.get("taskId"));
        BigDecimal score = toDecimal(body == null ? null : body.get("score"));
        if (taskId == null)
        {
            return error("请选择阅卷任务");
        }
        if (score == null)
        {
            return error("请输入分数");
        }
        return success(reviewService.submitScore(taskId, score));
    }

    /** 组装复核队列行 */
    private Map<String, Object> recheckRow(XdReviewTask task, Long taskId,
            Map<Long, XdReviewGroup> groupCache, boolean canArbitrate)
    {
        XdReviewGroup group = groupCache.get(task.getGroupId());
        if (group == null)
        {
            group = reviewGroupMapper.selectXdReviewGroupByGroupId(task.getGroupId());
            if (group != null)
            {
                groupCache.put(group.getGroupId(), group);
            }
        }

        XdReviewTask roundsQuery = new XdReviewTask();
        roundsQuery.setGroupId(task.getGroupId());
        roundsQuery.setSheetId(task.getSheetId());
        List<Map<String, Object>> rounds = new ArrayList<>();
        for (XdReviewTask round : reviewService.selectTaskList(roundsQuery))
        {
            if (!"0".equals(round.getIsArbiter()))
            {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("round", round.getReviewRound());
            item.put("score", round.getScore());
            item.put("teacherName", round.getTeacherName());
            rounds.add(item);
        }

        Map<String, Object> row = new LinkedHashMap<>();
        row.put("taskId", taskId);
        row.put("groupId", task.getGroupId());
        row.put("groupName", group == null ? "" : group.getGroupName());
        row.put("fullScore", group == null ? null : group.getFullScore());
        row.put("errorValue", group == null ? null : group.getErrorValue());
        row.put("sheetId", task.getSheetId());
        // 背靠背阅卷：任务列表只暴露匿名密号，不返回学生姓名/学号
        row.put("anonNo", task.getAnonNo());
        row.put("reviewRound", task.getReviewRound());
        row.put("score", task.getScore());
        row.put("scoreDiff", task.getScoreDiff());
        row.put("status", task.getStatus());
        row.put("rounds", rounds);
        row.put("canArbitrate", canArbitrate);
        return row;
    }

    /* ------------------------------------------------------------------
     * 答题卡异常认领（待认领 / 异常卷）
     * ------------------------------------------------------------------ */

    /**
     * 答题卡识别明细（移动端识别核对页：原图 + 逐题识别结果）
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:query')")
    @GetMapping("/sheet/detail/{sheetId}")
    public AjaxResult sheetDetail(@PathVariable("sheetId") Long sheetId)
    {
        scopeService.assertSheet(sheetId);
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null)
        {
            return error("答题卡不存在");
        }
        XdAnswerDetail cond = new XdAnswerDetail();
        cond.setSheetId(sheetId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sheet", sheet);
        data.put("details", answerDetailMapper.selectXdAnswerDetailList(cond));
        return success(data);
    }

    /**
     * 移动端重新识别客观题
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:edit')")
    @PostMapping("/sheet/recognize/{sheetId}")
    public AjaxResult recognizeSheet(@PathVariable("sheetId") Long sheetId,
            @RequestParam(value = "examCourseId", required = false) Long examCourseId)
    {
        scopeService.assertSheet(sheetId);
        try
        {
            return success(omrRecognitionService.recognize(sheetId, examCourseId));
        }
        catch (RuntimeException e)
        {
            String msg = e.getMessage();
            return error(msg == null || msg.trim().isEmpty() ? "客观题识别失败，请稍后重试" : msg);
        }
    }

    /**
     * 异常答题卡队列
     *
     * @param examCourseId 考试科目ID（可选）
     * @param status       all / unmatched（未匹配学生）/ abnormal（异常卷）
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:list')")
    @GetMapping("/sheet/failed")
    public TableDataInfo failedSheets(@RequestParam(value = "examCourseId", required = false) Long examCourseId,
            @RequestParam(value = "status", required = false, defaultValue = "all") String status)
    {
        startPage();
        if (examCourseId != null)
        {
            scopeService.assertExamCourse(examCourseId, "考试科目");
        }
        List<XdAnswerSheet> sheets = answerSheetMapper.selectFailedSheets(examCourseId, status,
                scopeService.classScope(), scopeService.limited() ? getUsername() : null);
        List<Map<String, Object>> rows = new ArrayList<>();
        for (XdAnswerSheet sheet : sheets)
        {
            boolean unmatched = sheet.getStudentId() == null;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("sheetId", sheet.getSheetId());
            row.put("stuExamId", sheet.getStuExamId());
            row.put("studentId", sheet.getStudentId());
            row.put("imageUrl", sheet.getImageUrl());
            row.put("scanStatus", sheet.getScanStatus());
            row.put("abnormalType", sheet.getAbnormalType());
            row.put("abnormalRemark", sheet.getAbnormalRemark());
            row.put("scanTime", sheet.getScanTime());
            row.put("failedType", unmatched ? "unmatched" : "abnormal");
            rows.add(row);
        }
        TableDataInfo table = getDataTable(rows);
        table.setTotal(new PageInfo<>(sheets).getTotal());
        return table;
    }

    /**
     * 手工认领：把答题卡绑定到某条参考记录（同时清除异常标记）
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:edit')")
    @PostMapping("/sheet/bind")
    public AjaxResult bindSheet(@RequestBody Map<String, Object> body)
    {
        Long sheetId = toLong(body == null ? null : body.get("sheetId"));
        Long stuExamId = toLong(body == null ? null : body.get("stuExamId"));
        if (sheetId == null || stuExamId == null)
        {
            return error("请选择答题卡与考生");
        }
        XdAnswerSheet sheet = answerSheetMapper.selectXdAnswerSheetBySheetId(sheetId);
        if (sheet == null)
        {
            return error("答题卡不存在");
        }
        scopeService.assertSheet(sheetId);
        XdStudentExam studentExam = studentExamMapper.selectXdStudentExamByStuExamId(stuExamId);
        if (studentExam == null || studentExam.getStudentId() == null)
        {
            return error("考生参考记录不存在");
        }
        scopeService.assertStudent(studentExam.getStudentId(), "考生");

        XdAnswerSheet upd = new XdAnswerSheet();
        upd.setSheetId(sheetId);
        upd.setStuExamId(stuExamId);
        upd.setStudentId(studentExam.getStudentId());
        upd.setAbnormalType("0");
        upd.setUpdateBy(getUsername());
        upd.setUpdateTime(new Date());
        answerSheetMapper.updateXdAnswerSheet(upd);

        XdStudent student = studentMapper.selectXdStudentByStudentId(studentExam.getStudentId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("sheetId", sheetId);
        data.put("stuExamId", stuExamId);
        data.put("studentId", studentExam.getStudentId());
        data.put("studentName", student == null ? null : student.getRealName());
        return success(data);
    }

    /**
     * 移动端标记异常卷：缺考 / 空白 / 多涂 / 错页 / 重复卷 / 模糊
     */
    @PreAuthorize("@ss.hasPermi('grading:answerSheet:edit')")
    @PostMapping("/sheet/abnormal")
    public AjaxResult markAbnormal(@RequestBody Map<String, Object> body)
    {
        Long sheetId = toLong(body == null ? null : body.get("sheetId"));
        if (sheetId == null)
        {
            return error("请选择答题卡");
        }
        scopeService.assertSheet(sheetId);
        String type = body.get("abnormalType") == null ? "0" : String.valueOf(body.get("abnormalType"));
        String remark = body.get("remark") == null ? null : String.valueOf(body.get("remark"));
        return toAjax(answerSheetService.updateAbnormal(new Long[] {sheetId}, type, remark));
    }

    /**
     * 认领候选人搜索：只在该考试科目的参考名单中按学号/姓名匹配
     */
    @PreAuthorize("@ss.hasPermi('grading:student:query')")
    @GetMapping("/students")
    public AjaxResult searchStudents(@RequestParam(value = "examCourseId") Long examCourseId,
            @RequestParam(value = "keyword", required = false) String keyword)
    {
        scopeService.assertExamCourse(examCourseId, "考试科目");
        String kw = keyword == null ? "" : keyword.trim();
        List<Map<String, Object>> rows = new ArrayList<>();
        XdStudentExam cond = new XdStudentExam();
        cond.setExamCourseId(examCourseId);
        for (XdStudentExam se : studentExamMapper.selectXdStudentExamList(cond))
        {
            XdStudent student = se.getStudentId() == null ? null
                    : studentMapper.selectXdStudentByStudentId(se.getStudentId());
            if (student == null)
            {
                continue;
            }
            if (!kw.isEmpty()
                    && !containsIgnoreCase(student.getStudentNo(), kw)
                    && !containsIgnoreCase(student.getRealName(), kw))
            {
                continue;
            }
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("stuExamId", se.getStuExamId());
            row.put("studentId", student.getStudentId());
            row.put("studentNo", student.getStudentNo());
            row.put("realName", student.getRealName());
            row.put("className", student.getClassName());
            rows.add(row);
            if (rows.size() >= 50)
            {
                break;
            }
        }
        return success(rows);
    }

    private boolean containsIgnoreCase(String text, String keyword)
    {
        return text != null && text.toLowerCase().contains(keyword.toLowerCase());
    }

    private Long toLong(Object value)
    {
        if (value == null || String.valueOf(value).trim().isEmpty())
        {
            return null;
        }
        try
        {
            return Long.valueOf(String.valueOf(value).trim());
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }

    private BigDecimal toDecimal(Object value)
    {
        if (value == null || String.valueOf(value).trim().isEmpty())
        {
            return null;
        }
        try
        {
            return new BigDecimal(String.valueOf(value).trim());
        }
        catch (NumberFormatException e)
        {
            return null;
        }
    }
}
