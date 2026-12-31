<template>
  <div class="scan-stage">
    <!-- 顶部工具栏 -->
    <div class="stage-top">
      <div class="stage-top__main">
        <el-button class="stage-back" size="mini" icon="el-icon-back" @click="goBack">返回列表</el-button>
        <span class="stage-divider" />
        <span class="stage-item"><em>科目</em>{{ currentCourseName || '未选择' }}</span>
        <span class="stage-item"><em>设备</em>{{ currentDeviceName }}</span>
        <span class="stage-item"><em>分辨率</em>{{ isCameraMode ? '自动' : scanForm.dpi + ' dpi' }}</span>
        <span class="stage-item"><em>色彩</em>{{ colorText }}</span>
        <span class="stage-item"><em>模式</em>{{ scanForm.duplex ? '双面' : '单面' }} · {{ scanForm.feeder === 'adf' ? '自动进纸' : '平板' }}</span>
      </div>
      <div class="stage-top__tools">
        <el-radio-group v-model="scanZoom" size="mini" class="stage-zoom">
          <el-radio-button label="fit">适宽</el-radio-button>
          <el-radio-button label="actual">原始像素</el-radio-button>
        </el-radio-group>
        <el-popover placement="bottom-end" width="620" trigger="click">
          <el-form class="stage-paras" :inline="true" size="small" label-width="72px">
            <el-form-item label="考试科目">
              <el-select v-model="scanForm.examCourseId" placeholder="选择后扫描即按考号自动匹配" filterable clearable style="width: 220px" :disabled="scanScanning">
                <el-option v-for="c in courseOptions" :key="c.value" :label="c.label" :value="c.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="设备">
              <el-select v-model="scanDeviceId" style="width: 220px" :disabled="scanScanning">
                <el-option
                  v-for="d in scanDevices"
                  :key="d.id"
                  :label="(d.kind === 'camera' ? '[高拍仪] ' : '[扫描仪] ') + d.name"
                  :value="d.id"
                />
                <template slot="empty">
                  <p class="scan-empty-tip">未发现设备，请连接后点"刷新设备"</p>
                </template>
              </el-select>
            </el-form-item>
            <el-form-item label="分辨率">
              <el-select v-model="scanForm.dpi" style="width: 130px" :disabled="isCameraMode || scanScanning">
                <el-option :value="300" label="300dpi 标准" />
                <el-option :value="400" label="400dpi 清晰" />
                <el-option :value="600" label="600dpi 最清晰（推荐）" />
              </el-select>
            </el-form-item>
            <el-form-item label="色彩">
              <el-select v-model="scanForm.color" style="width: 110px" :disabled="isCameraMode || scanScanning">
                <el-option value="bw" label="黑白" />
                <el-option value="gray" label="灰度" />
                <el-option value="color" label="彩色" />
              </el-select>
            </el-form-item>
            <el-form-item label="进纸">
              <el-select v-model="scanForm.feeder" style="width: 110px" :disabled="isCameraMode || scanScanning">
                <el-option value="adf" label="自动进纸" />
                <el-option value="flatbed" label="平板单张" />
              </el-select>
            </el-form-item>
            <el-form-item label="纸张">
              <el-select v-model="scanForm.paper" style="width: 110px" :disabled="isCameraMode || scanScanning">
                <el-option value="auto" label="自动识别" />
                <el-option value="a4" label="A4" />
                <el-option value="a3" label="A3" />
              </el-select>
            </el-form-item>
            <el-form-item label="拍摄尺寸">
              <el-select v-model="scanForm.cameraSize" style="width: 130px" :disabled="!isCameraMode || scanScanning">
                <el-option label="自动(最高)" value="auto" />
                <el-option label="1920×1080" value="1920x1080" />
                <el-option label="1600×1200" value="1600x1200" />
                <el-option label="2592×1944" value="2592x1944" />
                <el-option label="3264×2448" value="3264x2448" />
                <el-option label="4000×3000" value="4000x3000" />
              </el-select>
            </el-form-item>
            <el-form-item label="双面">
              <el-switch v-model="scanForm.duplex" :disabled="isCameraMode || scanScanning || scanForm.feeder === 'flatbed'" />
            </el-form-item>
            <el-form-item label="边扫边识别">
              <el-switch v-model="scanForm.autoRecognize" :disabled="scanScanning" />
            </el-form-item>
            <div class="stage-paras__hint">
              本机扫描仪光学上限 600dpi（A4 约 4960×7016 像素），再调高只是软件插值，不会更清晰。桥接已对图像做对比度增强与锐化；要看真实细节，请把预览切到右上角「原始像素」。
            </div>
          </el-form>
          <el-button slot="reference" size="mini" type="text" icon="el-icon-setting" :disabled="scanScanning">扫描设置</el-button>
        </el-popover>
        <el-button size="mini" type="text" icon="el-icon-refresh" :disabled="scanScanning" @click="connectWs(true)">刷新设备</el-button>
      </div>
    </div>

    <!-- 统计条 -->
    <div class="stage-stats">
      <span class="stage-stats__item">已扫描 <b>{{ scanPages }}</b> 页</span>
      <span class="stage-stats__item">答题卡 <b>{{ scanGroups.length }}</b> 张</span>
      <span class="stage-stats__item">已匹配 <b>{{ scanMatchedCount }}</b></span>
      <span class="stage-stats__item">识别完成 <b>{{ scanDoneCount }}</b></span>
      <span class="scan-status" :class="'scan-status-' + scanWsStatus">
        <template v-if="scanWsStatus === 'connected'">桥接服务已连接</template>
        <template v-else-if="scanWsStatus === 'connecting'">正在连接桥接服务…</template>
        <template v-else>桥接服务未连接（请先启动 scanner-bridge.exe）</template>
      </span>
      <span class="stage-stats__spacer" />
      <el-button
        v-if="scanDoneCount > 0"
        size="mini"
        type="primary"
        plain
        icon="el-icon-s-check"
        :disabled="scanScanning"
        @click="$router.push('/grading/reviewGroup')"
      >去分配阅卷任务</el-button>
      <span class="stage-stats__queue">
        <el-button circle size="mini" icon="el-icon-arrow-left" :disabled="activeScanIndex <= 0" @click="stepPage(-1)" />
        第 {{ activeScanIndex + 1 }} / {{ scanGroups.length || 1 }} 张
        <el-button circle size="mini" icon="el-icon-arrow-right" :disabled="activeScanIndex >= scanGroups.length - 1" @click="stepPage(1)" />
      </span>
    </div>

    <div v-if="scanForm.autoRecognize && !scanForm.examCourseId" class="scan-warn scan-warn--bar">
      <i class="el-icon-warning-outline" />
      尚未选择考试科目：现在只会扫描出图，不会上传识别。请点右上角「扫描设置」先选科目。
    </div>

    <!-- 三栏主体 -->
    <div class="stage-body">
      <!-- 左：识别结果 -->
      <aside class="stage-left">
        <div class="stage-tip stage-tip--plain">
          <div class="stage-tip__head"><i class="el-icon-tickets" />识别结果</div>
          <p>每扫一张出现一行，点击行可回看该张。</p>
        </div>
        <el-table
          v-loading="scanUploading"
          :data="scanGroups"
          height="calc(100% - 104px)"
          size="mini"
          :row-class-name="scanRowClass"
          empty-text="等待扫描"
          @row-click="focusScanPage"
        >
          <el-table-column label="张" width="44" align="center">
            <template #default="{ row }">{{ row.sheetNo }}</template>
          </el-table-column>
          <el-table-column label="考号" width="86" align="center">
            <template #default="{ row }">{{ row.studentNo || '—' }}</template>
          </el-table-column>
          <el-table-column label="学生" min-width="70" show-overflow-tooltip>
            <template #default="{ row }">{{ row.studentName || '—' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="78" align="center">
            <template #default="{ row }">
              <el-tag size="mini" :type="statusType(row)">{{ row.statusText || '待处理' }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </aside>

      <!-- 中：大图预览 -->
      <section class="stage-center">
        <div v-if="!activeScanGroup" class="stage-empty">
          <i class="el-icon-picture-outline" />
          <p>暂无扫描图像</p>
          <span>放好答题卡后点右侧「开始扫描」，每进一张立即出图并识别</span>
        </div>
        <div v-else class="stage-images">
          <div v-for="img in activeScanGroup.images" :key="img.uid" class="stage-image">
            <div class="stage-image__box">
              <el-image
                v-if="scanZoom === 'fit'"
                :src="img.url"
                :preview-src-list="activeScanGroup.images.map(i => i.url)"
                fit="contain"
              />
              <img
                v-else
                :src="img.url"
                class="stage-image__raw"
              />
            </div>
            <div class="stage-image__cap">第 {{ activeScanGroup.sheetNo }} 张 · {{ img.side || '单面' }} · 点图可放大</div>
          </div>
        </div>
      </section>

      <!-- 右：扫描控制 -->
      <aside class="stage-right">
        <div v-if="activeScanGroup" class="scan-current">
          <div class="scan-current__row"><span>答题卡</span><b>第 {{ activeScanGroup.sheetNo }} 张</b></div>
          <div class="scan-current__row"><span>考号</span><b>{{ activeScanGroup.studentNo || '—' }}</b></div>
          <div class="scan-current__row"><span>学生</span><b>{{ activeScanGroup.studentName || '—' }}</b></div>
          <div class="scan-current__row">
            <span>状态</span>
            <el-tag size="mini" :type="statusType(activeScanGroup)">{{ activeScanGroup.statusText || '待处理' }}</el-tag>
          </div>
          <div v-if="activeScanGroup.tip" class="scan-current__tip">{{ activeScanGroup.tip }}</div>
          <el-button
            v-if="activeScanGroup.status === 'unmatched'"
            type="warning"
            plain
            size="mini"
            class="scan-current__bind"
            @click="openBind(activeScanGroup)"
          >绑定考生</el-button>
        </div>

        <el-button class="stage-submit" type="primary" :loading="scanScanning" :disabled="scanWsStatus !== 'connected'" @click="startScan">
          {{ isCameraMode ? '拍摄一张' : '开始扫描（Enter）' }}
        </el-button>
        <el-button class="stage-stop" :disabled="!scanScanning || isCameraMode" @click="stopScan">停止扫描</el-button>

        <div class="stage-tip stage-tip--plain">
          <div class="stage-tip__head"><i class="el-icon-view" />扫描须知</div>
          <p>先在「扫描设置」里选考试科目，再点开始扫描。</p>
          <p>每进一张纸立即上传、按考号匹配学生并识别。</p>
          <p>双面答题卡的正反面会自动合并为同一张。</p>
        </div>
      </aside>
    </div>

    <!-- 未匹配：手工绑定参考记录 -->
    <el-dialog title="绑定考生" :visible.sync="bindOpen" width="520px" append-to-body :close-on-click-modal="false">
      <el-form size="small" label-width="90px">
        <el-form-item label="答题卡">
          <span>第 {{ bindRow ? bindRow.sheetNo : '' }} 张（{{ bindRow && bindRow.images.length > 1 ? '正反两面' : '单面' }}）</span>
        </el-form-item>
        <el-form-item label="参考记录">
          <el-select v-model="bindStuExamId" filterable clearable placeholder="请选择学生参考记录" style="width: 100%">
            <el-option v-for="o in stuExamOptions" :key="o.value" :label="o.label" :value="o.value" />
          </el-select>
        </el-form-item>
        <div class="scan-warn" style="margin-bottom:0">
          <i class="el-icon-info" /> 绑定后自动识别客观题并切割主观题题块，参考状态更新为「已考」。
        </div>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" :loading="bindLoading" :disabled="!bindStuExamId" @click="submitBind">绑定并识别</el-button>
        <el-button @click="bindOpen = false">取 消</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import { scanCreateSheet, addAnswerSheet, recognizeAnswerSheetAsync, getRecognizeStatus } from "@/api/grading/answerSheet"
import { listStudentExam } from "@/api/grading/studentExam"
import { listExamCourse } from "@/api/grading/examCourse"
import { cutSheet } from "@/api/grading/sheetBlock"
import { getToken } from "@/utils/auth"
import axios from "axios"

export default {
  name: "ScanWorkspace",
  data() {
    return {
      // 扫描参数
      scanForm: {
        examCourseId: null,
        dpi: 300,
        color: "bw",
        feeder: "adf",
        paper: "auto",
        duplex: true,
        cameraSize: "auto",
        autoRecognize: true
      },
      // 设备
      scanDevices: [],
      scanDeviceId: "",
      scanWs: null,
      scanWsStatus: "idle",
      scanScanning: false,
      scanUploading: false,
      // 扫描结果：一页一条，双面正反两页属于同一张（sheetNo）
      scanImages: [],
      scanPages: 0,
      activeScanKey: "",
      scanQueue: [],
      scanQueueRunning: false,
      // 预览方式：fit 适宽 / actual 原始像素（1:1）
      scanZoom: "fit",
      // 未匹配绑定
      bindOpen: false,
      bindRow: null,
      bindStuExamId: null,
      bindLoading: false,
      // 下拉数据
      examCourseRows: [],
      stuExamRows: [],
      // 上传
      uploadUrl: process.env.VUE_APP_BASE_API + "/common/upload",
      uploadHeaders: { Authorization: "Bearer " + getToken() }
    }
  },
  computed: {
    isCameraMode() {
      const dev = this.scanDevices.find(d => d.id === this.scanDeviceId)
      return !!dev && dev.kind === "camera"
    },
    scanAutoMode() {
      return !!(this.scanForm.autoRecognize && this.scanForm.examCourseId)
    },
    scanMatchedCount() {
      return this.scanGroups.filter(g => g.sheetId).length
    },
    scanDoneCount() {
      return this.scanGroups.filter(g => g.status === "done").length
    },
    /** 按“张”聚合：双面时正反两页属于同一张答题卡 */
    scanGroups() {
      const groups = []
      const byKey = {}
      const rank = { done: 1, uploading: 2, recognizing: 3, unmatched: 4, error: 5 }
      this.scanImages.forEach(img => {
        let g = byKey[img.sheetNo]
        if (!g) {
          g = {
            key: img.sheetNo,
            sheetNo: img.sheetNo,
            images: [],
            status: "",
            statusText: "",
            studentNo: "",
            studentName: "",
            sheetId: null,
            tip: ""
          }
          byKey[img.sheetNo] = g
          groups.push(g)
        }
        g.images.push(img)
        if (img.studentNo) g.studentNo = img.studentNo
        if (img.studentName) g.studentName = img.studentName
        if (img.sheetId) g.sheetId = img.sheetId
        if (!g.status || (rank[img.status] || 0) > (rank[g.status] || 0)) {
          g.status = img.status || g.status
          g.statusText = img.statusText || g.statusText
          g.tip = img.tip || g.tip
        }
      })
      return groups
    },
    activeScanGroup() {
      const list = this.scanGroups
      if (!list.length) return null
      return list.find(g => g.key === this.activeScanKey) || list[list.length - 1]
    },
    activeScanIndex() {
      return this.scanGroups.indexOf(this.activeScanGroup)
    },
    courseOptions() {
      // 选项名称取「科目管理」的科目名（语文/数学…），值仍是考试科目ID；
      // 同一科目存在多场考试时追加考试名，避免看起来重复。
      const rows = this.examCourseRows
      const count = {}
      rows.forEach(c => {
        if (c.courseName) count[c.courseName] = (count[c.courseName] || 0) + 1
      })
      return rows.map(c => {
        const name = c.courseName || c.examName || ('科目#' + c.examCourseId)
        const label = c.courseName && count[c.courseName] > 1 && c.examName ? name + ' · ' + c.examName : name
        return { value: c.examCourseId, label }
      })
    },
    currentCourseName() {
      const c = this.courseOptions.find(o => o.value === this.scanForm.examCourseId)
      return c ? c.label : ''
    },
    currentDeviceName() {
      const d = this.scanDevices.find(o => o.id === this.scanDeviceId)
      return d ? d.name : '未连接'
    },
    colorText() {
      return { bw: '黑白', gray: '灰度', color: '彩色' }[this.scanForm.color] || '灰度'
    },
    /** 当前科目下的参考记录，用于未匹配答题卡手工绑定 */
    stuExamOptions() {
      const rows = this.stuExamRows.filter(o => !this.scanForm.examCourseId || o.examCourseId === this.scanForm.examCourseId)
      return rows.map(o => ({
        value: o.stuExamId,
        label: (o.studentName ? o.studentName + ' · ' : '') + (o.studentNo ? o.studentNo + ' · ' : '') + '座位号 ' + (o.seatNo || '-')
      }))
    }
  },
  created() {
    this.loadOptions()
    this.connectWs()
    window.addEventListener("beforeunload", this.closeWs)
    window.addEventListener("keydown", this.onKeydown)
  },
  beforeDestroy() {
    window.removeEventListener("beforeunload", this.closeWs)
    window.removeEventListener("keydown", this.onKeydown)
    this.closeWs()
  },
  /** 被 keep-alive 缓存时：离开断开扫描仪，回来自动重连 */
  activated() {
    if (this.scanWsStatus !== "connected") this.connectWs(true)
  },
  deactivated() {
    this.closeWs()
  },
  methods: {
    /** 回车 = 开始扫描（输入框内不拦截） */
    onKeydown(e) {
      if (e.key !== "Enter" || this.scanScanning || this.bindOpen) return
      const tag = (e.target && e.target.tagName) || ""
      if (tag === "INPUT" || tag === "TEXTAREA" || tag === "BUTTON") return
      this.startScan()
    },
    goBack() {
      this.$router.push("/grading/answerSheet")
    },
    loadOptions() {
      listExamCourse({ pageNum: 1, pageSize: 1000 }).then(res => {
        this.examCourseRows = (res && res.rows) || []
        if (!this.scanForm.examCourseId && this.examCourseRows.length === 1) {
          this.scanForm.examCourseId = this.examCourseRows[0].examCourseId
        }
      }).catch(() => {})
      listStudentExam({ pageNum: 1, pageSize: 9999 }).then(res => {
        this.stuExamRows = (res && res.rows) || []
      }).catch(() => {})
    },
    /** 连接本机扫描桥接服务 */
    connectWs(keepImages) {
      this.closeWs()
      if (!keepImages) {
        this.scanImages = []
        this.scanQueue = []
        this.scanQueueRunning = false
        this.scanPages = 0
        this.activeScanKey = ""
      }
      this.scanWsStatus = "connecting"
      try {
        const ws = new WebSocket("ws://127.0.0.1:9090/scan")
        ws.onopen = () => {
          this.scanWsStatus = "connected"
          ws.send(JSON.stringify({ type: "list" }))
        }
        ws.onmessage = ev => this.handleMessage(ev)
        ws.onerror = () => {
          if (this.scanWsStatus !== "connected") this.scanWsStatus = "idle"
        }
        ws.onclose = () => {
          if (this.scanWs === ws) {
            this.scanWs = null
            this.scanWsStatus = "idle"
            this.scanScanning = false
          }
        }
        this.scanWs = ws
      } catch (e) {
        this.scanWsStatus = "idle"
      }
    },
    closeWs() {
      if (this.scanWs) {
        try {
          this.scanWs.onclose = null
          this.scanWs.close()
        } catch (e) {}
        this.scanWs = null
      }
      this.scanWsStatus = "idle"
      this.scanScanning = false
    },
    handleMessage(ev) {
      let msg
      try {
        msg = JSON.parse(ev.data)
      } catch (e) {
        return
      }
      switch (msg.type) {
        case "devices":
          this.scanDevices = msg.list || []
          if (this.scanDevices.length && !this.scanDevices.find(d => d.id === this.scanDeviceId)) {
            this.scanDeviceId = this.scanDevices[0].id
          }
          break
        case "opened":
          if (this.scanWs && this.scanWs.readyState === WebSocket.OPEN) {
            this.scanWs.send(JSON.stringify({ type: "scan" }))
          }
          break
        case "image": {
          // 双面时驱动按“正面、反面、正面、反面”出图，两张算同一张答题卡
          const duplex = !!this.scanForm.duplex && this.scanForm.feeder !== "flatbed"
          const sheetNo = duplex ? Math.ceil(msg.page / 2) : msg.page
          const img = {
            uid: "scan-" + Date.now() + "-" + this.scanImages.length,
            page: msg.page,
            sheetNo,
            side: duplex ? (msg.page % 2 === 1 ? "正面" : "反面") : "",
            url: "data:image/jpeg;base64," + msg.data,
            imageUrl: "",
            sheetId: null,
            studentNo: "",
            studentName: "",
            status: "",
            statusText: "",
            tip: ""
          }
          this.scanImages.push(img)
          this.scanPages = this.scanImages.length
          this.activeScanKey = sheetNo
          if (this.scanAutoMode) {
            if (!duplex || this.scanImages.filter(i => i.sheetNo === sheetNo).length >= 2) {
              this.enqueueSheet(sheetNo)
            }
          }
          break
        }
        case "done":
          this.scanScanning = false
          if (this.scanAutoMode) this.flushTail()
          this.$modal.msgSuccess("扫描完成，共 " + (msg.pages || 0) + " 页")
          break
        case "stopped":
          this.scanScanning = false
          if (this.scanAutoMode) this.flushTail()
          this.$modal.msgSuccess("已停止扫描")
          break
        case "error":
          this.scanScanning = false
          this.$modal.msgError(msg.message || "扫描失败")
          break
      }
    },
    /** 开始扫描 */
    startScan() {
      if (!this.scanWs || this.scanWs.readyState !== WebSocket.OPEN) {
        this.$modal.msgError("桥接服务未连接，请先启动 python-service/scanner-bridge/start.bat")
        return
      }
      const dev = this.scanDevices.find(d => d.id === this.scanDeviceId)
      if (!dev) {
        this.$modal.msgWarning("请先选择设备")
        return
      }
      this.scanScanning = true
      const payload = { type: "open", kind: dev.kind }
      if (dev.kind === "camera") {
        payload.cameraIndex = dev.index
        if (this.scanForm.cameraSize && this.scanForm.cameraSize !== "auto") {
          const parts = String(this.scanForm.cameraSize).split("x")
          payload.cameraWidth = parseInt(parts[0], 10)
          payload.cameraHeight = parseInt(parts[1], 10)
        }
      } else if (dev.kind === "twain") {
        payload.deviceIndex = dev.index
        payload.sourceName = dev.name
        payload.dpi = this.scanForm.dpi
        payload.color = this.scanForm.color
        payload.duplex = this.scanForm.duplex
        payload.feeder = this.scanForm.feeder
        payload.paper = this.scanForm.paper
        payload.deskew = true
      } else {
        payload.deviceIndex = dev.index
        payload.dpi = this.scanForm.dpi
        payload.color = this.scanForm.color
        payload.duplex = this.scanForm.duplex
        payload.feeder = this.scanForm.feeder
      }
      this.scanWs.send(JSON.stringify(payload))
    },
    stopScan() {
      if (this.scanWs && this.scanWs.readyState === WebSocket.OPEN) {
        this.scanWs.send(JSON.stringify({ type: "stop" }))
      }
      this.scanScanning = false
    },
    /** 结果表：点行切换预览 */
    focusScanPage(row) {
      if (row && row.key) this.activeScanKey = row.key
    },
    stepPage(step) {
      const idx = this.activeScanIndex + step
      if (idx < 0 || idx >= this.scanGroups.length) return
      this.activeScanKey = this.scanGroups[idx].key
    },
    statusType(row) {
      switch (row.status) {
        case "done": return "success"
        case "error": return "danger"
        case "unmatched": return "info"
        case "uploading":
        case "recognizing": return "warning"
        default: return "info"
      }
    },
    scanRowClass({ row }) {
      return row.key === this.activeScanKey ? "scan-row-active" : ""
    },
    /** 把一张（双面含正反两面）加入处理队列 */
    enqueueSheet(sheetNo) {
      const images = this.scanImages.filter(i => i.sheetNo === sheetNo)
      if (!images.length || images.some(i => i.status)) return
      images.forEach(i => {
        i.status = "uploading"
        i.statusText = "上传中"
      })
      this.scanQueue.push({ sheetNo, images })
      this.runQueue()
    },
    /** 扫描结束补交还没排队的张 */
    flushTail() {
      this.scanImages
        .filter(i => !i.status)
        .map(i => i.sheetNo)
        .filter((v, i, arr) => arr.indexOf(v) === i)
        .forEach(sheetNo => this.enqueueSheet(sheetNo))
    },
    runQueue() {
      if (this.scanQueueRunning) return
      const task = this.scanQueue.shift()
      if (!task) return
      this.scanQueueRunning = true
      this.processSheet(task).then(() => {
        this.scanQueueRunning = false
        this.runQueue()
      })
    },
    /** 一张答题卡：逐面上传 → 按考号建卡匹配学生 → 异步识别判分 → 自动切割 */
    processSheet(task) {
      return new Promise(resolve => {
        const images = task.images
        const urls = []
        const fail = text => {
          images.forEach(i => {
            i.status = "error"
            i.statusText = "处理失败"
            i.tip = text
          })
          resolve()
        }
        const uploadNext = idx => {
          if (idx >= images.length) {
            if (!urls.length) {
              fail("图片上传失败")
              return
            }
            images.forEach(i => { i.statusText = "匹配中" })
            scanCreateSheet({ imageUrl: urls.join(","), examCourseId: this.scanForm.examCourseId })
              .then(res => {
                const data = (res && res.data) || {}
                if (!data.matched || !data.sheetId) {
                  images.forEach(i => {
                    i.status = "unmatched"
                    i.statusText = "未匹配"
                    i.tip = data.message || "未按考号匹配到学生"
                  })
                  resolve()
                  return
                }
                const stuExam = this.stuExamRows.find(o => o.stuExamId === data.stuExamId)
                images.forEach(i => {
                  i.sheetId = data.sheetId
                  i.studentNo = data.studentNo || data.seatNo || ""
                  i.studentName = stuExam ? stuExam.studentName || "" : ""
                  i.status = "recognizing"
                  i.statusText = "识别中"
                })
                resolve()
                this.startRecognize(data.sheetId, this.scanForm.examCourseId)
              })
              .catch(err => fail((err && (err.msg || err.message)) || "建卡失败"))
            return
          }
          const img = images[idx]
          const b64 = String(img.url || "").split(",")[1]
          if (!b64) {
            fail("图片无效")
            return
          }
          const fd = new FormData()
          fd.append("file", this.dataToFile(b64, `扫描页${img.page}.jpg`))
          axios.post(this.uploadUrl, fd, {
            headers: { ...this.uploadHeaders, "Content-Type": "multipart/form-data" },
            timeout: 60000
          }).then(res => {
            const body = res.data || {}
            if (body.code !== 200 || !(body.url || body.fileName)) {
              throw new Error(body.msg || "图片上传失败")
            }
            img.imageUrl = body.url || body.fileName
            urls.push(img.imageUrl)
            uploadNext(idx + 1)
          }).catch(err => fail((err && (err.msg || err.message)) || "图片上传失败"))
        }
        uploadNext(0)
      })
    },
    dataToFile(b64, name) {
      const byteStr = atob(b64)
      const arr = new Uint8Array(byteStr.length)
      for (let i = 0; i < byteStr.length; i++) arr[i] = byteStr.charCodeAt(i)
      return new File([arr], name, { type: "image/jpeg" })
    },
    /** 后台识别 + 轮询状态，结束后回写表格 */
    startRecognize(sheetId, examCourseId) {
      recognizeAnswerSheetAsync(sheetId, examCourseId).then(() => {
        this.pollStatus(sheetId, 0)
      }).catch(() => {
        this.finishSheet(sheetId, false, "识别失败")
      })
    },
    pollStatus(sheetId, times) {
      if (times > 80) {
        this.finishSheet(sheetId, false, "识别超时")
        return
      }
      getRecognizeStatus(sheetId).then(res => {
        const st = (res && res.data) || {}
        const finished = st.scanStatus === "1" || st.scanStatus === "2"
        if (!finished) {
          setTimeout(() => this.pollStatus(sheetId, times + 1), 1500)
          return
        }
        const ok = st.scanStatus === "1"
        this.finishSheet(sheetId, ok, ok ? "已完成" : "识别失败")
        this.cutBlocks(sheetId)
      }).catch(() => {
        this.finishSheet(sheetId, false, "识别状态查询失败")
      })
    },
    finishSheet(sheetId, ok, text) {
      this.scanImages
        .filter(i => i.sheetId === sheetId)
        .forEach(i => {
          i.status = ok ? "done" : "error"
          i.statusText = text
        })
    },
    cutBlocks(sheetId) {
      cutSheet(sheetId).catch(() => {})
    },
    /** 未匹配的答题卡：手工选择参考记录后建卡 */
    openBind(row) {
      this.bindRow = row
      this.bindStuExamId = null
      this.bindOpen = true
    },
    submitBind() {
      if (!this.bindRow || !this.bindStuExamId) return
      const stuExam = this.stuExamRows.find(o => o.stuExamId === this.bindStuExamId)
      const urls = this.bindRow.images.map(i => i.imageUrl).filter(Boolean)
      if (!urls.length) {
        this.$modal.msgError("该答题卡图片还未上传，请重新扫描")
        return
      }
      this.bindLoading = true
      addAnswerSheet({
        stuExamId: this.bindStuExamId,
        studentId: stuExam ? stuExam.studentId : null,
        imageUrl: urls.join(","),
        imageCount: urls.length,
        scanStatus: "1",
        scanTime: this.parseTime(new Date()),
        scanUser: (this.$store.state.user && this.$store.state.user.name) || ""
      }).then(res => {
        const sheetId = res && res.sheetId
        this.bindOpen = false
        this.$modal.msgSuccess("绑定成功")
        if (sheetId && this.scanForm.examCourseId) {
          this.bindRow.images.forEach(i => {
            i.sheetId = sheetId
            i.status = "recognizing"
            i.statusText = "识别中"
          })
          this.startRecognize(sheetId, this.scanForm.examCourseId)
        }
      }).finally(() => {
        this.bindLoading = false
      })
    }
  }
}
</script>

<style scoped>
.scan-page {
  padding-bottom: 16px;
}
.scan-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}
.scan-head-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.scan-head-left i {
  font-size: 20px;
  color: #409eff;
}
.scan-head-title {
  font-size: 17px;
  font-weight: 600;
  color: #303133;
}
.scan-head-sub {
  font-size: 12px;
  color: #909399;
  margin-left: 4px;
}
.scan-param-form {
  background: #fafafa;
  border: 1px solid #ebeef5;
  border-radius: 4px;
  padding: 10px 12px 0;
}
.scan-toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 10px 0;
}
.scan-status {
  font-size: 12px;
  color: #909399;
}
.scan-status-connected {
  color: #67c23a;
}
.scan-pages {
  margin-left: auto;
  font-size: 12px;
  color: #606266;
}
.scan-body {
  display: flex;
  gap: 12px;
  align-items: stretch;
}
.scan-list-pane {
  width: 470px;
  flex: 0 0 470px;
}
.scan-preview-pane {
  flex: 1;
  min-width: 0;
  height: 560px;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  background: #f7f9fc;
  display: flex;
  flex-direction: column;
  padding: 8px;
  box-sizing: border-box;
}
.scan-preview-imgs {
  flex: 1;
  min-height: 0;
  display: flex;
  gap: 8px;
}
.scan-preview-cell {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}
.scan-preview-img {
  flex: 1;
  width: 100%;
  min-height: 0;
}
.scan-preview-img ::v-deep img {
  max-height: 100%;
}
.scan-preview-label {
  text-align: center;
  font-size: 12px;
  color: #909399;
  padding-top: 2px;
}
.scan-preview-bar {
  margin-top: 6px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: #606266;
}
.scan-side-tag {
  font-size: 12px;
  color: #606266;
}
.scan-warn {
  margin: 0 0 8px;
  padding: 6px 10px;
  font-size: 12px;
  color: #e6a23c;
  background: #fdf6ec;
  border-radius: 4px;
}
.scan-empty-tip {
  padding: 8px 10px;
  font-size: 12px;
  color: #909399;
}
.scan-list-pane ::v-deep .scan-row-active td {
  background: #ecf5ff;
}
.scan-preview-pane .el-empty {
  margin: auto;
}
/* ===== 与阅卷打分台一致的整页工作台布局 ===== */
.scan-stage {
  display: flex;
  flex-direction: column;
  height: 100vh;
  margin: 0;
  background: #eef2f7;
  overflow: hidden;
}
.stage-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 16px;
  background: #ffffff;
  border-bottom: 1px solid #e6edf6;
}
.stage-top__main {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}
.stage-back {
  border-color: #d6e2f2;
  color: #2f6fe4;
}
.stage-divider {
  width: 1px;
  height: 16px;
  background: #e6edf6;
}
.stage-item {
  font-size: 13px;
  color: #1f2d3d;
}
.stage-item em {
  margin-right: 4px;
  font-style: normal;
  font-size: 12px;
  color: #8a97a8;
}
.stage-top__tools {
  display: flex;
  align-items: center;
  gap: 2px;
}
.stage-top__tools .el-button--text {
  color: #4b5c73;
}
.stage-stats {
  display: flex;
  align-items: center;
  gap: 26px;
  padding: 7px 16px;
  background: #f7fafd;
  border-bottom: 1px solid #e6edf6;
  font-size: 13px;
  color: #5b6b82;
}
.stage-stats__item b {
  margin-left: 6px;
  color: #1f2d3d;
  font-size: 15px;
}
.stage-stats__spacer {
  flex: 1;
}
.stage-stats__queue {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #1f2d3d;
}
.stage-body {
  flex: 1;
  min-height: 0;
  display: flex;
}
.stage-left {
  width: 330px;
  flex: none;
  display: flex;
  flex-direction: column;
  padding: 12px;
  overflow: hidden;
  background: #ffffff;
  border-right: 1px solid #e6edf6;
}
.stage-tip {
  flex: none;
  margin-bottom: 10px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #eef6ff;
  border: 1px solid #d6e6fb;
  font-size: 12px;
  line-height: 1.7;
  color: #4a5b70;
}
.stage-tip--plain {
  background: #f7f9fc;
  border-color: #e6edf6;
}
.stage-tip__head {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 4px;
  font-weight: 600;
  color: #1f2d3d;
}
.stage-tip p {
  margin: 2px 0;
}
.stage-center {
  flex: 1;
  min-width: 0;
  padding: 14px;
  overflow-y: auto;
  background: #eef2f7;
}
.stage-images {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
}
.stage-image {
  width: 100%;
  max-width: 900px;
  padding: 8px;
  border-radius: 10px;
  background: #ffffff;
  box-shadow: 0 2px 10px rgba(15, 35, 70, 0.06);
}
.stage-image .el-image {
  display: block;
  width: 100%;
}
.stage-image__box {
  width: 100%;
  max-height: calc(100vh - 260px);
  overflow: auto;
}
/* 原始像素：按 1:1 显示，可拖动滚动条看细节 */
.stage-image__raw {
  display: block;
  width: auto;
  max-width: none;
}
.stage-zoom {
  margin-right: 10px;
}
.stage-image .el-image__inner {
  display: block;
  width: 100%;
  height: auto;
}
.stage-image__cap {
  margin-top: 6px;
  text-align: center;
  font-size: 12px;
  color: #8a97a8;
}
.stage-empty {
  height: 100%;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #8a97a8;
}
.stage-empty i {
  font-size: 40px;
  color: #c3cfdf;
}
.stage-empty p {
  margin: 0;
  font-size: 15px;
  color: #4a5b70;
}
.stage-empty span {
  font-size: 12px;
}
.stage-right {
  width: 300px;
  flex: none;
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 14px;
  overflow-y: auto;
  background: #ffffff;
  border-left: 1px solid #e6edf6;
}
.stage-submit {
  width: 100%;
  height: 40px;
  font-size: 15px;
}
.stage-stop {
  width: 100%;
  margin: 0 !important;
}
.scan-current {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 12px 14px;
  border-radius: 10px;
  background: #f7f9fc;
  border: 1px solid #e6edf6;
  font-size: 13px;
  color: #4a5b70;
}
.scan-current__row {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.scan-current__row b {
  color: #1f2d3d;
}
.scan-current__tip {
  font-size: 12px;
  color: #e6a23c;
  line-height: 1.6;
}
.scan-current__bind {
  width: 100%;
}
.scan-warn--bar {
  margin: 0;
  border-radius: 0;
  padding: 6px 16px;
}
.stage-paras {
  padding: 4px 2px 0;
}
.stage-paras .el-form-item {
  margin-bottom: 10px;
}
.stage-paras__hint {
  width: 100%;
  padding: 6px 8px;
  font-size: 12px;
  line-height: 1.6;
  color: #909399;
  background: #f7f9fc;
  border-radius: 4px;
}
.stage-left ::v-deep .scan-row-active td {
  background: #ecf5ff;
}
</style>
