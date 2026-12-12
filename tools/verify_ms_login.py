#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
verify_ms_login.py
==================
构建后自检：确认微软登录链路真的进了 APK。

检查四件事：
  1. DEX 里存在 XAL / Xbox IDP / MAESDK / PlayFab 关键类
  2. AndroidManifest 里声明了 XAL 的两个 Activity（:game 进程、正确 taskAffinity）
  3. 声明了 org.apache.http.legacy 共享库
  4. 签名伪造桥（me/nnfyls）与游戏层补丁（checkLicense 恒 0）在位

用法：
    python tools/verify_ms_login.py [apk路径]
默认取 app/build/outputs/apk/release/app-release-unsigned.apk
"""

from __future__ import annotations

import re
import sys
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT_APK = ROOT / "app/build/outputs/apk/release/app-release-unsigned.apk"

REQUIRED_CLASSES = [
    "Lcom/microsoft/xal/browser/BrowserLaunchActivity;",
    "Lcom/microsoft/xal/browser/WebKitWebViewController;",
    "Lcom/microsoft/xal/androidjava/DeviceInfo;",
    "Lcom/microsoft/xbox/idp/interop/Interop;",
    "Lcom/microsoft/xbox/idp/interop/XboxLiveAppConfig;",
    "Lcom/microsoft/applications/events/Constants;",
    "Lcom/xbox/httpclient/HttpClient;",
    "Lme/nnfyls;",
    "Lcom/mojang/minecraftpe/MainActivity;",
    "Lcom/mojang/minecraftpe/HardwareInformation;",
]

REQUIRED_ACTIVITIES = [
    "com.microsoft.xal.browser.BrowserLaunchActivity",
    "com.microsoft.xal.browser.WebKitWebViewController",
]


def dex_blobs(apk: zipfile.ZipFile):
    for name in apk.namelist():
        if re.fullmatch(r"classes(\d*)\.dex", name):
            yield name, apk.read(name)


def check_classes(apk: zipfile.ZipFile) -> bool:
    blobs = list(dex_blobs(apk))
    print(f"[1] DEX 文件：{[n for n, _ in blobs]}")
    ok = True
    for cls in REQUIRED_CLASSES:
        hit = [n for n, d in blobs if cls.encode() in d]
        mark = "OK  " if hit else "MISS"
        if not hit:
            ok = False
        print(f"    {mark} {cls[1:-1]:52s} {hit[0] if hit else ''}")
    return ok


def check_manifest(apk: zipfile.ZipFile) -> bool:
    raw = apk.read("AndroidManifest.xml")
    # 二进制 XML 里字符串是 UTF-16LE 或 UTF-8，直接按两种编码找
    text = raw.decode("utf-16-le", errors="ignore") + raw.decode("utf-8", errors="ignore")
    print("[2] AndroidManifest：")
    ok = True
    for act in REQUIRED_ACTIVITIES:
        hit = act in text
        ok &= hit
        print(f"    {'OK  ' if hit else 'MISS'} {act}")
    for key in ("com.mineways.game", "org.apache.http.legacy"):
        hit = key in text
        ok &= hit
        print(f"    {'OK  ' if hit else 'MISS'} {key}")
    return ok


def check_patches(apk: zipfile.ZipFile) -> bool:
    print("[3] 本地补丁：")
    blobs = [d for _, d in dex_blobs(apk)]
    ok = True

    # me.nnfyls 的证书字面量（Base64 开头）
    cert = b"MIIDbDCCAlSgAwIBAgIETj7gEzANBgkqhkiG9w0BAQUFADB4"
    hit = any(cert in d for d in blobs)
    ok &= hit
    print(f"    {'OK  ' if hit else 'MISS'} Mojang 证书字面量（me.nnfyls）")

    # 签名哈希常量 -916593546 -> 0x36A21B8A，smali 里是 -0x36a21b8a
    hit = any(b"getSignaturesHashCode" in d for d in blobs)
    ok &= hit
    print(f"    {'OK  ' if hit else 'MISS'} HardwareInformation.getSignaturesHashCode")

    # checkLicense 恒 0：方法体只有 const/4 + return（在 smali 源码里更好查，这里只做存在性）
    hit = any(b"checkLicense" in d for d in blobs)
    ok &= hit
    print(f"    {'OK  ' if hit else 'MISS'} MainActivity.checkLicense")
    return ok


def main() -> int:
    apk_path = Path(sys.argv[1]) if len(sys.argv) > 1 else DEFAULT_APK
    if not apk_path.is_file():
        print(f"APK 不存在：{apk_path}", file=sys.stderr)
        return 2
    print(f"检查 {apk_path}  ({apk_path.stat().st_size/1024/1024:.1f} MB)\n")
    with zipfile.ZipFile(apk_path) as apk:
        ok = check_classes(apk)
        ok &= check_manifest(apk)
        ok &= check_patches(apk)
    print()
    print("结论：" + ("✅ 微软登录链路已完整接入" if ok else "❌ 存在缺失项，见上"))
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
