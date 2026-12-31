<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="答题卡" prop="sheetId">
        <el-select v-model="queryParams.sheetId" placeholder="请选择答题卡" filterable clearable>
          <el-option
            v-for="item in sheetIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
          />
        </el-select>
      </el-form-item>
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
      <el-form-item label="AI评语建议" prop="aiSuggest">
        <el-input
          v-model="queryParams.aiSuggest"
          placeholder="请输入AI评语建议"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="复核状态" prop="reviewStatus">
        <el-select v-model="queryParams.reviewStatus" placeholder="请选择复核状态" clearable>
          <el-option
            v-for="dict in dict.type.review_status"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="复核人" prop="reviewerId">
        <el-select v-model="queryParams.reviewerId" placeholder="请选择复核人" filterable clearable>
          <el-option
            v-for="item in reviewerIdOptions"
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
          v-hasPermi="['grading:subjectiveScore:add']"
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
          v-hasPermi="['grading:subjectiveScore:edit']"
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
          v-hasPermi="['grading:subjectiveScore:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:subjectiveScore:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="subjectiveScoreList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="题号" align="center" prop="questionNo" width="80" />
      <el-table-column label="学号" align="center" prop="studentNo" width="140" show-overflow-tooltip />
      <el-table-column label="最终得分" align="center" prop="finalScore" width="194" />
      <el-table-column label="AI评分" align="center" prop="aiScore" width="191" />
      <el-table-column label="教师评分" align="center" prop="teacherScore" width="191" />
      <el-table-column label="复核状态" align="center" prop="reviewStatus" width="191">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.review_status" :value="scope.row.reviewStatus"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:subjectiveScore:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-magic-stick"
            @click="handleAiScore(scope.row)"
            v-hasPermi="['grading:subjectiveScore:edit']"
          >AI评阅</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:subjectiveScore:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:subjectiveScore:remove']"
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

    <!-- 主观题评分详情抽屉 -->
    <subjectivescore-view-drawer ref="subjectiveScoreViewRef" />
    <!-- 添加或修改主观题评分对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="答题卡" prop="sheetId">
              <el-select v-model="form.sheetId" placeholder="请选择答题卡" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in sheetIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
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
            <el-form-item label="最终得分" prop="finalScore">
              <el-input v-model="form.finalScore" placeholder="请输入最终得分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="AI评分" prop="aiScore">
              <el-input v-model="form.aiScore" placeholder="请输入AI评分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="教师评分" prop="teacherScore">
              <el-input v-model="form.teacherScore" placeholder="请输入教师评分" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="AI评语建议" prop="aiSuggest">
              <el-input v-model="form.aiSuggest" type="textarea" placeholder="请输入AI评语建议" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="复核状态" prop="reviewStatus">
              <el-select v-model="form.reviewStatus" placeholder="请选择复核状态">
                <el-option
                  v-for="dict in dict.type.review_status"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="复核人" prop="reviewerId">
              <el-select v-model="form.reviewerId" placeholder="请选择复核人" filterable clearable style="width: 100%">
                <el-option
                  v-for="item in reviewerIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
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
import { listSubjectiveScore, getSubjectiveScore, delSubjectiveScore, addSubjectiveScore, updateSubjectiveScore, aiScoreSubjectiveScore } from "@/api/grading/subjectiveScore"
import { listReviewerOptions } from "@/api/grading/options"
import { listAnswerSheet } from "@/api/grading/answerSheet"
import { listQuestion } from "@/api/grading/question"
import { listStudent } from "@/api/grading/student"
import XdSubjectiveScoreViewDrawer from "./view"

export default {
  name: "XdSubjectiveScore",
  components: { 'subjectivescore-view-drawer': XdSubjectiveScoreViewDrawer },
  dicts: ['review_status'],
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
      // 主观题评分表格数据
      subjectiveScoreList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // sheetId 下拉选项
      sheetIdOptions: [],
      // questionId 下拉选项
      questionIdOptions: [],
      // reviewerId 下拉选项
      reviewerIdOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        sheetId: null,
        questionId: null,
        aiSuggest: null,
        reviewStatus: null,
        reviewerId: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        sheetId: [
          { required: true, message: "答题卡不能为空", trigger: "change" }
        ],
        questionId: [
          { required: true, message: "题目不能为空", trigger: "change" }
        ],
        finalScore: [
          { required: true, message: "最终得分不能为空", trigger: "blur" }
        ],
        reviewStatus: [
          { required: true, message: "复核状态不能为空", trigger: "change" }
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
        listAnswerSheet({ pageNum: 1, pageSize: 1000 }),
        listStudent({ pageNum: 1, pageSize: 1000 })
      ]).then(([sheetRes, stuRes]) => {
        const stuMap = {}
        ;(stuRes.rows || []).forEach(s => { stuMap[s.studentId] = s.realName })
        this.sheetIdOptions = (sheetRes.rows || []).map(o => ({
          value: o.sheetId,
          label: `${o.studentName || stuMap[o.studentId] || '未知学生'}${o.examCourseName ? ' - ' + o.examCourseName : ''}${o.anonNo ? '（密号 ' + o.anonNo + '）' : ''}`
        }))
        if (this.open && !this.form.subjectiveId && this.sheetIdOptions.length) this.form.sheetId = this.sheetIdOptions[0].value
      })
      listQuestion({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.questionIdOptions = (res.rows || []).map(o => ({ value: o.questionId, label: `第${o.questionNo}题` }))
        if (this.open && !this.form.subjectiveId && this.questionIdOptions.length) this.form.questionId = this.questionIdOptions[0].value
      })
      // reviewerId: 从阅卷业务复核人选项加载（不依赖系统用户管理权限）
      listReviewerOptions().then(res => {
        this.reviewerIdOptions = (res.data || []).map(u => ({ value: u.userId, label: u.nickName }))
        if (this.open && !this.form.subjectiveId && this.reviewerIdOptions.length) this.form.reviewerId = this.reviewerIdOptions[0].value
      })
    },
    /** 查询主观题评分列表 */
    getList() {
      this.loading = true
      listSubjectiveScore(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.subjectiveScoreList = response.rows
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
        subjectiveId: null,
        sheetId: null,
        questionId: null,
        finalScore: null,
        aiScore: null,
        teacherScore: null,
        aiSuggest: null,
        reviewStatus: null,
        reviewerId: null,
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
      this.ids = selection.map(item => item.subjectiveId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加主观题评分"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.sheetIdOptions && this.sheetIdOptions.length) this.form.sheetId = this.sheetIdOptions[0].value
        if (this.questionIdOptions && this.questionIdOptions.length) this.form.questionId = this.questionIdOptions[0].value
        if (this.reviewerIdOptions && this.reviewerIdOptions.length) this.form.reviewerId = this.reviewerIdOptions[0].value
        const reviewStatusDict = (this.dict && this.dict.type && this.dict.type.review_status) || []
        if (reviewStatusDict.length) this.form.reviewStatus = reviewStatusDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const subjectiveId = row.subjectiveId || this.ids
      getSubjectiveScore(subjectiveId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改主观题评分"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.subjectiveId != null) {
            updateSubjectiveScore(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addSubjectiveScore(this.form).then(response => {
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
      const subjectiveIds = row.subjectiveId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delSubjectiveScore(subjectiveIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** AI 评阅：对已识别的作答重新调用大模型打分 */
    handleAiScore(row) {
      this.$modal.confirm('确认对该主观题重新执行 AI 评阅？评分后会重置为待复核状态。').then(() => {
        return aiScoreSubjectiveScore(row.subjectiveId)
      }).then(res => {
        const data = res.data || {}
        this.$modal.msgSuccess('AI 评阅完成，AI 评分：' + (data.aiScore == null ? '-' : data.aiScore))
        this.getList()
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["subjectiveScoreViewRef"].open(row.subjectiveId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/subjectiveScore/export', {
        ...this.queryParams
      }, '主观题评分数据.xlsx')
    }
  }
}
</script>
