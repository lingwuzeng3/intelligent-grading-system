# 智能阅卷系统（Intelligent Grading System）

基于 **RuoYi v3.9.2** 前后端分离架构二次开发的学校级全链路智能阅卷平台，覆盖**考务组织 → 试卷导入与组卷 → 答卷扫描/拍照采集 → OMR/OCR/AI 智能识别预评 → 教师在线阅卷与复核 → 成绩汇总与数据大屏**完整闭环。

---

## 一、核心功能

### 1. 基础教务与考务管理
- **基础台账**：学校、年级、班级、课程、教师、学生及班级授课分配管理。
- **考试组织**：考试计划、考试科目、参考班级、学生参考登记与考场座位管理。

### 2. 试卷组卷与文档导入
- **试卷与题库**：支持试卷模板、大题结构、单选/多选/填空/简答/作文题目与选项维护，提供可视化组卷与试卷预览。
- **Word / PDF 试卷解析导入**：内置 Apache POI（`.docx`）与 PDFBox（`.pdf`）解析引擎，图片型 PDF 支持逐页渲染后通过 OCR 提取题干。

### 3. 双通道答卷采集
- **PC 扫描工作台**：浏览器通过 WebSocket 连接本机 `python-service/scanner-bridge`（支持 WIA / TWAIN / 摄像头驱动），将高速扫描仪采集的答卷图像上传至后端。
- **移动端拍照上传**：教师可通过 `RuoYi-App` 手机端直接连续拍照上传答题卡，并处理待认领、重复卷等异常卷。

### 4. OMR + OCR + AI 混合智能识别
- **离线考号识别**：集成 `ZXing` 离线识别答题卡条码/二维码，自动匹配考生参考记录。
- **客观题 OMR 自动判分**：支持答题卡 OMR 模板标定、图像几何纠偏、模板对齐、涂点定位与按块切图，自动完成客观题判分。
- **手写体 OCR 与主观题 AI 预评**：
  - 集成腾讯云 OCR 识别填空题与手写内容；
  - 集成 OpenAI 兼容大模型接口（默认 DeepSeek）对简答/作文题进行 AI 预评分并生成评语建议；
  - 遵循 **“AI 仅作建议，教师拥有最终定稿权”** 原则，未配置密钥时自动安全降级，不影响人工阅卷流程。

### 5. 阅卷分工与在线评阅
- 支持阅卷题组、任务分配、主观题评分、评分复核/仲裁及任务消息通知。
- 提供 PC 端与移动端两套阅卷工作台，满足不同场景下的批阅与复核需求。

### 6. 成绩汇总、学情分析与数据大屏
- 自动从作答明细汇总各科及总分、排名与成绩等级，生成班级成绩分析报表。
- 提供实时扫描进度看板、公开统计接口与 ECharts 可视化数据大屏。

---

## 二、技术栈与整体架构

| 模块 / 端 | 目录 | 核心技术 |
|---|---|---|
| **Java 后端** | `ruoyi-admin`、`ruoyi-grading` 等 7 个 Maven 模块 | Java 17、Spring Boot 4.0.3、MyBatis、MySQL 8.0、Redis、Druid、Spring Security、JWT、SpringDoc |
| **PC 管理端** | `ruoyi-ui` | Vue 2.6、Element UI、Vuex、Vue Router、ECharts 5、PDF.js、Three.js |
| **移动端 App** | `RuoYi-App` | uni-app（Vue 2）、uni-ui（聚焦打分、复核、拍照上传、成绩概览） |
| **本地扫描桥接** | `python-service/scanner-bridge` | Python 3、WebSocket（`127.0.0.1:9090`）、WIA/TWAIN 驱动（附 Windows x64/x86 部署包） |
| **文档与数据库** | `doc/`、`sql/` | 详细设计说明书、数据库设计说明书、移动端规划、全量初始化 SQL |

---

## 三、项目目录结构

```text
intelligent-grading/
├── ruoyi-admin/                 # 后端启动模块、Web 入口、全局配置与扫描桥接拉起器
├── ruoyi-grading/               # 智能阅卷核心业务模块（考务/组卷/OMR/OCR/AI预评/阅卷/分析/大屏）
├── ruoyi-system/                # 若依系统管理（用户/角色/菜单/字典/参数/通知）
├── ruoyi-framework/             # 框架核心（安全认证/权限/数据源/拦截器）
├── ruoyi-common/                # 通用工具类、基础实体与常量
├── ruoyi-quartz/                # 定时任务模块
├── ruoyi-generator/             # 代码生成模块
├── ruoyi-ui/                    # PC 管理端（Vue 2 + Element UI）
├── RuoYi-App/                   # 教师移动端（uni-app）
├── python-service/              # Windows 本地扫描仪 WebSocket 桥接服务与教学案例
├── sql/                         # MySQL 全量建表与初始数据脚本（intelligent-grading-system.sql）
├── doc/                         # 详细设计说明书、数据库设计说明书、移动端功能规划
├── start-backend.bat            # Windows 免 IDE 一键启动后端脚本（自动拉起本机 Redis）
├── start-frontend.bat           # Windows 一键启动前端脚本
└── pom.xml                      # Maven 父工程配置
```

---

## 四、本地快速运行指南

### 1. 环境要求
- **JDK**：17+
- **Maven**：3.8+
- **Node.js**：16+（Node 17+ / 24 需配置 `NODE_OPTIONS=--openssl-legacy-provider`）
- **MySQL**：8.0+
- **Redis**：5.0+（本机服务或使用 `tools/redis/` 便携版）

### 2. 初始化数据库
在 MySQL 中创建数据库 `intelligent-grading-system`（字符集 `utf8mb4`），并导入全量脚本：
```sql
CREATE DATABASE IF NOT EXISTS `intelligent-grading-system`
  DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
```
```bash
mysql -u root -p intelligent-grading-system < sql/intelligent-grading-system.sql
```

### 3. 检查本地配置
- **数据源**：`ruoyi-admin/src/main/resources/application-druid.yml`（默认连接本机 `127.0.0.1:3306/intelligent-grading-system`）。
- **Redis 与上传路径**：`ruoyi-admin/src/main/resources/application.yml`（默认连接本机 `127.0.0.1:6379`，端口 `8887`）。
- **OCR 与 AI 预评（可选）**：在 `ruoyi-admin/src/main/resources/` 下新建 `application-local.yml`（已加入 `.gitignore`，不会提交到仓库）配置密钥：
  ```yaml
  ocr:
    tencent:
      secret-id: your-secret-id
      secret-key: your-secret-key
      region: ap-shanghai
  ai:
    scoring:
      base-url: https://api.deepseek.com/v1
      api-key: your-api-key
      model: deepseek-chat
  ```

### 4. 启动项目

#### 方式一：Windows 一键脚本（推荐，免 IDE）
1. 双击根目录 `start-backend.bat` 启动后端（`http://localhost:8887`）。
2. 双击根目录 `start-frontend.bat` 启动前端（`http://localhost:8080`）。

#### 方式二：命令行手动启动
```powershell
# 1. 打包并启动后端
mvn package -DskipTests
java -Dfile.encoding=UTF-8 -jar ruoyi-admin/target/jxxdxy-igs.jar

# 2. 启动 PC 前端（新开终端）
cd ruoyi-ui
npm install --legacy-peer-deps
$env:NODE_OPTIONS="--openssl-legacy-provider"
$env:port="8080"
npm run dev
```

### 5. 访问系统
- **PC 管理端**：`http://localhost:8080`
- **后端 API / Swagger 文档**：`http://localhost:8887/swagger-ui.html`
- **默认管理员账号**：`admin` / `admin123`（以数据库实际数据为准）

---

## 五、相关文档

- [智能阅卷功能详细设计](doc/智能阅卷功能详细设计.md)
- [移动端功能规划](doc/移动端功能规划.md)
- [Python 扫描桥接功能与教学说明](python-service/README-教学说明.md)
- `doc/智能阅卷系统_数据库设计说明书.docx`

---

## 六、开源协议

本项目基于 [RuoYi-Vue](https://gitee.com/y_project/RuoYi-Vue) 开源框架构建，遵循 [MIT License](LICENSE)。
