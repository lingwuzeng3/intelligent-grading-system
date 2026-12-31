<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="年级" prop="gradeId">
        <el-select v-model="queryParams.gradeId" placeholder="请选择年级" filterable clearable>
          <el-option
            v-for="item in gradeOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="考试" prop="examId">
        <el-select v-model="queryParams.examId" placeholder="请选择考试" filterable clearable>
          <el-option
            v-for="item in examIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="科目" prop="courseId">
        <el-select v-model="queryParams.courseId" placeholder="请选择科目" filterable clearable>
          <el-option
            v-for="item in courseIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="试卷类型" prop="paperType">
        <el-select v-model="queryParams.paperType" placeholder="请选择试卷类型" clearable>
          <el-option
            v-for="dict in dict.type.paper_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option
            v-for="dict in dict.type.status"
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
          v-hasPermi="['grading:examCourse:add']"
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
          v-hasPermi="['grading:examCourse:edit']"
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
          v-hasPermi="['grading:examCourse:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:examCourse:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="examCourseList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="年级" align="center" prop="gradeName" width="100">
        <template slot-scope="scope">{{ scope.row.gradeName || '-' }}</template>
      </el-table-column>
      <el-table-column label="考试" align="center" prop="examName" :show-overflow-tooltip="true" min-width="200" />
      <el-table-column label="科目" align="center" prop="courseName" :show-overflow-tooltip="true" width="100">
        <template slot-scope="scope">
          <span>{{ scope.row.courseName }}</span>
          <el-tooltip
            v-if="combinedPartner(scope.row.gradeName, scope.row.courseName)"
            :content="'与' + combinedPartner(scope.row.gradeName, scope.row.courseName) + '同场合卷，考试时长按合计填写'"
            placement="top"
          >
            <el-tag size="mini" type="warning" style="margin-left: 6px">合卷</el-tag>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column label="满分" align="center" prop="fullScore" width="100" />
      <el-table-column label="及格分" align="center" prop="passScore" width="100" />
      <el-table-column label="考试时长" align="center" prop="duration" width="100" />
      <el-table-column label="试卷类型" align="center" prop="paperType" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.paper_type" :value="scope.row.paperType"/>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:examCourse:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:examCourse:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:examCourse:remove']"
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

    <!-- 考试科目详情抽屉 -->
    <examcourse-view-drawer ref="examCourseViewRef" />
    <!-- 添加或修改考试科目对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="720px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="年级" prop="gradeId">
              <el-select
                v-model="form.gradeId"
                placeholder="请先选择年级"
                filterable
                clearable
                style="width: 100%"
                @change="handleGradeChange"
              >
                <el-option
                  v-for="item in gradeOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试" prop="examId">
              <el-select v-model="form.examId" placeholder="请选择考试" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in examIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试科目" prop="courseId">
              <el-select
                v-model="form.courseId"
                :disabled="!form.gradeId"
                :placeholder="form.gradeId ? '请选择考试科目' : '请先选择年级'"
                filterable
                clearable
                style="width: 100%"
                @change="handleCourseChange"
              >
                <el-option
                  v-for="item in courseIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="满分" prop="fullScore">
              <el-input v-model="form.fullScore" placeholder="选择科目后自动带出，可修改">
                <template slot="append">分</template>
              </el-input>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="及格分" prop="passScore">
              <el-input v-model="form.passScore" placeholder="请输入及格分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="考试时长" prop="duration">
              <el-input v-model="form.duration" placeholder="选择科目后自动带出，可修改">
                <template slot="append">分钟</template>
              </el-input>
            </el-form-item>
          </el-col>
          <el-col :span="24" v-if="form.gradeId && form.courseId">
            <div class="preset-tip">
              <i class="el-icon-info" />
              <div v-if="presetMatched">已按「{{ presetLabel }}」带出满分与时长，可直接修改。</div>
              <div v-else>「{{ presetLabel }}」没有内置默认值，请手动填写满分与时长。</div>
              <div v-if="formPartner" class="preset-tip__combined">
                「{{ formCourseName }}」与「{{ formPartner }}」同场合卷：时长填两科合计（{{ form.duration || '-' }} 分钟）。
              </div>
            </div>
          </el-col>
          <el-col :span="12">
            <el-form-item label="试卷类型" prop="paperType">
              <el-select v-model="form.paperType" placeholder="请选择试卷类型">
                <el-option
                  v-for="dict in dict.type.paper_type"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" placeholder="请选择状态">
                <el-option
                  v-for="dict in dict.type.status"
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
  </div>
</template>

<script>
import { listExamCourse, getExamCourse, delExamCourse, addExamCourse, updateExamCourse } from "@/api/grading/examCourse"
import { listExam } from "@/api/grading/exam"
import { listCourse } from "@/api/grading/course"
import { listGrade } from "@/api/grading/grade"

import { findCoursePreset, combinedPartner as getCombinedPartner, passScoreOf } from "@/utils/gradingPreset"
import XdExamCourseViewDrawer from "./view"

export default {
  name: "XdExamCourse",
  components: { 'examcourse-view-drawer': XdExamCourseViewDrawer },
  dicts: ['paper_type', 'status'],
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
      // 考试科目表格数据
      examCourseList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // gradeId 下拉选项
      gradeOptions: [],
      // examId 下拉选项
      examIdOptions: [],
      // courseId 下拉选项
      courseIdOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        gradeId: null,
        examId: null,
        courseId: null,
        paperType: null,
        status: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        gradeId: [
          { required: true, message: "年级不能为空", trigger: "change" }
        ],
        examId: [
          { required: true, message: "考试不能为空", trigger: "change" }
        ],
        courseId: [
          { required: true, message: "科目不能为空", trigger: "change" }
        ],
        fullScore: [
          { required: true, message: "满分不能为空", trigger: "blur" }
        ],
        status: [
          { required: true, message: "状态不能为空", trigger: "change" }
        ]
      }
    }
  },
  computed: {
    /** 当前所选的「年级 · 科目」，用于提示文案 */
    presetLabel() {
      const grade = this.gradeOptions.find(o => o.value === this.form.gradeId)
      const course = this.courseIdOptions.find(o => o.value === this.form.courseId)
      return [grade ? grade.label : "", course ? course.label : ""].filter(Boolean).join(" · ")
    },
    /** 当前所选年级名称 */
    formGradeName() {
      const grade = this.gradeOptions.find(o => o.value === this.form.gradeId)
      return grade ? grade.label : ""
    },
    /** 当前所选科目名称 */
    formCourseName() {
      const course = this.courseIdOptions.find(o => o.value === this.form.courseId)
      return course ? course.label : ""
    },
    /** 是否存在内置默认值 */
    presetMatched() {
      return !!findCoursePreset(this.formGradeName, this.formCourseName)
    },
    /** 当前科目在初中是否为合卷，返回同场的另一科 */
    formPartner() {
      return getCombinedPartner(this.formGradeName, this.formCourseName)
    }
  },
  created() {
    this.getList()
    this.loadOptions()
  },
  methods: {
    /** 加载下拉选项数据 */
    loadOptions() {
      listGrade({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.gradeOptions = (res.rows || []).map(o => ({ value: o.gradeId, label: String(o.gradeName) }))
      })
      listExam({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.examIdOptions = (res.rows || []).map(o => ({ value: o.examId, label: String(o.examName) }))
        if (this.open && !this.form.examCourseId && this.examIdOptions.length) this.form.examId = this.examIdOptions[0].value
      })
      listCourse({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.courseIdOptions = (res.rows || []).map(o => ({ value: o.courseId, label: String(o.courseName) }))
        if (this.open && !this.form.examCourseId && this.courseIdOptions.length) this.form.courseId = this.courseIdOptions[0].value
      })
    },
    /** 查询考试科目列表 */
    getList() {
      this.loading = true
      listExamCourse(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.examCourseList = response.rows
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
        examCourseId: null,
        gradeId: null,
        examId: null,
        courseId: null,
        fullScore: null,
        passScore: null,
        startTime: null,
        duration: null,
        paperType: null,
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
      this.ids = selection.map(item => item.examCourseId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加考试科目"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.examIdOptions && this.examIdOptions.length) this.form.examId = this.examIdOptions[0].value
        const paperTypeDict = (this.dict && this.dict.type && this.dict.type.paper_type) || []
        // 试卷类型默认混合卷，可再通过下拉框修改
        const mixedPaperType = paperTypeDict.find(d => (d.label || '').indexOf('混合') >= 0)
        if (mixedPaperType) this.form.paperType = mixedPaperType.value
        else if (paperTypeDict.length) this.form.paperType = paperTypeDict[0].value
        const statusDict = (this.dict && this.dict.type && this.dict.type.status) || []
        if (statusDict.length) this.form.status = statusDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const examCourseId = row.examCourseId || this.ids
      getExamCourse(examCourseId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改考试科目"
      })
    },
    /** 年级变化：清空科目与自动带出的分值，等待重新选择 */
    handleGradeChange() {
      this.form.courseId = null
      this.form.fullScore = null
      this.form.duration = null
      this.form.passScore = null
      this.$nextTick(() => {
        if (this.$refs["form"]) this.$refs["form"].clearValidate(["courseId", "fullScore"])
      })
    },
    /** 科目变化：按「年级 + 科目」带出默认满分与时长（可再修改） */
    handleCourseChange() {
      const preset = findCoursePreset(this.formGradeName, this.formCourseName)
      if (!preset) {
        this.form.fullScore = null
        this.form.duration = null
        return
      }
      this.form.fullScore = preset.score
      this.form.duration = preset.minutes
      // 及格分默认按满分的 60% 带出，允许修改
      if (this.form.passScore === null || this.form.passScore === undefined || this.form.passScore === "") {
        this.form.passScore = passScoreOf(preset.score)
      }
    },
    /** 列表里判断合卷（供模板调用） */
    combinedPartner(gradeName, courseName) {
      return getCombinedPartner(gradeName, courseName)
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.examCourseId != null) {
            updateExamCourse(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addExamCourse(this.form).then(response => {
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
      const examCourseIds = row.examCourseId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delExamCourse(examCourseIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["examCourseViewRef"].open(row.examCourseId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/examCourse/export', {
        ...this.queryParams
      }, '考试科目数据.xlsx')
    }
  }
}
</script>

<style scoped>
.preset-tip {
  margin: -4px 0 16px 110px;
  padding: 8px 12px;
  font-size: 12px;
  line-height: 1.7;
  color: #8a6d3b;
  background: #fdf6ec;
  border-left: 3px solid #e6a23c;
  border-radius: 4px;
}

.preset-tip i {
  margin-right: 6px;
  color: #e6a23c;
}

.preset-tip__combined {
  margin-top: 4px;
  color: #d9822b;
}
</style>
