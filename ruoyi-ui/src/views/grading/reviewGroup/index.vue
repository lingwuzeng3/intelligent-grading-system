<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="80px">
      <el-form-item label="考试科目" prop="examCourseId">
        <el-select v-model="queryParams.examCourseId" placeholder="请选择考试科目" filterable clearable>
          <el-option
            v-for="item in examCourseOptions"
            :key="item.examCourseId"
            :label="item.label"
            :value="item.examCourseId"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option v-for="item in statusOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['grading:reviewGroup:add']"
        >新增题组</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['grading:reviewGroup:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['grading:reviewGroup:remove']"
        >删除</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="groupList" @selection-change="handleSelectionChange" border>
      <el-table-column type="selection" width="50" align="center" />
      <el-table-column label="序号" width="49" align="center">
        <template slot-scope="scope">{{ scope.$index + 1 }}</template>
      </el-table-column>
      <el-table-column label="考试科目" align="center" prop="examCourseName" min-width="286" show-overflow-tooltip />
      <el-table-column label="题号范围" align="center" width="100">
        <template slot-scope="scope">
          <span v-if="scope.row.startNo || scope.row.endNo">{{ scope.row.startNo }} - {{ scope.row.endNo }}</span>
          <span v-else>-</span>
        </template>
      </el-table-column>
      <el-table-column label="满分" align="center" width="100">
        <template slot-scope="scope">
          <span v-if="Number(scope.row.fullScore) > 0">{{ scope.row.fullScore }}</span>
          <span v-else title="多题范围按每题满分逐题判分">按题</span>
        </template>
      </el-table-column>
      <el-table-column label="评阅模式" align="center" width="100">
        <template slot-scope="scope">
          <el-tag size="mini" :type="modeTagType(scope.row.reviewMode)">{{ modeLabel(scope.row.reviewMode) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="允许误差" align="center" prop="errorValue" width="100" />
      <el-table-column label="阅卷教师" align="center" min-width="165" show-overflow-tooltip>
        <template slot-scope="scope">{{ teacherNames(scope.row.teacherIds) }}</template>
      </el-table-column>
      <el-table-column label="仲裁教师" align="center" min-width="100">
        <template slot-scope="scope">{{ teacherName(scope.row.arbiterId) }}</template>
      </el-table-column>
      <el-table-column label="状态" align="center" width="100">
        <template slot-scope="scope">
          <el-tag size="mini" :type="statusTagType(scope.row.status)">{{ statusLabel(scope.row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="270" align="center" fixed="right">
        <template slot-scope="scope">
          <div class="op-row">
            <el-button
              size="mini"
              type="text"
              icon="el-icon-s-data"
              @click="handleProgress(scope.row)"
              v-hasPermi="['grading:reviewTask:list']"
            >进度</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-refresh-right"
              @click="handleGenerate(scope.row)"
              v-hasPermi="['grading:reviewGroup:generate']"
            >生成任务</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-edit"
              @click="handleUpdate(scope.row)"
              v-hasPermi="['grading:reviewGroup:edit']"
            >修改</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-delete"
              @click="handleDelete(scope.row)"
              v-hasPermi="['grading:reviewGroup:remove']"
            >删除</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total > 0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 题组编辑 -->
    <el-dialog :title="title" :visible.sync="open" width="700px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="考试科目" prop="examCourseId">
              <el-select v-model="form.examCourseId" placeholder="请选择考试科目" filterable style="width: 100%">
                <el-option
                  v-for="item in examCourseOptions"
                  :key="item.examCourseId"
                  :label="item.label"
                  :value="item.examCourseId"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="阅卷教师" prop="teacherIdList">
              <el-select v-model="form.teacherIdList" multiple filterable placeholder="请选择阅卷教师（双评/多评需足够人数）" style="width: 100%">
                <el-option
                  v-for="item in teacherOptions"
                  :key="item.teacherId"
                  :label="item.label"
                  :value="item.teacherId"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="起始题号" prop="startNo">
              <el-input-number v-model="form.startNo" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结束题号" prop="endNo">
              <el-input-number v-model="form.endNo" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="题组满分" prop="fullScore">
              <el-input-number v-model="form.fullScore" :min="0" :precision="2" :disabled="isMultiQuestion" controls-position="right" style="width: 100%" />
              <div class="score-tip">{{ fullScoreTip }}</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="评阅模式" prop="reviewMode">
              <el-select v-model="form.reviewMode" style="width: 100%">
                <el-option v-for="item in modeOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row>
          <el-col :span="12">
            <el-form-item label="允许误差" prop="errorValue">
              <el-input-number v-model="form.errorValue" :min="0" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="仲裁教师" prop="arbiterId">
              <el-select v-model="form.arbiterId" placeholder="请选择仲裁教师" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in teacherOptions"
                  :key="item.teacherId"
                  :label="item.label"
                  :value="item.teacherId"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" placeholder="请输入备注" />
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 进度 -->
    <el-dialog title="题组阅卷进度" :visible.sync="progressOpen" width="520px" append-to-body>
      <div v-loading="progressLoading" class="progress-panel">
        <div class="progress-panel__title">{{ progressRange }}</div>
        <el-progress :percentage="progressPercent" :status="progressPercent >= 100 ? 'success' : ''" />
        <div class="progress-panel__grid">
          <div class="progress-panel__item">
            <div class="progress-panel__value">{{ progress.totalCount || 0 }}</div>
            <div class="progress-panel__label">任务总数</div>
          </div>
          <div class="progress-panel__item">
            <div class="progress-panel__value">{{ progress.reviewedCount || 0 }}</div>
            <div class="progress-panel__label">已评</div>
          </div>
          <div class="progress-panel__item">
            <div class="progress-panel__value">{{ progress.pendingCount || 0 }}</div>
            <div class="progress-panel__label">待评</div>
          </div>
          <div class="progress-panel__item">
            <div class="progress-panel__value">{{ progress.arbiterCount || 0 }}</div>
            <div class="progress-panel__label">待仲裁</div>
          </div>
          <div class="progress-panel__item">
            <div class="progress-panel__value">{{ progress.sheetCount || 0 }}</div>
            <div class="progress-panel__label">答题卡数</div>
          </div>
          <div class="progress-panel__item">
            <div class="progress-panel__value">{{ progress.settledSheetCount || 0 }}</div>
            <div class="progress-panel__label">已结算</div>
          </div>
        </div>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button @click="progressOpen = false">关 闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listReviewGroup, getReviewGroup, addReviewGroup, updateReviewGroup, delReviewGroup, generateReviewTasks, getReviewProgress } from '@/api/grading/reviewGroup'
import { listExamCourse } from '@/api/grading/examCourse'
import { listPaper } from '@/api/grading/paper'
import { listQuestion } from '@/api/grading/question'
import { listTeacherOptions } from '@/api/grading/options'

export default {
  name: 'ReviewGroup',
  data() {
    return {
      loading: false,
      showSearch: true,
      ids: [],
      single: true,
      multiple: true,
      total: 0,
      groupList: [],
      title: '',
      open: false,
      examCourseOptions: [],
      teacherOptions: [],
      modeOptions: [
        { label: '单评', value: '1' },
        { label: '双评', value: '2' },
        { label: '多评', value: '3' }
      ],
      statusOptions: [
        { label: '未开始', value: '0' },
        { label: '进行中', value: '1' },
        { label: '已完成', value: '2' }
      ],
      progressOpen: false,
      progressLoading: false,
      progress: {},
      progressRange: '',
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        examCourseId: undefined,
        status: undefined
      },
      form: {},
      // 题号 -> 题目满分，用于单选题自动带出满分
      questionScoreMap: {},
      scoreLoaded: false,
      rules: {
        examCourseId: [{ required: true, message: '请选择考试科目', trigger: 'change' }],
        reviewMode: [{ required: true, message: '请选择评阅模式', trigger: 'change' }],
        teacherIdList: [{ required: true, type: 'array', message: '请选择阅卷教师', trigger: 'change' }]
      }
    }
  },
  computed: {
    progressPercent() {
      return Number(this.progress.progress || 0)
    },
    /** 结束题号为空时按单选题处理 */
    effectiveEndNo() {
      const { startNo, endNo } = this.form
      return endNo == null ? startNo : endNo
    },
    /** 题号范围是否为多题 */
    isMultiQuestion() {
      const { startNo } = this.form
      return startNo != null && this.effectiveEndNo != null && Number(startNo) !== Number(this.effectiveEndNo)
    },
    fullScoreTip() {
      if (this.isMultiQuestion) {
        return '多题范围无需填写，逐题按各自满分评分（如 /15）'
      }
      const { startNo } = this.form
      if (startNo == null) return '单选一题时自动带出该题满分'
      const score = this.questionScoreMap[Number(startNo)]
      if (score != null) return `已按第 ${startNo} 题自动带出满分 ${score} 分`
      return this.scoreLoaded ? '未找到该题满分，请手动填写' : '正在匹配该题满分…'
    }
  },
  watch: {
    'form.examCourseId'() {
      this.loadQuestionScores()
    },
    'form.startNo'() {
      this.applyAutoFullScore()
    },
    'form.endNo'() {
      this.applyAutoFullScore()
    }
  },
  created() {
    this.getList()
    this.loadExamCourses()
    this.loadTeachers()
  },
  methods: {
    getList() {
      this.loading = true
      listReviewGroup(this.queryParams).then(res => {
        this.groupList = res.rows || []
        this.total = Number(res.total || 0)
      }).finally(() => {
        this.loading = false
      })
    },
    loadExamCourses() {
      listExamCourse({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.examCourseOptions = (res.rows || []).map(item => ({
          examCourseId: item.examCourseId,
          label: [item.examName, item.gradeName, item.courseName].filter(Boolean).join(' · ') || ('考试科目 ' + item.examCourseId)
        }))
      })
    },
    loadTeachers() {
      listTeacherOptions().then(res => {
        this.teacherOptions = (res.data || []).map(item => ({
          teacherId: item.teacherId,
          label: item.teacherNo ? `${item.realName}（${item.teacherNo}）` : (item.realName || '')
        }))
      })
    },
    /** 题号归一：题目里可能存 "1"、"1."、"第1题"，统一取第一段数字 */
    parseQuestionNo(value) {
      if (value == null || value === '') return null
      const match = String(value).match(/\d+/)
      return match ? Number(match[0]) : null
    },
    /** 按所选考试科目的试卷加载「题号 -> 满分」映射 */
    loadQuestionScores() {
      const examCourseId = this.form.examCourseId
      this.questionScoreMap = {}
      this.scoreLoaded = false
      if (!examCourseId) return
      listPaper({ examCourseId: examCourseId, pageNum: 1, pageSize: 10 }).then(res => {
        const paper = (res.rows || [])[0]
        if (!paper || !paper.paperId) {
          this.scoreLoaded = true
          return
        }
        return listQuestion({ paperId: paper.paperId, pageNum: 1, pageSize: 1000 }).then(q => {
          const map = {}
          ;(q.rows || []).forEach(item => {
            const no = this.parseQuestionNo(item.questionNo)
            if (no != null && item.score != null) map[no] = Number(item.score)
          })
          this.questionScoreMap = map
          this.scoreLoaded = true
          this.applyAutoFullScore()
        })
      }).catch(() => {
        this.scoreLoaded = true
      })
    },
    /**
     * 题号联动满分：
     * 起始题号 = 结束题号（单题）时自动带出该题满分；
     * 多题范围则清空为 0，由阅卷页按每道题块自身满分逐题判分。
     */
    applyAutoFullScore() {
      const { startNo } = this.form
      if (startNo == null) return
      if (this.isMultiQuestion) {
        this.form.fullScore = 0
        return
      }
      const score = this.questionScoreMap[Number(startNo)]
      if (score != null) {
        this.form.fullScore = score
      }
    },
    modeLabel(mode) {
      const item = this.modeOptions.find(o => o.value === String(mode))
      return item ? item.label : '-'
    },
    modeTagType(mode) {
      const map = { '1': 'info', '2': 'warning', '3': 'danger' }
      return map[String(mode)] || 'info'
    },
    statusLabel(status) {
      const item = this.statusOptions.find(o => o.value === String(status))
      return item ? item.label : '-'
    },
    statusTagType(status) {
      const map = { '0': 'info', '1': 'warning', '2': 'success' }
      return map[String(status)] || 'info'
    },
    /** 题号范围展示（替代原题组名称） */
    groupRange(group) {
      if (!group) return ''
      const { startNo, endNo } = group
      if (startNo != null && endNo != null) return `第${startNo}-${endNo}题`
      if (startNo != null) return `第${startNo}题`
      if (endNo != null) return `第${endNo}题`
      return ''
    },
    teacherName(teacherId) {
      if (!teacherId) return '-'
      const teacher = this.teacherOptions.find(t => t.teacherId === teacherId)
      return teacher ? teacher.label : String(teacherId)
    },
    teacherNames(teacherIds) {
      if (!teacherIds) return '-'
      return String(teacherIds)
        .split(',')
        .filter(id => id && id.trim() !== '')
        .map(id => this.teacherName(Number(id)))
        .join('、')
    },
    cancel() {
      this.open = false
      this.reset()
    },
    reset() {
      this.form = {
        groupId: undefined,
        examCourseId: undefined,
        startNo: undefined,
        endNo: undefined,
        fullScore: 0,
        reviewMode: '1',
        errorValue: 0,
        teacherIdList: [],
        arbiterId: undefined,
        remark: undefined
      }
      this.resetForm('form')
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm('queryForm')
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.groupId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() {
      this.reset()
      this.open = true
      this.title = '新增阅卷题组'
    },
    handleUpdate(row) {
      this.reset()
      const groupId = row.groupId || this.ids[0]
      getReviewGroup(groupId).then(res => {
        const data = res.data || {}
        this.form = {
          ...data,
          teacherIdList: data.teacherIds
            ? String(data.teacherIds).split(',').filter(id => id && id.trim() !== '').map(id => Number(id))
            : []
        }
        this.open = true
        this.title = '修改阅卷题组'
      })
    },
    /** 题组名称按题号范围自动生成（数据库字段非空） */
    buildGroupName() {
      const { startNo, endNo } = this.form
      if (startNo != null && endNo != null) return `第${startNo}-${endNo}题`
      if (startNo != null) return `第${startNo}题`
      if (endNo != null) return `第${endNo}题`
      return '未命名题组'
    },
    submitForm() {
      this.$refs['form'].validate(valid => {
        if (!valid) return
        const data = {
          ...this.form,
          // 题组名称不再手工填写，按题号范围自动生成
          groupName: this.buildGroupName(),
          teacherIds: (this.form.teacherIdList || []).join(',')
        }
        delete data.teacherIdList
        const request = data.groupId ? updateReviewGroup(data) : addReviewGroup(data)
        request.then(() => {
          this.$modal.msgSuccess(data.groupId ? '修改成功' : '新增成功')
          this.open = false
          this.getList()
        })
      })
    },
    handleDelete(row) {
      const groupIds = row.groupId ? [row.groupId] : this.ids
      this.$modal.confirm('是否删除选中的 ' + groupIds.length + ' 个题组？该题组下的阅卷任务会一并删除。').then(() => {
        return delReviewGroup(groupIds.join(','))
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess('删除成功')
      }).catch(() => {})
    },
    handleGenerate(row) {
      this.$modal.confirm('将按题组配置为每张有效答题卡生成阅卷任务，是否继续？').then(() => {
        return generateReviewTasks(row.groupId)
      }).then(res => {
        this.$modal.msgSuccess((res && res.msg) || '生成成功')
        this.getList()
      }).catch(() => {})
    },
    handleProgress(row) {
      this.progressOpen = true
      this.progressLoading = true
      this.progressRange = this.groupRange(row)
      this.progress = {}
      getReviewProgress(row.groupId).then(res => {
        this.progress = res.data || {}
      }).finally(() => {
        this.progressLoading = false
      })
    }
  }
}
</script>

<style scoped>
/* 满分联动提示 */
.score-tip {
  line-height: 1.4;
  margin-top: 2px;
  font-size: 12px;
  color: #909399;
}

/* 操作列单行紧凑排列 */
.op-row {
  display: flex;
  align-items: center;
  justify-content: center;
  flex-wrap: nowrap;
  white-space: nowrap;
}

.op-row ::v-deep .el-button--mini.is-text {
  padding: 4px 3px;
  margin-left: 3px;
}

.op-row ::v-deep .el-button--mini.is-text:first-child {
  margin-left: 0;
}

.progress-panel__title {
  font-size: 15px;
  font-weight: 600;
  margin-bottom: 14px;
  color: #303133;
}

.progress-panel__grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  margin-top: 18px;
}

.progress-panel__item {
  padding: 12px 0;
  text-align: center;
  background: #f7f9fc;
  border-radius: 6px;
}

.progress-panel__value {
  font-size: 20px;
  font-weight: 600;
  color: #1f6fb8;
}

.progress-panel__label {
  margin-top: 4px;
  font-size: 12px;
  color: #909399;
}
</style>
