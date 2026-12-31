# -*- coding: utf-8 -*-
"""连接本机扫描桥接服务，接收扫描图片并保存到当前目录。"""
import base64
import json
from pathlib import Path

from websockets.sync.client import connect

BRIDGE_URL = "ws://127.0.0.1:9090/scan"


def main():
    with connect(BRIDGE_URL, max_size=64 * 1024 * 1024) as ws:
        ws.send(json.dumps({"type": "list"}))
        reply = json.loads(ws.recv())
        devices = reply.get("list", [])
        if reply.get("type") != "devices" or not devices:
            print("没有找到扫描仪，请检查桥接服务和设备。")
            return

        for number, device in enumerate(devices, start=1):
            print(f"{number}. [{device['kind']}] {device['name']}")
        choice = int(input("输入设备编号：")) - 1
        if not 0 <= choice < len(devices):
            print("设备编号无效。")
            return

        device = devices[choice]
        settings = {"type": "open", "kind": device["kind"], "dpi": 200,
                    "color": "gray", "duplex": False, "feeder": "adf"}
        if device["kind"] == "camera":
            settings["cameraIndex"] = device["index"]
        else:
            settings["deviceIndex"] = device["index"]
        if device["kind"] == "twain":
            settings["sourceName"] = device["name"]

        ws.send(json.dumps(settings))
        reply = json.loads(ws.recv())
        if reply.get("type") != "opened":
            print("设备打开失败：", reply.get("message", reply))
            return

        ws.send(json.dumps({"type": "scan"}))
        while True:
            reply = json.loads(ws.recv())
            if reply["type"] == "image":
                path = Path(f"scan_page_{reply['page']:03}.jpg")
                path.write_bytes(base64.b64decode(reply["data"]))
                print("已保存：", path.resolve())
            elif reply["type"] in ("done", "stopped", "error"):
                print("扫描结束：", reply)
                break


if __name__ == "__main__":
    main()
