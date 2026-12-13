#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Mineways 资源瘦身脚本（无损优先，可一键还原）

做什么：
  1. Mine-imator 字体子集化：Data/Fonts/NotoSansSC-Regular.otf
     → 只保留 ASCII + 拉丁补充 + 常用标点 + CJK 标点 + 全角 + GB2312 6763 汉字
  2. Splash 启动图：Data/Splashes/*.png 调色板量化（256 色 + 抖动），尺寸不变
  3. 其余 PNG：无损重编码（PIL optimize，不改像素）
  4. Data/Minecraft/1.20.2.zip：解压后用 deflate 9 重新打包（文件名/顺序不变）

用法：
  python tools/optimize_assets.py            # 执行（已优化的自动跳过）
  python tools/optimize_assets.py --restore  # 从 tools/asset-backup/ 还原

备份：tools/asset-backup/<相对路径>，还原时按同一路径覆盖回去。
"""
import os
import shutil
import sys
import zipfile

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "app", "src", "main", "assets")
BACKUP = os.path.join(ROOT, "tools", "asset-backup")

FONT = os.path.join(ASSETS, "Data", "Fonts", "NotoSansSC-Regular.otf")
SPLASH_DIR = os.path.join(ASSETS, "Data", "Splashes")
MC_ZIP = os.path.join(ASSETS, "Data", "Minecraft", "1.20.2.zip")


def rel(p):
    return os.path.relpath(p, ROOT)


def backup(path):
    """首次改动前备份到 tools/asset-backup/，已存在就不覆盖（保住原始版本）。"""
    dst = os.path.join(BACKUP, os.path.relpath(path, ROOT))
    if os.path.exists(dst):
        return
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    shutil.copy2(path, dst)
    print("  备份 ->", rel(dst))


def restore():
    if not os.path.isdir(BACKUP):
        print("没有备份目录，无需还原")
        return
    n = 0
    for dirpath, _dirs, files in os.walk(BACKUP):
        for f in files:
            src = os.path.join(dirpath, f)
            dst = os.path.join(ROOT, os.path.relpath(src, BACKUP))
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copy2(src, dst)
            n += 1
    print("已还原 %d 个文件" % n)


# ---------------------------------------------------------------- 字体子集
def gb2312_chars():
    """GB2312 全部字符（一级+二级汉字共 6763 个，外加全角符号区）。"""
    out = set()
    for hi in range(0xA1, 0xFA):
        for lo in range(0xA1, 0xFF):
            try:
                ch = bytes([hi, lo]).decode("gb2312")
            except Exception:
                continue
            out.add(ch)
    return out


def subset_font():
    if not os.path.isfile(FONT):
        print("跳过字体：找不到", rel(FONT))
        return 0
    # 用 pyftsubset 命令行而不是 import fontTools：本机跑脚本的解释器
    # （WorkBuddy 自带的 python）不一定装了 fontTools，而 pyftsubset 一定在 PATH 里。
    import subprocess
    exe = shutil.which("pyftsubset")
    if not exe:
        print("  跳过字体：PATH 里没有 pyftsubset（pip install fonttools）")
        return 0

    before = os.path.getsize(FONT)
    chars = set()
    # ASCII 可见字符
    for c in range(0x20, 0x7F):
        chars.add(chr(c))
    # 拉丁补充 + 常用标点 + CJK 标点 + 全角
    for a, b in ((0xA0, 0x100), (0x2000, 0x2070), (0x3000, 0x3040), (0xFF00, 0xFFF0)):
        for c in range(a, b):
            chars.add(chr(c))
    chars |= gb2312_chars()
    text = "".join(sorted(chars))

    tmp = FONT + ".subset.otf"
    txt = FONT + ".chars.txt"
    with open(txt, "w", encoding="utf-8") as f:
        f.write(text)
    cmd = [exe, FONT, "--text-file=" + txt, "--output-file=" + tmp,
           "--layout-features=*", "--name-IDs=*", "--name-languages=*",
           "--notdef-outline", "--recalc-bounds", "--drop-tables+=DSIG",
           "--glyph-names", "--symbol-cmap", "--legacy-cmap", "--no-hinting"]
    r = subprocess.run(cmd, capture_output=True, text=True)
    try:
        os.remove(txt)
    except OSError:
        pass
    if r.returncode != 0 or not os.path.isfile(tmp):
        print("  字体子集失败：", (r.stderr or "").strip()[:300])
        if os.path.isfile(tmp):
            os.remove(tmp)
        return 0

    after = os.path.getsize(tmp)
    if after >= before:
        os.remove(tmp)
        print("  字体子集没有收益（%.1fMB），保持原样" % (before / 1048576))
        return 0
    backup(FONT)
    os.replace(tmp, FONT)
    print("  字体 %.2fMB -> %.2fMB（%d 字）" % (before / 1048576, after / 1048576, len(chars)))
    return before - after


# ---------------------------------------------------------------- 图片
def quantize_splash():
    from PIL import Image

    if not os.path.isdir(SPLASH_DIR):
        return 0
    saved = 0
    for name in sorted(os.listdir(SPLASH_DIR)):
        if not name.lower().endswith(".png"):
            continue
        p = os.path.join(SPLASH_DIR, name)
        before = os.path.getsize(p)
        if before < 120 * 1024:          # 小图不值得动，量化收益抵不过质量风险
            continue
        try:
            im = Image.open(p)
            im.load()
            if im.mode not in ("RGB", "RGBA"):
                im = im.convert("RGBA" if "A" in im.getbands() else "RGB")
            q = im.quantize(colors=256, method=Image.MEDIANCUT, dither=Image.FLOYDSTEINBERG)
            q.save(p + ".tmp", "PNG", optimize=True)
            after = os.path.getsize(p + ".tmp")
            if after < before * 0.92:     # 收益 <8% 就不换，避免无谓画质损失
                backup(p)
                os.replace(p + ".tmp", p)
                saved += before - after
            else:
                os.remove(p + ".tmp")
        except Exception as e:
            if os.path.exists(p + ".tmp"):
                os.remove(p + ".tmp")
            print("  跳过", name, e)
    print("  Splash 量化共省 %.2fMB" % (saved / 1048576))
    return saved


def optimize_pngs():
    from PIL import Image

    saved = 0
    skip_dirs = {"Splashes", "opencut", "minigame", "rhinelab"}
    for dirpath, dirs, files in os.walk(ASSETS):
        dirs[:] = [d for d in dirs if d not in skip_dirs]
        for f in files:
            if not f.lower().endswith(".png"):
                continue
            p = os.path.join(dirpath, f)
            before = os.path.getsize(p)
            if before < 30 * 1024:
                continue
            try:
                im = Image.open(p)
                im.load()
                im.save(p + ".tmp", "PNG", optimize=True)
                after = os.path.getsize(p + ".tmp")
                if after < before:
                    backup(p)
                    os.replace(p + ".tmp", p)
                    saved += before - after
                else:
                    os.remove(p + ".tmp")
            except Exception:
                if os.path.exists(p + ".tmp"):
                    os.remove(p + ".tmp")
    print("  PNG 无损重编码共省 %.2fMB" % (saved / 1048576))
    return saved


# ---------------------------------------------------------------- zip
def repack_minecraft():
    if not os.path.isfile(MC_ZIP):
        return 0
    before = os.path.getsize(MC_ZIP)
    tmp = MC_ZIP + ".tmp"
    try:
        with zipfile.ZipFile(MC_ZIP) as src, \
                zipfile.ZipFile(tmp, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as dst:
            for info in src.infolist():
                data = src.read(info.filename)
                # 保留原目录结构与时间戳，避免引擎按 zip 内路径/时间判断缓存
                zi = zipfile.ZipInfo(info.filename, date_time=info.date_time)
                zi.external_attr = info.external_attr
                dst.writestr(zi, data)
        after = os.path.getsize(tmp)
        if after < before:
            backup(MC_ZIP)
            os.replace(tmp, MC_ZIP)
            print("  Minecraft 资源包 %.2fMB -> %.2fMB" % (before / 1048576, after / 1048576))
            return before - after
        os.remove(tmp)
    except Exception as e:
        if os.path.exists(tmp):
            os.remove(tmp)
        print("  跳过 Minecraft 包：", e)
    return 0


def main():
    if "--restore" in sys.argv:
        restore()
        return
    if not os.path.isdir(ASSETS):
        print("找不到 assets 目录：", ASSETS)
        return
    print("== 字体子集 ==")
    a = subset_font()
    print("== Splash 量化 ==")
    b = quantize_splash()
    print("== PNG 无损 ==")
    c = optimize_pngs()
    print("== Minecraft 资源包 ==")
    d = repack_minecraft()
    print("\n合计省 %.2fMB" % ((a + b + c + d) / 1048576))


if __name__ == "__main__":
    main()
