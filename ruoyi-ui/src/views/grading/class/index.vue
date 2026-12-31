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
      <el-form-item label="所属年级" prop="gradeId">
        <el-select v-model="queryParams.gradeId" placeholder="请选择所属年级" filterable clearable>
          <el-option
            v-for="item in gradeIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="班级名称" prop="className">
        <el-input
          v-model="queryParams.className"
          placeholder="请输入班级名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="班主任" prop="headteacherId">
        <el-select v-model="queryParams.headteacherId" placeholder="请选择班主任" filterable clearable>
          <el-option
            v-for="item in headteacherIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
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
          v-hasPermi="['grading:class:add']"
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
          v-hasPermi="['grading:class:edit']"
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
          v-hasPermi="['grading:class:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:class:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="classList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="所属学校" align="center" prop="schoolName" minwidth="100" />
      <el-table-column label="所属年级" align="center" prop="gradeId" width="100">
        <template slot-scope="scope">
          <span>{{ (gradeIdOptions.find(o => o.value === scope.row.gradeId) || {}).label || scope.row.gradeId }}</span>
        </template>
      </el-table-column>
      <el-table-column label="班级名称" align="center" prop="className" width="120" />
      <el-table-column label="班主任" align="center" prop="headteacherName" width="100" />
      <el-table-column label="班级人数" align="center" prop="classSize" width="100" />
      <el-table-column label="教室位置" align="center" prop="classroom" width="100" />
      <el-table-column label="显示顺序" align="center" prop="orderNum" width="100" />
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="184" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:class:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:class:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:class:remove']"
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

    <!-- 班级信息详情抽屉 -->
    <class-view-drawer ref="classViewRef" />
    <!-- 添加或修改班级信息对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="所属年级" prop="gradeId">
              <el-select v-model="form.gradeId" placeholder="请选择所属年级" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in gradeIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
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
            <el-form-item label="班级名称" prop="className">
              <el-input v-model="form.className" placeholder="请输入班级名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="班主任" prop="headteacherId">
              <el-select v-model="form.headteacherId" placeholder="请选择班主任" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in headteacherIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="教室位置" prop="classroom">
              <el-input v-model="form.classroom" placeholder="请输入教室位置" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示顺序" prop="orderNum">
              <el-input v-model="form.orderNum" placeholder="请输入显示顺序" />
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
import { listClass, getClass, delClass, addClass, updateClass } from "@/api/grading/class"
import { listGrade } from "@/api/grading/grade"
import { listSchool } from "@/api/grading/school"
import { listTeacher } from '@/api/grading/teacher'
import XdClassViewDrawer from "./view"

export default {
  name: "XdClass",
  components: { 'class-view-drawer': XdClassViewDrawer },
  dicts: ['status'],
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
      // 班级信息表格数据
      classList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // gradeId 下拉选项
      gradeIdOptions: [],
      // schoolId 下拉选项
      schoolIdOptions: [],
      // headteacherId 下拉选项
      headteacherIdOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        gradeId: null,
        schoolId: null,
        className: null,
        headteacherId: null,
        classroom: null,
        status: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        gradeId: [
          { required: true, message: "所属年级不能为空", trigger: "change" }
        ],
        schoolId: [
          { required: true, message: "所属学校不能为空", trigger: "change" }
        ],
        className: [
          { required: true, message: "班级名称不能为空", trigger: "blur" }
        ],
        status: [
          { required: true, message: "状态不能为空", trigger: "change" }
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
      listGrade({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.gradeIdOptions = (res.rows || []).map(o => ({ value: o.gradeId, label: String(o.gradeName) }))
        if (this.open && !this.form.classId && this.gradeIdOptions.length) this.form.gradeId = this.gradeIdOptions[0].value
      })
      listSchool({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.schoolIdOptions = (res.rows || []).map(o => ({ value: o.schoolId, label: String(o.schoolName) }))
        if (this.open && !this.form.classId && this.schoolIdOptions.length) this.form.schoolId = this.schoolIdOptions[0].value
      })
      // headteacherId: 只从教师管理加载，避免把系统用户（管理员/测试账号）混进来
      listTeacher({ pageNum: 1, pageSize: 1000, status: '0' }).then(res => {
        this.headteacherIdOptions = (res.rows || []).map(t => ({ value: t.teacherId, label: t.realName }))
        if (this.open && !this.form.classId && this.headteacherIdOptions.length) this.form.headteacherId = this.headteacherIdOptions[0].value
      })
    },
    /** 查询班级信息列表 */
    getList() {
      this.loading = true
      listClass(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.classList = response.rows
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
        classId: null,
        gradeId: null,
        schoolId: null,
        className: null,
        headteacherId: null,
        classroom: null,
        orderNum: null,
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
      this.ids = selection.map(item => item.classId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加班级信息"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.gradeIdOptions && this.gradeIdOptions.length) this.form.gradeId = this.gradeIdOptions[0].value
        if (this.schoolIdOptions && this.schoolIdOptions.length) this.form.schoolId = this.schoolIdOptions[0].value
        if (this.headteacherIdOptions && this.headteacherIdOptions.length) this.form.headteacherId = this.headteacherIdOptions[0].value
        const statusDict = (this.dict && this.dict.type && this.dict.type.status) || []
        if (statusDict.length) this.form.status = statusDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const classId = row.classId || this.ids
      getClass(classId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改班级信息"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.classId != null) {
            updateClass(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addClass(this.form).then(response => {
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
      const classIds = row.classId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delClass(classIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["classViewRef"].open(row.classId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/class/export', {
        ...this.queryParams
      }, '班级信息数据.xlsx')
    }
  }
}
</script>
