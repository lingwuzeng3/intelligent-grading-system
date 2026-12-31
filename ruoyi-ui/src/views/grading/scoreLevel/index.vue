<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="考试名称" prop="examId">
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
      <el-form-item label="等级名称" prop="levelName">
        <el-input
          v-model="queryParams.levelName"
          placeholder="请输入等级名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 成绩等级分布（真实统计） -->
    <el-card class="box-card distribution-card" shadow="never">
      <div slot="header" class="distribution-header">
        <span>成绩等级分布</span>
        <el-select
          v-model="distExamCourseId"
          size="mini"
          placeholder="全部考试科目"
          clearable
          style="width: 240px"
          @change="loadDistribution"
        >
          <el-option v-for="item in distExamCourseOptions" :key="item.value" :label="item.label" :value="item.value" />
        </el-select>
      </div>
      <el-row :gutter="12">
        <el-col :span="4" v-for="d in distribution" :key="d.level">
          <div class="level-box">
            <div class="level-box__name">{{ levelLabel(d.level) }}</div>
            <div class="level-box__count">{{ d.studentCount }} 人</div>
            <div class="level-box__rate">占比 {{ d.rate }}%</div>
            <div class="level-box__avg">均分 {{ d.avgScore }}</div>
          </div>
        </el-col>
        <el-col :span="24" v-if="!distribution.length">
          <div class="level-empty">该范围内暂无成绩数据，请先在【成绩汇总】中重算成绩</div>
        </el-col>
      </el-row>
      <div v-if="distribution.length" class="distribution-total">共统计 {{ distributionTotal }} 名学生</div>
    </el-card>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['grading:scoreLevel:add']"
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
          v-hasPermi="['grading:scoreLevel:edit']"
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
          v-hasPermi="['grading:scoreLevel:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:scoreLevel:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="scoreLevelList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="55" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="考试名称" align="center" prop="examName" min-width="180" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          {{ scope.row.examName || '全部考试' }}
        </template>
      </el-table-column>
      <el-table-column label="科目" align="center" prop="courseName" width="120" />
      <el-table-column label="等级名称" align="center" prop="levelName" width="120" />
      <el-table-column label="最高分" align="center" prop="maxScore" width="100" />
      <el-table-column label="最低分" align="center" prop="minScore" width="100" />
      <el-table-column label="操作" width="200" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:scoreLevel:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:scoreLevel:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:scoreLevel:remove']"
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

    <!-- 成绩等级配置详情抽屉 -->
    <scorelevel-view-drawer ref="scoreLevelViewRef" />
    <!-- 添加或修改成绩等级配置对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="800px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="考试名称" prop="examId">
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
            <el-form-item label="等级名称" prop="levelName">
              <el-input v-model="form.levelName" placeholder="请输入等级名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="等级编码" prop="levelCode">
              <el-select v-model="form.levelCode" placeholder="请选择等级编码">
                <el-option
                  v-for="dict in dict.type.score_level"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最低分" prop="minScore">
              <el-input v-model="form.minScore" placeholder="请输入最低分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="最高分" prop="maxScore">
              <el-input v-model="form.maxScore" placeholder="请输入最高分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="显示颜色" prop="color">
              <el-input v-model="form.color" placeholder="请输入显示颜色" />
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
import { listScoreLevel, getScoreLevel, delScoreLevel, addScoreLevel, updateScoreLevel, getLevelDistribution } from "@/api/grading/scoreLevel"
import { listCourse } from "@/api/grading/course"
import { listExamCourse } from "@/api/grading/examCourse"
import { listExam } from "@/api/grading/exam"
import XdScoreLevelViewDrawer from "./view"

export default {
  name: "XdScoreLevel",
  components: { 'scorelevel-view-drawer': XdScoreLevelViewDrawer },
  dicts: ['score_level'],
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
      // 成绩等级配置表格数据
      scoreLevelList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // courseId 下拉选项
      courseIdOptions: [],
      // examId 下拉选项
      examIdOptions: [],
      // 等级分布统计
      distribution: [],
      distributionTotal: 0,
      distExamCourseId: null,
      distExamCourseOptions: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        examId: null,
        courseId: null,
        levelName: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        levelName: [
          { required: true, message: "等级名称不能为空", trigger: "blur" }
        ],
        levelCode: [
          { required: true, message: "等级编码不能为空", trigger: "change" }
        ],
        minScore: [
          { required: true, message: "最低分不能为空", trigger: "blur" }
        ],
        maxScore: [
          { required: true, message: "最高分不能为空", trigger: "blur" }
        ]
      }
    }
  },
  created() {
    this.getList()
    this.loadOptions()
    this.loadDistribution()
    this.loadDistOptions()
  },
  methods: {
    /** 加载等级分布筛选用的考试科目选项 */
    loadDistOptions() {
      Promise.all([
        listExamCourse({ pageNum: 1, pageSize: 1000 }),
        listExam({ pageNum: 1, pageSize: 1000 }),
        listCourse({ pageNum: 1, pageSize: 1000 })
      ]).then(([ecRes, examRes, courseRes]) => {
        const examMap = {}
        ;(examRes.rows || []).forEach(e => { examMap[e.examId] = e.examName })
        const courseMap = {}
        ;(courseRes.rows || []).forEach(c => { courseMap[c.courseId] = c.courseName })
        this.distExamCourseOptions = (ecRes.rows || []).map(o => ({
          value: o.examCourseId,
          label: [examMap[o.examId], courseMap[o.courseId]].filter(Boolean).join(' - ') || String(o.examCourseId)
        }))
      })
    },
    /** 查询成绩等级分布 */
    loadDistribution() {
      getLevelDistribution({ examCourseId: this.distExamCourseId }).then(res => {
        const data = res.data || {}
        this.distribution = data.distributions || []
        this.distributionTotal = data.total || 0
      })
    },
    /** 等级编码转名称 */
    levelLabel(code) {
      const list = (this.dict && this.dict.type && this.dict.type.score_level) || []
      const hit = list.find(d => d.value === code)
      return hit ? hit.label : (code || '-')
    },
    /** 加载下拉选项数据 */
    loadOptions() {
      listCourse({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.courseIdOptions = (res.rows || []).map(o => ({ value: o.courseId, label: String(o.courseName) }))
        if (this.open && !this.form.levelId && this.courseIdOptions.length) this.form.courseId = this.courseIdOptions[0].value
      })
      listExam({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.examIdOptions = (res.rows || []).map(o => ({ value: o.examId, label: String(o.examName) }))
      })
    },
    /** 查询成绩等级配置列表 */
    getList() {
      this.loading = true
      listScoreLevel(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.scoreLevelList = response.rows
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
        levelId: null,
        examId: null,
        courseId: null,
        levelName: null,
        levelCode: null,
        minScore: null,
        maxScore: null,
        color: null,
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
      this.ids = selection.map(item => item.levelId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加成绩等级配置"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.courseIdOptions && this.courseIdOptions.length) this.form.courseId = this.courseIdOptions[0].value
        const levelCodeDict = (this.dict && this.dict.type && this.dict.type.score_level) || []
        if (levelCodeDict.length) this.form.levelCode = levelCodeDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const levelId = row.levelId || this.ids
      getScoreLevel(levelId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改成绩等级配置"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.levelId != null) {
            updateScoreLevel(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addScoreLevel(this.form).then(response => {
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
      const levelIds = row.levelId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delScoreLevel(levelIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["scoreLevelViewRef"].open(row.levelId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/scoreLevel/export', {
        ...this.queryParams
      }, '成绩等级配置数据.xlsx')
    }
  }
}
</script>

<style scoped>
.distribution-card {
  margin-bottom: 12px;
}
.distribution-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.level-box {
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px;
  text-align: center;
  background: #fafcff;
}
.level-box__name {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
}
.level-box__count {
  font-size: 20px;
  font-weight: 700;
  color: #1f6fb8;
  margin: 6px 0;
}
.level-box__rate {
  font-size: 12px;
  color: #606266;
}
.level-box__avg {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
.level-empty {
  text-align: center;
  color: #909399;
  font-size: 13px;
  padding: 18px 0;
}
.distribution-total {
  margin-top: 10px;
  font-size: 12px;
  color: #909399;
  text-align: right;
}
</style>
