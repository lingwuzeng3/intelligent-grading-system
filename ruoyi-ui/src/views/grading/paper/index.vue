<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="试卷名称" prop="paperName">
        <el-input
          v-model="queryParams.paperName"
          placeholder="请输入试卷名称"
          clearable
          @keyup.enter.native="handleQuery"
        />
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
            v-for="dict in dict.type.paper_status"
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
      <el-col :span="2.5">
        <el-button
          type="primary"
          icon="el-icon-magic-stick"
          size="mini"
          @click="openComposeFlow"
          v-hasPermi="['grading:paper:add']"
        >新建试卷并组卷</el-button>
      </el-col>
      <el-col :span="2.5">
        <el-button
          type="success"
          plain
          icon="el-icon-upload2"
          size="mini"
          @click="openImportFile"
          v-hasPermi="['grading:paper:add']"
        >导入试卷文件</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['grading:paper:add']"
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
          v-hasPermi="['grading:paper:edit']"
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
          v-hasPermi="['grading:paper:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['grading:paper:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="paperList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="序号" width="53" align="center">
        <template #default="{ $index }">
          {{ $index + 1 }}
        </template>
      </el-table-column>
      <el-table-column label="试卷名称" align="center" prop="paperName" min-width="100" />
      <el-table-column label="考试安排" align="center" prop="examName" width="300" />
      <el-table-column label="科目" align="center" prop="courseName" width="100" />
      <el-table-column label="总分" align="center" prop="totalScore" width="100" />
      <el-table-column label="题目数量" align="center" prop="questionCount" width="100" />
      <el-table-column label="试卷类型" align="center" prop="paperType" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.paper_type" :value="scope.row.paperType"/>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.paper_status" :value="scope.row.status"/>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="260" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <div class="action-line">
            <el-button
              size="mini"
              type="text"
              icon="el-icon-magic-stick"
              @click="handleAutoCompose(scope.row)"
              v-hasPermi="['grading:paper:edit']"
            >智能组卷</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-document"
              @click="handleOriginalPreview(scope.row)"
              v-hasPermi="['grading:paper:query']"
            >原卷预览</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-printer"
              @click="handlePreview(scope.row)"
              v-hasPermi="['grading:paper:query']"
            >预览打印</el-button>
          </div>
          <div class="action-line">
            <el-button
              size="mini"
              type="text"
              icon="el-icon-link"
              @click="handleBindGrade(scope.row)"
              v-hasPermi="['grading:paper:edit']"
            >绑定年级</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-view"
              @click="handleViewData(scope.row)"
              v-hasPermi="['grading:paper:query']"
            >详情</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-edit"
              @click="handleUpdate(scope.row)"
              v-hasPermi="['grading:paper:edit']"
            >修改</el-button>
            <el-button
              size="mini"
              type="text"
              icon="el-icon-delete"
              @click="handleDelete(scope.row)"
              v-hasPermi="['grading:paper:remove']"
            >删除</el-button>
          </div>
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

    <!-- 试卷模板详情抽屉 -->
    <paper-view-drawer ref="paperViewRef" />

    <!-- 导入试卷文件：Word 直接生成试卷与题目 -->
    <el-dialog title="导入试卷文件" :visible.sync="importFileOpen" width="760px" append-to-body :close-on-click-modal="false">
      <el-form :model="importFileForm" label-width="90px" size="small">
        <el-form-item label="考试科目" required>
          <el-select v-model="importFileForm.courseId" placeholder="请选择考试科目（语文、数学、英语…）" filterable style="width: 100%" @change="handleImportCourseChange">
            <el-option v-for="item in importSubjectOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="试卷名称">
          <el-select v-model="importFileForm.paperId" placeholder="请选择该科目下已有的试卷" filterable clearable style="width: 100%" @change="handleImportPaperChange">
            <el-option v-for="item in importPaperOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
          <div style="color: #909399; font-size: 12px; line-height: 18px">
            选择已有试卷会覆盖该卷的题目与原卷；该科目下只有一张空白卷时自动选中并覆盖，不选则按文件名新建
          </div>
        </el-form-item>
        <el-form-item label="试卷文件">
          <el-upload
            ref="paperImportUpload"
            drag
            action="#"
            :auto-upload="false"
            :limit="1"
            accept=".docx"
            :file-list="importFileList"
            :on-change="handleImportFileChange"
            :on-remove="handleImportFileRemove"
            :on-exceed="handleImportFileExceed"
            style="width: 100%"
          >
            <i class="el-icon-upload"></i>
            <div class="el-upload__text">将 .docx 试卷拖到此处，或<em>点击选择</em></div>
            <div slot="tip" class="el-upload__tip">
              仅支持 Word .docx（.doc 请先另存为 .docx）；导入会写入所选试卷（空白卷优先覆盖，不新增记录），未选试卷时按文件名新建；同时把题目、选项和答案同步到公共题库（细分题型标记为“试卷导入”），客观题答案用于扫描判分
            </div>
          </el-upload>
        </el-form-item>
      </el-form>
      <div v-if="importResult" class="import-result">
        <el-alert
          type="success"
          :closable="false"
          show-icon
          :title="'导入成功：' + importResult.paperName + '（' + importResult.questionCount + ' 题 / 总分 ' + importResult.totalScore + '，已解析答案 ' + importResult.answerCount + ' 题，已同步题库 ' + (importResult.bankQuestionCount || 0) + ' 题）'"
        />
        <div v-if="importResult.previewPages && importResult.previewPages.length" class="preview-pages">
          <el-image
            v-for="(src, i) in importResult.previewPages"
            :key="i"
            :src="imageUrl(src)"
            :preview-src-list="imageUrls(importResult.previewPages)"
            fit="contain"
            class="import-preview-page"
          />
        </div>
        <div v-else-if="importResult.previewPending" class="preview-tip">原卷预览正在后台生成（Word 转 PDF 约需数秒），稍后可在「原卷预览」中查看。</div>
        <div v-else class="preview-tip">未生成原卷页面图，请检查 Word/WPS 或 LibreOffice 转换组件。</div>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="importFileLoading" @click="submitImportFile">导 入</el-button>
        <el-button @click="importFileOpen = false">关 闭</el-button>
      </div>
    </el-dialog>

    <!-- 原卷预览 -->
    <el-dialog :title="previewFileTitle" :visible.sync="previewFileOpen" width="900px" append-to-body>
      <div v-if="previewFileImages.length" class="preview-pages">
        <el-image
          v-for="(src, i) in previewFileImages"
          :key="i"
          :src="imageUrl(src)"
          :preview-src-list="imageUrls(previewFileImages)"
          fit="contain"
          class="import-preview-page"
        />
      </div>
      <el-empty v-else description="这份试卷尚未生成原卷页面图，请重新打开预览或检查转换组件" />
    </el-dialog>
    <!-- 一键组卷向导对话框 -->
    <el-dialog title="新建试卷并组卷" :visible.sync="composeOpen" width="620px" append-to-body :close-on-click-modal="false">
      <el-steps :active="composeStep" align-center finish-status="success" class="compose-steps">
        <el-step title="考试信息" />
        <el-step title="科目与分值" />
        <el-step title="试卷信息" />
      </el-steps>
      <el-form ref="composeForm" :model="composeForm" :rules="composeRules" label-width="100px" class="compose-body">
        <div v-show="composeStep === 0">
          <el-form-item label="所属学校" prop="schoolId">
            <el-select v-model="composeForm.schoolId" placeholder="请选择学校" filterable clearable style="width: 100%">
              <el-option v-for="s in schoolOptions" :key="s.value" :label="s.label" :value="s.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="考试名称" prop="examName">
            <el-select v-model="composeForm.examName" placeholder="选择已有考试，或输入新考试名称" filterable allow-create default-first-option style="width: 100%" @change="onExamNameChange">
              <el-option v-for="e in examNameOptions" :key="e" :label="e" :value="e" />
            </el-select>
          </el-form-item>
          <el-form-item label="学期" prop="semester">
            <el-select v-model="composeForm.semester" placeholder="请选择学期" clearable style="width: 100%">
              <el-option v-for="d in dict.type.course_semester" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="考试类型" prop="examType">
            <el-select v-model="composeForm.examType" placeholder="请选择考试类型" clearable style="width: 100%">
              <el-option v-for="d in dict.type.exam_type" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="考试时间" prop="startTime">
            <el-date-picker v-model="composeForm.startTime" type="datetime" format="yyyy-MM-dd HH:mm" value-format="yyyy-MM-dd HH:mm:ss" placeholder="选择考试开始时间" style="width: 100%" />
          </el-form-item>
        </div>
        <div v-show="composeStep === 1">
          <el-form-item label="绑定年级" required>
            <el-select
              v-model="composeForm.gradeId"
              placeholder="请选择年级（用于区分初中/高中模板）"
              clearable
              style="width: 100%"
              @change="onComposeGradeChange"
            >
              <el-option v-for="g in composeGradeOptions" :key="g.value" :label="g.label" :value="g.value" />
            </el-select>
            <div v-if="composeGradeTip" class="compose-grade-tip">{{ composeGradeTip }}</div>
          </el-form-item>
          <el-form-item label="出题科目" prop="courseNames">
            <el-select v-model="composeForm.courseNames" placeholder="勾选要出题的科目（可多选，也可输入新科目）" multiple filterable allow-create default-first-option style="width: 100%" @change="onCourseNamesChange">
              <el-option v-for="c in courseNameOptions" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="统一填">
            <div class="uniform-row">
              <el-input v-model="uniform.duration" placeholder="考试用时(分钟)" style="width: 130px" />
              <el-input v-model="uniform.fullScore" placeholder="满分" style="width: 110px" @input="onUniformFullScoreInput" />
              <el-input v-model="uniform.passScore" placeholder="及格分(60%)" style="width: 110px" />
              <el-button size="mini" type="primary" plain @click="applyUniform">应用到全部</el-button>
            </div>
          </el-form-item>
          <el-form-item v-if="composeSubjects.length" label="各科分值" required>
            <el-table :data="composeSubjects" size="mini" border class="compose-subject-table">
              <el-table-column prop="courseName" label="科目" min-width="57" />
              <el-table-column label="用时(分)" width="100">
                <template slot-scope="scope">
                  <el-input v-model="scope.row.duration" size="mini" placeholder="分钟" />
                </template>
              </el-table-column>
              <el-table-column label="满分" width="90">
                <template slot-scope="scope">
                  <el-input v-model="scope.row.fullScore" size="mini" placeholder="满分" @input="(v) => onSubjectFullScoreInput(scope.row, v)" />
                </template>
              </el-table-column>
              <el-table-column label="及格分" width="90">
                <template slot-scope="scope">
                  <el-input v-model="scope.row.passScore" size="mini" placeholder="60%自动" />
                </template>
              </el-table-column>
            </el-table>
          </el-form-item>
        </div>
        <div v-show="composeStep === 2">
          <el-form-item label="试卷名称" prop="paperName">
            <el-input v-model="composeForm.paperName" placeholder="可选，留空自动生成「考试名-科目名」" />
          </el-form-item>
          <el-form-item label="总分" prop="totalScore">
            <el-input v-model="composeForm.totalScore" placeholder="可选，留空默认等于满分" />
          </el-form-item>
          <el-form-item label="试卷类型" prop="paperType">
            <el-select v-model="composeForm.paperType" placeholder="请选择试卷类型" clearable style="width: 100%">
              <el-option v-for="d in dict.type.paper_type" :key="d.value" :label="d.label" :value="d.value" />
            </el-select>
          </el-form-item>
        </div>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button v-if="composeStep > 0" @click="composeStep--">上一步</el-button>
        <el-button v-if="composeStep < 2" type="primary" @click="composeNext">下一步</el-button>
        <el-button v-if="composeStep === 2" type="primary" :loading="composeLoading" @click="submitComposeFlow">创建并组卷</el-button>
        <el-button @click="composeOpen = false">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 添加或修改试卷模板对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="110px">
        <el-row>
          <el-col :span="12">
            <el-form-item label="考试安排" prop="examId">
              <el-select v-model="form.examId" placeholder="请选择考试安排" filterable clearable style="width: 100%" @change="handleExamChange">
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
            <el-form-item label="试卷名称" prop="paperName">
              <el-input v-model="form.paperName" placeholder="请输入试卷名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="总分" prop="totalScore">
              <el-input v-model="form.totalScore" placeholder="请输入总分" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="题目数量" prop="questionCount">
              <el-input v-model="form.questionCount" placeholder="系统自动维护" disabled />
            </el-form-item>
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
            <el-form-item label="试卷文件" prop="paperFile">
              <div v-if="form.paperFile" class="paper-file-box">
                <i class="el-icon-document paper-file-icon"></i>
                <span class="paper-file-name" :title="form.paperFile">{{ paperFileName }}</span>
                <el-button
                  type="text"
                  size="mini"
                  icon="el-icon-download"
                  :href="imageUrl(form.paperFile)"
                  target="_blank"
                  :download="paperFileName"
                  class="paper-file-download"
                >下载</el-button>
              </div>
              <span v-else class="paper-file-empty">暂无</span>
              <div class="paper-file-tip">如需更换试卷文件，请使用列表中的「导入试卷文件」功能重新导入</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="状态" prop="status">
              <el-select v-model="form.status" placeholder="请选择状态">
                <el-option
                  v-for="dict in dict.type.paper_status"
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

    <!-- 绑定年级对话框 -->
    <el-dialog title="绑定年级" :visible.sync="gradeOpen" width="480px" append-to-body :close-on-click-modal="false">
      <div class="grade-bind-tip">当前试卷：{{ currentPaper ? currentPaper.paperName : '' }}</div>
      <el-checkbox-group v-model="boundGradeIds">
        <el-row>
          <el-col :span="8" v-for="g in gradeOptions" :key="g.gradeId">
            <el-checkbox :label="g.gradeId">{{ g.gradeName }}</el-checkbox>
          </el-col>
        </el-row>
      </el-checkbox-group>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="gradeLoading" @click="submitBindGrade">保 存</el-button>
        <el-button @click="gradeOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listPaper, getPaper, delPaper, addPaper, updatePaper, getPaperGrades, bindPaperGrades, composeFlowPaper, importPaperFile, getPaperPreviewPages } from "@/api/grading/paper"
import { listExamCourse } from "@/api/grading/examCourse"
import { listExam } from "@/api/grading/exam"
import { listCourse } from "@/api/grading/course"
import { listGrade } from "@/api/grading/grade"
import { listSchool } from "@/api/grading/school"
import { findCoursePreset, passScoreOf } from "@/utils/gradingPreset"
import { resolveAssetUrl } from "@/utils/assetUrl"
import XdPaperViewDrawer from "./view"

export default {
  name: "XdPaper",
  components: { 'paper-view-drawer': XdPaperViewDrawer },
  dicts: ['paper_type', 'paper_status', 'question_type', 'xd_difficulty', 'course_semester', 'exam_type'],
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
      // 试卷模板表格数据
      paperList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 日期范围
      dateRange: [],
      // examCourseId 下拉选项
      examCourseIdOptions: [],
      // 导入试卷文件
      importFileOpen: false,
      importFileLoading: false,
      importFileList: [],
      importFile: null,
      importFileForm: { courseId: null, examCourseId: null, paperId: null, paperName: '', schoolName: '' },
      importResult: null,
      // 全部试卷：导入时按所选考试科目筛选，直接写入考试已生成的试卷
      allPapers: [],
      // 原卷预览
      previewFileOpen: false,
      previewFileTitle: '',
      previewFileImages: [],
      // 全部考试科目（按考试安排过滤用）
      examCourseList: [],
      // examId 下拉选项
      examIdOptions: [],
      // courseId 下拉选项
      courseIdOptions: [],
      // 一键组卷向导
      composeOpen: false,
      composeStep: 0,
      composeLoading: false,
      schoolOptions: [],
      examNameOptions: [],
      courseNameOptions: [],
      examPlainOptions: [],
      coursePlainOptions: [],
      // 统一分值快捷填充
      uniform: { duration: '', fullScore: '', passScore: '' },
      // 各科目分值明细行
      composeSubjects: [],
      // 向导中的年级选项（区分初中/高中模板）
      composeGradeOptions: [],
      composeForm: {
        schoolId: null,
        examId: null,
        examName: null,
        semester: null,
        examType: null,
        startTime: null,
        courseNames: [],
        fullScore: null,
        passScore: null,
        duration: null,
        paperName: null,
        totalScore: null,
        paperType: null,
        gradeId: ''
      },
      composeRules: {
        schoolId: [{ required: true, message: "学校不能为空", trigger: "change" }],
        examName: [{ required: true, message: "考试名称不能为空", trigger: "change" }],
        courseNames: [{ required: true, type: 'array', message: "请至少勾选一个科目", trigger: "change" }]
      },
      // 当前操作试卷
      currentPaper: null,
      // 绑定年级
      gradeOpen: false,
      gradeLoading: false,
      gradeOptions: [],
      boundGradeIds: [],
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        courseId: null,
        paperName: null,
        paperType: null,
        status: null,
      },
      // 表单参数
      form: {},
      // 表单校验
      rules: {
        courseId: [
          { required: true, message: "科目不能为空", trigger: "change" }
        ],
        paperName: [
          { required: true, message: "试卷名称不能为空", trigger: "blur" }
        ],
        totalScore: [
          { required: true, message: "总分不能为空", trigger: "blur" }
        ],
        status: [
          { required: true, message: "状态不能为空", trigger: "change" }
        ]
      }
    }
  },
  computed: {
    /** 导入试卷时的考试科目：仅按科目去重，显示语文/数学/英语 */
    importSubjectOptions() {
      const seen = {}
      return this.examCourseList
        .filter(o => {
          if (!o.courseId || seen[o.courseId]) return false
          seen[o.courseId] = true
          return true
        })
        .map(o => ({ value: o.courseId, label: o.courseName || ('科目 ' + o.courseId) }))
    },
    /** 所选科目下已有的试卷（跨考试列出，选择后直接覆盖该卷题目） */
    importPaperOptions() {
      const courseId = this.importFileForm.courseId
      if (!courseId) return []
      return this.allPapers
        .filter(p => p.courseId === courseId)
        .map(p => {
          const ec = this.examCourseList.find(o => o.value === p.examCourseId)
          const count = Number(p.questionCount) || 0
          return {
            value: p.paperId,
            examCourseId: p.examCourseId,
            questionCount: count,
            label: [ec ? ec.examName : '', p.paperName || p.paperTitle || ('试卷 ' + p.paperId)]
              .filter(Boolean).join(' · ') + (count > 0 ? '（' + count + ' 题）' : '（空卷）')
          }
        })
    },
    /** 向导里选中的年级名称 */
    composeGradeName() {
      const first = this.composeForm.gradeId
      const grade = this.composeGradeOptions.find(g => g.value === first)
      return grade ? grade.label : ''
    },
    /** 年级默认值提示 */
    composeGradeTip() {
      const name = this.composeGradeName
      if (!name) return ''
      const matched = this.composeSubjects.filter(r => findCoursePreset(name, r.courseName)).length
      if (!matched) return '「' + name + '」没有内置的科目分值，请手动填写各科用时与满分'
      return '已按「' + name + '」带出 ' + matched + ' 个科目的满分与用时，可直接修改'
    },
    /** 从试卷文件路径中提取文件名（如 source.docx） */
    paperFileName() {
      if (!this.form.paperFile) return ''
      const parts = String(this.form.paperFile).split('/')
      return parts[parts.length - 1] || this.form.paperFile
    }
  },
  created() {
    this.getList()
    this.loadOptions()
  },
  methods: {
    /** 打开导入试卷文件对话框 */
    openImportFile() {
      if (!this.examCourseList.length) {
        this.$modal.msgWarning('还没有考试科目：请先在「考试科目」里新建考试与科目，再导入试卷')
        return
      }
      this.importResult = null
      this.importFileList = []
      this.importFile = null
      const ec = this.examCourseList.find(o => o.value === this.queryParams.examCourseId)
      const courseId = ec ? ec.courseId : null
      this.importFileForm = {
        courseId: courseId,
        examCourseId: null,
        paperId: null,
        paperName: '',
        schoolName: ec ? (ec.schoolName || '') : ''
      }
      this.importFileOpen = true
      this.loadAllPapers().then(() => {
        this.$nextTick(() => {
          if (this.$refs.paperImportUpload) this.$refs.paperImportUpload.clearFiles()
          if (courseId) this.handleImportCourseChange(courseId)
        })
      })
    },
    /** 全部试卷：导入弹窗按科目筛选用 */
    loadAllPapers() {
      return listPaper({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.allPapers = res.rows || []
      })
    },
    /** 切换考试科目：只按科目筛选试卷，唯一空白卷自动选中并覆盖 */
    handleImportCourseChange(courseId) {
      this.importFileForm.paperId = null
      this.importFileForm.examCourseId = null
      const course = this.examCourseList.find(o => o.courseId === courseId)
      this.importFileForm.schoolName = course ? (course.schoolName || '') : ''
      const options = this.importPaperOptions
      const blanks = options.filter(o => o.questionCount === 0)
      if (blanks.length === 1) {
        this.importFileForm.paperId = blanks[0].value
        this.handleImportPaperChange(blanks[0].value)
      } else if (options.length === 1) {
        this.importFileForm.paperId = options[0].value
        this.handleImportPaperChange(options[0].value)
      }
    },
    /** 切换试卷：同步该卷所属考试科目与学校 */
    handleImportPaperChange(paperId) {
      if (!paperId) {
        this.importFileForm.examCourseId = null
        return
      }
      const paper = this.allPapers.find(o => o.paperId === paperId)
      if (!paper) return
      this.importFileForm.examCourseId = paper.examCourseId || null
      const ec = this.examCourseList.find(o => o.value === paper.examCourseId)
      if (ec && ec.schoolName) this.importFileForm.schoolName = ec.schoolName
    },
    handleImportFileChange(file, fileList) {
      const name = (file.name || '').toLowerCase()
      if (!name.endsWith('.docx')) {
        this.$modal.msgWarning('只支持 .docx 文件（.doc 请先另存为 .docx）')
        this.importFileList = []
        this.importFile = null
        return
      }
      this.importFileList = fileList.slice(-1)
      this.importFile = file.raw
    },
    handleImportFileRemove() {
      this.importFileList = []
      this.importFile = null
    },
    handleImportFileExceed() {
      this.$modal.msgWarning('一次只能导入一个文件，请先移除已选文件')
    },
    /** 提交导入：新建试卷 + 写入题目与答案 */
    submitImportFile() {
      if (!this.importFileForm.courseId) {
        this.$modal.msgWarning('请先选择考试科目')
        return
      }
      if (!this.importFile) {
        this.$modal.msgWarning('请选择要导入的试卷文件')
        return
      }
      const paper = this.importFileForm.paperId
        ? this.allPapers.find(p => p.paperId === this.importFileForm.paperId)
        : null
      let examCourseId = paper && paper.examCourseId ? paper.examCourseId : this.importFileForm.examCourseId
      if (!examCourseId) {
        const courses = this.examCourseList.filter(o => o.courseId === this.importFileForm.courseId)
        if (courses.length) {
          const latest = courses.reduce((a, b) => (Number(b.value) > Number(a.value) ? b : a))
          examCourseId = latest.value
          if (latest.schoolName) this.importFileForm.schoolName = latest.schoolName
        }
      }
      if (!examCourseId) {
        this.$modal.msgWarning('该科目下还没有考试安排，请先在「考试科目」里创建考试')
        return
      }
      const data = new FormData()
      data.append('file', this.importFile)
      data.append('examCourseId', examCourseId)
      if (this.importFileForm.paperId) data.append('paperId', this.importFileForm.paperId)
      if (this.importFileForm.paperName) data.append('paperName', this.importFileForm.paperName)
      if (this.importFileForm.schoolName) data.append('schoolName', this.importFileForm.schoolName)
      this.importFileLoading = true
      importPaperFile(data).then(res => {
        this.importResult = res.data || {}
        this.$modal.msgSuccess('导入成功，共 ' + (this.importResult.questionCount || 0) + ' 题')
        this.getList()
        this.loadAllPapers()
      }).finally(() => {
        this.importFileLoading = false
      })
    },
    imageUrl(src) {
      return resolveAssetUrl(src, process.env.VUE_APP_BASE_API)
    },
    imageUrls(sources) {
      return (sources || []).map(src => this.imageUrl(src))
    },
    /** 原卷预览：PDF直接按页渲染，Word先转换为PDF再渲染 */
    handleOriginalPreview(row) {
      this.previewFileTitle = '原卷预览 - ' + (row.paperName || row.paperTitle || '')
      this.previewFileImages = []
      this.previewFileOpen = true
      getPaperPreviewPages(row.paperId).then(res => {
        this.previewFileImages = res.data || []
      })
    },
    /** 加载下拉选项数据 */
    loadOptions() {
      Promise.all([
        listExamCourse({ pageNum: 1, pageSize: 1000 }),
        listExam({ pageNum: 1, pageSize: 1000 }),
        listCourse({ pageNum: 1, pageSize: 1000 }),
        listPaper({ pageNum: 1, pageSize: 1000 })
      ]).then(([ecRes, examRes, courseRes, paperRes]) => {
        const examMap = {}
        const examSchoolMap = {}
        ;(examRes.rows || []).forEach(e => {
          examMap[e.examId] = e.examName
          examSchoolMap[e.examId] = e.schoolName
        })
        const courseMap = {}
        ;(courseRes.rows || []).forEach(c => { courseMap[c.courseId] = c.courseName })
        this.allPapers = paperRes.rows || []
        this.examIdOptions = (examRes.rows || []).map(e => {
          const term = [e.semester].filter(Boolean).join(' ')
          return { value: e.examId, label: term ? e.examName + '（' + term + '）' : e.examName }
        })
        this.examPlainOptions = (examRes.rows || []).map(e => ({ value: e.examId, label: e.examName }))
        this.examNameOptions = this.examPlainOptions.map(o => o.label)
        if (this.open && !this.form.paperId && this.examIdOptions.length) this.form.examId = this.examIdOptions[0].value
        this.examCourseList = (ecRes.rows || []).map(o => ({
          value: o.examCourseId,
          examId: o.examId,
          courseId: o.courseId,
          examName: examMap[o.examId] || '',
          courseName: courseMap[o.courseId] || '',
          schoolName: examSchoolMap[o.examId] || '',
          label: [examMap[o.examId], courseMap[o.courseId]].filter(Boolean).join(' - ') || String(o.examCourseId)
        }))
        this.buildExamCourseOptions()
      })
      listCourse({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.courseIdOptions = (res.rows || []).map(o => ({ value: o.courseId, label: String(o.courseName) }))
        this.coursePlainOptions = this.courseIdOptions.map(o => ({ value: o.value, label: o.label }))
        this.courseNameOptions = this.coursePlainOptions.map(o => o.label)
        if (this.open && !this.form.paperId && this.courseIdOptions.length) this.form.courseId = this.courseIdOptions[0].value
      })
    },
    /** 按所选考试安排筛选考试科目 */
    buildExamCourseOptions() {
      const examId = this.form.examId
      this.examCourseIdOptions = this.examCourseList.filter(o => !examId || o.examId === examId)
    },
    /** 切换考试安排后重载考试科目选项 */
    handleExamChange() {
      this.form.examCourseId = null
      this.buildExamCourseOptions()
    },
    /** 查询试卷模板列表 */
    getList() {
      this.loading = true
      listPaper(this.addDateRange(this.queryParams, this.dateRange)).then(response => {
        this.paperList = response.rows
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
        paperId: null,
        examId: null,
        examCourseId: null,
        courseId: null,
        paperName: null,
        totalScore: null,
        questionCount: null,
        paperType: null,
        paperFile: null,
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
      this.ids = selection.map(item => item.paperId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset()
      this.buildExamCourseOptions()
      this.open = true
      this.title = "添加试卷模板"
      // 新增时下拉框默认选中第一项
      this.$nextTick(() => {
        if (this.examIdOptions && this.examIdOptions.length) this.form.examId = this.examIdOptions[0].value
        if (this.courseIdOptions && this.courseIdOptions.length) this.form.courseId = this.courseIdOptions[0].value
        const paperTypeDict = (this.dict && this.dict.type && this.dict.type.paper_type) || []
        // 试卷类型默认混合卷，可再通过下拉框修改
        const mixedPaperType = paperTypeDict.find(d => (d.label || '').indexOf('混合') >= 0)
        if (mixedPaperType) this.form.paperType = mixedPaperType.value
        else if (paperTypeDict.length) this.form.paperType = paperTypeDict[0].value
        const statusDict = (this.dict && this.dict.type && this.dict.type.paper_status) || []
        if (statusDict.length) this.form.status = statusDict[0].value
      })
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset()
      const paperId = row.paperId || this.ids
      getPaper(paperId).then(response => {
        this.form = response.data
        this.buildExamCourseOptions()
        this.open = true
        this.title = "修改试卷模板"
      })
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (this.form.paperId != null) {
            updatePaper(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addPaper(this.form).then(response => {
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
      const paperIds = row.paperId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delPaper(paperIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    /** 详情按钮操作 */
    handleViewData(row) {
      this.$refs["paperViewRef"].open(row.paperId)
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('grading/paper/export', {
        ...this.queryParams
      }, '试卷模板数据.xlsx')
    },
    /** 预览打印：进入试卷预览页 */
    handlePreview(row) {
      this.$router.push({ path: '/paper/paperPreview', query: { paperId: row.paperId } })
    },
    /** 智能组卷：进入智能组卷页面 */
    handleAutoCompose(row) {
      this.$router.push({ path: '/paper/paperAutoCompose', query: { paperId: row.paperId } })
    },
    /** 打开一键组卷向导 */
    openComposeFlow() {
      this.composeForm = {
        schoolId: null, examId: null, examName: null, semester: null, examType: null, startTime: null,
        courseNames: [], fullScore: null, passScore: null, duration: null,
        paperName: null, totalScore: null, paperType: null, gradeId: ''
      }
      this.composeStep = 0
      this.examNameOptions = this.examPlainOptions.map(o => o.label)
      this.courseNameOptions = this.coursePlainOptions.map(o => o.label)
      const semesterDict = (this.dict && this.dict.type && this.dict.type.course_semester) || []
      if (semesterDict.length) this.composeForm.semester = semesterDict[0].value
      const examTypeDict = (this.dict && this.dict.type && this.dict.type.exam_type) || []
      if (examTypeDict.length) this.composeForm.examType = examTypeDict[0].value
      const paperTypeDict = (this.dict && this.dict.type && this.dict.type.paper_type) || []
      // 试卷类型默认混合卷，可再通过下拉框修改
      const mixedPaperType = paperTypeDict.find(d => (d.label || '').indexOf('混合') >= 0)
      if (mixedPaperType) this.composeForm.paperType = mixedPaperType.value
      else if (paperTypeDict.length) this.composeForm.paperType = paperTypeDict[0].value
      this.uniform = { duration: '', fullScore: '', passScore: '' }
      this.composeSubjects = []
      this.composeOpen = true
      if (this.schoolOptions.length === 0) {
        listSchool({ pageNum: 1, pageSize: 1000 }).then(res => {
          this.schoolOptions = (res.rows || []).map(o => ({ value: o.schoolId, label: String(o.schoolName) }))
          if (this.schoolOptions.length) this.composeForm.schoolId = this.schoolOptions[0].value
        })
      } else {
        this.composeForm.schoolId = this.schoolOptions[0].value
      }
      if (this.composeGradeOptions.length === 0) {
        listGrade({ pageNum: 1, pageSize: 1000 }).then(res => {
          this.composeGradeOptions = (res.rows || []).filter(g => g.delFlag === '0').map(g => ({ value: g.gradeId, label: String(g.gradeName) }))
        })
      }
    },
    /** 考试名变化：匹配已有考试回填 examId（新名称则置空由后端新建） */
    onExamNameChange(val) {
      const found = this.examPlainOptions.find(o => o.label === val)
      this.composeForm.examId = found ? found.value : null
    },
    /** 科目勾选变化：同步分值明细行（保留已填的值，新科目优先按年级默认值带出） */
    onCourseNamesChange(val) {
      const map = {}
      this.composeSubjects.forEach(r => { map[r.courseName] = r })
      const gradeName = this.composeGradeName
      this.composeSubjects = val.map(name => {
        if (map[name]) return map[name]
        const preset = findCoursePreset(gradeName, name)
        return {
          courseName: name,
          duration: preset ? preset.minutes : (this.uniform.duration || ''),
          fullScore: preset ? preset.score : (this.uniform.fullScore || ''),
          passScore: preset ? passScoreOf(preset.score) : (this.uniform.passScore || '')
        }
      })
    },
    /** 绑定年级变化：按「年级 + 科目」带出满分、用时、及格分（可再修改） */
    onComposeGradeChange() {
      const gradeName = this.composeGradeName
      if (!gradeName) return
      this.composeSubjects.forEach(row => {
        const preset = findCoursePreset(gradeName, row.courseName)
        if (!preset) return
        row.duration = preset.minutes
        row.fullScore = preset.score
        row.passScore = passScoreOf(preset.score)
      })
    },
    /** 把统一填的值应用到全部科目行 */
    applyUniform() {
      this.composeSubjects.forEach(r => {
        if (this.uniform.duration !== '') r.duration = this.uniform.duration
        if (this.uniform.fullScore !== '') r.fullScore = this.uniform.fullScore
        if (this.uniform.passScore !== '') r.passScore = this.uniform.passScore
      })
    },
    /** 统一填的满分变化：自动算及格分（60%） */
    onUniformFullScoreInput(val) {
      const v = parseFloat(val)
      this.uniform.passScore = Number.isNaN(v) ? '' : Math.round(v * 0.6)
    },
    /** 某科满分变化：自动算该科及格分（60%） */
    onSubjectFullScoreInput(row, val) {
      const v = parseFloat(val)
      row.passScore = Number.isNaN(v) ? '' : Math.round(v * 0.6)
    },
    /** 向导下一步：校验当前步骤必填项 */
    composeNext() {
      if (this.composeStep === 0) {
        if (!this.composeForm.schoolId) return this.$modal.msgWarning("请选择学校")
        if (!this.composeForm.examName) return this.$modal.msgWarning("请输入考试名称")
      } else if (this.composeStep === 1) {
        if (!this.composeForm.gradeId) return this.$modal.msgWarning("请选择绑定年级")
        if (!this.composeForm.courseNames || this.composeForm.courseNames.length === 0) return this.$modal.msgWarning("请勾选至少一个科目")
        for (const r of this.composeSubjects) {
          if (r.duration === '' || r.duration == null) return this.$modal.msgWarning("请填写「" + r.courseName + "」的考试用时")
          if (r.fullScore === '' || r.fullScore == null) return this.$modal.msgWarning("请填写「" + r.courseName + "」的满分")
        }
      }
      this.composeStep++
    },
    /** 提交一键组卷聚合流程，成功后刷新列表并进入第一张试卷组卷 */
    submitComposeFlow() {
      if (!this.composeForm.gradeId) return this.$modal.msgWarning("请选择绑定年级")
      this.composeLoading = true
      const { gradeId, ...composeFormRest } = this.composeForm
      const payload = {
        ...composeFormRest,
        gradeIds: gradeId ? [gradeId] : [],
        duration: this.uniform.duration || null,
        fullScore: this.uniform.fullScore || null,
        passScore: this.uniform.passScore || null,
        subjects: this.composeSubjects.map(r => ({
          courseName: r.courseName,
          duration: r.duration === '' ? null : r.duration,
          fullScore: r.fullScore === '' ? null : r.fullScore,
          passScore: r.passScore === '' ? null : r.passScore
        }))
      }
      composeFlowPaper(payload).then(res => {
        this.composeLoading = false
        const data = res.data || {}
        const paperId = data.paperId
        if (!paperId) {
          return this.$modal.msgError("创建失败")
        }
        const count = data.count || 1
        const rows = data.rows || []
        const classCount = rows.reduce((sum, r) => sum + (r.classCount || 0), 0)
        const studentCount = rows.reduce((sum, r) => sum + (r.studentCount || 0), 0)
        this.composeOpen = false
        const joinTip = classCount > 0 ? "，并自动加入 " + classCount + " 个参考班级、" + studentCount + " 名学生" : ""
        this.$modal.msgSuccess("已生成 " + count + " 张试卷" + joinTip + "，即将进入组卷")
        this.getList()
        this.$router.push({ path: '/paper/paperAutoCompose', query: { paperId } })
      }).catch(() => {
        this.composeLoading = false
      })
    },
    /** 绑定年级按钮操作 */
    handleBindGrade(row) {
      this.currentPaper = row
      this.boundGradeIds = []
      if (this.gradeOptions.length === 0) {
        listGrade({ pageNum: 1, pageSize: 1000 }).then(res => {
          this.gradeOptions = (res.rows || []).filter(g => g.delFlag === '0')
        })
      }
      getPaperGrades(row.paperId).then(res => {
        this.boundGradeIds = (res.data || []).map(Number)
        this.gradeOpen = true
      })
    },
    /** 提交绑定年级 */
    submitBindGrade() {
      this.gradeLoading = true
      bindPaperGrades(this.currentPaper.paperId, { gradeIds: this.boundGradeIds }).then(() => {
        this.$modal.msgSuccess('绑定年级成功')
        this.gradeOpen = false
      }).finally(() => {
        this.gradeLoading = false
      })
    }
  }
}
</script>

<style>
/* 试卷文件展示：文件名 + 下载按钮，不暴露内部路径 */
.paper-file-box {
  display: flex;
  align-items: center;
  gap: 6px;
}
.paper-file-icon {
  color: #409eff;
  font-size: 16px;
}
.paper-file-name {
  color: #606266;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.paper-file-download {
  padding: 0 4px;
}
.paper-file-empty {
  color: #c0c4cc;
}
.paper-file-tip {
  color: #909399;
  font-size: 12px;
  line-height: 1.5;
  margin-top: 4px;
}
/* 操作列按钮按两行固定排列，任何分辨率下都不再逐字换行 */
.action-line {
  white-space: nowrap;
}
/* ===== 一键组卷向导 ===== */
.compose-steps {
  margin-bottom: 24px;
}
.compose-body {
  max-height: 420px;
  overflow-y: auto;
}
.uniform-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.uniform-row .el-button {
  margin-left: 0;
}
.compose-subject-table .el-input__inner {
  height: 28px;
  line-height: 28px;
}
.compose-grade-tip {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.6;
  color: #d9822b;
}
/* ===== 操作栏两行布局 ===== */
.op-col {
  display: flex;
  flex-direction: column;
  align-items: stretch;
}
.op-col .op-row {
  display: flex;
  justify-content: center;
  white-space: nowrap;
}
.op-col .op-row + .op-row {
  margin-top: 2px;
  padding-top: 2px;
  border-top: 1px dashed #ebeef5;
}
.op-col .op-row .el-button {
  margin: 0 4px;
  padding: 0 2px;
}

/* ===== 绑定年级弹窗 ===== */
.grade-bind-tip {
  margin-bottom: 14px;
  color: #606266;
  font-size: 13px;
  background: #f4f7fb;
  border-left: 3px solid #409eff;
  padding: 8px 12px;
  border-radius: 0 6px 6px 0;
}
.grade-bind-tip + .el-checkbox-group .el-checkbox {
  margin: 8px 0;
}

/* ===== 导入试卷文件 ===== */
.import-result {
  margin-top: 14px;
}
.preview-pages {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 12px;
  max-height: 480px;
  overflow-y: auto;
}
.import-preview-page {
  width: 150px;
  height: 200px;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  cursor: zoom-in;
}
.preview-tip {
  margin-top: 10px;
  color: #909399;
  font-size: 13px;
}
</style>
