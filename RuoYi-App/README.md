# 智能阅卷系统 · 移动端（RuoYi-App）

教师端移动应用：**批（在线打分）、采（拍照上传答题卡）、看（成绩概览）**，其余管理配置功能保留在 PC 端。

- 技术栈：uni-app + Vue 2 + Vuex + uni-ui，一套代码覆盖 **Android / iOS / H5 / 微信小程序**
- 配套后端：`ruoyi-admin`（端口 8886），业务模块 `ruoyi-grading`
- 功能规划与取舍依据：`../doc/移动端功能规划.md`

## 快速开始

1. 用 HBuilderX 打开本目录（`RuoYi-App`）。
2. 修改 `config.js` 的 `baseUrl`：
   - H5 / 模拟器：`http://localhost:8887`
   - 真机调试：改为电脑局域网 IP，如 `http://192.168.1.10:8887`（手机与电脑需在同一网络）
3. 运行 → 运行到浏览器 / 手机 / 微信开发者工具。
4. 登录账号由学校管理员在 PC 端创建（移动端不提供注册）。

> 小程序端还需在微信公众平台配置 **request / uploadFile / downloadFile 合法域名**（指向后端服务地址，需 HTTPS）。
> App 端打包前请确认 `manifest.json` 的 DCloud appid 与 Android 权限（CAMERA 已声明）。

## 目录结构

```
RuoYi-App
├─ api
│  ├─ grading.js          阅卷业务接口（/grading/app/* 待后端实现，另含已实现的 omr/upload 复用接口）
│  ├─ login.js            登录、验证码、退出
│  └─ system/             个人资料、改密、头像、字典
├─ components
│  └─ app-state/          统一 加载 / 空态 / 错误重试 组件（easycom 自动引入）
├─ pages
│  ├─ index.vue           工作台（Tab 1）
│  ├─ review/task.vue     我的阅卷任务（Tab 2）
│  ├─ review/detail.vue   在线打分
│  ├─ review/recheck.vue  复核 / 仲裁队列
│  ├─ scan/upload.vue     拍照上传答题卡
│  ├─ scan/result.vue     识别核对 / 待认领
│  ├─ score/analysis.vue  成绩分析（只读）
│  ├─ notice/index.vue    消息（Tab 3）
│  ├─ mine/               我的（Tab 4）及个人信息、改密、设置、帮助、关于
│  └─ common/             webview、textview
├─ store / utils / plugins 框架基础（请求封装、鉴权、路由、弹窗）
├─ static                 图标、TabBar 图标、logo
└─ pages.json             页面与 TabBar 配置
```

## 页面清单

| 页面 | 路径 | 说明 |
|---|---|---|
| 登录 | `pages/login` | 账号密码 + 验证码，无注册入口 |
| 工作台 | `pages/index` | 待阅/待复核/我的班级 + 快捷入口 + 最近动态 |
| 阅卷任务 | `pages/review/task` | 按考试分组，进度、截止时间、续评 |
| 在线打分 | `pages/review/detail` | 原图 + 评分板 + 数字键盘 + AI 建议分 |
| 复核仲裁 | `pages/review/recheck` | 双评分差超限、AI 低置信度 |
| 拍照上传 | `pages/scan/upload` | 选科目 → 连拍 → 上传 → 识别考号 → 建卡 |
| 识别核对 | `pages/scan/result` | 待认领 / 重复卷 / 识别失败处理 |
| 成绩分析 | `pages/score/analysis` | 均分、四率、分数段、排名（只读） |
| 消息 | `pages/notice/index` | 任务、异常、复核、公告四类 |
| 我的 | `pages/mine/index` | 身份、统计、设置入口 |

## 接口状态

| 接口 | 状态 |
|---|---|
| `/grading/app/home`、`/review/tasks`、`/review/{id}`、`/review/submit`、`/review/recheck`、`/sheet/bind`、`/sheet/failed`、`/analysis/*` | **后端未实现**（需新增 `GradingAppController`） |
| `POST /grading/omr/scan` | 已实现，拍照上传可直接用 |
| `POST /grading/omr/recognize/{sheetId}` | 已实现，客观题识别 |
| `POST /common/upload` | 已实现，图片上传 |
| `/grading/examCourse/list`、`/grading/class/list` | 已实现，用作筛选下拉 |

接口未就绪时页面使用本地兜底数据演示，接入后端后自动切换，无需改页面结构。

## 开发约定

- **TabBar 页面跳转必须用 `this.$tab.switchTab`**，普通页面用 `navigateTo`（用错会导致跳转失败）。
- 业务请求统一 `hideErrorToast: true`，由页面用 `<app-state>` 展示错误与重试，避免弱网层层弹窗。
- 分数步长 0.5，提交前校验 `0 ≤ 分 ≤ 满分`；未提交内容写入 `review_draft_*` 本地草稿。
- 只清理业务缓存（`review_draft_*`、`notice_read_ids`），不得清理登录 token。
- 新增移动端功能前，先按 `../doc/移动端功能规划.md` 第 1 节七问判断是否该上移动端。

## 进度

- [x] M0 底座纠偏：清理异业务代码、补齐缺失页面、修复缺失依赖、TabBar 与 6 个页面壳、统一状态组件
- [ ] M1 阅卷闭环：`GradingAppController` + 打分页接真数据
- [ ] M2 采集链路：拍照上传接 `/grading/omr/scan`，待认领处理
- [ ] M3 复核与看数：复核队列、成绩分析、消息中心接真数据
- [ ] M4 打磨发布：草稿/预加载/打包

## 说明

本项目基于 RuoYi-App（MIT）脚手架，保留了其登录、鉴权、请求封装与 uni-ui 组件；业务页面已替换为智能阅卷场景。
`RuoYi-App-master` 为另一套进销存 App，仅供参考 UI 交互，**不要并入本工程**。