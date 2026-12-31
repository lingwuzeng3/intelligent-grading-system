# Python 扫描桥接功能与教学案例

## 这个功能做什么

`scanner-bridge` 是安装在连接扫描仪的 Windows 电脑上的本地 Python 服务。它通过 WIA、TWAIN 或摄像头驱动枚举设备、设置扫描参数并采集图像。服务只监听 `127.0.0.1:9090`，不会让其他电脑直接访问扫描仪。

实际数据流程如下：

1. 浏览器扫描工作台通过 WebSocket 向本机 Python 服务发送 JSON 命令，例如 `list`、`open` 和 `scan`。
2. Python 服务调用 Windows 扫描仪驱动，将每页 JPEG 图片以 Base64 数据通过 WebSocket 回传给浏览器。
3. 浏览器把图片上传到 Java 后端；Java 后端负责保存、建答题卡、识别和切割。

所以 Python 服务并非 Java 的内嵌模块，也不是 Python 直接调用 Java。它是浏览器和本机硬件之间的桥；浏览器另外通过 HTTP API 与 Java 通信。这样扫描仪数据留在连接扫描仪的电脑上，Java 后端仍集中处理业务和识别。

## PyCharm 案例

案例文件：[教学案例_WebSocket扫描仪通信.py](scanner-bridge/教学案例_WebSocket扫描仪通信.py)

这个约 50 行的案例演示 WebSocket 客户端、JSON 消息、列表、条件判断、循环和文件写入。它使用与系统相同的消息协议，选择设备后扫描，并把收到的 JPEG 保存为 `scan_page_001.jpg` 等文件。

运行条件：

- Windows 电脑已连接并安装扫描仪驱动；ADF 扫描仪中放好纸张。
- 先运行学校部署包中的 `scanner-bridge.exe`，或在 Windows 上启动 `start.bat`。看到 `ws://127.0.0.1:9090/scan` 即表示服务已启动。
- 在 PyCharm 为项目解释器安装依赖：`python -m pip install websockets`
- 用 PyCharm 运行案例，选择列表中的设备。扫描图片保存在 PyCharm 当前工作目录。

注意：代码本身可在 PyCharm 中运行，但真实扫描依赖 Windows、已启动的桥接服务和可用设备；没有硬件或服务时会出现连接失败或设备列表为空。双面扫描、考号匹配、图片上传和 Java 识别等后续流程由系统工作台处理，本入门案例刻意聚焦在 Python 与本地扫描服务之间的通信。
