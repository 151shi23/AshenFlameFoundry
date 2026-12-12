from __future__ import annotations

import re
import shutil
import sys
import zipfile
from pathlib import Path

MAGIC_MARKER = "META-INF/magicloader-dex.txt"
GAME_MARKER = "META-INF/game-dex.txt"


def _dex_number(name: str) -> int:
    match = re.fullmatch(r"classes(\d*)\.dex", name)
    return int(match.group(1) or "1") if match else 0


def main() -> int:
    if len(sys.argv) not in (3, 4):
        print(
            "usage: merge_magicloader_dex.py <input.apk> <magicloader.dex> [game-dex-dir]",
            file=sys.stderr,
        )
        return 2
    apk = Path(sys.argv[1]).resolve()
    dex = Path(sys.argv[2]).resolve()
    game_dex_dir = Path(sys.argv[3]).resolve() if len(sys.argv) == 4 else None
    if not apk.is_file() or not dex.is_file():
        print("input APK or dex not found", file=sys.stderr)
        return 2

    # 游戏自己的 dex：宿主只拷了一份「改造过的」Java 层进 classes12.dex，
    # 游戏 APK 里剩下的 9680 个类（Play Games / Billing / Firebase / Xbox
    # toolkit / R 类……）在运行时并不在宿主 ClassLoader 里。native 的
    # FindClass("com/google/android/gms/games/PlayGames") 拿到 null，
    # JniHelper 直接 destroy，PlayFab 网络层随之死掉 —— 表现就是
    # 「已登录但点开始游戏一直卡在查找服务器」。
    # 把游戏 dex 原样作为 classesN.dex 塞进宿主 APK，ClassLoader 自然可见；
    # 与 classes12.dex 重名的类由先出现的宿主版本生效，补丁不会被覆盖。
    game_dex: list[tuple[str, Path]] = []
    if game_dex_dir and game_dex_dir.is_dir():
        for candidate in sorted(game_dex_dir.glob("g_classes*.dex")):
            with open(candidate, "rb") as fh:
                if fh.read(4) != b"dex\n":
                    print(f"skip invalid dex: {candidate}", file=sys.stderr)
                    continue
            game_dex.append((candidate.name, candidate))

    temp = apk.with_name(apk.stem + ".magicloader.tmp.apk")
    with zipfile.ZipFile(apk, "r") as source:
        names = source.namelist()
        used = set(names)

        previous_name = None
        if MAGIC_MARKER in used:
            lines = source.read(MAGIC_MARKER).decode("utf-8").splitlines()
            if lines:
                previous_name = lines[0].strip()

        already_game: dict[str, str] = {}
        if GAME_MARKER in used:
            for line in source.read(GAME_MARKER).decode("utf-8").splitlines():
                if "=" in line:
                    original, name = line.strip().split("=", 1)
                    already_game[original] = name

        numbers = [_dex_number(name) for name in names if _dex_number(name)]
        allocated: list[str] = []

        def next_name() -> str:
            nonlocal used
            number = max(numbers, default=1) + 1
            while f"classes{number}.dex" in used:
                number += 1
            name = f"classes{number}.dex"
            numbers.append(number)
            used.add(name)
            allocated.append(name)
            return name

        if previous_name and previous_name in used:
            dex_name = previous_name
        else:
            dex_name = next_name()

        game_names: list[str] = []
        for original, path in game_dex:
            old_name = already_game.get(original)
            if old_name and old_name in used:
                # 已经合过：沿用原来的 dex 名，不再重复塞一份
                game_names.append(old_name)
            else:
                game_names.append(next_name())

        with zipfile.ZipFile(temp, "w", compression=zipfile.ZIP_DEFLATED, compresslevel=6) as target:
            skip = set(allocated) | {MAGIC_MARKER, GAME_MARKER}
            for info in source.infolist():
                if info.filename in skip:
                    continue
                target.writestr(info, source.read(info.filename))

            target.writestr(dex_name, dex.read_bytes(), compress_type=zipfile.ZIP_DEFLATED)
            target.writestr(
                MAGIC_MARKER,
                (dex_name + "\n" + str(dex.stat().st_size) + "\n").encode("utf-8"),
                compress_type=zipfile.ZIP_DEFLATED,
            )

            for (original, path), name in zip(game_dex, game_names):
                # 已合入过的条目 source 里已经保留，不必再写一遍
                if original in already_game and name in names:
                    continue
                target.writestr(name, path.read_bytes(), compress_type=zipfile.ZIP_DEFLATED)
                print(f"merged {path.name} -> {name}")

            if game_dex:
                lines = [f"{original}={name}" for (original, _), name in zip(game_dex, game_names)]
                target.writestr(
                    GAME_MARKER,
                    ("\n".join(lines) + "\n").encode("utf-8"),
                    compress_type=zipfile.ZIP_DEFLATED,
                )

    shutil.move(str(temp), str(apk))
    print(f"merged {dex_name} into {apk}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
