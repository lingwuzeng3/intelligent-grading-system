<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="科目" prop="category">
        <el-select v-model="queryParams.category" placeholder="请选择科目" filterable clearable>
          <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
        </el-select>
      </el-form-item>
      <el-form-item label="题型" prop="tag">
        <el-select v-model="queryParams.tag" placeholder="如：现代文阅读 / 完形填空" filterable allow-create default-first-option clearable>
          <el-option
            v-for="d in querySubtypeOptions"
            :key="d.value"
            :label="d.label"
            :value="d.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="题目类型" prop="questionType">
        <el-select v-model="queryParams.questionType" placeholder="请选择题目类型" clearable>
          <el-option
            v-for="dict in dict.type.question_type"
            :key="dict.value"
            :label="dict.label"
            :value="dict.value"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="题干" prop="content">
        <el-input
          v-model="queryParams.content"
          placeholder="请输入题干"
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
          icon="el-icon-upload2"
          size="mini"
          @click="openImport"
          v-hasPermi="['grading:question:add']"
        >导入题库</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-download"
          size="mini"
          @click="downloadQuestionTemplate"
          v-hasPermi="['grading:question:add']"
        >下载导入模板</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['grading:question:add']"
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
          v-hasPermi="['grading:question:edit']"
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
          v-hasPermi="['grading:question:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:question:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="questionList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="53" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="科目" align="center" prop="category" :show-overflow-tooltip="true" width="56" />
      <el-table-column label="题型" align="center" prop="tag" :show-overflow-tooltip="true" width="111">
        <template slot-scope="scope">
          <span v-if="scope.row.tag">{{ scope.row.tag }}</span>
          <span v-else class="answer-empty">未分类</span>
        </template>
      </el-table-column>
      <el-table-column label="题目类型" align="center" prop="questionType" width="88">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.question_type" :value="scope.row.questionType"/>
        </template>
      </el-table-column>
      <el-table-column label="题干" align="left" min-width="463" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <span>{{ plainContent(scope.row.content) || '-' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="答案" align="center" min-width="68" :show-overflow-tooltip="true">
        <template slot-scope="scope">
          <span v-if="scope.row.answer">{{ scope.row.answer }}</span>
          <span v-else-if="isObjective(scope.row)" class="answer-missing">未配置</span>
          <span v-else class="answer-empty">-</span>
        </template>
      </el-table-column>
      <el-table-column label="分值" align="center" prop="score" width="58" />
      <el-table-column label="显示顺序" align="center" prop="orderNum" width="79" />
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button
            size="mini"
            type="text"
            icon="el-icon-view"
            @click="handleViewData(scope.row)"
            v-hasPermi="['grading:question:query']"
          >详情</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-edit"
            @click="handleUpdate(scope.row)"
            v-hasPermi="['grading:question:edit']"
          >修改</el-button>
          <el-button
            size="mini"
            type="text"
            icon="el-icon-delete"
            @click="handleDelete(scope.row)"
            v-hasPermi="['grading:question:remove']"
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

    <!-- 题目信息详情抽屉 -->
    <question-view-drawer ref="questionViewRef" />
    <!-- 添加或修改题目信息对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="760px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="24">
            <el-form-item label="题号" prop="questionNo">
              <el-input v-model="form.questionNo" placeholder="请输入题号" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="题目类型" prop="questionType">
              <el-select v-model="form.questionType" placeholder="请选择题目类型">
                <el-option
                  v-for="dict in dict.type.question_type"
                  :key="dict.value"
                  :label="dict.label"
                  :value="dict.value"
                ></el-option>
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="科目" prop="category">
              <el-select
                v-model="form.category"
                placeholder="如：语文 / 英语"
                filterable
                allow-create
                default-first-option
                clearable
                style="width: 100%"
              >
                <el-option v-for="item in categoryOptions" :key="item" :label="item" :value="item" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="题型" prop="tag">
              <el-select
                v-model="form.tag"
                placeholder="如：现代文阅读 / 完形填空"
                filterable
                allow-create
                default-first-option
                clearable
                style="width: 100%"
              >
                <el-option v-for="d in subtypeOptions" :key="d.value" :label="d.label" :value="d.value" />
              </el-select>
              <div v-if="!form.category" class="subtype-tip">先选科目，题型会按科目收窄</div>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="题干" prop="content">
              <editor v-model="form.content" :min-height="140" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="题干图片" prop="imageUrl">
              <image-upload v-model="form.imageUrl" :limit="3" :file-size="10" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item v-if="isObjectiveForm" label="正确答案">
              <div class="answer-picker">
                <template v-if="formOptions.length">
                  <el-radio-group v-if="form.questionType === '1'" v-model="answerSingle" class="answer-options">
                    <el-radio v-for="o in formOptions" :key="o.optionKey" :label="o.optionKey" class="answer-option">
                      <span class="answer-key">{{ o.optionKey }}</span>
                      <span class="answer-text">{{ optionLabel(o.optionText) }}</span>
                    </el-radio>
                  </el-radio-group>
                  <el-checkbox-group v-else v-model="answerMulti" class="answer-options">
                    <el-checkbox v-for="o in formOptions" :key="o.optionKey" :label="o.optionKey" class="answer-option">
                      <span class="answer-key">{{ o.optionKey }}</span>
                      <span class="answer-text">{{ optionLabel(o.optionText) }}</span>
                    </el-checkbox>
                  </el-checkbox-group>
                  <div class="answer-hint">
                    保存后会把答案同步到选项上，扫描判分只认这个标记
                  </div>
                </template>
                <div v-else class="answer-tip">
                  <i class="el-icon-warning-outline" />
                  <span v-if="form.questionId">该题还没有选项，请先到「题目选项」里录入选项，再回来配答案。</span>
                  <span v-else>题目保存后，请先在「题目选项」里录入选项，再点「修改」配置正确答案。</span>
                </div>
              </div>
            </el-form-item>
            <el-form-item v-else label="参考答案" prop="answer">
              <el-input v-model="form.answer" type="textarea" placeholder="请输入参考答案" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分值" prop="score">
              <el-input v-model="form.score" placeholder="请输入分值" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="答题留白" prop="answerSpace">
              <el-input-number v-model="form.answerSpace" :min="0" :max="40" controls-position="right" style="width: 100%" placeholder="行数（0 为不预留）" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="解析" prop="analysis">
              <el-input v-model="form.analysis" type="textarea" placeholder="请输入解析" />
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

    <!-- 导入题库：选择信息 → 上传解析 → 核对导入 -->
    <el-dialog title="导入题库" :visible.sync="importOpen" width="1000px" append-to-body :close-on-click-modal="false" top="6vh" custom-class="question-import-dialog">
      <el-form :model="importForm" label-width="70px" size="small">
      <!-- 步骤条 -->
      <el-steps :active="importStep" align-center finish-status="success" class="import-steps">
        <el-step title="选择信息" description="科目与学段" />
        <el-step title="上传解析" description="上传 Word 并解析" />
        <el-step title="核对导入" description="确认题目后入库" />
      </el-steps>

      <!-- 第 1 步：选择科目与学段 -->
      <div class="import-step-card">
        <div class="step-title"><span class="step-num">1</span>选择科目与学段</div>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="科目" required>
              <el-select v-model="importForm.category" placeholder="请选择科目（用于按卷面大题归类）" filterable allow-create default-first-option style="width: 100%">
                <el-option v-for="c in categoryOptions" :key="c" :label="c" :value="c" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="学段">
              <el-select v-model="importForm.stage" placeholder="默认高中" clearable style="width: 100%">
                <el-option label="初中" value="初中" />
                <el-option label="高中" value="高中" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
      </div>

      <!-- 第 2 步：上传并解析 -->
      <div class="import-step-card">
        <div class="step-title"><span class="step-num">2</span>上传 Word 并解析</div>
        <div class="upload-row">
          <el-upload
            ref="importUpload"
            drag
            action="#"
            :auto-upload="false"
            :limit="1"
            accept=".docx"
            :file-list="importFileList"
            :on-change="handleImportFileChange"
            :on-remove="handleImportFileRemove"
            :on-exceed="handleImportExceed"
            class="upload-area"
          >
            <i class="el-icon-upload"></i>
            <div class="el-upload__text">将 .docx 试卷拖到此处，或<em>点击选择</em></div>
          </el-upload>
          <div class="upload-side">
            <div class="format-tip">
              <i class="el-icon-info" />
              <div>
                <div class="tip-main">仅支持 Word .docx（.doc 请先另存为 .docx）</div>
                <div class="tip-sub">题号如「1.」，选项如「A.」，分值如「（2分）」</div>
              </div>
            </div>
            <el-button icon="el-icon-download" size="mini" @click="downloadQuestionTemplate">下载 Word 模板</el-button>
            <el-button
              type="primary"
              icon="el-icon-search"
              :loading="importParsing"
              :disabled="!importFile"
              @click="doParseDocument"
              style="width: 100%; margin-top: 10px"
            >解析文件</el-button>
            <div v-if="parsedQuestions.length" class="parse-result">
              已解析 <b>{{ parsedQuestions.length }}</b> 道题<template v-if="parsedMeta.usedOcr">（OCR 识别）</template>
            </div>
          </div>
        </div>
      </div>

      <!-- 第 3 步：核对并导入 -->
      <div class="import-step-card" :class="{ 'step-empty': !parsedQuestions.length }">
        <div class="step-title">
          <span class="step-num">3</span>核对题目并导入
          <span v-if="!parsedQuestions.length" class="step-wait">（请先完成第 2 步解析）</span>
        </div>
        <el-table v-if="parsedQuestions.length" :data="parsedQuestions" border size="mini" max-height="360">
          <el-table-column label="序号" width="50" align="center">
            <template #default="{ $index }">{{ $index + 1 }}</template>
          </el-table-column>
          <el-table-column label="题号" width="70" align="center" prop="questionNo" />
          <el-table-column label="题型" width="100" align="center">
            <template slot-scope="scope">
              <dict-tag :options="dict.type.question_type" :value="scope.row.questionType" />
            </template>
          </el-table-column>
          <el-table-column label="分值" width="80" align="center">
            <template slot-scope="scope">
              <el-input v-model="scope.row.score" size="mini" />
            </template>
          </el-table-column>
          <el-table-column label="题干" prop="content" :show-overflow-tooltip="true" />
          <el-table-column label="选项" width="200" :show-overflow-tooltip="true">
            <template slot-scope="scope">{{ optionSummary(scope.row.options) }}</template>
          </el-table-column>
          <el-table-column label="答案" width="70" align="center">
            <template slot-scope="scope">
              <el-input v-model="scope.row.answer" size="mini" placeholder="如 B / AC" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="60" align="center">
            <template slot-scope="scope">
              <el-button type="text" size="mini" class="danger-text" @click="parsedQuestions.splice(scope.$index, 1)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div v-else class="empty-hint">
          <i class="el-icon-document" />
          <span>上传并解析文件后，题目将显示在这里，可修改分值、答案或删除不需要的题目</span>
        </div>
      </div>
      </el-form>

      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="importLoading" :disabled="!parsedQuestions.length" @click="submitImport">导 入</el-button>
        <el-button @click="importOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listQuestion, getQuestion, delQuestion, addQuestion, updateQuestion, saveQuestionAnswer, parseQuestionDocument, importQuestionDocument } from "@/api/grading/question"
import { listQuestionOption } from "@/api/grading/questionOption"
import { listCourse } from "@/api/grading/course"
import XdQuestionViewDrawer from "./view"

export default {
  name: "XdQuestion",
  components: { 'question-view-drawer': XdQuestionViewDrawer },
  dicts: ['question_type', 'xd_difficulty', 'question_subtype'],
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
      // 题目信息表格数据
      questionList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // 科目下拉选项
      categoryOptions: [],
      // 导入题库
      importOpen: false,
      importParsing: false,
      importLoading: false,
      questionTemplateUrl: process.env.BASE_URL + 'templates/question-bank-import-template.docx',
      importFile: null,
      importFileList: [],
      importForm: {
        category: null,
        stage: null
      },
      parsedQuestions: [],
      parsedMeta: {
        lineCount: 0,
        usedOcr: false
      },
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        // 题目统一归入公共题库
        paperId: 0,
        questionType: null,
        category: null,
        tag: null,
        content: null,
      },
      // 表单参数
      form: {},
      // 当前题目的选项（客观题配答案用）
      formOptions: [],
      // 单选答案
      answerSingle: '',
      // 多选答案
      answerMulti: [],
      // 表单校验
      rules: {
        questionNo: [
          { required: true, message: "题号不能为空", trigger: "blur" }
        ],
        questionType: [
          { required: true, message: "题目类型不能为空", trigger: "change" }
        ],
        content: [
          { required: true, message: "题干不能为空", trigger: "blur" }
        ],
        score: [
          { required: true, message: "分值不能为空", trigger: "blur" }
        ]
      }
    }
  },
  computed: {
    /** 当前表单是否为客观题（1 单选 / 2 多选），这类题需要直接配答案 */
    isObjectiveForm() {
      return this.form.questionType === '1' || this.form.questionType === '2'
    },
    /** 表单里的细分题型候选：按试题分类过滤字典，remark 里登记了适用科目 */
    subtypeOptions() {
      return this.filterSubtypeByCategory(this.form.category)
    },
    /** 查询区的细分题型候选 */
    querySubtypeOptions() {
      return this.filterSubtypeByCategory(this.queryParams.category)
    },
    /** 导入步骤：0=选择信息，1=上传解析，2=核对导入 */
    importStep() {
      if (this.parsedQuestions.length) return 2
      if (this.importFile) return 1
      return 0
    }
  },
  created() {
    this.getList()
    this.loadOptions()
  },
  methods: {
    /** 下载可直接用于解析的题库 Word 模板 */
    downloadQuestionTemplate() {
      const link = document.createElement('a')
      link.href = this.questionTemplateUrl
      link.download = '题库导入模板.docx'
      document.body.appendChild(link)
      link.click()
      document.body.removeChild(link)
    },
    /** 打开导入题库弹窗 */
    openImport() {
      this.importFile = null
      this.importFileList = []
      this.parsedQuestions = []
      this.parsedMeta = { lineCount: 0, usedOcr: false }
      this.importForm = {
        category: null,
        stage: null
      }
      this.importOpen = true
      this.$nextTick(() => {
        if (this.$refs.importUpload) this.$refs.importUpload.clearFiles()
      })
    },
    /** 选择文件：只保留最新一个，并校验格式 */
    handleImportFileChange(file, fileList) {
      if (!/\.docx$/i.test(file.name || '')) {
        this.$modal.msgError("只支持 .docx 文件（.doc 请先另存为 .docx）")
        this.importFile = null
        this.importFileList = []
        this.$nextTick(() => {
          if (this.$refs.importUpload) this.$refs.importUpload.clearFiles()
        })
        return
      }
      this.importFile = file.raw
      this.importFileList = fileList.slice(-1)
      this.parsedQuestions = []
      this.parsedMeta = { lineCount: 0, usedOcr: false }
    },
    /** 移除已选文件 */
    handleImportFileRemove() {
      this.importFile = null
      this.importFileList = []
      this.parsedQuestions = []
    },
    /** 超出单文件限制 */
    handleImportExceed() {
      this.$modal.msgWarning("一次只能解析一个文件，请先移除已选文件")
    },
    /** 解析文件，拿到题目初稿 */
    doParseDocument() {
      if (!this.importForm.category) return this.$modal.msgWarning("请先选择科目")
      if (!this.importFile) return this.$modal.msgWarning("请先选择试卷文件")
      const formData = new FormData()
      formData.append("file", this.importFile)
      this.importParsing = true
      parseQuestionDocument(formData).then(res => {
        const data = res.data || {}
        this.parsedQuestions = data.questions || []
        this.parsedMeta = { lineCount: data.lineCount || 0, usedOcr: !!data.usedOcr }
        if (!this.parsedQuestions.length) this.$modal.msgError("导入错误，请联系管理员")
      }).finally(() => {
        this.importParsing = false
      })
    },
    /** 选项摘要：A. xxx  B. xxx */
    optionSummary(options) {
      if (!options || !options.length) return ""
      return options.map(o => (o.key || "") + ". " + (o.text || "")).join("  ")
    },
    /** 确认导入到公共题库 */
    submitImport() {
      if (!this.importForm.category) return this.$modal.msgWarning("请先选择科目")
      if (!this.parsedQuestions.length) return this.$modal.msgWarning("没有可导入的题目")
      this.$modal.confirm("确认把 " + this.parsedQuestions.length + " 道题导入到题库？").then(() => {
        const total = this.parsedQuestions.length
        this.importLoading = true
        importQuestionDocument({
          paperId: 0,
          category: this.importForm.category,
          stage: this.importForm.stage,
          questions: this.parsedQuestions
        }).then(res => {
          const added = Number(res.data) || 0
          const skipped = Math.max(total - added, 0)
          this.$modal.msgSuccess(skipped > 0
            ? "已导入 " + added + " 道题，跳过 " + skipped + " 道重复题"
            : "已导入 " + added + " 道题")
          this.importOpen = false
          this.getList()
        }).finally(() => {
          this.importLoading = false
        })
      }).catch(() => {})
    },
    /** 加载下拉选项数据 */
    loadOptions() {
      if (!this.categoryOptions.length) {
        listCourse({ pageNum: 1, pageSize: 1000 }).then(res => {
          const names = (res.rows || []).map(o => String(o.courseName || '')).filter(Boolean)
          this.categoryOptions = Array.from(new Set(names))
        })
      }
    },
    /** 按科目过滤细分题型：remark 为空视为通用，任何科目都显示 */
    filterSubtypeByCategory(category) {
      const all = (this.dict && this.dict.type && this.dict.type.question_subtype) || []
      const cat = (category || '').trim()
      if (!cat) {
        return all
      }
      const hit = all.filter(d => {
        const remark = ((d.raw && d.raw.remark) || '').trim()
        return !remark || remark.indexOf(cat) >= 0
      })
      return hit.length ? hit : all
    },
    /** 加载题目选项（客观题配答案用），并回填已选中的正确项 */
    loadFormOptions(questionId) {
      this.formOptions = []
      this.answerSingle = ''
      this.answerMulti = []
      if (!questionId) return
      listQuestionOption({ questionId: questionId, pageNum: 1, pageSize: 100 }).then(res => {
        const rows = (res.rows || []).slice().sort((a, b) => (a.orderNum || 0) - (b.orderNum || 0))
        this.formOptions = rows
        const picked = rows.filter(o => o.isCorrect === '1').map(o => o.optionKey)
        if (picked.length) {
          this.answerSingle = picked[0]
          this.answerMulti = picked
        } else if (this.form.answer) {
          // 选项没打正确标记时，用参考答案文本回填，方便老师一眼看出差异
          const keys = Array.from(new Set(String(this.form.answer).toUpperCase().replace(/[^A-Z0-9]/g, '').split('')))
          this.answerSingle = keys[0] || ''
          this.answerMulti = keys
        }
      }).catch(() => {
        this.formOptions = []
      })
    },
    /** 选项文本摘要：去 HTML 标签并截断 */
    optionLabel(text) {
      const plain = String(text == null ? '' : text).replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim()
      if (!plain) return '（无内容）'
      return plain.length > 18 ? plain.slice(0, 18) + '…' : plain
    },
    /** 列表题干：去掉富文本标签后展示 */
    plainContent(text) {
      return String(text == null ? '' : text).replace(/<[^>]+>/g, '').replace(/\s+/g, ' ').trim()
    },
    /** 是否客观题（列表里据此提示「未配置」答案） */
    isObjective(row) {
      return !!row && (row.questionType === '1' || row.questionType === '2')
    },
    /** 查询题目信息列表 */
    getList() {
      this.loading = true
      listQuestion(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.questionList = response.rows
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
        questionId: null,
        // 新增题目统一归入公共题库
        paperId: 0,
        parentId: null,
        questionNo: null,
        questionType: null,
        category: null,
        tag: null,
        content: null,
        answer: null,
        score: null,
        analysis: null,
        imageUrl: null,
        answerSpace: null,
        orderNum: null,
        delFlag: "0",
        createBy: null,
        createTime: null,
        updateBy: null,
        updateTime: null
      }
      this.resetForm("form")
      this.formOptions = []
      this.answerSingle = ''
      this.answerMulti = []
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
      this.ids = selection.map(item => item.questionId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加题目信息"
      // 新增默认写入公共题库
      this.$nextTick(() => {
        const questionTypeDict = (this.dict && this.dict.type && this.dict.type.question_type) || []
        if (questionTypeDict.length) this.form.questionType = questionTypeDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const questionId = row.questionId || this.ids
      getQuestion(questionId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改题目信息"
        this.loadFormOptions(response.data.questionId)
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (!valid) return
        const isEdit = this.form.questionId != null
        const objective = this.isObjectiveForm
        const hasOptions = this.formOptions.length > 0
        // 客观题：把勾选的答案字母写回参考答案字段，保存后同步到选项标记
        if (objective && hasOptions) {
          const keys = this.form.questionType === '1'
            ? (this.answerSingle ? [this.answerSingle] : [])
            : (this.answerMulti || []).slice().sort()
          if (!keys.length) {
            return this.$modal.msgWarning("请选择正确答案")
          }
          this.form.answer = keys.join("")
        }
        const request = isEdit ? updateQuestion(this.form) : addQuestion(this.form)
        request.then(() => {
          if (objective && isEdit && hasOptions) {
            return saveQuestionAnswer(this.form.questionId, this.form.answer).then(() => {
              this.$modal.msgSuccess("修改成功，已按答案同步选项标记")
            })
          }
          this.$modal.msgSuccess(isEdit ? "修改成功" : "新增成功")
          if (!isEdit && objective) {
            this.$modal.msgWarning("题目已新建：请先在「题目选项」录入选项，再编辑该题配置正确答案")
          }
        }).then(() => {
          this.open = false
          this.getList()
        }).catch(() => {})
      })
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const questionIds = row.questionId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delQuestion(questionIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["questionViewRef"].open(row.questionId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/question/export', {
        ...this.queryParams
      }, '题目信息数据.xlsx')
    }
  }
}
</script>

<style>
.question-import-dialog .import-steps {
  margin: 4px 0 20px;
}
.import-step-card {
  border: 1px solid #ebeef5;
  border-radius: 8px;
  padding: 14px 16px;
  margin-bottom: 14px;
  background: #fafbfc;
}
.import-step-card.step-empty {
  border-style: dashed;
  background: #f5f7fa;
}
.step-title {
  display: flex;
  align-items: center;
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 12px;
}
.step-title .step-num {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #409eff;
  color: #fff;
  font-size: 13px;
  margin-right: 8px;
  flex-shrink: 0;
}
.step-title .step-wait {
  font-size: 12px;
  font-weight: normal;
  color: #909399;
  margin-left: 8px;
}
.upload-row {
  display: flex;
  gap: 16px;
  align-items: stretch;
}
.upload-area {
  flex: 1;
}
.upload-area .el-upload-dragger {
  width: 100%;
  padding: 24px 10px;
}
.upload-side {
  width: 240px;
  display: flex;
  flex-direction: column;
}
.format-tip {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  padding: 8px 10px;
  background: #ecf5ff;
  border-radius: 6px;
  margin-bottom: 10px;
}
.format-tip .el-icon-info {
  color: #409eff;
  margin-top: 2px;
}
.format-tip .tip-main {
  font-size: 12px;
  color: #303133;
  line-height: 1.5;
}
.format-tip .tip-sub {
  font-size: 12px;
  color: #606266;
  line-height: 1.5;
  margin-top: 2px;
}
.parse-result {
  margin-top: 8px;
  font-size: 12px;
  color: #67c23a;
  text-align: center;
}
.empty-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 28px 0;
  color: #909399;
  font-size: 13px;
}
.empty-hint .el-icon-document {
  font-size: 24px;
  color: #c0c4cc;
}
.danger-text {
  color: #f56c6c;
}

/* 直接配答案 */
.answer-picker {
  width: 100%;
}
.answer-options {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.answer-option {
  display: flex;
  align-items: center;
  width: 100%;
  margin-right: 0;
  height: auto;
  line-height: 1.6;
  padding: 3px 0;
}
.answer-option .el-radio__label,
.answer-option .el-checkbox__label {
  display: inline-flex;
  align-items: baseline;
  gap: 6px;
  white-space: normal;
  word-break: break-all;
}
.answer-key {
  flex-shrink: 0;
  min-width: 16px;
  font-weight: 600;
  color: #1f2d3d;
}
.answer-text {
  color: #606266;
}
.answer-hint {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: #909399;
}
.answer-tip {
  display: flex;
  align-items: flex-start;
  gap: 6px;
  padding: 8px 10px;
  border-radius: 4px;
  background: #fdf6ec;
  color: #b88230;
  font-size: 12.5px;
  line-height: 1.7;
}
.answer-tip i {
  margin-top: 2px;
}
.answer-missing {
  color: #e6a23c;
}
.answer-empty {
  color: #c0c4cc;
}
.subtype-tip {
  margin-top: 2px;
  font-size: 12px;
  line-height: 1.5;
  color: #909399;
}
</style>
