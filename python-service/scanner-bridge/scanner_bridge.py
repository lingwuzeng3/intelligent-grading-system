# -*- coding: utf-8 -*-
"""
智能阅卷系统 - 扫描仪本地桥接服务（WIA + TWAIN 版）

适用：中晶 Microtek MRS-600A3ADFS / S400DC 等扫描仪。
部分机型（如 S400DC）只提供 TWAIN 驱动，系统中没有 WIA 设备，此时走 TWAIN 数据源取图。
架构：浏览器(Chrome/Edge) --WebSocket--> 本服务 --WIA COM / TWAIN DSM--> 扫描仪驱动

仅监听 127.0.0.1，WebSocket 路径 /scan，消息协议为 JSON 文本帧：

  前端 -> 服务：
    {"type":"ping"}
    {"type":"list"}                                   枚举本机扫描仪（WIA + TWAIN + 摄像头）
    {"type":"open","kind":"wia|twain|camera","deviceIndex":0,"dpi":200,
     "color":"gray","duplex":true,"feeder":"adf"}     设置参数（open 时仅记录，scan 时生效）
    {"type":"scan"}                                   开始扫描批次（ADF 连续出图，直至无纸或 stop）
    {"type":"stop"}                                   请求终止当前批次
    {"type":"close"}                                  关闭当前设备会话

  服务 -> 前端：
    {"type":"pong"}
    {"type":"devices","list":[{"index":1,"name":"...","id":"..."}]}
    {"type":"opened","settings":{...}}
    {"type":"image","page":1,"data":"<base64 JPEG>"}   每页一张（双面时正/反面交替）
    {"type":"done","pages":N}                          批次正常结束
    {"type":"stopped","pages":N}                       批次被前端终止
    {"type":"error","code":"0x80210003","message":"卡纸"}  异常

启动：
    python scanner_bridge.py            # 默认端口 9090
    python scanner_bridge.py 9091       # 指定端口
"""

import asyncio
import base64
import json
import os
import queue
import shutil
import subprocess
import sys
import tempfile
import threading
import time
import traceback

import pythoncom
import websockets
import win32com.client

import twain_source

try:
    import pywintypes
except ImportError:  # pragma: no cover
    pywintypes = None

WS_HOST = "127.0.0.1"
WS_PORT = int(sys.argv[1]) if len(sys.argv) > 1 else 9090

# WIA 常量
FORMAT_JPEG = "{B96B3CAE-0728-11D3-9D7B-0000F81EF32E}"
DHC_FEEDER = 1
DHC_FLATBED = 2
DHC_DUPLEX = 4

BITS_PER_PIXEL = {"color": 24, "gray": 8, "bw": 1}

# 常见 WIA 错误码 -> 中文提示
WIA_ERRORS = {
    0x80210000: "扫描仪一般错误",
    0x80210001: "纸张与扫描区域不一致",
    0x80210002: "纸张尺寸不符",
    0x80210003: "卡纸，请打开机盖取出纸张",
    0x80210004: "纸张过厚/过薄",
    0x80210005: "扫描仪脱机，请检查电源和 USB 连接",
    0x80210006: "进纸器已空",
    0x80210007: "纸张问题，请重新放纸",
    0x80210009: "需要人工干预（请查看扫描仪面板）",
    0x8021000A: "扫描仪忙，请稍后重试",
    0x8021000B: "扫描仪正在预热",
}

def app_dir():
    """程序所在目录：打包成 exe 后为 exe 同目录，源码运行时为脚本所在目录。"""
    if getattr(sys, "frozen", False):
        return os.path.dirname(os.path.abspath(sys.executable))
    return os.path.dirname(os.path.abspath(__file__))


# 允许的页面来源（防恶意网页调用本地服务）；额外来源可在同目录 config.json 配置
DEFAULT_ORIGINS = {"http://localhost", "http://127.0.0.1", "https://localhost", "https://127.0.0.1"}


def load_extra_origins():
    try:
        cfg_path = os.path.join(app_dir(), "config.json")
        with open(cfg_path, "r", encoding="utf-8") as f:
            cfg = json.load(f)
        return set(cfg.get("allowedOrigins", []))
    except Exception:
        return set()


EXTRA_ORIGINS = load_extra_origins()

# 日志同时写文件，便于扫描仪现场问题回溯（只记关键流程，不记图像数据）
# 打包后写到 exe 同目录的 logs/，源码运行仍写到项目根目录的 logs/
LOG_PATH = (os.path.join(app_dir(), "logs", "scanner-bridge.log")
            if getattr(sys, "frozen", False)
            else os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "..", "logs", "scanner-bridge.log"))


def log_line(text):
    line = "%s %s" % (time.strftime("%Y-%m-%d %H:%M:%S"), text)
    print(line, flush=True)
    try:
        os.makedirs(os.path.dirname(os.path.abspath(LOG_PATH)), exist_ok=True)
        with open(LOG_PATH, "a", encoding="utf-8") as fh:
            fh.write(line + "\n")
    except Exception:
        pass


def origin_allowed(origin):
    """校验浏览器来源：仅允许本机页面调用。"""
    if not origin:
        return True  # 非浏览器客户端（便于本机测试）
    try:
        from urllib.parse import urlparse
        p = urlparse(origin)
        host = (p.hostname or "").lower()
        if host in ("localhost", "127.0.0.1", "::1"):
            return True
    except Exception:
        pass
    return origin in EXTRA_ORIGINS


# ---------------------------------------------------------------- WIA 工具

def _com_error_hresult(e):
    hr = getattr(e, "hresult", None)
    if hr is None and e.args:
        hr = e.args[0]
    try:
        return int(hr) & 0xFFFFFFFF
    except Exception:
        return 0


def wia_error_message(e):
    hr = _com_error_hresult(e)
    msg = WIA_ERRORS.get(hr)
    if msg:
        return msg, hr
    desc = ""
    if e.args and len(e.args) > 2 and e.args[2]:
        desc = str(e.args[2])
    return (desc or "扫描失败（0x%08X）" % hr), hr


def get_prop(item, name):
    try:
        return item.Properties.Item(name)
    except Exception:
        return None


def set_prop(item, name, value):
    """设置 WIA 属性，失败抛 com_error。"""
    p = get_prop(item, name)
    if p is None:
        raise RuntimeError("驱动不支持属性：%s" % name)
    p.Value = value


def try_set_prop(item, name, value):
    try:
        set_prop(item, name, value)
        return True
    except Exception:
        return False


def image_bytes(img):
    """WIA ImageFile -> JPEG 字节"""
    try:
        data = bytes(img.FileData)
        if data:
            return data
    except Exception:
        pass
    tmp = os.path.join(tempfile.gettempdir(), "scan_bridge_%d.jpg" % threading.get_ident())
    img.SaveFile(tmp)
    with open(tmp, "rb") as f:
        data = f.read()
    try:
        os.remove(tmp)
    except OSError:
        pass
    return data


def list_devices():
    pythoncom.CoInitialize()
    try:
        dm = win32com.client.Dispatch("WIA.DeviceManager")
        infos = dm.DeviceInfos
        devices = []
        for i in range(1, infos.Count + 1):
            di = infos.Item(i)
            def name_of(o, key):
                try:
                    return o.Properties.Item(key).Value
                except Exception:
                    return ""
            devices.append({
                "index": i,
                "name": name_of(di, "Name") or name_of(di, "Description") or ("WIA 设备 %d" % i),
                "id": name_of(di, "Device ID"),
            })
        return devices
    finally:
        pythoncom.CoUninitialize()


# ---------------------------------------------------------------- 高拍仪 / 摄像头模式
# 说明：高拍仪（如良田 Eloam）以 UVC 摄像头方式接入，不走 WIA。
# 这部分与上面的 WIA 逻辑完全独立，互不影响。

def list_cameras():
    """枚举 DirectShow 摄像头（高拍仪）。pygrabber 不可用时回退到 cv2 探测。"""
    cams = []
    try:
        from pygrabber.dshow_graph import FilterGraph
        for i, name in enumerate(FilterGraph().get_input_devices()):
            cams.append({"id": "cam:%d" % i, "kind": "camera", "index": i, "name": name})
        return cams
    except Exception:
        pass
    try:
        import cv2
        for i in range(6):
            cap = cv2.VideoCapture(i, cv2.CAP_DSHOW)
            if cap.isOpened():
                cams.append({"id": "cam:%d" % i, "kind": "camera", "index": i, "name": "摄像头 %d" % i})
            cap.release()
    except Exception:
        pass
    return cams


def _set_camera_size(cap, width, height):
    """
    设置采集分辨率。

    未指定尺寸（前端选“自动(最高)”）时，按从高到低依次探测，
    取驱动实际支持的最大分辨率——DirectShow 默认往往只给 640x480，
    对答题卡识别来说不够用。
    """
    import cv2

    if width and height:
        cap.set(cv2.CAP_PROP_FRAME_WIDTH, float(width))
        cap.set(cv2.CAP_PROP_FRAME_HEIGHT, float(height))
    else:
        for w, h in ((3264, 2448), (2592, 1944), (1920, 1440), (1600, 1200), (1280, 960), (1024, 768)):
            cap.set(cv2.CAP_PROP_FRAME_WIDTH, float(w))
            cap.set(cv2.CAP_PROP_FRAME_HEIGHT, float(h))
            if cap.get(cv2.CAP_PROP_FRAME_WIDTH) >= w * 0.95 and cap.get(cv2.CAP_PROP_FRAME_HEIGHT) >= h * 0.95:
                break
    return int(cap.get(cv2.CAP_PROP_FRAME_WIDTH)), int(cap.get(cv2.CAP_PROP_FRAME_HEIGHT))


def capture_frame(camera_index, width=None, height=None, warmup=6):
    """
    抓取一帧并编码为 JPEG。高拍仪每次拍一张，由前端多次触发。
    返回 (jpeg_bytes, 实际宽, 实际高)。
    """
    try:
        import cv2
    except ImportError:
        raise RuntimeError("未安装 opencv-python，无法使用高拍仪模式，请执行：python -m pip install opencv-python")

    cap = cv2.VideoCapture(int(camera_index), cv2.CAP_DSHOW)
    if not cap.isOpened():
        cap.release()
        cap = cv2.VideoCapture(int(camera_index))
    if not cap.isOpened():
        cap.release()
        raise RuntimeError("无法打开摄像头 %s，请确认高拍仪已连接，并关闭良田等占用摄像头的软件" % camera_index)

    try:
        _set_camera_size(cap, width, height)
        frame = None
        for _ in range(max(1, int(warmup))):
            ok, f = cap.read()
            if ok and f is not None:
                frame = f
            time.sleep(0.06)
        if frame is None:
            raise RuntimeError("摄像头未返回画面，请检查高拍仪镜头是否被遮挡/未就绪")
        h, w = frame.shape[:2]
        ok, buf = cv2.imencode(".jpg", frame, [int(cv2.IMWRITE_JPEG_QUALITY), 92])
        if not ok:
            raise RuntimeError("图像编码失败")
        return buf.tobytes(), w, h
    finally:
        cap.release()


def run_capture(settings, send_json_sync):
    """摄像头模式：抓一帧推送（每次 scan 拍一张）。"""
    pages = 0
    data, w, h = capture_frame(
        settings.get("cameraIndex", 0),
        settings.get("cameraWidth"),
        settings.get("cameraHeight"),
    )
    pages += 1
    payload = {
        "type": "image",
        "page": pages,
        "width": w,
        "height": h,
        "data": base64.b64encode(data).decode("ascii"),
    }
    send_json_sync(payload)
    return pages


def run_batch(settings, send_json_sync, stop_event):
    """
    在工作线程中执行一次扫描批次（COM 对象不能跨线程，故每批次独立连接）。
    send_json_sync(dict)：线程安全地向前端推送一条消息（阻塞直至写入）。
    返回扫描页数；被 stop 时抛 StopRequested。
    """
    class StopRequested(Exception):
        pass

    pythoncom.CoInitialize()
    try:
        dm = win32com.client.Dispatch("WIA.DeviceManager")
        infos = dm.DeviceInfos
        count = infos.Count
        if count == 0:
            raise RuntimeError("未发现扫描仪，请确认已安装驱动并用 USB 连接")
        idx = int(settings.get("deviceIndex") or 1)
        if idx < 1 or idx > count:
            idx = 1
        dev = infos.Item(idx).Connect()
        item = dev.Items.Item(1)

        feeder = settings.get("feeder", "adf") == "adf"
        duplex = bool(settings.get("duplex")) and feeder
        dpi = int(settings.get("dpi") or 200)
        bpp = BITS_PER_PIXEL.get(settings.get("color", "gray"), 8)

        # 分辨率
        try_set_prop(item, "Horizontal Resolution", dpi)
        try_set_prop(item, "Vertical Resolution", dpi)
        # 色彩深度
        try_set_prop(item, "Bits Per Pixel", bpp)
        # 输出格式 JPEG
        try_set_prop(item, "Format ID", FORMAT_JPEG)
        # 进纸方式与双面
        if feeder:
            try_set_prop(item, "Document Handling Select", (DHC_FEEDER | DHC_DUPLEX) if duplex else DHC_FEEDER)
            # Pages=0 表示持续进纸直至空；部分驱动不接受 0，则回退大值
            if not try_set_prop(item, "Pages", 0):
                try_set_prop(item, "Pages", 9999)
        else:
            try_set_prop(item, "Document Handling Select", DHC_FLATBED)

        pages = 0
        while True:
            if stop_event.is_set():
                raise StopRequested()
            try:
                img = item.Transfer(FORMAT_JPEG)
            except pythoncom.com_error as e:
                hr = _com_error_hresult(e)
                # 进纸器无纸：正常结束
                if hr == 0x80210006 and feeder and pages > 0:
                    break
                # 平板扫描页与页之间停止
                if stop_event.is_set() and pages > 0:
                    raise StopRequested()
                msg, code = wia_error_message(e)
                err = RuntimeError(msg)
                err.code = code
                raise err
            pages += 1
            payload = {
                "type": "image",
                "page": pages,
                "data": base64.b64encode(image_bytes(img)).decode("ascii"),
            }
            send_json_sync(payload)
            if not feeder:
                break  # 平板一次只扫一张
        return pages, duplex, feeder
    finally:
        pythoncom.CoUninitialize()


def run_twain_batch(settings, send_json_sync, stop_event):
    """
    TWAIN 扫描批次：一个 32 位进程内保持同一个扫描会话，把进纸器上的纸一次扫完。

    实测该驱动收到第一页“就绪”后已经把整叠纸缓冲在内存里，
    ENDXFER 返回的待取张数不为 0 时必须直接继续取图（驱动不会再发“就绪”）。
    中途关闭会话会丢掉已缓冲的页面，所以整批只开一次会话。
    返回总页数；被 stop 时抛 StopRequested。
    """
    attempts = 0
    while True:
        try:
            return _run_twain_one(settings, send_json_sync, stop_event)
        except twain_source.TwainError as exc:
            if attempts < 2 and _retryable_empty(str(exc)):
                attempts += 1
                delay = 0.8 * attempts
                log_line("[twain] 未取到纸（%s），%.1f 秒后重试" % (exc, delay))
                time.sleep(delay)
                continue
            raise


# 这些提示并非真的没纸/故障：换页瞬间驱动常误报，稍等重试即可继续出纸
RETRYABLE_HINTS = (
    "没有检测到纸张",
    "没有扫描到",
    "无纸张",
    "进纸器已空",
    "扫描仪没有响应",
    "未就绪",
    "扫描仪忙",
    "正在预热",
    "状态不允许",
)


def _retryable_empty(text):
    return any(h in (text or "") for h in RETRYABLE_HINTS)


def _run_twain_one(settings, send_json_sync, stop_event, page_offset=0):
    """
    TWAIN 扫描批次（用于只提供 TWAIN 驱动的扫描仪，如中晶 S400DC）。

    取图交给 32 位辅助进程完成：该机型 64 位 TWAIN 驱动返回的图像句柄无效，
    32 位驱动才是厂商原生路径。
    返回扫描页数；被 stop 时抛 twain_source.StopRequested。
    """
    bridge_dir = app_dir()
    worker_exe = os.path.join(bridge_dir, "twain-worker.exe")
    py32 = os.path.join(bridge_dir, "py32", "python.exe")
    worker = os.path.join(bridge_dir, "twain_worker32.py")

    # 临时目录优先放在纯英文路径下（PUBLIC），避免中文用户名导致子进程路径传递异常
    temp_base = os.environ.get("PUBLIC") or ""
    try:
        work_dir = tempfile.mkdtemp(prefix="twain_", dir=temp_base if os.path.isdir(temp_base) else None)
    except OSError:
        work_dir = tempfile.mkdtemp(prefix="twain_")
    stop_file = os.path.join(work_dir, "stop.flag")
    cfg_path = os.path.join(work_dir, "config.json")

    if getattr(sys, "frozen", False) and os.path.exists(worker_exe):
        # 打包版：32 位取图程序与主程序放在同一目录
        worker_cmd = [worker_exe, cfg_path]
    else:
        if not os.path.exists(py32):
            raise twain_source.TwainError("缺少 32 位扫描组件（py32），请重新安装扫描桥接服务")
        worker_cmd = [py32, "-u", worker, cfg_path]
    config = {
        "sourceName": settings.get("twainSourceName") or "",
        "sourceIndex": int(settings.get("deviceIndex") or 1),
        "dpi": int(settings.get("dpi") or 200),
        "color": settings.get("color") or "gray",
        "duplex": bool(settings.get("duplex")),
        "feeder": settings.get("feeder") or "adf",
        "paper": settings.get("paper") or "auto",
        "deskew": settings.get("deskew", True) is not False,
        "outDir": work_dir,
        "stopFile": stop_file,
        "maxPages": 0,  # 0 = 不限：同一会话把进纸器上的纸全部取完
        "pageTimeout": 12,  # 无纸时等待出纸的秒数
    }
    with open(cfg_path, "w", encoding="utf-8") as fh:
        json.dump(config, fh, ensure_ascii=False)

    pages = [0]
    stop_sent = [False]
    output = queue.Queue()
    env = dict(os.environ)
    env["PYTHONIOENCODING"] = "utf-8"
    proc = subprocess.Popen(
        worker_cmd,
        cwd=bridge_dir,
        env=env,
        stdout=subprocess.PIPE,
        stderr=subprocess.DEVNULL,
        creationflags=0x08000000,  # CREATE_NO_WINDOW
    )

    def reader():
        for raw in proc.stdout:
            output.put(raw)
        output.put(None)

    threading.Thread(target=reader, daemon=True).start()

    deadline = time.time() + 1800
    try:
        while True:
            if stop_event.is_set() and not stop_sent[0]:
                with open(stop_file, "w", encoding="utf-8") as fh:
                    fh.write("stop")
                stop_sent[0] = True

            if time.time() > deadline:
                raise twain_source.TwainError("扫描超时，请检查扫描仪状态后重试")

            try:
                raw = output.get(timeout=0.2)
            except queue.Empty:
                if proc.poll() is not None:
                    break
                continue
            if raw is None:
                break

            line = raw.decode("utf-8", "replace").strip()
            if not line:
                continue
            try:
                event = json.loads(line)
            except ValueError:
                log_line("[twain] %s" % line)
                continue

            etype = event.get("event")
            if etype == "page":
                path = event.get("path") or ""
                bmp = None
                for _ in range(20):
                    try:
                        with open(path, "rb") as fh:
                            bmp = fh.read()
                        break
                    except FileNotFoundError:
                        time.sleep(0.05)
                if bmp is None:
                    raise twain_source.TwainError("扫描图像文件读取失败（临时目录：%s），请重试" % work_dir)
                os.remove(path)
                pages[0] += 1
                send_json_sync({
                    "type": "image",
                    "page": page_offset + pages[0],
                    "data": base64.b64encode(_bmp_to_jpeg(bmp)).decode("ascii"),
                })
            elif etype == "log":
                log_line("[twain] %s" % event.get("message"))
            elif etype == "done":
                pages[0] = max(pages[0], int(event.get("pages") or 0))
            elif etype == "stopped":
                raise twain_source.StopRequested()
            elif etype == "error":
                raise twain_source.TwainError(event.get("message") or "扫描失败")

        if pages[0] == 0:
            raise twain_source.TwainError("没有扫描到任何页面，请确认试卷已放好并推到位")
        return pages[0]
    finally:
        if proc.poll() is None:
            proc.terminate()
            try:
                proc.wait(timeout=8)
            except subprocess.TimeoutExpired:
                proc.kill()
        shutil.rmtree(work_dir, ignore_errors=True)


def _bmp_to_jpeg(bmp):
    import io
    from PIL import Image, ImageFilter, ImageOps

    img = Image.open(io.BytesIO(bmp))
    img.load()
    if img.mode not in ("L", "RGB"):
        img = img.convert("RGB")
    # 扫描件清晰化：轻微拉伸黑白对比 + 锐化，文字与涂点边缘更利落
    # （对识别无副作用，识别仍按原图灰度自适应二值化）
    try:
        img = ImageOps.autocontrast(img, cutoff=0.5)
        img = img.filter(ImageFilter.UnsharpMask(radius=1.4, percent=130, threshold=3))
    except Exception:
        pass
    out = io.BytesIO()
    img.save(out, format="JPEG", quality=97)
    return out.getvalue()


# ---------------------------------------------------------------- WebSocket 服务

async def handler(ws):
    req = getattr(ws, "request", None)
    origin = None
    try:
        origin = req.headers.get("Origin") if req is not None else None
    except Exception:
        origin = None
    if not origin_allowed(origin):
        await ws.send(json.dumps({"type": "error", "code": "origin", "message": "来源不被允许：" + str(origin)}))
        return

    peer = ws.remote_address
    print("[conn] %s origin=%s" % (peer, origin or "-"))

    settings = {"kind": "wia", "deviceIndex": 1, "dpi": 200, "color": "gray", "duplex": True, "feeder": "adf",
                "cameraIndex": 0, "cameraWidth": 0, "cameraHeight": 0, "twainSourceName": "",
                "paper": "auto", "deskew": True}
    stop_event = threading.Event()
    loop = asyncio.get_running_loop()

    async def push(m):
        await ws.send(json.dumps(m, ensure_ascii=False))

    def send_json_sync(m):
        """工作线程调用：把消息推回前端并等待写入完成（背压）。"""
        fut = asyncio.run_coroutine_threadsafe(push(m), loop)
        fut.result(timeout=120)

    try:
        async for raw in ws:
            try:
                msg = json.loads(raw)
            except ValueError:
                await push({"type": "error", "code": "badjson", "message": "消息不是合法 JSON"})
                continue

            mtype = msg.get("type")
            try:
                if mtype == "ping":
                    await push({"type": "pong"})

                elif mtype == "list":
                    wia = await asyncio.to_thread(list_devices)
                    for d in wia:
                        d["kind"] = "wia"
                        d["id"] = "wia:%d" % d.get("index", 1)
                    twain = []
                    try:
                        names = await asyncio.to_thread(twain_source.list_sources)
                        existed = set((d.get("name") or "").strip().lower() for d in wia)
                        for i, name in enumerate(names, 1):
                            # WIA 与 TWAIN 同时列出同一台设备时只保留 WIA
                            if name.strip().lower() in existed:
                                continue
                            twain.append({"index": i, "name": name, "kind": "twain", "id": "twain:%d" % i})
                    except Exception as e:
                        print("[twain] 枚举数据源失败: %s" % e)
                    cams = await asyncio.to_thread(list_cameras)
                    await push({"type": "devices", "list": wia + twain + cams})

                elif mtype == "open":
                    if msg.get("kind") in ("wia", "twain", "camera"):
                        settings["kind"] = msg["kind"]
                    if msg.get("sourceName"):
                        settings["twainSourceName"] = str(msg["sourceName"])
                    if "deviceIndex" in msg:
                        settings["deviceIndex"] = int(msg["deviceIndex"] or 1)
                    if "cameraIndex" in msg:
                        settings["cameraIndex"] = int(msg["cameraIndex"] or 0)
                    if msg.get("cameraWidth"):
                        settings["cameraWidth"] = int(msg["cameraWidth"])
                    if msg.get("cameraHeight"):
                        settings["cameraHeight"] = int(msg["cameraHeight"])
                    if msg.get("dpi"):
                        settings["dpi"] = int(msg["dpi"])
                    if msg.get("color") in BITS_PER_PIXEL:
                        settings["color"] = msg["color"]
                    settings["duplex"] = bool(msg.get("duplex", settings["duplex"]))
                    if msg.get("feeder") in ("adf", "flatbed"):
                        settings["feeder"] = msg["feeder"]
                    if msg.get("paper") in ("auto", "a4", "a3"):
                        settings["paper"] = msg["paper"]
                    if "deskew" in msg:
                        settings["deskew"] = bool(msg.get("deskew"))
                    await push({"type": "opened", "settings": settings})

                elif mtype == "scan":
                    stop_event.clear()
                    log_line("[scan] 开始扫描: kind=%s dpi=%s color=%s duplex=%s feeder=%s paper=%s index=%s"
                             % (settings.get("kind"), settings.get("dpi"), settings.get("color"),
                                settings.get("duplex"), settings.get("feeder"), settings.get("paper"),
                                settings.get("deviceIndex")))
                    try:
                        if settings.get("kind") == "camera":
                            pages = await asyncio.to_thread(run_capture, settings, send_json_sync)
                            await push({"type": "done", "pages": pages, "kind": "camera"})
                        elif settings.get("kind") == "twain":
                            pages = await asyncio.to_thread(run_twain_batch, settings, send_json_sync, stop_event)
                            log_line("[twain] 本批结束，共 %d 页" % pages)
                            await push({"type": "done", "pages": pages, "kind": "twain"})
                        else:
                            pages, duplex, feeder = await asyncio.to_thread(
                                run_batch, settings, send_json_sync, stop_event
                            )
                            await push({"type": "done", "pages": pages,
                                        "duplex": duplex, "feeder": feeder})
                    except Exception as inner:
                        if type(inner).__name__ == "StopRequested":
                            await push({"type": "stopped", "pages": 0})
                        elif isinstance(inner, twain_source.TwainError):
                            log_line("[twain] 扫描失败: %s" % inner)
                            await push({"type": "error", "code": "twain", "message": str(inner)})
                        else:
                            log_line("[twain] 扫描异常: %r" % inner)
                            await push({"type": "error", "code": "twain",
                                        "message": "扫描失败：%s" % inner})

                elif mtype == "stop":
                    stop_event.set()
                    await push({"type": "stop-ack"})

                elif mtype == "close":
                    await push({"type": "closed"})

                else:
                    await push({"type": "error", "code": "unknown", "message": "未知消息类型：" + str(mtype)})

            except Exception as e:
                if isinstance(e, pythoncom.com_error) or (pywintypes and isinstance(e, pywintypes.com_error)):
                    m, hr = wia_error_message(e)
                    await push({"type": "error", "code": "0x%08X" % hr, "message": m})
                else:
                    traceback.print_exc()
                    await push({"type": "error", "code": "internal", "message": str(e) or e.__class__.__name__})
    except websockets.ConnectionClosed:
        pass
    finally:
        print("[disc] %s" % (peer,))


async def main():
    # 允许回环以外的本机地址来源由 origin_allowed 控制；此处仅绑定回环地址
    try:
        server = await websockets.serve(handler, WS_HOST, WS_PORT, max_size=64 * 1024 * 1024, ping_interval=20)
    except OSError as e:
        if getattr(e, "winerror", None) == 10048 or "10048" in str(e):
            print("启动失败：端口 %d 已被占用。" % WS_PORT)
            print("请先关闭占用该端口的程序，常见情况：")
            print("  · HBuilderX 正在运行 uni-app 的 H5 预览（manifest.json 里 devServer.port 若为 9090 会冲突）")
            print("  · 已经开着一个桥接服务窗口")
            print("也可以换端口启动：python scanner_bridge.py 9091（前端地址需同步修改）")
            return
        raise
    async with server:
        log_line("扫描桥接服务已启动: ws://%s:%d/scan" % (WS_HOST, WS_PORT))
        print("适用设备: WIA 扫描仪（ADF/平板）与 UVC 高拍仪/摄像头")
        print("按 Ctrl+C 退出")
        await asyncio.Future()


if __name__ == "__main__":
    try:
        asyncio.run(main())
    except KeyboardInterrupt:
        print("\n已退出")
