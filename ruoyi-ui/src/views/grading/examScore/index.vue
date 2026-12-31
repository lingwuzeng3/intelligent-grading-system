<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="学生" prop="studentId">
        <el-select v-model="queryParams.studentId" placeholder="请选择学生" filterable clearable>
          <el-option
            v-for="item in studentIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="考试" prop="examId">
        <el-select v-model="queryParams.examId" placeholder="请选择考试" filterable clearable @change="handleQuery">
          <el-option
            v-for="item in examIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="科目" prop="courseId">
        <el-select v-model="queryParams.courseId" placeholder="请选择科目" filterable clearable @change="handleQuery">
          <el-option
            v-for="item in courseOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="等级" prop="level">
        <el-select v-model="queryParams.level" placeholder="请选择等级" clearable>
          <el-option
            v-for="dict in dict.type.score_level"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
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
          v-hasPermi="['grading:examScore:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['grading:examScore:edit']"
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
          v-hasPermi="['grading:examScore:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:examScore:export']"
        >导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="info"
          plain
          icon="el-icon-refresh"
          size="mini"
          :loading="recalcLoading"
          @click="handleRecalc"
          v-hasPermi="['grading:examScore:edit']"
        >重算成绩</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-data-analysis"
          size="mini"
          @click="handleStatistics"
          v-hasPermi="['grading:examScore:list']"
        >统计分析</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-s-data"
          size="mini"
          @click="handleAnswerRate"
          v-hasPermi="['grading:answerDetail:list']"
        >正答率</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="examScoreList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="学生姓名" align="center" prop="studentName" width="85" :show-overflow-tooltip="true" />
      <el-table-column label="班级" align="center" prop="className" :show-overflow-tooltip="true" width="88" />
      <el-table-column label="学号" align="center" prop="studentNo" width="110" :show-overflow-tooltip="true" />
      <el-table-column label="考试" align="center" prop="examName" width="182" :show-overflow-tooltip="true" />
      <el-table-column label="科目" align="center" prop="courseName" width="58" />
      <el-table-column label="客观题得分" align="center" prop="objectiveScore" width="86" />
      <el-table-column label="主观题得分" align="center" prop="subjectiveScore" width="86" />
      <el-table-column label="总分" align="center" prop="totalScore" width="50" />
      <el-table-column label="班级排名" align="center" prop="classRank" width="74" />
      <el-table-column label="年级排名" align="center" prop="gradeRank" width="75" />
      <el-table-column label="等级" align="center" prop="level" width="72">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.score_level" :value="scope.row.level"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:examScore:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:examScore:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:examScore:remove']"
          >删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination
      v-show="total>0"
      :total="total"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
    />

    <!-- 成绩汇总详情抽屉 -->
    <examscore-view-drawer ref="examScoreViewRef" />
    <!-- 添加或修改成绩汇总对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="学生" prop="studentId">
              <el-select v-model="form.studentId" placeholder="请选择学生" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in studentIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试科目" prop="examCourseId">
              <el-select v-model="form.examCourseId" placeholder="请选择考试科目" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in examCourseIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="客观题得分" prop="objectiveScore">
              <el-input v-model="form.objectiveScore" placeholder="请输入客观题得分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="主观题得分" prop="subjectiveScore">
              <el-input v-model="form.subjectiveScore" placeholder="请输入主观题得分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总分" prop="totalScore">
              <el-input v-model="form.totalScore" placeholder="请输入总分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="班级排名" prop="classRank">
              <el-input v-model="form.classRank" placeholder="请输入班级排名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="年级排名" prop="gradeRank">
              <el-input v-model="form.gradeRank" placeholder="请输入年级排名" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="等级" prop="level">
              <el-select v-model="form.level" placeholder="请选择等级">
                <el-option
                  v-for="dict in dict.type.score_level"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 成绩统计分析 -->
    <el-dialog title="成绩统计分析" :visible.sync="statOpen" width="1080px" top="5vh" append-to-body @close="closeStatistics">
      <el-form :inline="true" size="small" class="stat-filter">
        <el-form-item label="考试科目">
          <el-select v-model="statQuery.examCourseId" placeholder="请选择考试科目" filterable style="width: 260px" @change="loadStatistics">
            <el-option
              v-for="item in examCourseIdOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="班级">
          <el-select v-model="statQuery.classId" placeholder="全部班级" clearable filterable style="width: 180px" @change="loadStatistics">
            <el-option
              v-for="item in classIdOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
      </el-form>

      <div v-loading="statLoading">
        <el-row :gutter="12" class="stat-cards">
          <el-col :span="4" v-for="card in statCards" :key="card.label">
            <div class="stat-card">
              <div class="stat-value">{{ card.value }}</div>
              <div class="stat-label">{{ card.label }}</div>
            </div>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><div ref="distChart" class="stat-chart"></div></el-col>
          <el-col :span="12"><div ref="rankChart" class="stat-chart"></div></el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12"><div ref="classChart" class="stat-chart"></div></el-col>
          <el-col :span="12">
            <el-table :data="statData.topStudents" size="mini" border class="single-line-table" height="300">
              <el-table-column label="名次" width="55" align="center">
                <template slot-scope="scope">{{ scope.$index + 1 }}</template>
              </el-table-column>
              <el-table-column label="学生姓名" align="center" prop="studentName" :show-overflow-tooltip="true" width="85" />
              <el-table-column label="班级" align="center" prop="className" :show-overflow-tooltip="true" width="88" />
              <el-table-column label="总分" width="50" align="center" prop="totalScore" />
              <el-table-column label="年级排名" width="75" align="center" prop="gradeRank" />
            </el-table>
            <div class="stat-tip">前 10 名（按总分）</div>
          </el-col>
        </el-row>
      </div>
    </el-dialog>

    <!-- 正答率报表 -->
    <el-dialog title="正答率报表" :visible.sync="rateOpen" width="1080px" top="5vh" append-to-body>
      <el-form :inline="true" size="small" class="stat-filter">
        <el-form-item label="考试科目">
          <el-select v-model="rateQuery.examCourseId" placeholder="请选择考试科目" filterable style="width: 260px" @change="loadAnswerRate">
            <el-option
              v-for="item in examCourseIdOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="班级">
          <el-select v-model="rateQuery.classId" placeholder="全部班级" clearable filterable style="width: 180px" @change="loadAnswerRate">
            <el-option
              v-for="item in classIdOptions"
              :key="item.value"
              :label="item.label"
              :value="item.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleRateExport">导出报表</el-button>
        </el-form-item>
      </el-form>

      <div v-loading="rateLoading">
        <el-row :gutter="12" class="stat-cards">
          <el-col :span="4" v-for="card in rateCards" :key="card.label">
            <div class="stat-card">
              <div class="stat-value">{{ card.value }}</div>
              <div class="stat-label">{{ card.label }}</div>
            </div>
          </el-col>
        </el-row>
        <el-table :data="rateData.questions" size="mini" border class="single-line-table" max-height="520">
          <el-table-column type="expand">
            <template slot-scope="scope">
              <div class="rate-options">
                <el-table v-if="scope.row.options && scope.row.options.length" :data="scope.row.options" size="mini" border>
                  <el-table-column label="作答" width="90" align="center" prop="option" />
                  <el-table-column label="人数" width="90" align="center" prop="count" />
                  <el-table-column label="占比" width="110" align="center">
                    <template slot-scope="s">{{ s.row.ratio }}%</template>
                  </el-table-column>
                  <el-table-column label="是否正确" align="center">
                    <template slot-scope="s">
                      <el-tag v-if="s.row.correct" type="success" size="mini">正确答案</el-tag>
                      <span v-else>-</span>
                    </template>
                  </el-table-column>
                </el-table>
                <div v-else class="stat-tip">该题无选项作答数据（填空或主观题）</div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="题号" align="center" prop="questionNo" width="90" :show-overflow-tooltip="true" />
          <el-table-column label="题型" align="center" width="100">
            <template slot-scope="scope">
              <dict-tag :options="dict.type.question_type" :value="scope.row.questionType"/>
            </template>
          </el-table-column>
          <el-table-column label="参考答案" align="center" prop="standardAnswer" :show-overflow-tooltip="true" />
          <el-table-column label="满分" align="center" prop="fullScore" width="70" />
          <el-table-column label="作答人数" align="center" prop="totalCount" width="90" />
          <el-table-column label="答对人数" align="center" prop="correctCount" width="90" />
          <el-table-column label="正答率" align="center" width="220">
            <template slot-scope="scope">
              <el-progress :percentage="Number(scope.row.correctRate) || 0" :color="rateColor(scope.row.correctRate)" />
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listExamScore, getExamScore, delExamScore, addExamScore, updateExamScore, recalcExamScore, getExamScoreStatistics, getAnswerRate } from "@/api/grading/examScore"
import { listStudent } from "@/api/grading/student"
import { listExamCourse } from "@/api/grading/examCourse"
import { listExam } from "@/api/grading/exam"
import { listCourse } from "@/api/grading/course"
import { listClass } from "@/api/grading/class"
import * as echarts from 'echarts'
import XdExamScoreViewDrawer from "./view"

export default {
  name: "XdExamScore",
  components: { 'examscore-view-drawer': XdExamScoreViewDrawer },
  dicts: ['score_level', 'exam_score_status', 'question_type'],
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0,
      // 成绩汇总表格数据
      examScoreList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // 重算成绩中
      recalcLoading: false,
      // studentId 下拉选项
      studentIdOptions: [],
      // examCourseId 下拉选项
      examCourseIdOptions: [],
      // 考试下拉选项
      examIdOptions: [],
      // 科目下拉选项（全部）
      courseOptions: [],
      // 考试科目关联数据，用于按考试/科目反查 examCourseId
      examCourseRows: [],
      // classId 下拉选项
      classIdOptions: [],
      // 统计分析
      statOpen: false,
      statLoading: false,
      statQuery: {
        examCourseId: null,
        classId: null
      },
      statData: {
        studentCount: 0,
        avgScore: 0,
        maxScore: 0,
        minScore: 0,
        passRate: 0,
        excellentRate: 0,
        distribution: [],
        classStats: [],
        rankDistribution: [],
        topStudents: []
      },
      // 正答率报表
      rateOpen: false,
      rateLoading: false,
      rateQuery: {
        examCourseId: null,
        classId: null
      },
      rateData: {
        studentCount: 0,
        questionCount: 0,
        avgCorrectRate: 0,
        questions: []
      },
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        studentId: null,
        examId: null,
        courseId: null,
        examCourseId: null,
        level: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        studentId: [
          { required: true, message: "学生不能为空", trigger: "change" }
        ],
        examCourseId: [
          { required: true, message: "考试科目不能为空", trigger: "change" }
        ],
        totalScore: [
          { required: true, message: "总分不能为空", trigger: "blur" }
        ]
      }
    }
  },
  created() {
    this.getList()
    this.loadOptions()
    // 图表实例不放入 data，避免被 Vue 劫持
    this.distChart = null
    this.rankChart = null
    this.classChart = null
  },
  computed: {
    /** 统计分析指标卡 */
    statCards() {
      const d = this.statData || {}
      return [
        { label: '参考人数', value: d.studentCount || 0 },
        { label: '平均分', value: d.avgScore != null ? d.avgScore : 0 },
        { label: '最高分', value: d.maxScore != null ? d.maxScore : 0 },
        { label: '最低分', value: d.minScore != null ? d.minScore : 0 },
        { label: '及格率', value: this.formatRate(d.passRate) },
        { label: '优秀率', value: this.formatRate(d.excellentRate) }
      ]
    },
    /** 正答率指标卡 */
    rateCards() {
      const d = this.rateData || {}
      const rates = (d.questions || [])
        .filter(q => (q.totalCount || 0) > 0)
        .map(q => Number(q.correctRate) || 0)
      const lowest = rates.length ? Math.min(...rates) : 0
      return [
        { label: '参考人数', value: d.studentCount || 0 },
        { label: '统计题数', value: d.questionCount || 0 },
        { label: '平均正答率', value: this.formatPercent(d.avgCorrectRate) },
        { label: '最低正答率', value: this.formatPercent(lowest) }
      ]
    }
  },
  beforeDestroy() {
    this.disposeCharts()
    window.removeEventListener('resize', this.resizeCharts)
  },
  methods: {
    /** 加载下拉选项数据 */
    loadOptions() {
      listStudent({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.studentIdOptions = (res.rows || []).map(o => ({
          value: o.studentId,
          label: o.studentNo ? `${o.realName}（${o.studentNo}）` : String(o.realName)
        }))
        if (this.open && !this.form.scoreId && this.studentIdOptions.length) this.form.studentId = this.studentIdOptions[0].value
      })
      Promise.all([
        listExamCourse({ pageNum: 1, pageSize: 1000 }),
        listExam({ pageNum: 1, pageSize: 1000 }),
        listCourse({ pageNum: 1, pageSize: 1000 })
      ]).then(([ecRes, examRes, courseRes]) => {
        const examMap = {}
        ;(examRes.rows || []).forEach(e => { examMap[e.examId] = e.examName })
        const courseMap = {}
        ;(courseRes.rows || []).forEach(c => { courseMap[c.courseId] = c.courseName })
        this.examCourseIdOptions = (ecRes.rows || []).map(o => ({
          value: o.examCourseId,
          label: [examMap[o.examId], courseMap[o.courseId]].filter(Boolean).join(' - ') || String(o.examCourseId)
        }))
        this.examCourseRows = ecRes.rows || []
        this.examIdOptions = (examRes.rows || []).map(e => ({ value: e.examId, label: String(e.examName) }))
        this.courseOptions = (courseRes.rows || []).map(c => ({ value: c.courseId, label: String(c.courseName) }))
        if (this.open && !this.form.scoreId && this.examCourseIdOptions.length) this.form.examCourseId = this.examCourseIdOptions[0].value
      })
      listClass({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.classIdOptions = (res.rows || []).map(o => ({ value: o.classId, label: String(o.className) }))
      })
    },
    /** 查询成绩汇总列表 */
    getList() {
      this.loading = true
      listExamScore(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.examScoreList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    // 取消按钮
    cancel() {
      this.open = false
      this.reset()
    },
    // 表单重置
    reset() {
      this.form = {
        scoreId: null,
        studentId: null,
        examCourseId: null,
        objectiveScore: null,
        subjectiveScore: null,
        totalScore: null,
        classRank: null,
        gradeRank: null,
        level: null,
        status: null,
        delFlag: "0",
        createBy: null,
        createTime: null,
        updateBy: null,
        updateTime: null
      }
      this.resetForm("form")
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.dateRange = []
      this.resetForm("queryForm")
      this.handleQuery()
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.scoreId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加成绩汇总"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.studentIdOptions && this.studentIdOptions.length) this.form.studentId = this.studentIdOptions[0].value
        if (this.examCourseIdOptions && this.examCourseIdOptions.length) this.form.examCourseId = this.examCourseIdOptions[0].value
        const levelDict = (this.dict && this.dict.type && this.dict.type.score_level) || []
        if (levelDict.length) this.form.level = levelDict[0].value
        const statusDict = (this.dict && this.dict.type && this.dict.type.exam_score_status) || []
        if (statusDict.length) this.form.status = statusDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const scoreId = row.scoreId || this.ids
      getExamScore(scoreId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改成绩汇总"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.scoreId != null) {
            updateExamScore(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addExamScore(this.form).then(response => {
              this.$modal.msgSuccess("新增成功")
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const scoreIds = row.scoreId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delExamScore(scoreIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["examScoreViewRef"].open(row.scoreId)
    },
    /** 按搜索栏的「考试 + 科目」反查考试科目，供重算、统计、正答率使用 */
    resolveQueryExamCourseId() {
      if (this.queryParams.examCourseId) return this.queryParams.examCourseId
      const examId = this.queryParams.examId
      const courseId = this.queryParams.courseId
      if (!examId && !courseId) {
        this.$modal.msgWarning('请先在查询条件中选择「考试」和「科目」')
        return null
      }
      const matched = (this.examCourseRows || []).filter(row =>
        (!examId || row.examId === examId) && (!courseId || row.courseId === courseId)
      )
      if (matched.length === 1) return matched[0].examCourseId
      if (matched.length > 1) {
        this.$modal.msgWarning('该考试下有多门科目，请同时选择「科目」')
        return null
      }
      this.$modal.msgWarning('未找到对应的考试科目，请检查「考试」与「科目」')
      return null
    },
    /** 重算成绩：按识别明细与主观题评分重新汇总该考试科目全部学生成绩 */
    handleRecalc() {
      const examCourseId = this.resolveQueryExamCourseId()
      if (!examCourseId) {
        return
      }
      this.$modal.confirm('将按答题卡识别明细与主观题评分重新汇总该考试科目全部学生成绩，并刷新等级与排名，是否继续？').then(() => {
        this.recalcLoading = true
        return recalcExamScore(examCourseId)
      }).then(res => {
        this.$modal.msgSuccess((res && res.msg) || '重算完成')
        this.getList()
      }).catch(() => {}).finally(() => {
        this.recalcLoading = false
      })
    },
    /** 打开统计分析 */
    handleStatistics() {
      const examCourseId = this.resolveQueryExamCourseId()
      if (!examCourseId) {
        return
      }
      this.statQuery.examCourseId = examCourseId
      this.statQuery.classId = null
      this.statOpen = true
      window.addEventListener('resize', this.resizeCharts)
      this.$nextTick(() => this.loadStatistics())
    },
    /** 加载统计数据 */
    loadStatistics() {
      if (!this.statQuery.examCourseId) {
        return
      }
      this.statLoading = true
      getExamScoreStatistics({
        examCourseId: this.statQuery.examCourseId,
        classId: this.statQuery.classId || undefined
      }).then(res => {
        this.statData = res.data || {}
        this.statLoading = false
        this.$nextTick(() => this.renderCharts())
      }).catch(() => {
        this.statLoading = false
      })
    },
    /** 渲染三张图表 */
    renderCharts() {
      const d = this.statData || {}
      const dist = d.distribution || []
      const rank = d.rankDistribution || []
      const cls = d.classStats || []

      if (this.$refs.distChart) {
        this.disposeChart('distChart')
        this.distChart = echarts.init(this.$refs.distChart)
        this.distChart.setOption({
          title: { text: '分数段分布', left: 'center', textStyle: { fontSize: 14 } },
          tooltip: { trigger: 'axis' },
          grid: { left: 45, right: 20, top: 50, bottom: 55 },
          xAxis: {
            type: 'category',
            data: dist.map(i => i.label),
            axisLabel: { interval: 0, rotate: dist.length > 10 ? 40 : 0, fontSize: 11 }
          },
          yAxis: { type: 'value', name: '人数', minInterval: 1 },
          series: [{
            type: 'bar',
            data: dist.map(i => i.count),
            barMaxWidth: 30,
            itemStyle: { color: '#409eff', borderRadius: [4, 4, 0, 0] }
          }]
        })
      }

      if (this.$refs.rankChart) {
        this.disposeChart('rankChart')
        this.rankChart = echarts.init(this.$refs.rankChart)
        this.rankChart.setOption({
          title: { text: '年级排名分布', left: 'center', textStyle: { fontSize: 14 } },
          tooltip: { trigger: 'axis' },
          grid: { left: 45, right: 20, top: 50, bottom: 45 },
          xAxis: { type: 'category', data: rank.map(i => i.label), axisLabel: { interval: 0, fontSize: 11 } },
          yAxis: { type: 'value', name: '人数', minInterval: 1 },
          series: [{
            type: 'bar',
            data: rank.map(i => i.count),
            barMaxWidth: 40,
            itemStyle: { color: '#e6a23c', borderRadius: [4, 4, 0, 0] }
          }]
        })
      }

      if (this.$refs.classChart) {
        this.disposeChart('classChart')
        this.classChart = echarts.init(this.$refs.classChart)
        const names = cls.map(i => i.className).reverse()
        const avgs = cls.map(i => i.avgScore).reverse()
        this.classChart.setOption({
          title: { text: '班级平均分对比', left: 'center', textStyle: { fontSize: 14 } },
          tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
          grid: { left: 90, right: 45, top: 50, bottom: 25 },
          xAxis: { type: 'value', name: '平均分' },
          yAxis: { type: 'category', data: names, axisLabel: { fontSize: 11 } },
          series: [{
            type: 'bar',
            data: avgs,
            barMaxWidth: 18,
            itemStyle: { color: '#67c23a', borderRadius: [0, 4, 4, 0] },
            label: { show: true, position: 'right', fontSize: 11 }
          }]
        })
      }
    },
    /** 窗口尺寸变化时重绘 */
    resizeCharts() {
      ;['distChart', 'rankChart', 'classChart'].forEach(key => {
        if (this[key]) this[key].resize()
      })
    },
    /** 销毁单个图表 */
    disposeChart(key) {
      if (this[key]) {
        this[key].dispose()
        this[key] = null
      }
    },
    /** 销毁全部图表 */
    disposeCharts() {
      this.disposeChart('distChart')
      this.disposeChart('rankChart')
      this.disposeChart('classChart')
    },
    /** 关闭统计分析 */
    closeStatistics() {
      this.disposeCharts()
      window.removeEventListener('resize', this.resizeCharts)
    },
    /** 打开正答率报表 */
    handleAnswerRate() {
      const examCourseId = this.resolveQueryExamCourseId()
      if (!examCourseId) {
        return
      }
      this.rateQuery.examCourseId = examCourseId
      this.rateQuery.classId = null
      this.rateOpen = true
      this.$nextTick(() => this.loadAnswerRate())
    },
    /** 加载正答率数据 */
    loadAnswerRate() {
      if (!this.rateQuery.examCourseId) {
        return
      }
      this.rateLoading = true
      getAnswerRate({
        examCourseId: this.rateQuery.examCourseId,
        classId: this.rateQuery.classId || undefined
      }).then(res => {
        this.rateData = res.data || {}
        this.rateLoading = false
      }).catch(() => {
        this.rateLoading = false
      })
    },
    /** 导出正答率报表 */
    handleRateExport() {
      if (!this.rateQuery.examCourseId) {
        return this.$modal.msgWarning('请选择考试科目')
      }
      this.download('grading/answerDetail/rate/export', {
        examCourseId: this.rateQuery.examCourseId,
        classId: this.rateQuery.classId || undefined
      }, '正答率报表.xlsx')
    },
    /** 正答率进度条颜色 */
    rateColor(v) {
      const n = Number(v) || 0
      if (n >= 80) return '#67c23a'
      if (n >= 60) return '#e6a23c'
      return '#f56c6c'
    },
    /** 百分比数值转文案 */
    formatPercent(v) {
      return (Number(v) || 0).toFixed(1) + '%'
    },
    /** 比例转百分比文案 */
    formatRate(v) {
      const n = Number(v || 0) * 100
      return n.toFixed(1) + '%'
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/examScore/export', {
        ...this.queryParams
      }, '成绩汇总数据.xlsx')
    }
  }
}
</script>

<style scoped>
.stat-filter {
  margin-bottom: 4px;
}
.stat-cards {
  margin-bottom: 12px;
}
.stat-card {
  background: #f5f7fa;
  border-radius: 6px;
  padding: 12px 8px;
  text-align: center;
}
.stat-value {
  font-size: 20px;
  font-weight: 600;
  color: #303133;
}
.stat-label {
  font-size: 12px;
  color: #909399;
  margin-top: 4px;
}
.stat-chart {
  height: 300px;
}
.stat-tip {
  font-size: 12px;
  color: #909399;
  text-align: center;
  line-height: 24px;
}
.rate-options {
  padding: 6px 24px;
}
</style>
