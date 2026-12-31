package com.ruoyi.grading.service.impl;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.DateUtils;
import com.ruoyi.common.utils.SecurityUtils;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.grading.domain.XdAnswerSheet;
import com.ruoyi.grading.domain.XdQuestion;
import com.ruoyi.grading.domain.XdReviewGroup;
import com.ruoyi.grading.domain.XdReviewTask;
import com.ruoyi.grading.domain.XdSubjectiveScore;
import com.ruoyi.grading.domain.XdSubjectiveScoreDetail;
import com.ruoyi.grading.mapper.XdAnswerSheetMapper;
import com.ruoyi.grading.mapper.XdQuestionMapper;
import com.ruoyi.grading.mapper.XdReviewGroupMapper;
import com.ruoyi.grading.mapper.XdReviewNoticeMapper;
import com.ruoyi.grading.mapper.XdReviewTaskMapper;
import com.ruoyi.grading.mapper.XdSubjectiveScoreDetailMapper;
import com.ruoyi.grading.mapper.XdSubjectiveScoreMapper;
import com.ruoyi.grading.service.GradingScopeService;
import com.ruoyi.grading.service.IXdReviewService;
import com.ruoyi.grading.service.IXdSheetBlockService;

/**
 * 阅卷分工与评分Service业务层处理
 *
 * 流程说明：
 * 1. 题组配置好评阅模式（1单评 2双评 3多评）、阅卷教师与允许误差；
 * 2. generateTasks 为每张有效答题卡按轮次生成任务，教师按轮次轮转分配；
 * 3. submitScore 提交单轮分数，全部轮次评完后自动结算：
 *    分差在允许误差内取平均分作为终分，超差则转仲裁；
 * 4. arbitrate 仲裁打分，仲裁分直接作为终分。
 *
 * @author swz
 * @date 2026-10-28
 */
@Service
public class XdReviewServiceImpl implements IXdReviewService
{
    /** 任务状态：待评 */
    private static final String TASK_PENDING = "0";

    /** 任务状态：已评 */
    private static final String TASK_REVIEWED = "1";

    /** 任务状态：仲裁中 */
    private static final String TASK_ARBITRATING = "2";

    /** 任务状态：已结算 */
    private static final String TASK_SETTLED = "3";

    /** 题组状态：进行中 */
    private static final String GROUP_REVIEWING = "1";

    /** 题组状态：已完成 */
    private static final String GROUP_FINISHED = "2";

    /** 需要人工评阅回写的题型（3填空 4简答 5作文）：题组结算终分按比例回写到这些题目 */
    private static final Set<String> SUBJECTIVE_TYPES = new HashSet<>(Arrays.asList("3", "4", "5"));

    /** 多评明细来源：人工 */
    private static final String SOURCE_MANUAL = "0";

    /** 多评明细来源：仲裁 */
    private static final String SOURCE_ARBITER = "2";

    /** 多评明细来源：均值结算 */
    private static final String SOURCE_SETTLED = "3";

    @Autowired
    private XdReviewGroupMapper reviewGroupMapper;

    @Autowired
    private XdReviewTaskMapper reviewTaskMapper;

    @Autowired
    private XdReviewNoticeMapper reviewNoticeMapper;

    @Autowired
    private XdAnswerSheetMapper answerSheetMapper;

    @Autowired
    private XdQuestionMapper questionMapper;

    @Autowired
    private XdSubjectiveScoreMapper subjectiveScoreMapper;

    @Autowired
    private XdSubjectiveScoreDetailMapper subjectiveScoreDetailMapper;

    @Autowired
    private XdScoreCalcService scoreCalcService;

    @Autowired
    private IXdSheetBlockService sheetBlockService;

    @Autowired
    private GradingScopeService gradingScopeService;

    @Override
    public List<XdReviewGroup> selectGroupList(XdReviewGroup group)
    {
        return reviewGroupMapper.selectXdReviewGroupList(group);
    }

    @Override
    public XdReviewGroup selectGroupById(Long groupId)
    {
        return reviewGroupMapper.selectXdReviewGroupByGroupId(groupId);
    }

    @Override
    public int insertGroup(XdReviewGroup group)
    {
        validateGroup(group);
        if (StringUtils.isEmpty(group.getReviewMode()))
        {
            group.setReviewMode("1");
        }
        if (group.getErrorValue() == null)
        {
            group.setErrorValue(BigDecimal.ZERO);
        }
        group.setStatus("0");
        group.setDelFlag("0");
        group.setCreateBy(SecurityUtils.getUsername());
        group.setCreateTime(DateUtils.getNowDate());
        return reviewGroupMapper.insertXdReviewGroup(group);
    }

    @Override
    public int updateGroup(XdReviewGroup group)
    {
        if (group == null || group.getGroupId() == null)
        {
            throw new ServiceException("请选择题组");
        }
        XdReviewGroup db = reviewGroupMapper.selectXdReviewGroupByGroupId(group.getGroupId());
        if (db == null)
        {
            throw new ServiceException("题组不存在");
        }
        validateGroup(group);
        group.setUpdateBy(SecurityUtils.getUsername());
        group.setUpdateTime(DateUtils.getNowDate());
        return reviewGroupMapper.updateXdReviewGroup(group);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deleteGroups(Long[] groupIds)
    {
        if (groupIds == null || groupIds.length == 0)
        {
            throw new ServiceException("请选择要删除的题组");
        }
        // 题组与任务同步逻辑删除，避免残留任务影响后续统计
        for (Long groupId : groupIds)
        {
            reviewTaskMapper.deleteXdReviewTaskByGroupId(groupId);
        }
        return reviewGroupMapper.deleteXdReviewGroupByGroupIds(groupIds);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int generateTasks(Long groupId)
    {
        XdReviewGroup group = reviewGroupMapper.selectXdReviewGroupByGroupId(groupId);
        if (group == null)
        {
            throw new ServiceException("题组不存在");
        }
        if (group.getExamCourseId() == null)
        {
            throw new ServiceException("题组未关联考试科目，无法生成阅卷任务");
        }

        List<Long> teacherIds = parseIds(group.getTeacherIds());
        if (teacherIds.isEmpty())
        {
            throw new ServiceException("请先为题组分配阅卷教师");
        }

        int rounds = resolveRounds(group.getReviewMode());
        if (teacherIds.size() < rounds)
        {
            throw new ServiceException("阅卷教师数量不足：当前 " + teacherIds.size() + " 名，该评阅模式至少需要 " + rounds + " 名");
        }

        XdReviewTask query = new XdReviewTask();
        query.setGroupId(groupId);
        List<XdReviewTask> exists = reviewTaskMapper.selectXdReviewTaskList(query);
        if (exists != null && !exists.isEmpty())
        {
            throw new ServiceException("该题组已生成 " + exists.size() + " 条阅卷任务，请先清空任务后再重新生成");
        }

        List<XdAnswerSheet> sheets = answerSheetMapper.selectReviewableSheetsByExamCourseId(group.getExamCourseId());
        if (sheets == null || sheets.isEmpty())
        {
            throw new ServiceException("该考试科目下没有可评阅的答题卡（需已扫描且无异常）");
        }

        String username = SecurityUtils.getUsername();
        Date now = DateUtils.getNowDate();
        int count = 0;
        // 按教师统计本次分配的任务数，用于生成站内通知
        Map<Long, Integer> assignedCount = new LinkedHashMap<>();
        for (int i = 0; i < sheets.size(); i++)
        {
            XdAnswerSheet sheet = sheets.get(i);
            // 匿名密号：阅卷环节只以密号标识考生，评卷教师看不到姓名与考号
            sheetBlockService.generateAnonNo(sheet.getSheetId());
            for (int round = 1; round <= rounds; round++)
            {
                XdReviewTask task = new XdReviewTask();
                task.setGroupId(groupId);
                task.setExamCourseId(group.getExamCourseId());
                task.setSheetId(sheet.getSheetId());
                task.setStudentId(sheet.getStudentId());
                task.setReviewRound(round);
                // 教师按答题卡顺序轮转分配，保证每张卡的各轮由不同教师评阅
                Long teacherId = teacherIds.get((i + round - 1) % teacherIds.size());
                task.setTeacherId(teacherId);
                task.setStatus(TASK_PENDING);
                task.setIsArbiter("0");
                task.setDelFlag("0");
                task.setCreateBy(username);
                task.setCreateTime(now);
                count += reviewTaskMapper.insertXdReviewTask(task);
                assignedCount.merge(teacherId, 1, Integer::sum);
            }
        }

        // 给每位被分配的教师写入一条站内通知，教师端消息中心可见
        String groupName = StringUtils.isNotEmpty(group.getGroupName()) ? group.getGroupName() : ("题组" + groupId);
        for (Map.Entry<Long, Integer> entry : assignedCount.entrySet())
        {
            reviewNoticeMapper.insertNotice(entry.getKey(), groupId,
                    "题组「" + groupName + "」已分配 " + entry.getValue() + " 份阅卷任务",
                    "请进入阅卷任务列表完成评阅");
        }

        // 任务生成即进入阅卷中
        XdReviewGroup upd = new XdReviewGroup();
        upd.setGroupId(groupId);
        upd.setStatus(GROUP_REVIEWING);
        upd.setUpdateBy(username);
        upd.setUpdateTime(now);
        reviewGroupMapper.updateXdReviewGroup(upd);
        return count;
    }

    @Override
    public List<XdReviewTask> selectTaskList(XdReviewTask task)
    {
        // 阅卷教师/复核组长默认只看本人任务，避免越权查看/评阅他人试卷
        if (task != null && gradingScopeService.limited())
        {
            Long teacherId = gradingScopeService.teacherId();
            task.setTeacherId(teacherId == null ? -1L : teacherId);
        }
        List<XdReviewTask> list = reviewTaskMapper.selectXdReviewTaskList(task);
        if (list != null)
        {
            for (XdReviewTask t : list)
            {
                // 背靠背阅卷：任务列表不暴露考生身份，只保留匿名密号
                t.setStudentName(null);
                t.setStudentId(null);
            }
        }
        return list;
    }

    /**
     * 校验阅卷任务归属：受数据范围限制的账号只能操作分配给本人的任务
     */
    private void checkTaskOwner(XdReviewTask task)
    {
        if (!gradingScopeService.limited())
        {
            return;
        }
        Long teacherId = gradingScopeService.teacherId();
        if (teacherId == null || task.getTeacherId() == null || !task.getTeacherId().equals(teacherId))
        {
            throw new ServiceException("该阅卷任务不属于您，无法评分");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> submitScore(Long taskId, BigDecimal score)
    {
        if (taskId == null)
        {
            throw new ServiceException("请选择阅卷任务");
        }
        XdReviewTask task = reviewTaskMapper.selectXdReviewTaskByTaskId(taskId);
        if (task == null)
        {
            throw new ServiceException("阅卷任务不存在");
        }
        if (!TASK_PENDING.equals(task.getStatus()))
        {
            throw new ServiceException("该任务已评阅或正在仲裁，不能重复提交");
        }
        if ("1".equals(task.getIsArbiter()))
        {
            throw new ServiceException("仲裁任务请使用仲裁评分接口");
        }
        checkTaskOwner(task);

        XdReviewGroup group = reviewGroupMapper.selectXdReviewGroupByGroupId(task.getGroupId());
        if (group == null)
        {
            throw new ServiceException("题组不存在");
        }
        checkScore(score, group);

        String username = SecurityUtils.getUsername();
        Date now = DateUtils.getNowDate();

        XdReviewTask upd = new XdReviewTask();
        upd.setTaskId(taskId);
        upd.setScore(score);
        upd.setStatus(TASK_REVIEWED);
        upd.setUpdateBy(username);
        upd.setUpdateTime(now);
        reviewTaskMapper.updateXdReviewTask(upd);

        // 本轮打分留痕（题组维度），用于分差统计与评卷质量复查
        addRoundDetail(group, task, score, SOURCE_MANUAL);

        // 查询同一答题卡同一题组的全部正常评阅任务
        XdReviewTask query = new XdReviewTask();
        query.setGroupId(task.getGroupId());
        query.setSheetId(task.getSheetId());
        List<XdReviewTask> all = reviewTaskMapper.selectXdReviewTaskList(query);
        List<XdReviewTask> normalTasks = new ArrayList<>();
        int pending = 0;
        for (XdReviewTask t : all)
        {
            if ("1".equals(t.getIsArbiter()))
            {
                continue;
            }
            normalTasks.add(t);
            if (TASK_PENDING.equals(t.getStatus()))
            {
                pending++;
            }
        }

        if (pending > 0)
        {
            return buildResult(task, "reviewing", null, null, pending,
                    "分数已提交，该答题卡还有 " + pending + " 轮待评");
        }

        if (normalTasks.isEmpty())
        {
            throw new ServiceException("该答题卡没有可结算的评阅任务");
        }

        BigDecimal max = null;
        BigDecimal min = null;
        BigDecimal sum = BigDecimal.ZERO;
        for (XdReviewTask t : normalTasks)
        {
            BigDecimal s = t.getScore() == null ? BigDecimal.ZERO : t.getScore();
            sum = sum.add(s);
            if (max == null || s.compareTo(max) > 0)
            {
                max = s;
            }
            if (min == null || s.compareTo(min) < 0)
            {
                min = s;
            }
        }
        BigDecimal diff = max.subtract(min);
        BigDecimal allowError = group.getErrorValue() == null ? BigDecimal.ZERO : group.getErrorValue();

        if (diff.compareTo(allowError) <= 0)
        {
            // 分差在允许误差内：取平均分作为终分并整卡结算
            BigDecimal finalScore = sum.divide(new BigDecimal(normalTasks.size()), 2, RoundingMode.HALF_UP);
            for (XdReviewTask t : normalTasks)
            {
                updateTaskStatus(t.getTaskId(), TASK_SETTLED, diff, username, now);
            }
            // 终分回写主观题得分，保证教师评阅结果进入学生总成绩
            writeBackSubjective(group, task, finalScore, SOURCE_SETTLED, "各轮均值结算，分差 " + diff);
            refreshGroupStatus(group, username, now);
            return buildResult(task, "settled", finalScore, diff, 0,
                    "各轮分差 " + diff.stripTrailingZeros().toPlainString() + " 在允许误差内，取平均分作为终分");
        }

        // 分差超限：全部任务转仲裁中
        for (XdReviewTask t : normalTasks)
        {
            updateTaskStatus(t.getTaskId(), TASK_ARBITRATING, diff, username, now);
        }

        if (group.getArbiterId() == null)
        {
            Map<String, Object> result = buildResult(task, "arbitration_required", null, diff, 0,
                    "各轮分差 " + diff.stripTrailingZeros().toPlainString() + " 超过允许误差 "
                            + allowError.stripTrailingZeros().toPlainString() + "，请先为题组配置仲裁教师");
            result.put("allowError", allowError);
            return result;
        }

        int maxRound = 0;
        for (XdReviewTask t : normalTasks)
        {
            if (t.getReviewRound() != null && t.getReviewRound() > maxRound)
            {
                maxRound = t.getReviewRound();
            }
        }
        XdReviewTask arbiterTask = new XdReviewTask();
        arbiterTask.setGroupId(task.getGroupId());
        arbiterTask.setExamCourseId(task.getExamCourseId());
        arbiterTask.setSheetId(task.getSheetId());
        arbiterTask.setStudentId(task.getStudentId());
        arbiterTask.setReviewRound(maxRound + 1);
        arbiterTask.setTeacherId(group.getArbiterId());
        arbiterTask.setStatus(TASK_PENDING);
        arbiterTask.setIsArbiter("1");
        arbiterTask.setScoreDiff(diff);
        arbiterTask.setDelFlag("0");
        arbiterTask.setCreateBy(username);
        arbiterTask.setCreateTime(now);
        reviewTaskMapper.insertXdReviewTask(arbiterTask);

        Map<String, Object> result = buildResult(task, "arbitration", null, diff, 0,
                "各轮分差 " + diff.stripTrailingZeros().toPlainString() + " 超过允许误差 "
                        + allowError.stripTrailingZeros().toPlainString() + "，已转仲裁");
        result.put("allowError", allowError);
        result.put("arbiterTaskId", arbiterTask.getTaskId());
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> arbitrate(Long taskId, BigDecimal score, String reason)
    {
        if (taskId == null)
        {
            throw new ServiceException("请选择仲裁任务");
        }
        XdReviewTask task = reviewTaskMapper.selectXdReviewTaskByTaskId(taskId);
        if (task == null)
        {
            throw new ServiceException("阅卷任务不存在");
        }
        if (!"1".equals(task.getIsArbiter()))
        {
            throw new ServiceException("该任务不是仲裁任务，请使用普通评分接口");
        }
        if (!TASK_PENDING.equals(task.getStatus()))
        {
            throw new ServiceException("该仲裁任务已打分，不能重复提交");
        }
        checkTaskOwner(task);

        XdReviewGroup group = reviewGroupMapper.selectXdReviewGroupByGroupId(task.getGroupId());
        if (group == null)
        {
            throw new ServiceException("题组不存在");
        }
        checkScore(score, group);

        String username = SecurityUtils.getUsername();
        Date now = DateUtils.getNowDate();

        // 仲裁分直接作为终分
        XdReviewTask upd = new XdReviewTask();
        upd.setTaskId(taskId);
        upd.setScore(score);
        upd.setStatus(TASK_SETTLED);
        upd.setScoreDiff(task.getScoreDiff());
        // 仲裁理由留痕（任务备注）
        if (StringUtils.isNotEmpty(reason))
        {
            upd.setRemark(reason.trim());
        }
        upd.setUpdateBy(username);
        upd.setUpdateTime(now);
        reviewTaskMapper.updateXdReviewTask(upd);

        // 同一答题卡的正常评阅任务一并结算
        XdReviewTask query = new XdReviewTask();
        query.setGroupId(task.getGroupId());
        query.setSheetId(task.getSheetId());
        List<XdReviewTask> all = reviewTaskMapper.selectXdReviewTaskList(query);
        for (XdReviewTask t : all)
        {
            if (t.getTaskId().equals(taskId) || !"0".equals(t.getIsArbiter()))
            {
                continue;
            }
            if (!TASK_SETTLED.equals(t.getStatus()))
            {
                updateTaskStatus(t.getTaskId(), TASK_SETTLED, task.getScoreDiff(), username, now);
            }
        }

        // 仲裁分即终分：留痕并回写主观题得分
        addRoundDetail(group, task, score, SOURCE_ARBITER);
        writeBackSubjective(group, task, score, SOURCE_ARBITER, reason);
        refreshGroupStatus(group, username, now);

        Map<String, Object> result = buildResult(task, "settled", score, task.getScoreDiff(), 0, "仲裁完成，仲裁分即终分");
        result.put("arbitrated", Boolean.TRUE);
        return result;
    }

    @Override
    public Map<String, Object> groupProgress(Long groupId)
    {
        XdReviewGroup group = reviewGroupMapper.selectXdReviewGroupByGroupId(groupId);
        if (group == null)
        {
            throw new ServiceException("题组不存在");
        }
        Map<String, Object> raw = reviewTaskMapper.selectGroupProgress(groupId);
        long total = toLong(raw, "total_count");
        long reviewed = toLong(raw, "reviewed_count");
        long pending = toLong(raw, "pending_count");
        long arbiter = toLong(raw, "arbiter_count");
        long sheetCount = toLong(raw, "sheet_count");
        long settledSheets = toLong(raw, "settled_sheet_count");

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("groupId", group.getGroupId());
        data.put("groupName", group.getGroupName());
        data.put("reviewMode", group.getReviewMode());
        data.put("status", group.getStatus());
        data.put("totalCount", total);
        data.put("reviewedCount", reviewed);
        data.put("pendingCount", pending);
        data.put("arbiterCount", arbiter);
        data.put("sheetCount", sheetCount);
        data.put("settledSheetCount", settledSheets);
        BigDecimal rate = total == 0 ? BigDecimal.ZERO
                : new BigDecimal(reviewed).multiply(new BigDecimal(100))
                        .divide(new BigDecimal(total), 1, RoundingMode.HALF_UP);
        data.put("progress", rate);
        data.put("finished", total > 0 && pending == 0 && arbiter == 0);
        return data;
    }

    /** 校验题组必填项 */
    private void validateGroup(XdReviewGroup group)
    {
        if (group == null)
        {
            throw new ServiceException("题组信息不能为空");
        }
        if (group.getExamCourseId() == null)
        {
            throw new ServiceException("请选择考试科目");
        }
        if (StringUtils.isEmpty(group.getGroupName()))
        {
            throw new ServiceException("题组名称不能为空");
        }
        if (group.getFullScore() != null && group.getFullScore().compareTo(BigDecimal.ZERO) < 0)
        {
            throw new ServiceException("题组满分不能为负数");
        }
        if (group.getErrorValue() != null && group.getErrorValue().compareTo(BigDecimal.ZERO) < 0)
        {
            throw new ServiceException("允许误差不能为负数");
        }
    }

    /** 校验分数是否在题组满分范围内 */
    private void checkScore(BigDecimal score, XdReviewGroup group)
    {
        if (score == null)
        {
            throw new ServiceException("请填写评分");
        }
        if (score.compareTo(BigDecimal.ZERO) < 0)
        {
            throw new ServiceException("评分不能为负数");
        }
        // 满分未配置（空或 0）时不校验上限，避免题组漏填满分导致教师无法提交
        if (group.getFullScore() != null && group.getFullScore().compareTo(BigDecimal.ZERO) > 0
                && score.compareTo(group.getFullScore()) > 0)
        {
            throw new ServiceException("评分不能超过题组满分 " + group.getFullScore().stripTrailingZeros().toPlainString());
        }
    }

    /** 评阅模式对应轮次：1单评 2双评 3多评（三评） */
    private int resolveRounds(String reviewMode)
    {
        if (StringUtils.isEmpty(reviewMode))
        {
            return 1;
        }
        try
        {
            int mode = Integer.parseInt(reviewMode.trim());
            if (mode <= 1)
            {
                return 1;
            }
            return mode == 2 ? 2 : 3;
        }
        catch (NumberFormatException e)
        {
            return 1;
        }
    }

    /** 解析逗号分隔的ID串 */
    private List<Long> parseIds(String ids)
    {
        List<Long> list = new ArrayList<>();
        if (StringUtils.isEmpty(ids))
        {
            return list;
        }
        for (String item : ids.split(","))
        {
            String value = item.trim();
            if (value.isEmpty())
            {
                continue;
            }
            try
            {
                list.add(Long.parseLong(value));
            }
            catch (NumberFormatException ignored)
            {
                // 忽略非法ID
            }
        }
        return list;
    }

    /** 更新任务状态与分差 */
    private void updateTaskStatus(Long taskId, String status, BigDecimal scoreDiff, String username, Date now)
    {
        XdReviewTask upd = new XdReviewTask();
        upd.setTaskId(taskId);
        upd.setStatus(status);
        upd.setScoreDiff(scoreDiff);
        upd.setUpdateBy(username);
        upd.setUpdateTime(now);
        reviewTaskMapper.updateXdReviewTask(upd);
    }

    /** 题目全部结算后把题组置为已完成 */
    private void refreshGroupStatus(XdReviewGroup group, String username, Date now)
    {
        Map<String, Object> raw = reviewTaskMapper.selectGroupProgress(group.getGroupId());
        if (toLong(raw, "pending_count") == 0 && toLong(raw, "arbiter_count") == 0)
        {
            XdReviewGroup upd = new XdReviewGroup();
            upd.setGroupId(group.getGroupId());
            upd.setStatus(GROUP_FINISHED);
            upd.setUpdateBy(username);
            upd.setUpdateTime(now);
            reviewGroupMapper.updateXdReviewGroup(upd);
        }
    }

    private long toLong(Map<String, Object> map, String key)
    {
        if (map == null)
        {
            return 0L;
        }
        Object value = map.get(key);
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    /**
     * 记录一轮评阅的打分过程（题组维度留痕）
     */
    private void addRoundDetail(XdReviewGroup group, XdReviewTask task, BigDecimal score, String source)
    {
        XdSubjectiveScoreDetail detail = new XdSubjectiveScoreDetail();
        detail.setSheetId(task.getSheetId());
        detail.setTaskId(task.getTaskId());
        detail.setReviewRound(task.getReviewRound());
        detail.setTeacherId(task.getTeacherId());
        detail.setScore(score);
        detail.setScoreSource(source);
        detail.setIsArbiter("1".equals(task.getIsArbiter()) ? "1" : "0");
        detail.setDelFlag("0");
        detail.setCreateBy(SecurityUtils.getUsername());
        detail.setCreateTime(DateUtils.getNowDate());
        detail.setRemark("题组：" + (group == null ? "" : group.getGroupName()));
        subjectiveScoreDetailMapper.insertXdSubjectiveScoreDetail(detail);
    }

    /**
     * 把题组终分回写到主观题得分，并重算整张答题卡的成绩。
     *
     * 题组满分与单题满分不一定相等（一个题组可能含多道小题），
     * 因此按「单题满分 / 题组满分」的比例把题组终分分摊到各主观题。
     */
    private void writeBackSubjective(XdReviewGroup group, XdReviewTask task, BigDecimal groupScore,
            String source, String remark)
    {
        if (groupScore == null)
        {
            return;
        }
        List<Long> questionIds = parseIds(group.getQuestionIds());
        if (questionIds.isEmpty())
        {
            return;
        }
        BigDecimal groupFull = group.getFullScore() == null ? BigDecimal.ZERO : group.getFullScore();
        boolean changed = false;
        for (Long questionId : questionIds)
        {
            XdQuestion question = questionMapper.selectXdQuestionByQuestionId(questionId);
            if (question == null)
            {
                continue;
            }
            String type = question.getQuestionType();
            if (type == null || !SUBJECTIVE_TYPES.contains(type))
            {
                continue;
            }
            BigDecimal questionFull = question.getScore() == null ? BigDecimal.ZERO : question.getScore();
            BigDecimal perScore;
            if (groupFull.compareTo(BigDecimal.ZERO) > 0 && questionFull.compareTo(BigDecimal.ZERO) > 0)
            {
                perScore = groupScore.multiply(questionFull).divide(groupFull, 2, RoundingMode.HALF_UP);
            }
            else
            {
                perScore = groupScore;
            }
            if (perScore.compareTo(questionFull) > 0)
            {
                perScore = questionFull;
            }
            if (perScore.compareTo(BigDecimal.ZERO) < 0)
            {
                perScore = BigDecimal.ZERO;
            }

            Long subjectiveId = upsertSubjective(task.getSheetId(), questionId, perScore);

            XdSubjectiveScoreDetail detail = new XdSubjectiveScoreDetail();
            detail.setSubjectiveId(subjectiveId);
            detail.setSheetId(task.getSheetId());
            detail.setQuestionId(questionId);
            detail.setTaskId(task.getTaskId());
            detail.setReviewRound(task.getReviewRound());
            detail.setTeacherId(task.getTeacherId());
            detail.setScore(perScore);
            detail.setScoreSource(source);
            detail.setIsArbiter("1".equals(task.getIsArbiter()) ? "1" : "0");
            detail.setDelFlag("0");
            detail.setCreateBy(SecurityUtils.getUsername());
            detail.setCreateTime(DateUtils.getNowDate());
            detail.setRemark(remark);
            subjectiveScoreDetailMapper.insertXdSubjectiveScoreDetail(detail);
            changed = true;
        }
        if (changed)
        {
            scoreCalcService.recalcBySheet(task.getSheetId());
        }
    }

    /**
     * 写入（或更新）单题主观题得分：教师评阅结果为终分，已复核
     */
    private Long upsertSubjective(Long sheetId, Long questionId, BigDecimal score)
    {
        XdSubjectiveScore query = new XdSubjectiveScore();
        query.setSheetId(sheetId);
        query.setQuestionId(questionId);
        List<XdSubjectiveScore> list = subjectiveScoreMapper.selectXdSubjectiveScoreList(query);
        String username = SecurityUtils.getUsername();
        Date now = DateUtils.getNowDate();
        if (list != null && !list.isEmpty())
        {
            XdSubjectiveScore db = list.get(0);
            XdSubjectiveScore upd = new XdSubjectiveScore();
            upd.setSubjectiveId(db.getSubjectiveId());
            upd.setTeacherScore(score);
            upd.setFinalScore(score);
            upd.setReviewStatus("1");
            upd.setReviewerId(SecurityUtils.getUserId());
            upd.setUpdateBy(username);
            upd.setUpdateTime(now);
            subjectiveScoreMapper.updateXdSubjectiveScore(upd);
            return db.getSubjectiveId();
        }
        XdSubjectiveScore insert = new XdSubjectiveScore();
        insert.setSheetId(sheetId);
        insert.setQuestionId(questionId);
        insert.setTeacherScore(score);
        insert.setFinalScore(score);
        insert.setReviewStatus("1");
        insert.setReviewerId(SecurityUtils.getUserId());
        insert.setDelFlag("0");
        insert.setCreateBy(username);
        insert.setCreateTime(now);
        subjectiveScoreMapper.insertXdSubjectiveScore(insert);
        return insert.getSubjectiveId();
    }

    /** 组装结算结果 */
    private Map<String, Object> buildResult(XdReviewTask task, String status, BigDecimal finalScore,
            BigDecimal scoreDiff, int pendingRounds, String message)
    {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("taskId", task.getTaskId());
        result.put("groupId", task.getGroupId());
        result.put("sheetId", task.getSheetId());
        result.put("status", status);
        result.put("finalScore", finalScore);
        result.put("scoreDiff", scoreDiff);
        result.put("pendingRounds", pendingRounds);
        result.put("message", message);
        return result;
    }
}
