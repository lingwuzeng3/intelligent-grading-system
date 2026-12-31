<template>
  <div class="app-container">
    <!-- 顶部筛选 -->
    <el-form :inline="true" size="small" class="mb8">
      <el-form-item label="考试科目">
        <el-select v-model="courseFilter" placeholder="全部考试科目" filterable clearable @change="handleCourseChange">
          <el-option
            v-for="item in courseOptions"
            :key="item.examCourseId"
            :label="item.examCourseName"
            :value="item.examCourseId"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-refresh" size="mini" :loading="loading" @click="loadAll">刷新</el-button>
      </el-form-item>
      <span v-if="lastRefresh" class="update-tip">更新时间：{{ lastRefresh }}</span>
    </el-form>

    <!-- 汇总指标 -->
    <el-row :gutter="12" class="stat-cards">
      <el-col :span="4" v-for="card in summaryCards" :key="card.label">
        <div class="stat-card" :class="card.cls">
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </div>
      </el-col>
    </el-row>

    <!-- 考试科目进度 -->
    <div class="panel">
      <div class="panel-title">考试科目扫描进度</div>
      <el-table v-loading="loading" :data="filteredCourses" size="mini" border max-height="360" class="single-line-table">
        <el-table-column label="考试科目" prop="examCourseName" min-width="317" :show-overflow-tooltip="true" />
        <el-table-column label="年级" prop="gradeName" width="110" align="center" :show-overflow-tooltip="true" />
        <el-table-column label="计划人数" prop="planCount" width="90" align="center" />
        <el-table-column label="已上传" prop="uploadedCount" width="90" align="center" />
        <el-table-column label="未上传" prop="pendingCount" width="90" align="center" />
        <el-table-column label="识别失败" width="90" align="center">
          <template slot-scope="scope">
            <span :class="{ 'danger-text': scope.row.failedCount > 0 }">{{ scope.row.failedCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="异常卷" width="90" align="center">
          <template slot-scope="scope">
            <span :class="{ 'warning-text': scope.row.abnormalCount > 0 }">{{ scope.row.abnormalCount }}</span>
          </template>
        </el-table-column>
        <el-table-column label="上传进度" width="220" align="center">
          <template slot-scope="scope">
            <el-progress :percentage="Number(scope.row.progress) || 0" :color="progressColor(scope.row.progress)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center" fixed="right">
          <template slot-scope="scope">
            <el-button size="mini" type="text" icon="el-icon-view" @click="openDrill(scope.row)">下钻</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- 异常卷队列 -->
    <div class="panel">
      <div class="panel-title">
        <span>异常卷处理队列</span>
        <el-radio-group v-model="abnormalType" size="mini" class="abnormal-tabs" @change="handleAbnormalTypeChange">
          <el-radio-button label="unmatched">未匹配考号</el-radio-button>
          <el-radio-button label="duplicate">重号</el-radio-button>
          <el-radio-button label="failed">识别失败</el-radio-button>
          <el-radio-button label="all">全部异常</el-radio-button>
        </el-radio-group>
      </div>
      <el-table v-loading="abnormalLoading" :data="abnormalList" size="mini" border class="single-line-table">
        <el-table-column label="答题卡" width="80" align="center" prop="sheetId" />
        <el-table-column label="考试科目" prop="examCourseName" min-width="317" :show-overflow-tooltip="true">
          <template slot-scope="scope">{{ scope.row.examCourseName || '未关联' }}</template>
        </el-table-column>
        <el-table-column label="学生" width="90" align="center">
          <template slot-scope="scope">{{ scope.row.studentName || '未匹配' }}</template>
        </el-table-column>
        <el-table-column label="学号" width="110" align="center" prop="studentNo" :show-overflow-tooltip="true" />
        <el-table-column label="班级" width="120" align="center" prop="className" :show-overflow-tooltip="true" />
        <el-table-column label="扫描状态" width="100" align="center">
          <template slot-scope="scope">
            <dict-tag :options="dict.type.scan_status" :value="scope.row.scanStatus"/>
          </template>
        </el-table-column>
        <el-table-column label="异常类型" width="100" align="center">
          <template slot-scope="scope">
            <dict-tag v-if="scope.row.abnormalType" :options="dict.type.abnormal_type" :value="scope.row.abnormalType"/>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="扫描时间" width="150" align="center" prop="scanTime" />
        <el-table-column label="原图" width="90" align="center">
          <template slot-scope="scope">
            <el-image
              v-if="scope.row.imageUrl"
              :src="imgUrl(scope.row.imageUrl)"
              :preview-src-list="[imgUrl(scope.row.imageUrl)]"
              fit="cover"
              style="width: 42px; height: 32px"
            />
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center" fixed="right">
          <template slot-scope="scope">
            <el-button
              v-if="!scope.row.studentId"
              size="mini"
              type="text"
              icon="el-icon-connection"
              @click="handleAutoMatch(scope.row)"
            >自动匹配</el-button>
            <el-button
              v-if="!scope.row.studentId"
              size="mini"
              type="text"
              icon="el-icon-edit"
              @click="openBind(scope.row)"
            >人工绑定</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-refresh"
              @click="handleReRecognize(scope.row)"
            >重新识别</el-button>
          </template>
        </el-table-column>
      </el-table>
      <pagination
        v-show="abnormalTotal > 0"
        :total="abnormalTotal"
        :page.sync="abnormalQuery.pageNum"
        :limit.sync="abnormalQuery.pageSize"
        @pagination="loadAbnormal"
      />
    </div>

    <!-- 下钻：班级 + 学生 -->
    <el-dialog :title="'扫描进度下钻 - ' + (drillCourse.examCourseName || '')" :visible.sync="drillOpen" width="1080px" top="5vh" append-to-body>
      <div class="panel-title">班级进度</div>
      <el-table v-loading="classLoading" :data="classRows" size="mini" border max-height="240" class="single-line-table">
        <el-table-column label="班级" prop="className" min-width="120" :show-overflow-tooltip="true" />
        <el-table-column label="计划人数" prop="planCount" width="90" align="center" />
        <el-table-column label="已上传" prop="uploadedCount" width="90" align="center" />
        <el-table-column label="未上传" prop="pendingCount" width="90" align="center" />
        <el-table-column label="识别失败" prop="failedCount" width="90" align="center" />
        <el-table-column label="进度" width="200" align="center">
          <template slot-scope="scope">
            <el-progress :percentage="Number(scope.row.progress) || 0" :color="progressColor(scope.row.progress)" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" align="center">
          <template slot-scope="scope">
            <el-button size="mini" type="text" @click="loadStudents(scope.row.classId)">查看学生</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="panel-title student-title">
        <span>学生明细</span>
        <span class="student-filter">
          <el-select v-model="studentQuery.classId" placeholder="全部班级" clearable filterable size="mini" style="width: 160px" @change="loadStudents()">
            <el-option
              v-for="item in classRows"
              :key="item.classId"
              :label="item.className"
              :value="item.classId"
            />
          </el-select>
          <el-input
            v-model="studentQuery.keyword"
            placeholder="学号/姓名"
            clearable
            size="mini"
            style="width: 150px; margin-left: 8px"
            @keyup.enter.native="loadStudents()"
          />
          <el-button size="mini" type="primary" icon="el-icon-search" style="margin-left: 8px" @click="loadStudents()">搜索</el-button>
        </span>
      </div>
      <el-table v-loading="studentLoading" :data="studentRows" size="mini" border max-height="320" class="single-line-table">
        <el-table-column label="学号" prop="studentNo" width="110" align="center" :show-overflow-tooltip="true" />
        <el-table-column label="姓名" prop="studentName" width="100" align="center" :show-overflow-tooltip="true" />
        <el-table-column label="班级" prop="className" min-width="120" align="center" :show-overflow-tooltip="true" />
        <el-table-column label="参考状态" width="100" align="center">
          <template slot-scope="scope">
            <dict-tag :options="dict.type.stu_exam_status" :value="scope.row.examStatus"/>
          </template>
        </el-table-column>
        <el-table-column label="答题卡" width="80" align="center" prop="sheetCount" />
        <el-table-column label="扫描进度" width="120" align="center">
          <template slot-scope="scope">
            <el-tag :type="studentTagType(scope.row.status)" size="mini">{{ studentStatusText(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-dialog>

    <!-- 人工绑定 -->
    <el-dialog title="人工绑定考生" :visible.sync="bindOpen" width="560px" append-to-body :close-on-click-modal="false">
      <el-form label-width="90px" size="small">
        <el-form-item label="答题卡">
          <span>#{{ bindForm.sheetId }}（{{ bindForm.examCourseName || '未关联考试科目' }}）</span>
        </el-form-item>
        <el-form-item label="考试科目">
          <el-select v-model="bindForm.examCourseId" placeholder="请选择考试科目" filterable style="width: 100%" @change="searchCandidates('')">
            <el-option
              v-for="item in courseOptions"
              :key="item.examCourseId"
              :label="item.examCourseName"
              :value="item.examCourseId"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="考生">
          <el-select
            v-model="bindForm.stuExamId"
            placeholder="输入学号或姓名搜索"
            filterable
            remote
            clearable
            :remote-method="searchCandidates"
            :loading="candidateLoading"
            style="width: 100%"
          >
            <el-option
              v-for="item in candidates"
              :key="item.stuExamId"
              :label="item.studentNo + ' ' + item.realName + '（' + (item.className || '未分班') + '）'"
              :value="item.stuExamId"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="bindLoading" @click="submitBind">确 定</el-button>
        <el-button @click="bindOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { getScanCourseProgress, getScanClassProgress, getScanStudentProgress, listAbnormalSheets, listBindCandidates, bindSheet } from "@/api/grading/scan"
import { matchAnswerSheet, recognizeAnswerSheetAsync } from "@/api/grading/answerSheet"
import { resolveAssetUrl } from "@/utils/assetUrl"

export default {
  name: "ScanProgress",
  dicts: ['scan_status', 'abnormal_type', 'stu_exam_status'],
  data() {
    return {
      baseApi: process.env.VUE_APP_BASE_API,
      loading: false,
      lastRefresh: '',
      courseFilter: null,
      courses: [],
      summary: {},
      // 异常卷
      abnormalType: 'unmatched',
      abnormalLoading: false,
      abnormalList: [],
      abnormalTotal: 0,
      abnormalQuery: {
        pageNum: 1,
        pageSize: 10
      },
      // 下钻
      drillOpen: false,
      drillCourse: {},
      classLoading: false,
      classRows: [],
      studentLoading: false,
      studentRows: [],
      studentQuery: {
        examCourseId: null,
        classId: null,
        keyword: ''
      },
      // 人工绑定
      bindOpen: false,
      bindLoading: false,
      bindForm: {
        sheetId: null,
        examCourseId: null,
        examCourseName: '',
        stuExamId: null
      },
      candidateLoading: false,
      candidates: []
    }
  },
  computed: {
    courseOptions() {
      return this.courses
    },
    filteredCourses() {
      if (!this.courseFilter) {
        return this.courses
      }
      return this.courses.filter(c => c.examCourseId === this.courseFilter)
    },
    summaryCards() {
      const rows = this.filteredCourses
      let plan = 0
      let uploaded = 0
      let failed = 0
      let abnormal = 0
      rows.forEach(r => {
        plan += Number(r.planCount || 0)
        uploaded += Number(r.uploadedCount || 0)
        failed += Number(r.failedCount || 0)
        abnormal += Number(r.abnormalCount || 0)
      })
      const pending = Math.max(plan - uploaded, 0)
      const progress = plan === 0 ? 0 : Math.round(uploaded * 1000 / plan) / 10
      return [
        { label: '计划人数', value: plan, cls: '' },
        { label: '已上传', value: uploaded, cls: 'is-success' },
        { label: '未上传', value: pending, cls: pending > 0 ? 'is-warning' : '' },
        { label: '识别失败', value: failed, cls: failed > 0 ? 'is-danger' : '' },
        { label: '异常卷', value: abnormal, cls: abnormal > 0 ? 'is-warning' : '' },
        { label: '总上传进度', value: progress + '%', cls: '' }
      ]
    }
  },
  created() {
    this.loadAll()
  },
  methods: {
    loadAll() {
      this.loadCourses()
      this.loadAbnormal()
    },
    /** 加载考试科目进度 */
    loadCourses() {
      this.loading = true
      getScanCourseProgress().then(res => {
        const data = res.data || {}
        this.courses = data.courses || []
        this.summary = data.summary || {}
        this.loading = false
        this.lastRefresh = this.parseTime(new Date(), '{y}-{m}-{d} {h}:{i}:{s}')
        if (this.courseFilter && !this.courses.some(c => c.examCourseId === this.courseFilter)) {
          this.courseFilter = null
        }
      }).catch(() => {
        this.loading = false
      })
    },
    /** 加载异常卷队列 */
    loadAbnormal() {
      this.abnormalLoading = true
      listAbnormalSheets({
        examCourseId: this.courseFilter || undefined,
        failedType: this.abnormalType,
        pageNum: this.abnormalQuery.pageNum,
        pageSize: this.abnormalQuery.pageSize
      }).then(res => {
        this.abnormalList = res.rows || []
        this.abnormalTotal = res.total || 0
        this.abnormalLoading = false
      }).catch(() => {
        this.abnormalLoading = false
      })
    },
    handleCourseChange() {
      this.abnormalQuery.pageNum = 1
      this.loadAbnormal()
    },
    handleAbnormalTypeChange() {
      this.abnormalQuery.pageNum = 1
      this.loadAbnormal()
    },
    /** 打开下钻弹窗 */
    openDrill(row) {
      this.drillCourse = row
      this.drillOpen = true
      this.studentQuery.examCourseId = row.examCourseId
      this.studentQuery.classId = null
      this.studentQuery.keyword = ''
      this.studentRows = []
      this.loadClasses()
      this.loadStudents()
    },
    loadClasses() {
      this.classLoading = true
      getScanClassProgress(this.drillCourse.examCourseId).then(res => {
        this.classRows = res.data || []
        this.classLoading = false
      }).catch(() => {
        this.classLoading = false
      })
    },
    loadStudents(classId) {
      if (classId !== undefined) {
        this.studentQuery.classId = classId
      }
      if (!this.studentQuery.examCourseId) {
        return
      }
      this.studentLoading = true
      getScanStudentProgress({
        examCourseId: this.studentQuery.examCourseId,
        classId: this.studentQuery.classId || undefined,
        keyword: this.studentQuery.keyword || undefined
      }).then(res => {
        this.studentRows = res.data || []
        this.studentLoading = false
      }).catch(() => {
        this.studentLoading = false
      })
    },
    /** 自动匹配考号 */
    handleAutoMatch(row) {
      const examCourseId = row.examCourseId || this.courseFilter
      if (!examCourseId) {
        this.$modal.msgWarning('该答题卡未关联考试科目，请使用「人工绑定」')
        return
      }
      matchAnswerSheet(row.sheetId, examCourseId).then(res => {
        const data = res.data || {}
        this.$modal.msgSuccess('匹配成功：' + (data.studentName || '已绑定考生'))
        this.loadCourses()
        this.loadAbnormal()
      })
    },
    /** 重新识别 */
    handleReRecognize(row) {
      recognizeAnswerSheetAsync(row.sheetId, row.examCourseId || this.courseFilter || undefined).then(() => {
        this.$modal.msgSuccess('已提交识别，请稍后刷新查看结果')
        setTimeout(() => {
          this.loadCourses()
          this.loadAbnormal()
        }, 3000)
      })
    },
    /** 打开人工绑定 */
    openBind(row) {
      this.bindForm = {
        sheetId: row.sheetId,
        examCourseId: row.examCourseId || this.courseFilter || null,
        examCourseName: row.examCourseName || '',
        stuExamId: null
      }
      this.candidates = []
      this.bindOpen = true
      if (this.bindForm.examCourseId) {
        this.searchCandidates('')
      }
    },
    /** 搜索参考名单 */
    searchCandidates(keyword) {
      if (!this.bindForm.examCourseId) {
        this.candidates = []
        return
      }
      this.candidateLoading = true
      listBindCandidates({
        examCourseId: this.bindForm.examCourseId,
        keyword: keyword || ''
      }).then(res => {
        this.candidates = res.data || []
        this.candidateLoading = false
      }).catch(() => {
        this.candidateLoading = false
      })
    },
    /** 提交人工绑定 */
    submitBind() {
      if (!this.bindForm.stuExamId) {
        this.$modal.msgWarning('请选择考生')
        return
      }
      this.bindLoading = true
      bindSheet({
        sheetId: this.bindForm.sheetId,
        stuExamId: this.bindForm.stuExamId
      }).then(() => {
        this.$modal.msgSuccess('绑定成功')
        this.bindLoading = false
        this.bindOpen = false
        this.loadCourses()
        this.loadAbnormal()
      }).catch(() => {
        this.bindLoading = false
      })
    },
    /** 拼接答题卡图片地址 */
    imgUrl(url) {
      return resolveAssetUrl(url, this.baseApi)
    },
    progressColor(v) {
      const n = Number(v) || 0
      if (n >= 90) return '#67c23a'
      if (n >= 50) return '#e6a23c'
      return '#f56c6c'
    },
    studentTagType(status) {
      if (status === 'uploaded') return 'success'
      if (status === 'failed') return 'danger'
      if (status === 'absent') return 'warning'
      return 'info'
    },
    studentStatusText(status) {
      if (status === 'uploaded') return '已上传'
      if (status === 'failed') return '识别失败'
      if (status === 'absent') return '缺考'
      return '未上传'
    }
  }
}
</script>

<style scoped>
.stat-cards {
  margin-bottom: 16px;
}
.stat-card {
  padding: 14px 12px;
  border-radius: 4px;
  background: #f5f7fa;
  border: 1px solid #ebeef5;
  text-align: center;
}
.stat-card.is-success {
  background: #f0f9eb;
  border-color: #e1f3d8;
}
.stat-card.is-warning {
  background: #fdf6ec;
  border-color: #faecd8;
}
.stat-card.is-danger {
  background: #fef0f0;
  border-color: #fde2e2;
}
.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  line-height: 32px;
}
.stat-label {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
.panel {
  margin-bottom: 16px;
}
.panel-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 8px;
}
.abnormal-tabs {
  font-weight: normal;
}
.student-title {
  margin-top: 14px;
}
.student-filter {
  display: flex;
  align-items: center;
}
.update-tip {
  font-size: 12px;
  color: #909399;
  margin-left: 8px;
}
.danger-text {
  color: #f56c6c;
  font-weight: 600;
}
.warning-text {
  color: #e6a23c;
  font-weight: 600;
}
</style>
