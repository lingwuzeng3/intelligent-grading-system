<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="主观题评分" prop="subjectiveId">
        <el-select v-model="queryParams.subjectiveId" placeholder="请选择主观题评分" filterable clearable>
          <el-option
            v-for="item in subjectiveIdOptions"
            :key="item.value"
            :label="item.label"
            :value="item.value"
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
      <el-form-item label="修改理由" prop="reason">
        <el-input
          v-model="queryParams.reason"
          placeholder="请输入修改理由"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item label="复核时间">
        <el-date-picker v-model="dateRange" style="width: 240px" value-format="yyyy-MM-dd" type="daterange" range-separator="-" start-placeholder="开始日期" end-placeholder="结束日期"></el-date-picker>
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
          v-hasPermi="['grading:scoreReview:add']"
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
          v-hasPermi="['grading:scoreReview:edit']"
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
          v-hasPermi="['grading:scoreReview:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:scoreReview:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="scoreReviewList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="题号" align="center" prop="questionNo" width="80" />
      <el-table-column label="学号" align="center" prop="studentNo" width="140" show-overflow-tooltip />
      <el-table-column label="复核人" align="center" prop="reviewerName" width="110" />
      <el-table-column label="原评分" align="center" prop="originScore" width="160" />
      <el-table-column label="修改后评分" align="center" prop="modifyScore" width="159" />
      <el-table-column label="修改理由" align="center" prop="reason" width="159" />
      <el-table-column label="复核时间" align="center" prop="reviewTime" width="159" />
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:scoreReview:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:scoreReview:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:scoreReview:remove']"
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

    <!-- 评分复核记录详情抽屉 -->
    <scorereview-view-drawer ref="scoreReviewViewRef" />
    <!-- 添加或修改评分复核记录对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="720px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="主观题评分" prop="subjectiveId">
              <el-select v-model="form.subjectiveId" placeholder="请选择主观题评分" filterable clearable style="width: 100%" @change="onSubjectiveChange">
                <el-option
                  v-for="item in subjectiveIdOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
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
          <el-col :span="12">
            <el-form-item label="原评分" prop="originScore">
              <el-input v-model="form.originScore" placeholder="请输入原评分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="修改后评分" prop="modifyScore">
              <el-input v-model="form.modifyScore" placeholder="请输入修改后评分" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="修改理由" prop="reason">
              <el-input v-model="form.reason" type="textarea" placeholder="请输入修改理由" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="复核时间" prop="reviewTime">
              <el-date-picker clearable
                v-model="form.reviewTime"
                type="datetime"
                format="yyyy-MM-dd HH:mm"
                value-format="yyyy-MM-dd HH:mm:ss"
                placeholder="请选择复核时间"
                style="width: 100%">
              </el-date-picker>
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
import { listScoreReview, getScoreReview, delScoreReview, addScoreReview, updateScoreReview } from "@/api/grading/scoreReview"
import { listSubjectiveScore } from "@/api/grading/subjectiveScore"
import { listReviewerOptions } from "@/api/grading/options"
import { listQuestion } from "@/api/grading/question"
import XdScoreReviewViewDrawer from "./view"

export default {
  name: "XdScoreReview",
  components: { 'scorereview-view-drawer': XdScoreReviewViewDrawer },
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
      // 评分复核记录表格数据
      scoreReviewList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // subjectiveId 下拉选项
      subjectiveIdOptions: [],
      // reviewerId 下拉选项
      reviewerIdOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        subjectiveId: null,
        reviewerId: null,
        reason: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        subjectiveId: [
          { required: true, message: "主观题评分不能为空", trigger: "change" }
        ],
        reviewerId: [
          { required: true, message: "复核人不能为空", trigger: "change" }
        ],
        originScore: [
          { required: true, message: "原评分不能为空", trigger: "blur" }
        ],
        modifyScore: [
          { required: true, message: "修改后评分不能为空", trigger: "blur" }
        ],
        reason: [
          { required: true, message: "修改理由不能为空", trigger: "blur" }
        ],
        reviewTime: [
          { required: true, message: "复核时间不能为空", trigger: "change" }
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
        listSubjectiveScore({ pageNum: 1, pageSize: 1000 }),
        listQuestion({ pageNum: 1, pageSize: 1000 })
      ]).then(([ssRes, qRes]) => {
        const questionMap = {}
        ;(qRes.rows || []).forEach(q => { questionMap[q.questionId] = q.questionNo })
        this.subjectiveIdOptions = (ssRes.rows || []).map(o => {
          const no = questionMap[o.questionId]
          const base = no ? `第${no}题` : `评分 ${o.subjectiveId}`
          // 当前有效分：已复核取最终分，否则取 AI 预评分
          const current = (o.finalScore != null && Number(o.finalScore) > 0) ? o.finalScore : (o.aiScore || 0)
          return {
            value: o.subjectiveId,
            label: `${base}（${current}分）`,
            score: current
          }
        })
        if (this.open && !this.form.reviewId && this.subjectiveIdOptions.length) this.form.subjectiveId = this.subjectiveIdOptions[0].value
      })
      // reviewerId: 从阅卷业务复核人选项加载（不依赖系统用户管理权限）
      listReviewerOptions().then(res => {
        this.reviewerIdOptions = (res.data || []).map(u => ({ value: u.userId, label: u.nickName }))
        if (this.open && !this.form.reviewId && this.reviewerIdOptions.length) this.form.reviewerId = this.reviewerIdOptions[0].value
      })
    },
    /** 查询评分复核记录列表 */
    getList() {
      this.loading = true
      listScoreReview(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.scoreReviewList = response.rows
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
        reviewId: null,
        subjectiveId: null,
        reviewerId: null,
        originScore: null,
        modifyScore: null,
        reason: null,
        reviewTime: null,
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
      this.ids = selection.map(item => item.reviewId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加评分复核记录"
      // 新增时下拉框默认选中第一项，并自动带出当前评分
      this.$nextTick(() => {
        if (this.subjectiveIdOptions && this.subjectiveIdOptions.length) {
          this.form.subjectiveId = this.subjectiveIdOptions[0].value
          this.onSubjectiveChange(this.form.subjectiveId)
        }
        if (this.reviewerIdOptions && this.reviewerIdOptions.length) this.form.reviewerId = this.reviewerIdOptions[0].value
      })
    },
    /** 选择主观题后自动带出当前评分 */
    onSubjectiveChange(val) {
      const opt = (this.subjectiveIdOptions || []).find(o => o.value === val)
      if (!opt) {
        return
      }
      this.form.originScore = opt.score
      if (this.form.modifyScore == null || this.form.modifyScore === '') {
        this.form.modifyScore = opt.score
      }
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const reviewId = row.reviewId || this.ids
      getScoreReview(reviewId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改评分复核记录"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.reviewId != null) {
            updateScoreReview(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addScoreReview(this.form).then(response => {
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
      const reviewIds = row.reviewId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delScoreReview(reviewIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["scoreReviewViewRef"].open(row.reviewId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/scoreReview/export', {
        ...this.queryParams
      }, '评分复核记录数据.xlsx')
    }
  }
}
</script>
