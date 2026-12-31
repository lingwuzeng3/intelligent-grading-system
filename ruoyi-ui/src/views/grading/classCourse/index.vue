<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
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
      <el-form-item label="教师" prop="teacherId">
        <el-select v-model="queryParams.teacherId" placeholder="请选择教师" filterable clearable>
          <el-option
            v-for="item in teacherIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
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
          v-hasPermi="['grading:classCourse:add']"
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
          v-hasPermi="['grading:classCourse:edit']"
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
          v-hasPermi="['grading:classCourse:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:classCourse:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="classCourseList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="学期" align="center" prop="semester">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.course_semester" :value="scope.row.semester"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:classCourse:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:classCourse:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:classCourse:remove']"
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

    <!-- 授课关系详情抽屉 -->
    <classcourse-view-drawer ref="classCourseViewRef" />
    <!-- 添加或修改授课关系对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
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
            <el-form-item label="科目" prop="courseId">
              <el-select v-model="form.courseId" placeholder="请选择科目" filterable clearable style="width: 100%">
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
            <el-form-item label="教师" prop="teacherId">
              <el-select v-model="form.teacherId" placeholder="请选择教师" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in teacherIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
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
import { listClassCourse, getClassCourse, delClassCourse, addClassCourse, updateClassCourse } from "@/api/grading/classCourse"
import { listClass } from "@/api/grading/class"
import { listCourse } from "@/api/grading/course"
import { listTeacher } from "@/api/grading/teacher"
import XdClassCourseViewDrawer from "./view"

export default {
  name: "XdClassCourse",
  components: { 'classcourse-view-drawer': XdClassCourseViewDrawer },
  dicts: ['course_semester'],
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
      // 授课关系表格数据
      classCourseList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // classId 下拉选项
      classIdOptions: [],
      // courseId 下拉选项
      courseIdOptions: [],
      // teacherId 下拉选项
      teacherIdOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        classId: null,
        courseId: null,
        teacherId: null,
        semester: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        classId: [
          { required: true, message: "班级不能为空", trigger: "change" }
        ],
        courseId: [
          { required: true, message: "科目不能为空", trigger: "change" }
        ],
        teacherId: [
          { required: true, message: "教师不能为空", trigger: "change" }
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
      listClass({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.classIdOptions = (res.rows || []).map(o => ({ value: o.classId, label: String(o.className) }))
        if (this.open && !this.form.id && this.classIdOptions.length) this.form.classId = this.classIdOptions[0].value
      })
      listCourse({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.courseIdOptions = (res.rows || []).map(o => ({ value: o.courseId, label: String(o.courseName) }))
        if (this.open && !this.form.id && this.courseIdOptions.length) this.form.courseId = this.courseIdOptions[0].value
      })
      listTeacher({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.teacherIdOptions = (res.rows || []).map(o => ({
          value: o.teacherId,
          label: o.teacherNo ? `${o.realName}（${o.teacherNo}）` : String(o.realName)
        }))
        if (this.open && !this.form.id && this.teacherIdOptions.length) this.form.teacherId = this.teacherIdOptions[0].value
      })
    },
    /** 查询授课关系列表 */
    getList() {
      this.loading = true
      listClassCourse(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.classCourseList = response.rows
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
        id: null,
        classId: null,
        courseId: null,
        teacherId: null,
        semester: null,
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
      this.ids = selection.map(item => item.id)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加授课关系"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.classIdOptions && this.classIdOptions.length) this.form.classId = this.classIdOptions[0].value
        if (this.courseIdOptions && this.courseIdOptions.length) this.form.courseId = this.courseIdOptions[0].value
        if (this.teacherIdOptions && this.teacherIdOptions.length) this.form.teacherId = this.teacherIdOptions[0].value
        const semesterDict = (this.dict && this.dict.type && this.dict.type.course_semester) || []
        if (semesterDict.length) this.form.semester = semesterDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const id = row.id || this.ids
      getClassCourse(id).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改授课关系"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.id != null) {
            updateClassCourse(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addClassCourse(this.form).then(response => {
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
      const ids = row.id || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delClassCourse(ids)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["classCourseViewRef"].open(row.id)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/classCourse/export', {
        ...this.queryParams
      }, '授课关系数据.xlsx')
    }
  }
}
</script>
