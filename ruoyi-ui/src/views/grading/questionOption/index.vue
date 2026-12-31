<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="题目" prop="questionId">
        <el-select v-model="queryParams.questionId" placeholder="请选择题目" filterable clearable>
          <el-option
            v-for="item in questionIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="选项标识" prop="optionKey">
        <el-input
          v-model="queryParams.optionKey"
          placeholder="请输入选项标识"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="选项内容" prop="optionText">
        <el-input
          v-model="queryParams.optionText"
          placeholder="请输入选项内容"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="是否正确答案" prop="isCorrect">
        <el-select v-model="queryParams.isCorrect" placeholder="请选择是否正确答案" clearable>
          <el-option
            v-for="dict in dict.type.xd_yes_no"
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
          v-hasPermi="['grading:questionOption:add']"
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
          v-hasPermi="['grading:questionOption:edit']"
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
          v-hasPermi="['grading:questionOption:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:questionOption:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="questionOptionList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="选项标识" align="center" prop="optionKey" />
      <el-table-column label="选项内容" align="center" prop="optionText" />
      <el-table-column label="是否正确答案" align="center" prop="isCorrect">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.xd_yes_no" :value="scope.row.isCorrect"/>
        </template>
      </el-table-column>
      <el-table-column label="显示顺序" align="center" prop="orderNum" />
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:questionOption:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:questionOption:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:questionOption:remove']"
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

    <!-- 题目选项详情抽屉 -->
    <questionoption-view-drawer ref="questionOptionViewRef" />
    <!-- 添加或修改题目选项对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="题目" prop="questionId">
              <el-select v-model="form.questionId" placeholder="请选择题目" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in questionIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="选项标识" prop="optionKey">
              <el-input v-model="form.optionKey" placeholder="请输入选项标识" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="选项内容" prop="optionText">
              <el-input v-model="form.optionText" placeholder="请输入选项内容" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="选项图片" prop="optionImage">
              <image-upload v-model="form.optionImage" :limit="1" :file-size="5" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="是否正确答案" prop="isCorrect">
              <el-select v-model="form.isCorrect" placeholder="请选择是否正确答案">
                <el-option
                  v-for="dict in dict.type.xd_yes_no"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示顺序" prop="orderNum">
              <el-input v-model="form.orderNum" placeholder="请输入显示顺序" />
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
import { listQuestionOption, getQuestionOption, delQuestionOption, addQuestionOption, updateQuestionOption } from "@/api/grading/questionOption"
import { listQuestion } from "@/api/grading/question"
import XdQuestionOptionViewDrawer from "./view"

export default {
  name: "XdQuestionOption",
  components: { 'questionoption-view-drawer': XdQuestionOptionViewDrawer },
  dicts: ['xd_yes_no'],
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
      // 题目选项表格数据
      questionOptionList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // questionId 下拉选项
      questionIdOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        questionId: null,
        optionKey: null,
        optionText: null,
        isCorrect: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        questionId: [
          { required: true, message: "题目不能为空", trigger: "change" }
        ],
        optionKey: [
          { required: true, message: "选项标识不能为空", trigger: "blur" }
        ],
        optionText: [
          { required: true, message: "选项内容不能为空", trigger: "blur" }
        ],
        isCorrect: [
          { required: true, message: "是否正确答案不能为空", trigger: "change" }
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
      listQuestion({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.questionIdOptions = (res.rows || []).map(o => ({ value: o.questionId, label: `第${o.questionNo}题` }))
        if (this.open && !this.form.optionId && this.questionIdOptions.length) this.form.questionId = this.questionIdOptions[0].value
      })
    },
    /** 查询题目选项列表 */
    getList() {
      this.loading = true
      listQuestionOption(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.questionOptionList = response.rows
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
        optionId: null,
        questionId: null,
        optionKey: null,
        optionText: null,
        optionImage: null,
        isCorrect: null,
        orderNum: null,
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
      this.ids = selection.map(item => item.optionId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加题目选项"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.questionIdOptions && this.questionIdOptions.length) this.form.questionId = this.questionIdOptions[0].value
        const isCorrectDict = (this.dict && this.dict.type && this.dict.type.xd_yes_no) || []
        if (isCorrectDict.length) this.form.isCorrect = isCorrectDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const optionId = row.optionId || this.ids
      getQuestionOption(optionId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改题目选项"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.optionId != null) {
            updateQuestionOption(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addQuestionOption(this.form).then(response => {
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
      const optionIds = row.optionId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delQuestionOption(optionIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["questionOptionViewRef"].open(row.optionId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/questionOption/export', {
        ...this.queryParams
      }, '题目选项数据.xlsx')
    }
  }
}
</script>
