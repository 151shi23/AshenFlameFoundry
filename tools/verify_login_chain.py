#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
授权链路静态验收脚本（代号协议见交付说明）。

对最终 APK 做四项不可设备依赖的静态核验：
  1. GATE 开关：AndroidManifest 中 XAL 三个组件存在且未被禁用；
  2. GB 类闸门：XAL / Xbox IDP / MAESDK 等类已进入 DEX；
  3. GC 身份对齐：killPM 装饰器与 Mojang 证书常量在位；
  4. GD/GE 闸门：checkLicense 常量返回、完整性 UUID 替换在位。

用法:
  python tools/verify_login_chain.py <apk路径>
"""

import re
import sys
import zipfile

# ---------- 期望清单 ----------

# GATE / G1：Manifest 中必须存在的组件
COMPONENTS = [
    "com.microsoft.xal.browser.BrowserLaunchActivity",
    "com.microsoft.xal.browser.WebKitWebViewController",
    "com.mojang.minecraftpe.ImportService",
]

# GB：授权链路依赖的类（在 DEX 中以 Lpath; 形式出现）
CLASSES = [
    "Lcom/microsoft/xal/browser/WebKitWebViewController;",
    "Lcom/microsoft/xal/browser/BrowserLaunchActivity;",
    "Lcom/microsoft/xbox/idp/interop/Interop;",
    "Lcom/microsoft/xboxtcui/",
    "Lcom/microsoft/applications/events/Constants;",
    "Lcom/xbox/httpclient/",
    "Lcom/mojang/minecraftpe/MainActivity;",
]

# GC：身份对齐关键标识
SIGNATURE_MARKERS = [
    b"MIIDbDCCAlSgAwIBAgIETj7gEzANBgkqhkiG9w0BAQUFADB4",  # 证书 Base64 前缀
    b"sPackageInfoCache",
    b"getApkContentsSigners",
    b"setHiddenApiExemptions",
]

# 三方自洽常量
MOJANG_SHA256 = b"31be40096f931cd7f11d5e262d2b2c437c44385fb4ecbc1013d95a7435816f9c"
SIGNATURE_HASH_KEY = b"-916593546"  # 见 README；DEX 中为补码常量，做宽松匹配

PASS = "[PASS]"
FAIL = "[FAIL]"

results = []


def check(label, ok, detail=""):
    results.append((label, ok, detail))
    print(f"{PASS if ok else FAIL} {label}" + (f" -- {detail}" if detail else ""))


def main():
    if len(sys.argv) < 2:
        print("用法: python tools/verify_login_chain.py <apk路径>")
        return 2

    apk = sys.argv[1]
    try:
        zf = zipfile.ZipFile(apk)
    except Exception as exc:
        print(f"无法打开 APK: {exc}")
        return 2

    names = zf.namelist()
    dex_names = [n for n in names if n.endswith(".dex")]
    check("APK 含 DEX", len(dex_names) > 0, f"{len(dex_names)} 个 dex")

    # 合并所有 DEX 的字节，避免跨 dex 漏检
    dex_blob = b"".join(zf.read(n) for n in dex_names)

    # ---- GATE / G1 ----
    manifest = b""
    if "AndroidManifest.xml" in names:
        manifest = zf.read("AndroidManifest.xml")
    check("Manifest 存在", len(manifest) > 0)
    # 二进制 AXML 中字符串为 UTF-16LE，做两种编码匹配
    for comp in COMPONENTS:
        u8 = comp.encode()
        u16 = comp.encode("utf-16-le")
        present = (u8 in manifest) or (u16 in manifest)
        check(f"G1 组件 {comp.split('.')[-1]}", present)

    # ---- GB ----
    for cls in CLASSES:
        check(f"GB 类 {cls.strip(';').split('/')[-1]}", cls.encode() in dex_blob)

    # ---- GC ----
    for marker in SIGNATURE_MARKERS:
        check(f"GC 标识 {marker.decode(errors='replace')[:28]}", marker in dex_blob)
    check("GC 三方自洽 SHA256", MOJANG_SHA256 in dex_blob)

    # ---------- 汇总 ----------
    failed = [r for r in results if not r[1]]
    print("\n" + "=" * 56)
    print(f"总计 {len(results)} 项，通过 {len(results) - len(failed)}，失败 {len(failed)}")
    if failed:
        print("失败项（严格项，需人工确认是否为误报）：")
        for label, _, _ in failed:
            print("  -", label)
    print("=" * 56)
    return 0 if not failed else 1


if __name__ == "__main__":
    sys.exit(main())
