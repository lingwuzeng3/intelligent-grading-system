<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="所属学校" prop="schoolId">
        <el-select v-model="queryParams.schoolId" placeholder="请选择所属学校" filterable clearable>
          <el-option
            v-for="item in schoolIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="考试名称" prop="examName">
        <el-input
          v-model="queryParams.examName"
          placeholder="请输入考试名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="学期" prop="semester">
        <el-select v-model="queryParams.semester" placeholder="请选择学期" clearable>
          <el-option
            v-for="dict in dict.type.course_semester"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="考试类型" prop="examType">
        <el-select v-model="queryParams.examType" placeholder="请选择考试类型" clearable>
          <el-option
            v-for="dict in dict.type.exam_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="开始时间">
        <el-date-picker v-model="dateRange" value-format="yyyy-MM-dd" type="daterange" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期"></el-date-picker>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option
            v-for="dict in dict.type.exam_status"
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
          v-hasPermi="['grading:exam:add']"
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
          v-hasPermi="['grading:exam:edit']"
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
          v-hasPermi="['grading:exam:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:exam:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="examList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="考试名称" align="center" prop="examName" min-width="200" />
      <el-table-column label="学期" align="center" prop="semester" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.course_semester" :value="scope.row.semester"/>
        </template>
      </el-table-column>
      <el-table-column label="考试类型" align="center" prop="examType" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.exam_type" :value="scope.row.examType"/>
        </template>
      </el-table-column>
      <el-table-column label="开始时间" align="center" prop="startTime" width="200">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.startTime, '{y}-{m}-{d} {h}:{i}') }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.exam_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:exam:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:exam:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:exam:remove']"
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

    <!-- 考试信息详情抽屉 -->
    <exam-view-drawer ref="examViewRef" />
    <!-- 添加或修改考试信息对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="720px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="所属学校" prop="schoolId">
              <el-select v-model="form.schoolId" placeholder="请选择所属学校" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in schoolIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试名称" prop="examName">
              <el-input v-model="form.examName" placeholder="请输入考试名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学期" prop="semester">
              <el-select v-model="form.semester" placeholder="请选择学期">
                <el-option
                  v-for="dict in dict.type.course_semester"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试类型" prop="examType">
              <el-select v-model="form.examType" placeholder="请选择考试类型">
                <el-option
                  v-for="dict in dict.type.exam_type"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="开始时间" prop="startTime">
              <el-date-picker clearable
                v-model="form.startTime"
                type="datetime"
                format="yyyy-MM-dd HH:mm"
                value-format="yyyy-MM-dd HH:mm:ss"
                placeholder="请选择开始时间"
                style="width: 100%">
              </el-date-picker>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" placeholder="请选择状态">
                <el-option
                  v-for="dict in dict.type.exam_status"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" type="textarea" placeholder="请输入备注" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 新增考试后：选择科目并生成试卷 -->
    <el-dialog title="选择科目并生成试卷" :visible.sync="composeOpen" width="560px" append-to-body :close-on-click-modal="false" :close-on-press-escape="false">
      <el-form ref="composeForm" :model="composeForm" label-width="100px">
        <el-form-item label="考试名称">
          <el-input :value="composeForm.examName" disabled />
        </el-form-item>
        <el-form-item label="绑定年级" required>
          <el-select v-model="composeForm.gradeId" placeholder="请选择年级（用于区分初中/高中模板）" clearable style="width: 100%" @change="onComposeGradeChange">
            <el-option v-for="g in gradeOptions" :key="g.value" :label="g.label" :value="g.value" />
          </el-select>
          <div v-if="composeGradeTip" class="compose-grade-tip">{{ composeGradeTip }}</div>
        </el-form-item>
        <el-form-item label="出题科目" required>
          <el-select v-model="composeForm.courseNames" placeholder="勾选要出题的科目（可多选，也可输入新科目）" multiple filterable allow-create default-first-option style="width: 100%" @change="onCourseNamesChange">
            <el-option v-for="c in courseNameOptions" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="统一填">
          <div class="uniform-row">
            <el-input v-model="uniform.duration" placeholder="考试用时(分钟)" style="width: 130px" />
            <el-input v-model="uniform.fullScore" placeholder="满分" style="width: 110px" @input="onUniformFullScoreInput" />
            <el-input v-model="uniform.passScore" placeholder="及格分(60%)" style="width: 110px" />
            <el-button size="mini" type="primary" plain @click="applyUniform">应用到全部</el-button>
          </div>
        </el-form-item>
        <el-form-item v-if="composeSubjects.length" label="各科分值" required>
          <el-table :data="composeSubjects" size="mini" border class="compose-subject-table">
            <el-table-column prop="courseName" label="科目" min-width="90" />
            <el-table-column label="用时(分)" width="100">
              <template slot-scope="scope">
                <el-input v-model="scope.row.duration" size="mini" placeholder="分钟" />
              </template>
            </el-table-column>
            <el-table-column label="满分" width="90">
              <template slot-scope="scope">
                <el-input v-model="scope.row.fullScore" size="mini" placeholder="满分" @input="(v) => onSubjectFullScoreInput(scope.row, v)" />
              </template>
            </el-table-column>
            <el-table-column label="及格分" width="90">
              <template slot-scope="scope">
                <el-input v-model="scope.row.passScore" size="mini" placeholder="60%自动" />
              </template>
            </el-table-column>
          </el-table>
        </el-form-item>
        <el-form-item label="试卷类型">
          <el-select v-model="composeForm.paperType" placeholder="请选择试卷类型" clearable style="width: 100%">
            <el-option v-for="d in dict.type.paper_type" :key="d.value" :label="d.label" :value="d.value" />
          </el-select>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="composeLoading" @click="submitCompose">生成试卷并组卷</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listExam, getExam, delExam, addExam, updateExam } from "@/api/grading/exam"
import { listSchool } from "@/api/grading/school"
import { listCourse } from "@/api/grading/course"
import { listGrade } from "@/api/grading/grade"
import { composeFlowPaper } from "@/api/grading/paper"
import { findCoursePreset, passScoreOf } from "@/utils/gradingPreset"
import XdExamViewDrawer from "./view"

export default {
  name: "XdExam",
  components: { 'exam-view-drawer': XdExamViewDrawer },
  dicts: ['course_semester', 'exam_type', 'exam_status', 'paper_type'],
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
      // 考试信息表格数据
      examList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // schoolId 下拉选项
      schoolIdOptions: [],
      // 新增考试后选择科目并生成试卷
      composeOpen: false,
      composeLoading: false,
      courseNameOptions: [],
      // 统一分值快捷填充
      uniform: { duration: '', fullScore: '', passScore: '' },
      // 各科目分值明细行
      composeSubjects: [],
      // 年级选项（绑定到生成的试卷，用于区分初中/高中模板）
      gradeOptions: [],
      composeForm: {
        examName: null,
        schoolId: null,
        semester: null,
        examType: null,
        startTime: null,
        courseNames: [],
        fullScore: null,
        passScore: null,
        duration: null,
        paperType: null,
        gradeId: ''
      },
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        schoolId: null,
        examName: null,
        semester: null,
        examType: null,
        status: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        schoolId: [
          { required: true, message: "所属学校不能为空", trigger: "change" }
        ],
        examName: [
          { required: true, message: "考试名称不能为空", trigger: "blur" }
        ],
        examType: [
          { required: true, message: "考试类型不能为空", trigger: "change" }
        ],
        status: [
          { required: true, message: "状态不能为空", trigger: "change" }
        ]
      }
    }
  },
  computed: {
    /** 向导里选中的年级名称 */
    composeGradeName() {
      const first = this.composeForm.gradeId
      const grade = this.gradeOptions.find(g => g.value === first)
      return grade ? grade.label : ''
    },
    /** 年级默认值提示 */
    composeGradeTip() {
      const name = this.composeGradeName
      if (!name) return ''
      const matched = this.composeSubjects.filter(r => findCoursePreset(name, r.courseName)).length
      if (!matched) return '「' + name + '」没有内置的科目分值，请手动填写各科用时与满分'
      return '已按「' + name + '」带出 ' + matched + ' 个科目的满分与用时，可直接修改'
    }
  },
  created() {
    this.getList()
    this.loadOptions()
  },
  methods: {
    /** 加载下拉选项数据 */
    loadOptions() {
      listSchool({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.schoolIdOptions = (res.rows || []).map(o => ({ value: o.schoolId, label: String(o.schoolName) }))
        if (this.open && !this.form.examId && this.schoolIdOptions.length) this.form.schoolId = this.schoolIdOptions[0].value
      })
    },
    /** 查询考试信息列表 */
    getList() {
      this.loading = true
      listExam(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.examList = response.rows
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
        examId: null,
        schoolId: null,
        examName: null,
        semester: null,
        examType: null,
        startTime: null,
        endTime: null,
        status: null,
        delFlag: "0",
        createBy: null,
        createTime: null,
        updateBy: null,
        updateTime: null,
        remark: null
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
      this.ids = selection.map(item => item.examId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加考试信息"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.schoolIdOptions && this.schoolIdOptions.length) this.form.schoolId = this.schoolIdOptions[0].value
        const semesterDict = (this.dict && this.dict.type && this.dict.type.course_semester) || []
        if (semesterDict.length) this.form.semester = semesterDict[0].value
        const examTypeDict = (this.dict && this.dict.type && this.dict.type.exam_type) || []
        if (examTypeDict.length) this.form.examType = examTypeDict[0].value
        const statusDict = (this.dict && this.dict.type && this.dict.type.exam_status) || []
        if (statusDict.length) this.form.status = statusDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const examId = row.examId || this.ids
      getExam(examId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改考试信息"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.examId != null) {
            updateExam(this.form).then(response => {
              this.$modal.msgSuccess("修改成功，请选择出题科目")
              this.open = false
              this.getList()
              this.openComposeAfterAdd()
            })
          } else {
            addExam(this.form).then(response => {
              this.$modal.msgSuccess("新增成功，请选择出题科目")
              this.open = false
              this.getList()
              this.openComposeAfterAdd()
            })
          }
        }
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const examIds = row.examId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delExam(examIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["examViewRef"].open(row.examId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/exam/export', {
        ...this.queryParams
      }, '考试信息数据.xlsx')
    },
    /** 新增考试成功后：打开选择科目对话框 */
    openComposeAfterAdd() {
      this.composeForm = {
        examName: this.form.examName,
        schoolId: this.form.schoolId,
        semester: this.form.semester,
        examType: this.form.examType,
        startTime: this.form.startTime,
        courseNames: [],
        fullScore: null,
        passScore: null,
        duration: null,
        paperType: null,
        gradeId: ''
      }
      const paperTypeDict = (this.dict && this.dict.type && this.dict.type.paper_type) || []
      // 试卷类型默认混合卷，可再通过下拉框修改
      const mixedPaperType = paperTypeDict.find(d => (d.label || '').indexOf('混合') >= 0)
      if (mixedPaperType) this.composeForm.paperType = mixedPaperType.value
      else if (paperTypeDict.length) this.composeForm.paperType = paperTypeDict[0].value
      this.uniform = { duration: '', fullScore: '', passScore: '' }
      this.composeSubjects = []
      this.composeOpen = true
      if (this.courseNameOptions.length === 0) {
        listCourse({ pageNum: 1, pageSize: 1000 }).then(res => {
          this.courseNameOptions = (res.rows || []).map(o => String(o.courseName))
        })
      }
      if (this.gradeOptions.length === 0) {
        listGrade({ pageNum: 1, pageSize: 1000 }).then(res => {
          this.gradeOptions = (res.rows || []).filter(g => g.delFlag === '0').map(g => ({ value: g.gradeId, label: String(g.gradeName) }))
        })
      }
    },
    /** 科目勾选变化：同步分值明细行（保留已填的值，新科目优先按年级默认值带出） */
    onCourseNamesChange(val) {
      const map = {}
      this.composeSubjects.forEach(r => { map[r.courseName] = r })
      const gradeName = this.composeGradeName
      this.composeSubjects = val.map(name => {
        if (map[name]) return map[name]
        const preset = findCoursePreset(gradeName, name)
        return {
          courseName: name,
          duration: preset ? preset.minutes : (this.uniform.duration || ''),
          fullScore: preset ? preset.score : (this.uniform.fullScore || ''),
          passScore: preset ? passScoreOf(preset.score) : (this.uniform.passScore || '')
        }
      })
    },
    /** 绑定年级变化：按「年级 + 科目」带出满分、用时、及格分（可再修改） */
    onComposeGradeChange() {
      const gradeName = this.composeGradeName
      if (!gradeName) return
      this.composeSubjects.forEach(row => {
        const preset = findCoursePreset(gradeName, row.courseName)
        if (!preset) return
        row.duration = preset.minutes
        row.fullScore = preset.score
        row.passScore = passScoreOf(preset.score)
      })
    },
    /** 把统一填的值应用到全部科目行 */
    applyUniform() {
      this.composeSubjects.forEach(r => {
        if (this.uniform.duration !== '') r.duration = this.uniform.duration
        if (this.uniform.fullScore !== '') r.fullScore = this.uniform.fullScore
        if (this.uniform.passScore !== '') r.passScore = this.uniform.passScore
      })
    },
    /** 统一填的满分变化：自动算及格分（60%） */
    onUniformFullScoreInput(val) {
      const v = parseFloat(val)
      this.uniform.passScore = Number.isNaN(v) ? '' : Math.round(v * 0.6)
    },
    /** 某科满分变化：自动算该科及格分（60%） */
    onSubjectFullScoreInput(row, val) {
      const v = parseFloat(val)
      row.passScore = Number.isNaN(v) ? '' : Math.round(v * 0.6)
    },
    /** 提交生成试卷并跳转组卷 */
    submitCompose() {
      if (!this.composeForm.courseNames || this.composeForm.courseNames.length === 0) return this.$modal.msgWarning("请勾选至少一个科目")
      for (const r of this.composeSubjects) {
        if (r.duration === '' || r.duration == null) return this.$modal.msgWarning("请填写「" + r.courseName + "」的考试用时")
        if (r.fullScore === '' || r.fullScore == null) return this.$modal.msgWarning("请填写「" + r.courseName + "」的满分")
      }
      if (!this.composeForm.gradeId) return this.$modal.msgWarning("请选择绑定年级")
      this.composeLoading = true
      const { gradeId, ...composeFormRest } = this.composeForm
      const payload = {
        ...composeFormRest,
        gradeIds: gradeId ? [gradeId] : [],
        duration: this.uniform.duration || null,
        fullScore: this.uniform.fullScore || null,
        passScore: this.uniform.passScore || null,
        subjects: this.composeSubjects.map(r => ({
          courseName: r.courseName,
          duration: r.duration === '' ? null : r.duration,
          fullScore: r.fullScore === '' ? null : r.fullScore,
          passScore: r.passScore === '' ? null : r.passScore
        }))
      }
      composeFlowPaper(payload).then(res => {
        this.composeLoading = false
        const data = res.data || {}
        const paperId = data.paperId
        if (!paperId) return this.$modal.msgError("创建失败")
        const count = data.count || 1
        const rows = data.rows || []
        const classCount = rows.reduce((sum, r) => sum + (r.classCount || 0), 0)
        const studentCount = rows.reduce((sum, r) => sum + (r.studentCount || 0), 0)
        this.composeOpen = false
        const joinTip = classCount > 0 ? "，并自动加入 " + classCount + " 个参考班级、" + studentCount + " 名未参考学生" : ""
        this.$modal.msgSuccess("已生成 " + count + " 张试卷" + joinTip + "，即将进入组卷")
        this.$router.push({ path: '/paper/paperAutoCompose', query: { paperId } })
      }).catch(() => {
        this.composeLoading = false
      })
    }
  }
}
</script>

<style>
/* 选择科目对话框：统一填行 + 各科分值表 */
.uniform-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.uniform-row .el-button {
  margin-left: 0;
}
.compose-subject-table .el-input__inner {
  height: 28px;
  line-height: 28px;
}
.compose-grade-tip {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.6;
  color: #d9822b;
}
</style>
