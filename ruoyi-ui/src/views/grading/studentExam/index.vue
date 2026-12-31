<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="考试科目" prop="examCourseId">
        <el-select v-model="queryParams.examCourseId" placeholder="请选择考试科目" filterable clearable>
          <el-option
            v-for="item in examCourseIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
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
      <el-form-item label="座位号" prop="seatNo">
        <el-input
          v-model="queryParams.seatNo"
          placeholder="请输入座位号"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="参考状态" prop="examStatus">
        <el-select v-model="queryParams.examStatus" placeholder="请选择参考状态" clearable>
          <el-option
            v-for="dict in dict.type.stu_exam_status"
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
          v-hasPermi="['grading:studentExam:add']"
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
          v-hasPermi="['grading:studentExam:edit']"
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
          v-hasPermi="['grading:studentExam:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:studentExam:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="studentExamList" @selection-change="handleSelectionChange" border class="single-line-table" column-width-key="student-exam-table">
      <el-table-column type="selection" width="54" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="考试科目" align="center" prop="examCourseName" :show-overflow-tooltip="true" width="560" />
      <el-table-column label="学生" align="center" prop="studentName" width="126" :show-overflow-tooltip="true" />
      <el-table-column label="学号" align="center" prop="studentNo" width="105" />
      <el-table-column label="座位号" align="center" prop="seatNo" width="76" />
      <el-table-column label="参考状态" align="center" prop="examStatus" width="82">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.stu_exam_status" :value="scope.row.examStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:studentExam:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:studentExam:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:studentExam:remove']"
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

    <!-- 学生参考记录详情抽屉 -->
    <studentexam-view-drawer ref="studentExamViewRef" />
    <!-- 添加或修改学生参考记录对话框 -->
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
            <el-form-item label="座位号" prop="seatNo">
              <el-input v-model="form.seatNo" placeholder="请输入座位号" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="参考状态" prop="examStatus">
              <el-select v-model="form.examStatus" placeholder="请选择参考状态">
                <el-option
                  v-for="dict in dict.type.stu_exam_status"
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
  </div>
</template>

<script>
import { listStudentExam, getStudentExam, delStudentExam, addStudentExam, updateStudentExam } from "@/api/grading/studentExam"
import { listExamCourse } from "@/api/grading/examCourse"
import { listExam } from "@/api/grading/exam"
import { listCourse } from "@/api/grading/course"
import { listStudent } from "@/api/grading/student"
import XdStudentExamViewDrawer from "./view"

export default {
  name: "XdStudentExam",
  components: { 'studentexam-view-drawer': XdStudentExamViewDrawer },
  dicts: ['stu_exam_status'],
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
      // 学生参考记录表格数据
      studentExamList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // examCourseId 下拉选项
      examCourseIdOptions: [],
      // studentId 下拉选项
      studentIdOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        examCourseId: null,
        studentId: null,
        seatNo: null,
        examStatus: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        examCourseId: [
          { required: true, message: "考试科目不能为空", trigger: "change" }
        ],
        studentId: [
          { required: true, message: "学生不能为空", trigger: "change" }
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
        if (this.open && !this.form.stuExamId && this.examCourseIdOptions.length) this.form.examCourseId = this.examCourseIdOptions[0].value
      })
      listStudent({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.studentIdOptions = (res.rows || []).map(o => ({
          value: o.studentId,
          label: o.studentNo ? `${o.realName}（${o.studentNo}）` : String(o.realName)
        }))
        if (this.open && !this.form.stuExamId && this.studentIdOptions.length) this.form.studentId = this.studentIdOptions[0].value
      })
    },
    /** 查询学生参考记录列表 */
    getList() {
      this.loading = true
      listStudentExam(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.studentExamList = response.rows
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
        stuExamId: null,
        examCourseId: null,
        studentId: null,
        seatNo: null,
        examStatus: null,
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
      this.ids = selection.map(item => item.stuExamId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加学生参考记录"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.examCourseIdOptions && this.examCourseIdOptions.length) this.form.examCourseId = this.examCourseIdOptions[0].value
        if (this.studentIdOptions && this.studentIdOptions.length) this.form.studentId = this.studentIdOptions[0].value
        const examStatusDict = (this.dict && this.dict.type && this.dict.type.stu_exam_status) || []
        if (examStatusDict.length) this.form.examStatus = examStatusDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const stuExamId = row.stuExamId || this.ids
      getStudentExam(stuExamId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改学生参考记录"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.stuExamId != null) {
            updateStudentExam(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addStudentExam(this.form).then(response => {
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
      const stuExamIds = row.stuExamId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delStudentExam(stuExamIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["studentExamViewRef"].open(row.stuExamId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/studentExam/export', {
        ...this.queryParams
      }, '学生参考记录数据.xlsx')
    }
  }
}
</script>
