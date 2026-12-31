<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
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
      <el-form-item label="班级" prop="classId">
        <el-select v-model="queryParams.classId" placeholder="请选择班级" filterable clearable>
          <el-option
            v-for="item in classIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="分析数据" prop="analysisData">
        <el-input
          v-model="queryParams.analysisData"
          placeholder="请输入分析数据"
          clearable
          @keyup.enter.native="handleQuery"
        />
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
          v-hasPermi="['grading:examAnalysis:add']"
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
          v-hasPermi="['grading:examAnalysis:edit']"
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
          v-hasPermi="['grading:examAnalysis:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:examAnalysis:export']"
        >导出</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-s-data"
          size="mini"
          :loading="generateLoading"
          @click="handleGenerate"
          v-hasPermi="['grading:examAnalysis:edit']"
        >生成分析</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="examAnalysisList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="班级" align="center" prop="className" width="100" :show-overflow-tooltip="true" />
      <el-table-column label="考试" align="center" prop="examName" min-width="227" :show-overflow-tooltip="true" />
      <el-table-column label="科目" align="center" prop="courseName" width="80" />
      <el-table-column label="班主任" align="center" prop="headteacherName" width="80" :show-overflow-tooltip="true" />
      <el-table-column label="平均分" align="center" prop="avgScore" width="80" />
      <el-table-column label="最高分" align="center" prop="maxScore" width="80" />
      <el-table-column label="最低分" align="center" prop="minScore" width="80" />
      <el-table-column label="及格率" align="center" prop="passRate" width="80" />
      <el-table-column label="优秀率" align="center" prop="excellentRate" width="80" />
      <el-table-column label="难度系数" align="center" prop="difficulty" width="80" />
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:examAnalysis:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:examAnalysis:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:examAnalysis:remove']"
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

    <!-- 考试分析详情抽屉 -->
    <examanalysis-view-drawer ref="examAnalysisViewRef" />
    <!-- 添加或修改考试分析对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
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
            <el-form-item label="班级" prop="classId">
              <el-select v-model="form.classId" placeholder="请选择班级" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in classIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="平均分" prop="avgScore">
              <el-input v-model="form.avgScore" placeholder="请输入平均分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最高分" prop="maxScore">
              <el-input v-model="form.maxScore" placeholder="请输入最高分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最低分" prop="minScore">
              <el-input v-model="form.minScore" placeholder="请输入最低分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="及格率" prop="passRate">
              <el-input v-model="form.passRate" placeholder="请输入及格率" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="优秀率" prop="excellentRate">
              <el-input v-model="form.excellentRate" placeholder="请输入优秀率" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="难度系数" prop="difficulty">
              <el-input v-model="form.difficulty" placeholder="请输入难度系数" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="分析数据" prop="analysisData">
              <el-input v-model="form.analysisData" type="textarea" placeholder="请输入分析数据" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listExamAnalysis, getExamAnalysis, delExamAnalysis, addExamAnalysis, updateExamAnalysis, generateExamAnalysis } from "@/api/grading/examAnalysis"
import { listExamCourse } from "@/api/grading/examCourse"
import { listExam } from "@/api/grading/exam"
import { listCourse } from "@/api/grading/course"
import { listClass } from "@/api/grading/class"
import XdExamAnalysisViewDrawer from "./view"

export default {
  name: "XdExamAnalysis",
  components: { 'examanalysis-view-drawer': XdExamAnalysisViewDrawer },
  dicts: [],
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
      // 考试分析表格数据
      examAnalysisList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // 生成分析中
      generateLoading: false,
      // examCourseId 下拉选项
      examCourseIdOptions: [],
      // 考试下拉选项
      examIdOptions: [],
      // 科目下拉选项
      courseOptions: [],
      // 考试科目关联数据，用于按考试/科目反查 examCourseId
      examCourseRows: [],
      // classId 下拉选项
      classIdOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        examId: null,
        courseId: null,
        examCourseId: null,
        classId: null,
        analysisData: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        examCourseId: [
          { required: true, message: "考试科目不能为空", trigger: "change" }
        ]
      }
    }
  },
  created() {
    this.getList()
    this.loadOptions()
  },
  methods: {
    /** 加载下拉选项数据 */
    loadOptions() {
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
        if (this.open && !this.form.analysisId && this.examCourseIdOptions.length) this.form.examCourseId = this.examCourseIdOptions[0].value
      })
      listClass({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.classIdOptions = (res.rows || []).map(o => ({ value: o.classId, label: String(o.className) }))
        if (this.open && !this.form.analysisId && this.classIdOptions.length) this.form.classId = this.classIdOptions[0].value
      })
    },
    /** 查询考试分析列表 */
    getList() {
      this.loading = true
      listExamAnalysis(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.examAnalysisList = response.rows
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
        analysisId: null,
        examCourseId: null,
        classId: null,
        avgScore: null,
        maxScore: null,
        minScore: null,
        passRate: null,
        excellentRate: null,
        difficulty: null,
        analysisData: null,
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
      this.ids = selection.map(item => item.analysisId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加考试分析"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.examCourseIdOptions && this.examCourseIdOptions.length) this.form.examCourseId = this.examCourseIdOptions[0].value
        if (this.classIdOptions && this.classIdOptions.length) this.form.classId = this.classIdOptions[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const analysisId = row.analysisId || this.ids
      getExamAnalysis(analysisId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改考试分析"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.analysisId != null) {
            updateExamAnalysis(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addExamAnalysis(this.form).then(response => {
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
      const analysisIds = row.analysisId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delExamAnalysis(analysisIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["examAnalysisViewRef"].open(row.analysisId)
    },
    /** 按搜索栏的「考试 + 科目」反查考试科目，供生成分析使用 */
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
    /** 生成分析：按考试科目从成绩汇总表聚合各班级指标 */
    handleGenerate() {
      const examCourseId = this.resolveQueryExamCourseId()
      if (!examCourseId) {
        return
      }
      this.$modal.confirm('将按成绩汇总表重新统计该考试科目下各班级的平均分、最高分、最低分、及格率与优秀率，是否继续？').then(() => {
        this.generateLoading = true
        return generateExamAnalysis(examCourseId)
      }).then(res => {
        this.$modal.msgSuccess((res && res.msg) || '生成完成')
        this.queryParams.pageNum = 1
        this.getList()
      }).catch(() => {}).finally(() => {
        this.generateLoading = false
      })
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/examAnalysis/export', {
        ...this.queryParams
      }, '考试分析数据.xlsx')
    }
  }
}
</script>
