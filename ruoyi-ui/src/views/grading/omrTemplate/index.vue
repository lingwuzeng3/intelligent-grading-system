<template>
  <div class="app-container">
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true" v-show="showSearch" label-width="90px">
      <el-form-item label="模板名称" prop="name">
        <el-input v-model="queryParams.name" placeholder="请输入模板名称" clearable @keyup.enter.native="handleQuery" />
      </el-form-item>
      <el-form-item label="试卷" prop="paperId">
        <el-select v-model="queryParams.paperId" placeholder="请选择试卷" filterable clearable>
          <el-option v-for="p in paperOptions" :key="p.paperId" :label="p.paperName" :value="p.paperId" />
        </el-select>
      </el-form-item>
      <el-form-item label="科目" prop="courseId">
        <el-select v-model="queryParams.courseId" placeholder="请选择科目" filterable clearable>
          <el-option v-for="c in courseOptions" :key="c.courseId" :label="c.courseName" :value="c.courseId" />
        </el-select>
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="mini" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="mini" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button type="primary" plain icon="el-icon-plus" size="mini" @click="handleAdd" v-hasPermi="['grading:omrTemplate:add']">新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="success" plain icon="el-icon-edit" size="mini" :disabled="single" @click="handleUpdate" v-hasPermi="['grading:omrTemplate:edit']">修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="danger" plain icon="el-icon-delete" size="mini" :disabled="multiple" @click="handleDelete" v-hasPermi="['grading:omrTemplate:remove']">删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button type="warning" plain icon="el-icon-download" size="mini" @click="handleExport" v-hasPermi="['grading:omrTemplate:export']">导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <el-table v-loading="loading" :data="omrTemplateList" @selection-change="handleSelectionChange" border class="single-line-table">
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="模板名称" align="center" prop="name" width="200" />
      <el-table-column label="绑定对象" align="center" min-width="200" show-overflow-tooltip>
        <template slot-scope="scope">
          <span v-if="scope.row.courseName">{{ scope.row.courseName }}（科目通用）</span>
          <span v-else-if="scope.row.paperName">{{ scope.row.paperName }}（仅本卷）</span>
          <span v-else>未绑定</span>
        </template>
      </el-table-column>
      <el-table-column label="纸张规格" align="center" prop="paperSize" width="100" />
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template slot-scope="scope">
          <dict-tag :options="dict.type.sys_normal_disable" :value="scope.row.status" />
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160" />
      <el-table-column label="操作" width="170" align="center" fixed="right" :show-overflow-tooltip="false" class-name="small-padding fixed-width">
        <template slot-scope="scope">
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleAnnotate(scope.row)" v-hasPermi="['grading:omrTemplate:edit']">标定</el-button>
          <el-button size="mini" type="text" icon="el-icon-edit" @click="handleUpdate(scope.row)" v-hasPermi="['grading:omrTemplate:edit']">修改</el-button>
          <el-button size="mini" type="text" icon="el-icon-delete" @click="handleDelete(scope.row)" v-hasPermi="['grading:omrTemplate:remove']">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <pagination v-show="total>0" :total="total" :page.sync="queryParams.pageNum" :limit.sync="queryParams.pageSize" @pagination="getList" />

    <!-- 添加或修改对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="600px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="100px">
        <el-alert
          type="info"
          :closable="false"
          show-icon
          style="margin-bottom: 14px"
          title="学校答题卡版式固定：模板绑定「科目」后，该科目换新试卷可直接复用，无需重新标定；绑定试卷则仅对该卷生效。"
        />
        <el-form-item label="科目" prop="courseId">
          <el-select v-model="form.courseId" placeholder="选择科目（推荐，可跨试卷复用）" filterable clearable style="width: 100%">
            <el-option v-for="c in courseOptions" :key="c.courseId" :label="c.courseName" :value="c.courseId" />
          </el-select>
        </el-form-item>
        <el-form-item label="试卷" prop="paperId">
          <el-select v-model="form.paperId" placeholder="选择试卷（可不选）" filterable clearable style="width: 100%">
            <el-option v-for="p in paperOptions" :key="p.paperId" :label="p.paperName" :value="p.paperId" />
          </el-select>
        </el-form-item>
        <el-form-item label="模板名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入模板名称" />
        </el-form-item>
        <el-form-item label="纸张规格" prop="paperSize">
          <el-select v-model="form.paperSize" placeholder="请选择纸张规格" clearable style="width: 100%">
            <el-option label="A3" value="A3" />
            <el-option label="A4" value="A4" />
            <el-option label="B4" value="B4" />
            <el-option label="8开" value="8开" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-radio-group v-model="form.status">
            <el-radio v-for="dict in dict.type.sys_normal_disable" :key="dict.value" :label="dict.value">{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 标定对话框 -->
    <el-dialog title="答题卡标定" :visible.sync="annoOpen" width="1240px" append-to-body :close-on-click-modal="false" @opened="initCanvas" @closed="annoLoading = true">
      <div class="anno-tip">
        <i class="el-icon-info" /> 上传空白答题卡样图（支持 JPG / PNG / PDF，PDF 会自动逐页拆成样图）后，用鼠标在图上标注：定位点（点击即可）、题块（拖框）、姓名/考号/条码区（拖框）、缺考框（拖框）。坐标按百分比保存，识别时自动映射；「缺考框」被考生涂黑即判定该生缺考，空白则为已考。
      </div>
      <el-row :gutter="16">
        <el-col :span="18">
          <div class="anno-toolbar">
            <span class="anno-label">标注类型：</span>
            <el-radio-group v-model="annoMode" size="small">
              <el-radio-button label="mark">定位点</el-radio-button>
              <el-radio-button label="block">题块</el-radio-button>
              <el-radio-button label="name">姓名区</el-radio-button>
              <el-radio-button label="studentNo">考号区</el-radio-button>
              <el-radio-button label="barcode">条码区</el-radio-button>
              <el-radio-button label="absent">缺考框</el-radio-button>
            </el-radio-group>
          </div>
          <div class="anno-toolbar anno-row-page">
            <el-button size="mini" icon="el-icon-arrow-left" :disabled="pageNo <= 1" @click="changePage(-1)">上一页</el-button>
            <span class="anno-page">第 {{ pageNo }} / {{ pageCount }} 页</span>
            <el-button size="mini" :disabled="pageNo >= pageCount" @click="changePage(1)">下一页</el-button>
            <span class="anno-divider" />
            <el-button size="mini" type="success" plain icon="el-icon-plus" @click="addPage">新增一页</el-button>
            <el-button size="mini" type="danger" plain icon="el-icon-delete" @click="removePage">删除本页</el-button>
            <el-button size="mini" type="warning" plain icon="el-icon-refresh" @click="changeImage">更换样图</el-button>
            <el-button size="mini" type="danger" plain @click="clearAnno">清空标注</el-button>
          </div>
          <div v-if="uploadAsNewPage" class="anno-toolbar anno-row-upload">
            <span class="anno-label">新增第 {{ pageUrls.length + 1 }} 页：</span>
            <el-upload
              class="anno-upload-inline"
              :show-file-list="false"
              :action="uploadUrl"
              :headers="uploadHeaders"
              accept="image/*,.pdf,application/pdf"
              :on-success="handleImgSuccess"
              :before-upload="beforeImgUpload">
              <el-button size="mini" type="primary" icon="el-icon-upload2">上传本页样图</el-button>
            </el-upload>
            <el-button size="mini" @click="cancelAddPage">取消新增</el-button>
            <span class="anno-hint">支持 JPG / PNG / PDF，上传后自动切到该页，需重新标 3 个以上定位点</span>
          </div>
          <div class="anno-toolbar">
            <span class="anno-label">缩放：</span>
            <el-button size="mini" icon="el-icon-zoom-out" @click="zoomBy(-0.15)">缩小</el-button>
            <span class="anno-zoom">{{ Math.round(imgScale * 100) }}%</span>
            <el-button size="mini" icon="el-icon-zoom-in" @click="zoomBy(0.15)">放大</el-button>
            <el-button size="mini" icon="el-icon-refresh-left" @click="rotateBy(-90)">左旋</el-button>
            <el-button size="mini" icon="el-icon-refresh-right" @click="rotateBy(90)">右旋</el-button>
            <el-button size="mini" @click="resetView">重置</el-button>
            <el-divider direction="vertical" />
            <el-button size="mini" :type="panMode ? 'primary' : 'default'" icon="el-icon-rank" @click="togglePan">{{ panMode ? '拖动中' : '拖动图片' }}</el-button>
            <span class="anno-hint">按住 Ctrl + 滚轮缩放；左旋/右旋可把拍歪的样图摆正，保存时自动转正上传</span>
          </div>
          <div v-if="annoMode === 'block'" class="anno-toolbar">
            <span class="anno-label">题号：</span>
            <el-input-number v-model="blockNo" :min="1" size="mini" controls-position="right" style="width: 100px" />
            <span class="anno-label ml">题型：</span>
            <span class="block-type-wrap">
              <el-select v-model="blockType" size="mini" style="width: 100%">
                <el-option v-for="dict in dict.type.question_type" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </span>
            <el-checkbox v-if="isChoiceType(blockType)" v-model="blockAutoAlign" class="ml">自动识别选项区</el-checkbox>
            <el-button size="mini" type="primary" plain icon="el-icon-s-grid" class="ml" @click="startBatchSelect">批量生成</el-button>
            <el-button size="mini" icon="el-icon-crop" class="ml" :loading="alignLoading" @click="autoAlignAll">对齐本页题块</el-button>
          </div>
          <div v-else-if="annoMode === 'batch'" class="anno-toolbar">
            <span class="anno-label">请在样图上拖出<strong>整块答题区</strong>，松开后填写行列参数；生成后可继续框下一块</span>
            <el-button size="mini" @click="cancelBatch">取消</el-button>
          </div>
          <div v-if="!currentPageUrl" class="anno-empty">
            <el-upload :show-file-list="false" :action="uploadUrl" :headers="uploadHeaders" accept="image/*,.pdf,application/pdf" :on-success="handleImgSuccess" :before-upload="beforeImgUpload">
              <el-button type="primary" icon="el-icon-upload2">{{ uploadAsNewPage ? '上传第 ' + (pageUrls.length + 1) + ' 页样图' : '上传空白答题卡样图（图片/PDF）' }}</el-button>
            </el-upload>
          </div>
          <div v-else ref="canvasWrap" class="anno-canvas-wrap" :class="{ 'anno-canvas-pan': panMode }" @wheel="onWheel">
            <div class="anno-stage" :style="stageStyle">
              <div class="anno-canvas" ref="annoCanvas" :style="canvasStyle" @mousedown="onMouseDown" @mousemove="onMouseMove" @mouseup="onMouseUp" @mouseleave="onMouseUp">
                <img :src="imgUrl(currentPageUrl)" class="anno-img" :style="imgStyle" draggable="false" @load="onImgLoad" />
                <div v-for="(m, i) in markPoints" :key="'m' + i" class="anno-marker" :style="markerStyle(m)" title="定位点"></div>
                <div v-for="(b, i) in blocks" :key="'b' + i" class="anno-box block" :class="{ pure: b.hasQuestionNo === false }" :style="boxStyle(b)">
                  <span class="anno-box-label" :class="{ always: showBlockLabel(b) }">{{ b.no }}</span>
                </div>
                <div v-if="batchArea" class="anno-box batch" :style="boxStyle(batchArea)">批量区</div>
                <div v-if="nameArea" class="anno-box name" :style="boxStyle(nameArea)">姓名</div>
                <div v-if="studentNoArea" class="anno-box studentNo" :style="boxStyle(studentNoArea)">考号</div>
                <div v-if="barcodeArea" class="anno-box barcode" :style="boxStyle(barcodeArea)">条码</div>
                <div v-if="absentArea" class="anno-box absent" :style="boxStyle(absentArea)">缺考</div>
                <div v-if="tempRect" class="anno-box temp" :style="boxStyle(tempRect)"></div>
              </div>
            </div>
          </div>
        </el-col>
        <el-col :span="6">
          <div class="anno-panel">
            <div class="anno-panel-title">标注结果</div>
            <div class="anno-group">
              <div class="anno-group-title">定位点（{{ markPoints.length }}）</div>
              <div v-for="(m, i) in markPoints" :key="'p' + i" class="anno-item">
                <span>定位点 {{ i + 1 }}</span>
                <span class="anno-coord">({{ m.x }}%, {{ m.y }}%)</span>
                <i class="el-icon-close" @click="markPoints.splice(i, 1)"></i>
              </div>
            </div>
            <div class="anno-group">
              <div class="anno-group-title">题块（{{ blocks.length }}）<span class="anno-hint" style="margin-left: 6px">单选题/多选题自动对齐到选项区；其他题型按框选范围保存</span></div>
              <div v-for="(b, i) in blocks" :key="'q' + i" class="anno-item">
                <span>{{ b.no }} 题（{{ typeLabel(b.type) }}）</span>
                <span v-if="isChoiceType(b.type) && b.hasQuestionNo !== false" class="anno-tag-warn" title="题块未收紧到选项区，可点上方「对齐本页题块」">未对齐</span>
                <i class="el-icon-close" @click="removeBlock(i)"></i>
              </div>
            </div>
            <div class="anno-group">
              <div class="anno-group-title">区域</div>
              <div v-if="nameArea" class="anno-item"><span>姓名区</span><i class="el-icon-close" @click="nameArea = null"></i></div>
              <div v-if="studentNoArea" class="anno-item"><span>考号区</span><i class="el-icon-close" @click="studentNoArea = null"></i></div>
              <div v-if="barcodeArea" class="anno-item"><span>条码区</span><i class="el-icon-close" @click="barcodeArea = null"></i></div>
              <div v-if="absentArea" class="anno-item"><span>缺考框</span><i class="el-icon-close" @click="absentArea = null"></i></div>
              <div v-if="!nameArea && !studentNoArea && !barcodeArea && !absentArea" class="anno-item"><span class="anno-none">未标注区域</span></div>
            </div>
          </div>
        </el-col>
      </el-row>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="annoLoading" @click="submitAnno">保存标定</el-button>
        <el-button @click="annoOpen = false">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 批量生成题块：框一次答题区 + 行列参数，自动铺满题块 -->
    <el-dialog title="批量生成题块" :visible.sync="batchOpen" width="480px" append-to-body :close-on-click-modal="false">
      <el-alert
        type="info"
        :closable="false"
        show-icon
        style="margin-bottom: 14px"
        title="把框选区域按行列等分为多个题块，题号连续递增；纵向按列从上到下编号，横向按行从左到右编号，已存在的同题号题块会被替换"
      />
      <el-form label-width="110px" size="small">
        <el-form-item label="排列方向">
          <el-radio-group v-model="batchForm.direction" size="small">
            <el-radio-button label="v">纵向（按列）</el-radio-button>
            <el-radio-button label="h">横向（按行）</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="起始题号">
          <el-input-number v-model="batchForm.startNo" :min="1" controls-position="right" style="width: 150px" />
        </el-form-item>
        <el-form-item label="题型">
          <el-select v-model="batchForm.type" style="width: 150px">
            <el-option v-for="dict in dict.type.question_type" :key="dict.value" :label="dict.label" :value="dict.value" />
          </el-select>
        </el-form-item>
        <el-form-item :label="batchForm.direction === 'v' ? '每列题数' : '每行题数'">
          <el-input-number v-model="batchForm.perRow" :min="1" :max="60" controls-position="right" style="width: 150px" />
          <div class="batch-hint">{{ batchForm.direction === 'v' ? '一列里从上到下有几题' : '一行里从左到右有几题' }}</div>
        </el-form-item>
        <el-form-item :label="batchForm.direction === 'v' ? '总列数' : '总行数'">
          <el-input-number v-model="batchForm.rowCount" :min="1" :max="60" controls-position="right" style="width: 150px" />
          <div class="batch-hint">{{ batchForm.direction === 'v' ? '答题区共分几列，通常填 1' : '答题区共分几行' }}</div>
        </el-form-item>
        <el-form-item label="框内缩进(%)">
          <el-input-number v-model="batchForm.shrink" :min="0" :max="40" controls-position="right" style="width: 150px" />
          <div class="batch-hint">四周各缩进一半，防止初始格子压到相邻题；开启自动识别时填 0~10 即可，选项区会被自动收紧</div>
        </el-form-item>
        <el-form-item v-if="isChoiceType(batchForm.type)" label="题块范围">
          <el-checkbox v-model="batchForm.autoAlign">自动识别选项区（推荐）</el-checkbox>
          <span class="batch-hint" style="margin-left: 8px">
            生成后在样图上量出每题的选项框位置，把题块收紧到「第一个选项框 ~ 最后一个选项框」，
            题号会被排除在外
            <br />取消勾选则按行列等分生成，题号若在框内，识别时按几何特征自动排除
          </span>
        </el-form-item>
        <el-form-item v-else label="题块范围">
          <span class="batch-hint">
            当前题型（{{ typeLabel(batchForm.type) }}）没有选项框，不参与选项区识别，
            生成后按框选范围等分保存
          </span>
        </el-form-item>
        <el-form-item label="框选区域">
          <span class="batch-area">
            x {{ batchArea ? batchArea.x : '-' }}% · y {{ batchArea ? batchArea.y : '-' }}%
            · {{ batchArea ? batchArea.w : '-' }}% × {{ batchArea ? batchArea.h : '-' }}%
            <el-button size="mini" type="text" @click="startBatchSelect">重新框选</el-button>
          </span>
        </el-form-item>
        <el-form-item label="将生成">
          <span class="batch-count">{{ (batchForm.perRow || 0) * (batchForm.rowCount || 0) }} 个题块（第 {{ batchForm.startNo }} ~ {{ (batchForm.startNo || 1) + (batchForm.perRow || 0) * (batchForm.rowCount || 0) - 1 }} 题）</span>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="applyBatch">生 成</el-button>
        <el-button @click="batchOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { listOmrTemplate, getOmrTemplate, delOmrTemplate, addOmrTemplate, updateOmrTemplate, detectOmrOptions } from "@/api/grading/omrTemplate"
import { listPaper } from "@/api/grading/paper"
import { listCourse } from "@/api/grading/course"
import { getToken } from "@/utils/auth"
import { resolveAssetUrl } from "@/utils/assetUrl"
import request from "@/utils/request"
import axios from "axios"
import * as pdfjsLib from "pdfjs-dist/legacy/build/pdf.js"

// PDF 解析工作线程：随 public 目录静态发布，避免额外打包配置
pdfjsLib.GlobalWorkerOptions.workerSrc = (process.env.BASE_URL || "/") + "pdf.worker.min.js"

export default {
  name: "XdOmrTemplate",
  dicts: ['sys_normal_disable', 'question_type'],
  data() {
    return {
      loading: true,
      ids: [],
      single: true,
      multiple: true,
      showSearch: true,
      total: 0,
      omrTemplateList: [],
      title: "",
      open: false,
      paperOptions: [],
      courseOptions: [],
      baseApi: process.env.VUE_APP_BASE_API,
      uploadUrl: process.env.VUE_APP_BASE_API + "/common/upload",
      uploadHeaders: { Authorization: "Bearer " + getToken() },
      // 标定
      annoOpen: false,
      annoLoading: true,
      annoMode: "mark",
      blockNo: 1,
      blockType: "1",
      // 框完自动把题块收紧到选项区（题号排除在外），默认开启，省去逐个判断「含不含题号」
      blockAutoAlign: true,
      alignLoading: false,
      markPoints: [],
      blocks: [],
      // 多页标定：当前编辑页（1 基）与模板全部样图地址（逗号分隔存 form.imageUrl）
      pageNo: 1,
      pageUrls: [],
      // 全量标注（含各页），切换页时与当前页数组互转
      annoAll: { marks: [], blocks: [], name: [], studentNo: [], barcode: [], absent: [] },
      // 本次上传是否为「新增一页」
      uploadAsNewPage: false,
      // 样图缩放与旋转：旋转用于把拍歪的样图摆正，框选坐标按「摆正后」的图记录
      imgScale: 1,
      imgRotate: 0,
      // 每页各自的旋转角度（保存标定时把该页样图真正转正后重新上传）
      pageRotate: {},
      // 样图原始尺寸与画布容器宽度（像素），用于按旋转角度计算外框
      imgW: 0,
      imgH: 0,
      wrapWidth: 0,
      // 拖动模式：开启后按住鼠标左键平移图片，不再新增标注
      panMode: false,
      // 批量生成题块
      batchOpen: false,
      batchArea: null,
      batchForm: { direction: 'v', startNo: 1, perRow: 10, rowCount: 1, type: "1", shrink: 10, autoAlign: true },
      nameArea: null,
      studentNoArea: null,
      barcodeArea: null,
      absentArea: null,
      tempRect: null,
      drawing: false,
      startPos: null,
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        name: null,
        paperId: null,
        courseId: null,
        status: null,
      },
      form: {},
      rules: {
        name: [{ required: true, message: "模板名称不能为空", trigger: "blur" }]
      }
    }
  },
  computed: {
    /** 当前编辑页的样图地址 */
    currentPageUrl() {
      return this.pageUrls[this.pageNo - 1] || null
    },
    /** 样图总页数（至少算 1 页，便于空模板时也能上传） */
    pageCount() {
      return Math.max(this.pageUrls.length, 1)
    },
    /** 图片基准宽度（像素）：容器宽度 × 缩放比例 */
    baseWidth() {
      return Math.max(this.wrapWidth, 1) * this.imgScale
    },
    /** 图片基准高度：按样图原始宽高比换算，未加载完成前为 0 */
    baseHeight() {
      if (!this.imgW || !this.imgH) return 0
      return this.baseWidth * this.imgH / this.imgW
    },
    /** 旋转 90/270 度时宽高互换 */
    isSwapped() {
      return this.imgRotate === 90 || this.imgRotate === 270
    },
    /** 画布尺寸＝旋转后的样图尺寸：框选坐标直接对应「摆正后」的图，框始终屏幕正向 */
    canvasStyle() {
      const w = this.baseWidth
      const h = this.baseHeight
      if (!h) return { width: w + 'px', height: 'auto' }
      return {
        width: (this.isSwapped ? h : w) + 'px',
        height: (this.isSwapped ? w : h) + 'px'
      }
    },
    /** 样图按角度旋转并平移，使旋转后的包围盒正好铺满画布 */
    imgStyle() {
      const w = this.baseWidth
      const h = this.baseHeight
      if (!h) return {}
      const dw = this.isSwapped ? h : w
      const dh = this.isSwapped ? w : h
      return {
        width: w + 'px',
        height: h + 'px',
        transform: `translate(${(dw - w) / 2}px, ${(dh - h) / 2}px) rotate(${this.imgRotate}deg)`
      }
    },
    /** 外层舞台与画布同尺寸，容器据此滚动 */
    stageStyle() {
      return this.canvasStyle
    }
  },
  created() {
    this.getList()
    this.loadPaper()
    this.loadExamCourse()
  },
  methods: {
    loadExamCourse() {
      listCourse({ pageNum: 1, pageSize: 1000, status: '0' }).then(res => {
        this.courseOptions = res.rows || []
      }).catch(() => {})
    },
    typeLabel(t) {
      const d = (this.dict.type.question_type || []).find(x => x.value === t)
      return d ? d.label : t
    },
    /** 只有单选题、多选题有选项框，才需要「自动识别选项区」；填空/简答/作文等一律按框选范围保存 */
    isChoiceType(t) {
      const v = String(t == null ? '' : t)
      return v === '1' || v === '2'
    },
    imgUrl(url) {
      return resolveAssetUrl(url, this.baseApi)
    },
    loadPaper() {
      listPaper({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.paperOptions = res.rows || []
      })
    },
    getList() {
      this.loading = true
      listOmrTemplate(this.queryParams).then(response => {
        this.omrTemplateList = response.rows
        this.total = response.total
        this.loading = false
      })
    },
    cancel() {
      this.open = false
      this.reset()
    },
    reset() {
      this.form = {
        templateId: null,
        paperId: null,
        courseId: null,
        name: null,
        paperSize: null,
        imageUrl: null,
        markPoints: null,
        questionBlocks: null,
        nameArea: null,
        studentNoArea: null,
        barcodeArea: null,
        absentArea: null,
        status: "0"
      }
      this.resetForm("form")
    },
    handleQuery() {
      this.queryParams.pageNum = 1
      this.getList()
    },
    resetQuery() {
      this.resetForm("queryForm")
      this.handleQuery()
    },
    handleSelectionChange(selection) {
      this.ids = selection.map(item => item.templateId)
      this.single = selection.length !== 1
      this.multiple = !selection.length
    },
    handleAdd() {
      this.reset()
      this.open = true
      this.title = "添加答题卡模板"
      // 新增时默认纸张规格；试卷不预选，避免误绑成「仅本卷」
      this.$nextTick(() => {
        this.form.paperSize = "A3"
      })
    },
    handleUpdate(row) {
      this.reset()
      const templateId = row.templateId || this.ids
      getOmrTemplate(templateId).then(response => {
        this.form = response.data
        this.open = true
        this.title = "修改答题卡模板"
      })
    },
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          if (!this.form.courseId && !this.form.paperId) {
            this.$modal.msgWarning("请至少绑定「科目」或「试卷」，否则识别时找不到该模板")
            return
          }
          if (this.form.templateId != null) {
            updateOmrTemplate(this.form).then(response => {
              this.$modal.msgSuccess("修改成功")
              this.open = false
              this.getList()
            })
          } else {
            addOmrTemplate(this.form).then(response => {
              this.$modal.msgSuccess("新增成功")
              this.open = false
              this.getList()
            })
          }
        }
      })
    },
    handleDelete(row) {
      const templateIds = row.templateId || this.ids
      this.$modal.confirm('是否删除该数据').then(function() {
        return delOmrTemplate(templateIds)
      }).then(() => {
        this.getList()
        this.$modal.msgSuccess("删除成功")
      }).catch(() => {})
    },
    handleExport() {
      this.download('grading/omrTemplate/export', { ...this.queryParams }, '答题卡模板数据.xlsx')
    },
    // ===== 标定 =====
    beforeImgUpload(file) {
      const isPdf = file.type === 'application/pdf' || /\.pdf$/i.test(file.name)
      if (isPdf) {
        if (file.size / 1024 / 1024 >= 30) { this.$modal.msgError('PDF 不能超过 30MB'); return false }
        // PDF 走前端逐页转图，阻止 el-upload 直接上传原文件
        this.handlePdfFile(file)
        return false
      }
      const isImage = file.type.indexOf('image/') === 0
      const isLt10M = file.size / 1024 / 1024 < 10
      if (!isImage) { this.$modal.msgError('只能上传图片或 PDF'); return false }
      if (!isLt10M) { this.$modal.msgError('图片不能超过 10MB'); return false }
      return true
    },
    /** PDF：逐页渲染为高清 JPG 后上传，返回图片地址列表 */
    async handlePdfFile(file) {
      const MAX_PAGES = 20
      this.$modal.loading('正在解析 PDF...')
      let canvas = null
      let pdf = null
      try {
        const data = new Uint8Array(await file.arrayBuffer())
        pdf = await pdfjsLib.getDocument({ data }).promise
        if (pdf.numPages > MAX_PAGES) throw new Error('PDF 页数不能超过 ' + MAX_PAGES + ' 页')
        const urls = []
        const baseName = file.name.replace(/\.pdf$/i, '')
        for (let i = 1; i <= pdf.numPages; i++) {
          this.$modal.closeLoading()
          this.$modal.loading('正在转换 PDF 第 ' + i + '/' + pdf.numPages + ' 页...')
          const page = await pdf.getPage(i)
          const base = page.getViewport({ scale: 1 })
          // 约 2000px 宽，保证 OMR 涂点识别精度
          const scale = Math.min(3, Math.max(1.5, 2000 / base.width))
          const viewport = page.getViewport({ scale })
          canvas = document.createElement('canvas')
          canvas.width = Math.ceil(viewport.width)
          canvas.height = Math.ceil(viewport.height)
          const ctx = canvas.getContext('2d')
          ctx.fillStyle = '#fff'
          ctx.fillRect(0, 0, canvas.width, canvas.height)
          await page.render({ canvasContext: ctx, viewport }).promise
          const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/jpeg', 0.95))
          if (!blob) throw new Error('第 ' + i + ' 页转换失败')
          const url = await this.uploadPdfPage(blob, baseName + '_p' + i + '.jpg')
          urls.push(url)
          canvas.width = 0
          canvas.height = 0
        }
        this.applyPdfPages(urls)
        this.$modal.msgSuccess('PDF 已拆分为 ' + urls.length + ' 页样图')
      } catch (e) {
        const msg = e && e.name === 'PasswordException' ? 'PDF 已加密，请先取消密码后再上传' : (e && e.message) || 'PDF 导入失败'
        this.$modal.msgError(msg)
      } finally {
        if (canvas) { canvas.width = 0; canvas.height = 0 }
        if (pdf) pdf.destroy()
        this.$modal.closeLoading()
      }
    },
    /** 上传单页转换后的图片，返回系统内地址 */
    uploadPdfPage(blob, fileName) {
      const fd = new FormData()
      fd.append('file', blob, fileName)
      return axios.post(this.uploadUrl, fd, {
        // 全局默认是 application/json，这里必须显式改成 multipart，浏览器会自动补 boundary
        headers: { Authorization: 'Bearer ' + getToken(), 'Content-Type': 'multipart/form-data' }
      }).then(res => {
        const data = res.data || {}
        if (data.code !== 200) throw new Error(data.msg || (fileName + ' 上传失败'))
        return String(data.url || data.fileName).replace(/^https?:\/\/[^/]+\//, '/')
      })
    },
    /** 写入 PDF 拆出的多页样图：新增页则追加，首页样图则整体替换 */
    applyPdfPages(urls) {
      if (!urls || !urls.length) return
      if (this.uploadAsNewPage) {
        this.syncPage()
        const start = this.pageUrls.length + 1
        this.pageUrls = this.pageUrls.concat(urls)
        this.pageNo = start
        this.uploadAsNewPage = false
      } else {
        this.pageUrls = urls.slice()
        this.pageNo = 1
        this.annoAll = { marks: [], blocks: [], name: [], studentNo: [], barcode: [], absent: [] }
        this.pageRotate = {}
      }
      this.form.imageUrl = this.pageUrls.join(',')
      this.applyPage()
    },
    handleImgSuccess(res) {
      if (res.code !== 200) { this.$modal.msgError(res.msg || '上传失败'); return }
      const url = String(res.url || res.fileName).replace(/^https?:\/\/[^/]+\//, '/')
      if (this.uploadAsNewPage) {
        // 追加一页：保留已有页与标注
        this.syncPage()
        this.pageUrls.push(url)
        this.pageNo = this.pageUrls.length
        this.uploadAsNewPage = false
        this.form.imageUrl = this.pageUrls.join(',')
        this.applyPage()
        this.$modal.msgSuccess('已添加第 ' + this.pageNo + ' 页样图')
        return
      }
      // 首页样图：清空全部标注重新标定
      this.pageUrls = [url]
      this.pageNo = 1
      this.form.imageUrl = url
      this.annoAll = { marks: [], blocks: [], name: [], studentNo: [], barcode: [], absent: [] }
      this.uploadAsNewPage = false
      this.applyPage()
    },
    handleAnnotate(row) {
      getOmrTemplate(row.templateId).then(response => {
        this.form = response.data
        this.loadAnnoFromForm()
        this.annoOpen = true
      })
    },
    loadAnnoFromForm() {
      this.pageUrls = this.splitUrls(this.form.imageUrl)
      this.pageNo = 1
      this.annoAll = {
        marks: this.parseJson(this.form.markPoints, []),
        blocks: this.parseJson(this.form.questionBlocks, []),
        // 区域按页保存：兼容旧数据（单个对象）与多页（数组）
        name: this.toAreaList(this.parseJson(this.form.nameArea, null)),
        studentNo: this.toAreaList(this.parseJson(this.form.studentNoArea, null)),
        barcode: this.toAreaList(this.parseJson(this.form.barcodeArea, null)),
        absent: this.toAreaList(this.parseJson(this.form.absentArea, null))
      }
      this.uploadAsNewPage = false
      this.pageRotate = {}
      this.applyPage()
      this.annoMode = "mark"
      this.tempRect = null
    },
    /** 拆分多页样图地址（兼容中英文逗号与分号） */
    splitUrls(urls) {
      if (!urls) return []
      return String(urls).split(/[,，;；]/).map(s => s.trim()).filter(s => s)
    },
    /** 该标注是否用于当前页：未标页码的旧数据视为各页通用 */
    pageMatch(item) {
      if (!item) return false
      const p = Number(item.page) || 0
      return p <= 0 || p === this.pageNo
    },
    /** 区域统一成数组（旧数据是单个对象，新版按页各存一个） */
    toAreaList(v) {
      if (!v) return []
      return Array.isArray(v) ? v : [v]
    },
    /** 取当前页的区域：未标页码的旧标注视为各页通用 */
    pickArea(list) {
      return (list || []).find(a => this.pageMatch(a)) || null
    },
    /** 全量标注 -> 当前页的画布数组；区域（姓名/考号/条码/缺考框）按页各存一份 */
    applyPage() {
      const all = this.annoAll
      this.markPoints = (all.marks || []).filter(m => this.pageMatch(m))
      this.blocks = (all.blocks || []).filter(b => this.pageMatch(b))
      this.nameArea = this.pickArea(all.name)
      this.studentNoArea = this.pickArea(all.studentNo)
      this.barcodeArea = this.pickArea(all.barcode)
      this.absentArea = this.pickArea(all.absent)
      this.tempRect = null
      this.batchArea = null
      this.blockNo = this.blocks.length ? Math.max(...this.blocks.map(b => Number(b.no) || 0)) + 1 : 1
      // 缩放每页重置，旋转角度按该页记录恢复（照片本身可能是横向/倒的）
      this.imgScale = 1
      this.imgRotate = Number(this.pageRotate[this.pageNo]) || 0
    },
    /** 区域写回：先剔除本页旧区域，再把当前页区域（如果有）补上页号 */
    putArea(list, area) {
      const keep = (list || []).filter(a => {
        const p = Number(a.page) || 0
        return p > 0 && p !== this.pageNo
      })
      return area ? keep.concat([{ ...area, page: this.pageNo }]) : keep
    },
    /** 当前页的画布数组 -> 全量标注：先剔除本页旧数据，再把本页标注补上页号写回 */
    syncPage() {
      const all = this.annoAll
      const keepOther = list => (list || []).filter(x => {
        const p = Number(x.page) || 0
        return p > 0 && p !== this.pageNo
      })
      all.marks = keepOther(all.marks).concat(this.markPoints.map(m => ({ ...m, page: this.pageNo })))
      all.blocks = keepOther(all.blocks).concat(this.blocks.map(b => ({ ...b, page: this.pageNo })))
      all.name = this.putArea(all.name, this.nameArea)
      all.studentNo = this.putArea(all.studentNo, this.studentNoArea)
      all.barcode = this.putArea(all.barcode, this.barcodeArea)
      all.absent = this.putArea(all.absent, this.absentArea)
    },
    /** 翻页：先保存当前页标注，再载入目标页 */
    changePage(delta) {
      const target = this.pageNo + delta
      if (target < 1 || target > this.pageCount) {
        this.$modal.msgWarning(delta > 0 ? '已经是最后一页' : '已经是第一页')
        return
      }
      this.syncPage()
      this.uploadAsNewPage = false
      // 记住当前页的摆放角度，切回来时恢复
      this.pageRotate[this.pageNo] = this.imgRotate
      this.pageNo = target
      this.applyPage()
    },
    /** 新增一页：随后上传的样图追加到末尾 */
    addPage() {
      this.syncPage()
      this.uploadAsNewPage = true
      this.$modal.msgInfo('请上传第 ' + (this.pageCount + 1) + ' 页的空白答题卡样图')
    },
    /** 删除当前页样图与该页标注 */
    removePage() {
      if (this.pageUrls.length <= 1) {
        this.$modal.msgWarning('至少保留一页样图')
        return
      }
      const pageNo = this.pageNo
      this.$modal.confirm('删除第 ' + pageNo + ' 页样图及该页标注？').then(() => {
        // 后面的页整体前移一位，标注里的页号同步调整
        const shift = item => {
          const p = Number(item.page) || 0
          return p > pageNo ? { ...item, page: p - 1 } : item
        }
        this.pageUrls.splice(pageNo - 1, 1)
        // 角度记录随页号前移
        const newRotate = {}
        Object.keys(this.pageRotate).forEach(k => {
          const p = Number(k)
          if (p === pageNo) return
          newRotate[p > pageNo ? p - 1 : p] = this.pageRotate[k]
        })
        this.pageRotate = newRotate
        this.annoAll.marks = (this.annoAll.marks || []).filter(m => (Number(m.page) || 0) !== pageNo).map(shift)
        this.annoAll.blocks = (this.annoAll.blocks || []).filter(b => (Number(b.page) || 0) !== pageNo).map(shift)
        // 区域（姓名/考号/条码/缺考框）同样按页删除并前移
        ;['name', 'studentNo', 'barcode', 'absent'].forEach(k => {
          this.annoAll[k] = (this.annoAll[k] || []).filter(a => (Number(a.page) || 0) !== pageNo).map(shift)
        })
        this.pageNo = Math.min(pageNo, this.pageUrls.length)
        this.applyPage()
      }).catch(() => {})
    },
    parseJson(str, def) {
      if (!str) return def
      try { return JSON.parse(str) } catch (e) { return def }
    },
    initCanvas() {
      this.annoLoading = false
      // 缩放每次重置；旋转角度已在 applyPage 里按页恢复，不能清零（否则摆正的图又被转回去）
      this.imgScale = 1
      this.measureWidth()
    },
    /** 记录样图原始宽高：外框尺寸按宽高比换算 */
    onImgLoad(e) {
      const img = e.target
      if (img && img.naturalWidth) {
        this.imgW = img.naturalWidth
        this.imgH = img.naturalHeight
      }
      this.measureWidth()
    },
    /** 记录画布容器宽度（不含滚动条），缩放基于它换算像素 */
    measureWidth() {
      const wrap = this.$refs.canvasWrap
      if (wrap) this.wrapWidth = wrap.clientWidth
    },
    /** 更换样图：清空全部页与标注，重新上传（多页模板请用「新增一页」） */
    changeImage() {
      if (!this.form.imageUrl) return
      this.$modal.confirm('更换样图将清空所有页的样图与标注，是否继续？多页答题卡请改用「新增一页」。').then(() => {
        this.form.imageUrl = null
        this.pageUrls = []
        this.pageNo = 1
        this.annoAll = { marks: [], blocks: [], name: [], studentNo: [], barcode: [], absent: [] }
        this.uploadAsNewPage = false
        this.pageRotate = {}
        this.applyPage()
      }).catch(() => {})
    },
    clearAnno() {
      this.$modal.confirm('确认清空所有页的标注？').then(() => {
        this.annoAll = { marks: [], blocks: [], name: [], studentNo: [], barcode: [], absent: [] }
        this.applyPage()
      }).catch(() => {})
    },
    getPos(e) {
      const el = this.$refs.annoCanvas
      const rect = el.getBoundingClientRect()
      // 画布尺寸本身就是「摆正后」的样图尺寸，直接按包围盒取百分比，
      // 框和点因此始终屏幕正向，且坐标与最终转正上传的样图一一对应
      const x = Math.min(Math.max((e.clientX - rect.left) / rect.width * 100, 0), 100)
      const y = Math.min(Math.max((e.clientY - rect.top) / rect.height * 100, 0), 100)
      return { x: Math.round(x * 10) / 10, y: Math.round(y * 10) / 10 }
    },
    /** 滚轮缩放：仅在按住 Ctrl 时缩放，否则交给容器正常滚动 */
    onWheel(e) {
      if (!this.currentPageUrl || !e.ctrlKey) return
      if (e.preventDefault) e.preventDefault()
      this.zoomBy(e.deltaY > 0 ? -0.1 : 0.1)
    },
    zoomBy(delta) {
      const next = Math.min(4, Math.max(0.5, this.imgScale + delta))
      this.imgScale = Math.round(next * 100) / 100
    },
    /** 切换拖动模式：拖动时不产生新标注 */
    togglePan() {
      this.panMode = !this.panMode
      if (this.panMode) this.tempRect = null
    },
    /** 按住鼠标左键（或中键）平移图片：改的是容器的 scrollLeft/Top */
    startPan(e) {
      e.preventDefault()
      const wrap = this.$refs.canvasWrap
      if (!wrap) return
      const startX = e.clientX
      const startY = e.clientY
      const startLeft = wrap.scrollLeft
      const startTop = wrap.scrollTop
      const onMove = ev => {
        wrap.scrollLeft = startLeft - (ev.clientX - startX)
        wrap.scrollTop = startTop - (ev.clientY - startY)
      }
      const onUp = () => {
        document.removeEventListener('mousemove', onMove)
        document.removeEventListener('mouseup', onUp)
      }
      document.addEventListener('mousemove', onMove)
      document.addEventListener('mouseup', onUp)
    },
    rotateBy(deg) {
      this.imgRotate = (this.imgRotate + deg + 360) % 360
      this.pageRotate[this.pageNo] = this.imgRotate
    },
    resetView() {
      this.imgScale = 1
      this.imgRotate = 0
      this.pageRotate[this.pageNo] = 0
    },
    cancelAddPage() {
      this.uploadAsNewPage = false
    },
    onMouseDown(e) {
      if (!this.currentPageUrl) return
      // 拖动模式或用鼠标中键：平移图片，不新增标注
      if (this.panMode || e.button === 1) {
        this.startPan(e)
        return
      }
      if (e.button !== 0) return
      const p = this.getPos(e)
      if (this.annoMode === 'mark') {
        this.markPoints.push({ ...p, page: this.pageNo })
        return
      }
      this.drawing = true
      this.startPos = p
      this.tempRect = { x: p.x, y: p.y, w: 0, h: 0 }
    },
    onMouseMove(e) {
      if (!this.drawing || !this.startPos) return
      const p = this.getPos(e)
      this.tempRect = {
        x: Math.min(this.startPos.x, p.x),
        y: Math.min(this.startPos.y, p.y),
        w: Math.abs(p.x - this.startPos.x),
        h: Math.abs(p.y - this.startPos.y)
      }
    },
    onMouseUp() {
      if (!this.drawing) return
      this.drawing = false
      const r = this.tempRect
      this.tempRect = null
      this.startPos = null
      if (!r || r.w <= 0 || r.h <= 0) { this.$modal.msgWarning('拖拽区域太小，请重新框选'); return }
      // 最小尺寸按屏幕像素算：选择题一行、缺考小方框本身就很矮，
      // 用固定 2% 会把正常的小题块挡掉（A3 整页缩到屏幕后一行不足 2%）
      const canvasRect = this.$refs.annoCanvas ? this.$refs.annoCanvas.getBoundingClientRect() : null
      const minW = canvasRect ? 4 / canvasRect.width * 100 : 0.2
      const minH = canvasRect ? 4 / canvasRect.height * 100 : 0.2
      if (r.w < minW || r.h < minH) { this.$modal.msgWarning('拖拽区域太小，请重新框选'); return }
      const box = { x: Math.round(r.x * 100) / 100, y: Math.round(r.y * 100) / 100, w: Math.round(r.w * 100) / 100, h: Math.round(r.h * 100) / 100 }
      if (this.annoMode === 'block') {
        // 手绘的一般是从题号开始整行框，先按「含题号」存；对齐成功后会被改写为纯选项
        const blk = { no: this.blockNo, type: this.blockType, hasQuestionNo: true, ...box, page: this.pageNo }
        this.blocks.push(blk)
        this.blockNo += 1
        // 框完立即在样图上量一次选项框，把题块收紧成纯选项。
        // 只有单选题/多选题有选项框，其他题型（填空/简答/作文/阅读）按框选范围原样保存
        if (this.blockAutoAlign && this.isChoiceType(this.blockType)) this.autoAlignBlocks([blk])
      } else if (this.annoMode === 'batch') {
        // 记录答题区并打开参数弹窗；保持批量模式，生成后可接着框下一块
        this.batchArea = box
        this.batchForm.startNo = this.blockNo
        this.batchForm.type = this.blockType
        this.batchOpen = true
      } else if (this.annoMode === 'name') {
        this.nameArea = box
      } else if (this.annoMode === 'studentNo') {
        this.studentNoArea = box
      } else if (this.annoMode === 'barcode') {
        this.barcodeArea = box
      } else if (this.annoMode === 'absent') {
        this.absentArea = box
      }
    },
    /** 进入批量框选模式 */
    startBatchSelect() {
      if (!this.currentPageUrl) { this.$modal.msgWarning('请先上传空白答题卡样图'); return }
      this.batchOpen = false
      this.annoMode = 'batch'
      this.$modal.msgInfo('请在样图上拖出整块答题区，松开后填写行列参数')
    },
    /** 按行列把框选区域等分为多个题块，题号连续递增；纵向按列优先，横向按行优先 */
    applyBatch() {
      const area = this.batchArea
      if (!area) { this.$modal.msgWarning('请先框选答题区'); return }
      const vertical = this.batchForm.direction !== 'h'
      const per = Number(this.batchForm.perRow) || 0
      const count = Number(this.batchForm.rowCount) || 0
      if (per < 1 || count < 1) { this.$modal.msgWarning('题数与行/列数必须大于 0'); return }
      const rows = vertical ? per : count
      const cols = vertical ? count : per
      const shrink = Math.min(Math.max(Number(this.batchForm.shrink) || 0, 0), 40) / 100
      const cellW = area.w / cols
      const cellH = area.h / rows
      const gapX = cellW * shrink / 2
      const gapY = cellH * shrink / 2
      const boxW = cellW - gapX * 2
      const boxH = cellH - gapY * 2
      if (boxW <= 0 || boxH <= 0) { this.$modal.msgWarning('缩进过大，题块尺寸无效'); return }
      let no = Number(this.batchForm.startNo) || 1
      const startNo = no
      const created = []
      // 纵向：先列后行（从上到下）；横向：先行后列（从左到右）
      const order = []
      if (vertical) {
        for (let c = 0; c < cols; c++) for (let r = 0; r < rows; r++) order.push([r, c])
      } else {
        for (let r = 0; r < rows; r++) for (let c = 0; c < cols; c++) order.push([r, c])
      }
      order.forEach(([r, c]) => {
        created.push({
          no: no,
          type: this.batchForm.type,
          x: Math.round((area.x + c * cellW + gapX) * 10) / 10,
          y: Math.round((area.y + r * cellH + gapY) * 10) / 10,
          w: Math.round(boxW * 10) / 10,
          h: Math.round(boxH * 10) / 10,
          page: this.pageNo,
          // 等分格子里通常带着题号：先按「含题号」存，识别时由几何判据剔除；
          // 若开启自动识别选项区，下一步对齐成功会改写为 false
          hasQuestionNo: true
        })
        no += 1
      })
      // 同题号覆盖、其余追加，最后按题号排序
      const map = {}
      this.blocks.forEach(b => { map[b.no] = b })
      created.forEach(b => { map[b.no] = b })
      this.blocks = Object.keys(map).map(k => map[k]).sort((a, b) => a.no - b.no)
      this.blockNo = no
      this.batchOpen = false
      // 生成后停留在批量模式，直接接着框下一块答题区；清掉旧批量区避免残框
      this.batchArea = null
      this.annoMode = 'batch'
      const tip = '已生成 ' + created.length + ' 个题块（第 ' + startNo + ' ~ ' + (no - 1) + ' 题）'
      if (this.batchForm.autoAlign && this.isChoiceType(this.batchForm.type)) {
        // 等分坐标先落库，再异步量出真实选项区并收紧，失败也不影响已有的题块
        this.autoAlignBlocks(created, tip)
      } else {
        this.$modal.msgSuccess(tip + '，可继续框选下一块')
      }
    },
    /**
     * 在空白样图上量出每个题块的选项区并写回坐标（批量标定的核心）。
     *
     * 对齐成功一律置 hasQuestionNo=false：题块已被收紧到「第一个选项框 ~ 最后一个选项框」，
     * 题号不在其中，识别时不会再把它当成第一个选项。
     */
    async autoAlignBlocks(targets, successTip) {
      const all = (targets || []).filter(b => b && b.w > 0 && b.h > 0)
      // 选项区只存在于单选题/多选题：其他题型不做对齐，避免把简答、作文的大框
      // 误收紧到某几行文字上（这类题块只需要一个答题范围）
      const list = all.filter(b => this.isChoiceType(b.type))
      const skipped = all.length - list.length
      if (!list.length) return
      // 按页分组：接口一次读图处理同一页的所有题块，避免重复解码
      const groups = {}
      list.forEach(b => {
        const p = Number(b.page) || this.pageNo
        const url = this.pageUrls[p - 1]
        if (!url) return
        if (!groups[p]) groups[p] = { url, items: [] }
        groups[p].items.push(b)
      })
      const pages = Object.keys(groups)
      if (!pages.length) {
        if (successTip) this.$modal.msgSuccess(successTip + '，可继续框选下一块')
        return
      }
      this.alignLoading = true
      let aligned = 0
      let checked = 0
      let shifted = 0
      const failed = []
      let firstError = ''
      try {
        for (const p of pages) {
          const g = groups[p]
          const res = await detectOmrOptions({
            imageUrl: g.url,
            blocks: g.items.map(b => ({ no: b.no, type: b.type, x: b.x, y: b.y, w: b.w, h: b.h }))
          })
          const data = (res && res.data) || res || {}
          const items = data.items || []
          items.forEach(it => {
            const b = g.items[it.index]
            if (!b) return
            checked += 1
            if (!it.aligned) { failed.push(b.no); return }
            b.x = it.x
            b.y = it.y
            b.w = it.w
            b.h = it.h
            b.hasQuestionNo = false
            aligned += 1
            if (it.recovered) shifted += 1
          })
        }
      } catch (e) {
        firstError = e && e.message ? e.message : String(e)
      } finally {
        this.alignLoading = false
      }
      if (firstError) {
        this.$modal.msgWarning((successTip ? successTip + '；' : '') + '自动识别选项失败：'
          + firstError + '，题块已按原范围保留，可稍后点「对齐本页题块」重试')
        return
      }
      // 提示要短：el-message 单行定宽，长句会被屏幕宽度吃掉后半段，
      // 「哪几题失败」这种最要紧的信息必须放在最前面
      let msg = ''
      if (failed.length) {
        msg = '有 ' + failed.length + ' 个题块没量到选项区（第 ' + failed.slice(0, 10).join('、')
          + (failed.length > 10 ? ' 等' : '') + ' 题），请单独重框这几题'
        msg += '；其余 ' + aligned + ' 个已对齐'
      } else {
        msg = '已自动对齐 ' + aligned + '/' + checked + ' 个选择题的选项区'
      }
      if (shifted > 0) {
        msg += '（其中 ' + shifted + ' 个因格子偏移做了微调，建议扫一眼）'
      }
      if (skipped > 0) {
        msg += '；另有 ' + skipped + ' 个非选择题按原范围保存'
      }
      if (failed.length) this.$modal.msgWarning((successTip ? successTip + '；' : '') + msg)
      else this.$modal.msgSuccess((successTip ? successTip + '；' : '') + msg)
    },
    /** 对已标注的选择题题块重跑一次自动对齐（其他题型不参与） */
    async autoAlignAll() {
      if (!this.blocks.length) { this.$modal.msgWarning('本页还没有题块，请先框选或批量生成'); return }
      const list = this.blocks.filter(b => this.isChoiceType(b.type))
      if (!list.length) {
        this.$modal.msgWarning('本页没有单选题/多选题题块，其他题型无需对齐选项区')
        return
      }
      await this.autoAlignBlocks(list, '本页共 ' + list.length + ' 个选择题题块')
    },
    /** 删除题块：其余题块保留原题号不重排，「当前题号」回到被删的号，方便重标 */
    removeBlock(index) {
      const removed = this.blocks[index]
      this.blocks.splice(index, 1)
      if (removed && Number(removed.no) > 0) this.blockNo = Number(removed.no)
    },
    /** 退出批量模式，清掉尚未生成的批量区 */
    cancelBatch() {
      this.annoMode = 'block'
      this.batchArea = null
    },
    markerStyle(m) {
      return { left: m.x + '%', top: m.y + '%' }
    },
    boxStyle(b) {
      return { left: b.x + '%', top: b.y + '%', width: b.w + '%', height: b.h + '%' }
    },
    /**
     * 题块编号是否常显。
     * 答题卡上一行选项在屏幕里往往只有 6~10px 高，20 个编号全画出来会把整片区域糊住，
     * 所以只在放大到能容下标签时才常显，其余情况鼠标移上去才显示。
     */
    showBlockLabel(b) {
      const hpx = this.baseHeight * (Number(b.h) || 0) / 100
      return hpx >= 16
    },
    async submitAnno() {
      if (!this.pageUrls.length) { this.$modal.msgWarning('请先上传空白答题卡样图'); return }
      if (this.markPoints.length < 3) { this.$modal.msgWarning('第 ' + this.pageNo + ' 页请至少标注 3 个定位点'); return }
      this.syncPage()
      // 每页都要有定位点，否则该页做不了几何矫正
      const missing = []
      for (let p = 1; p <= this.pageUrls.length; p++) {
        const cnt = (this.annoAll.marks || []).filter(m => (Number(m.page) || 0) === p).length
        if (cnt < 3) missing.push(p)
      }
      if (missing.length) {
        this.$modal.msgWarning('第 ' + missing.join('、') + ' 页定位点不足 3 个，请切到该页补齐后再保存')
        return
      }
      this.annoLoading = true
      // 旋转过的页：先把样图按角度真正转正并重新上传，标注坐标本就是按转正后的图记录的
      try {
        for (let i = 0; i < this.pageUrls.length; i++) {
          const angle = (Number(this.pageRotate[i + 1]) || 0) % 360
          if (!angle || !this.pageUrls[i]) continue
          const newUrl = await this.rotateAndUpload(this.pageUrls[i], angle)
          this.pageUrls.splice(i, 1, newUrl)
          this.pageRotate[i + 1] = 0
        }
      } catch (err) {
        this.annoLoading = false
        this.$modal.msgError('样图转正失败：' + (err && err.message ? err.message : err))
        return
      }
      const payload = {
        templateId: this.form.templateId,
        imageUrl: this.pageUrls.join(','),
        markPoints: JSON.stringify(this.annoAll.marks || []),
        questionBlocks: JSON.stringify(this.annoAll.blocks || []),
        nameArea: this.annoAll.name.length ? JSON.stringify(this.annoAll.name) : null,
        studentNoArea: this.annoAll.studentNo.length ? JSON.stringify(this.annoAll.studentNo) : null,
        barcodeArea: this.annoAll.barcode.length ? JSON.stringify(this.annoAll.barcode) : null,
        absentArea: this.annoAll.absent.length ? JSON.stringify(this.annoAll.absent) : ''
      }
      updateOmrTemplate(payload).then(() => {
        this.$modal.msgSuccess('标定保存成功')
        this.annoOpen = false
        this.getList()
      }).finally(() => { this.annoLoading = false })
    },
    /** 把样图按角度转正（离屏 canvas）后以文件形式重新上传，返回新图片地址 */
    rotateAndUpload(url, angle) {
      return new Promise((resolve, reject) => {
        const image = new Image()
        image.crossOrigin = 'anonymous'
        image.onload = () => {
          try {
            const swap = angle % 180 !== 0
            const w = swap ? image.naturalHeight : image.naturalWidth
            const h = swap ? image.naturalWidth : image.naturalHeight
            const canvas = document.createElement('canvas')
            canvas.width = w
            canvas.height = h
            const ctx = canvas.getContext('2d')
            ctx.translate(w / 2, h / 2)
            ctx.rotate(angle * Math.PI / 180)
            ctx.drawImage(image, -image.naturalWidth / 2, -image.naturalHeight / 2)
            canvas.toBlob(blob => {
              if (!blob) { reject(new Error('转正后导出图片失败')); return }
              const fd = new FormData()
              fd.append('file', blob, 'omr-page-' + Date.now() + '.jpg')
              request({
                url: '/common/upload',
                method: 'post',
                data: fd,
                headers: { 'Content-Type': 'multipart/form-data' }
              }).then(res => {
                const newUrl = (res && (res.url || res.fileName)) || ''
                if (newUrl) resolve(newUrl)
                else reject(new Error('上传接口未返回图片地址'))
              }).catch(reject)
            }, 'image/jpeg', 0.92)
          } catch (e) {
            reject(new Error('样图无法读取像素（跨域受限）：' + e.message))
          }
        }
        image.onerror = () => reject(new Error('样图读取失败，请检查图片地址'))
        image.src = this.imgUrl(url)
      })
    }
  }
}
</script>

<style>
.anno-tip {
  font-size: 12px;
  color: #909399;
  background: #f4f7fb;
  border-left: 3px solid #409eff;
  border-radius: 0 6px 6px 0;
  padding: 6px 12px;
  margin-bottom: 12px;
}
.anno-tip i { color: #409eff; margin-right: 6px; }
.anno-toolbar {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 10px;
}
.anno-toolbar .el-button { flex: none; margin-left: 0; }
.anno-label { font-size: 13px; color: #606266; white-space: nowrap; }
.anno-toolbar .ml { margin-left: 12px; }
.anno-row-page {
  padding: 6px 10px;
  background: #f5f7fa;
  border-radius: 4px;
}
.anno-row-upload {
  padding: 6px 10px;
  background: #ecf5ff;
  border: 1px solid #b3d8ff;
  border-radius: 4px;
}
.anno-page { font-size: 13px; color: #303133; white-space: nowrap; padding: 0 4px; }
.anno-divider { width: 1px; height: 20px; background: #dcdfe6; margin: 0 4px; flex: none; }
.flex-spacer { flex: 1; min-width: 16px; }
.block-type-wrap { display: inline-block; width: 80px; flex: none; }
.anno-empty {
  height: 520px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px dashed #d9d9d9;
  border-radius: 8px;
  background: #fafbfc;
}
.anno-canvas-wrap { position: relative; max-height: 560px; overflow: auto; }
.anno-stage { position: relative; margin: 0 auto; display: flex; align-items: center; justify-content: center; }
.anno-canvas-pan { cursor: grab; }
.anno-canvas-pan:active { cursor: grabbing; }
.anno-canvas-pan .anno-canvas { cursor: inherit; }
.anno-canvas {
  position: relative;
  flex: none;
  transform-origin: center center;
  user-select: none;
  border: 1px solid #e4e7ed;
  background: #fff;
  cursor: crosshair;
  overflow: hidden;
  line-height: 0;
}
.anno-zoom { display: inline-block; min-width: 42px; text-align: center; font-size: 12px; color: #606266; }
.anno-hint { font-size: 12px; color: #909399; margin-left: 8px; }
.anno-upload-inline { display: inline-block; margin-left: 8px; }
.anno-img { position: absolute; left: 0; top: 0; display: block; transform-origin: center center; user-select: none; }
.anno-marker {
  position: absolute;
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: #409eff;
  border: 2px solid #fff;
  box-shadow: 0 0 4px rgba(0,0,0,0.4);
  transform: translate(-50%, -50%);
  z-index: 5;
}
.anno-box {
  position: absolute;
  border: 2px dashed;
  box-sizing: border-box;
  z-index: 4;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: bold;
  color: #fff;
}
.anno-box.block { border-color: #e6a23c; background: rgba(230,162,60,0.25); color: #b88230; }
.anno-box.block.pure { border-color: #67c23a; background: rgba(103,194,58,0.22); color: #4d9e4d; border-style: solid; }
/* 题号标签挂在框外左上角：选择题题块只有一行字那么高，画在框内必然压住 A/B/C/D。
   默认不显示（整片 20 个标签会把版面糊住），放大到能容下或鼠标悬停时才出现。 */
.anno-box-label {
  display: none;
  position: absolute;
  left: -2px;
  top: -16px;
  z-index: 5;
  padding: 0 4px;
  border-radius: 3px;
  background: #e6a23c;
  color: #fff;
  font-size: 11px;
  font-weight: normal;
  line-height: 15px;
  white-space: nowrap;
  pointer-events: none;
}
.anno-box-label.always,
.anno-box.block:hover .anno-box-label { display: block; }
.anno-box.block.pure .anno-box-label { background: #67c23a; }
.anno-box.name { border-color: #409eff; background: rgba(64,158,255,0.2); color: #2f7ce0; }
.anno-box.studentNo { border-color: #67c23a; background: rgba(103,194,58,0.2); color: #4d9e4d; }
.anno-box.barcode { border-color: #f56c6c; background: rgba(245,108,108,0.2); color: #d95353; }
.anno-box.absent { border-color: #7b1fa2; background: rgba(123,31,162,0.22); color: #6a1b9a; }
.anno-box.temp { border-color: #909399; background: rgba(144,147,153,0.15); }
.anno-box.batch { border-color: #409eff; border-style: dashed; background: rgba(64,158,255,0.12); color: #2f7ce0; }
.batch-hint { font-size: 12px; color: #909399; line-height: 1.5; margin-top: 2px; }
.batch-area { font-size: 12px; color: #606266; }
.batch-count { font-size: 13px; color: #e6a23c; font-weight: 600; }
.anno-panel {
  border: 1px solid #e4e7ed;
  border-radius: 8px;
  padding: 12px;
  height: 520px;
  overflow-y: auto;
  background: #fff;
}
.anno-panel-title { font-size: 14px; font-weight: bold; color: #303133; margin-bottom: 8px; }
.anno-group { margin-bottom: 14px; }
.anno-group-title { font-size: 13px; color: #606266; margin-bottom: 6px; }
.anno-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  color: #303133;
  padding: 4px 6px;
  border-radius: 4px;
  background: #f5f7fa;
  margin-bottom: 4px;
}
.anno-coord { color: #909399; margin: 0 6px; }
.anno-tag-warn { color: #e6a23c; margin-left: auto; margin-right: 8px; font-size: 11px; }
.anno-item .el-icon-close { color: #c0c4cc; cursor: pointer; }
.anno-item .el-icon-close:hover { color: #f56c6c; }
.anno-none { color: #c0c4cc; }
</style>
