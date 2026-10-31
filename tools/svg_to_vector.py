"""把设计导出的 SVG 转成 Android VectorDrawable。

规则：丢掉整幅背景路径（方案 B 里背景由系统圆盘 / 自适应图标背景层提供），
只保留图形本身。
"""
import re
import pathlib

from lxml import etree

NS = "{http://www.w3.org/2000/svg}"
NUM = re.compile(r"-?\d+(?:\.\d+)?(?:[eE][-+]?\d+)?")

SRC = pathlib.Path(r"D:\Users\xiaox\Downloads\组 8.svg")
RES = pathlib.Path(r"D:\Users\xiaox\Desktop\Dev\App\XiaoCalc\app\src\main\res")

# 设计稿画布边长；超出这个范围又没有变换的路径视为导出残留
ARTBOARD = 100.0
TOLERANCE = 0.5

HEADER = """<?xml version="1.0" encoding="utf-8"?>
<!-- 由设计稿 SVG 转换生成，请勿手改坐标 -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="{w}dp"
    android:height="{h}dp"
    android:viewportWidth="{vw}"
    android:viewportHeight="{vh}">
"""


def approx_bbox(d: str):
    nums = [float(n) for n in NUM.findall(d)]
    if len(nums) < 2:
        return None
    xs, ys = nums[0::2], nums[1::2]
    return min(xs), min(ys), max(xs), max(ys)


def load_paths():
    root = etree.parse(str(SRC)).getroot()
    out = []
    for p in root.iter(NS + "path"):
        d = p.get("d") or ""
        fill = p.get("fill") or "#FFFFFF"
        bb = approx_bbox(d)
        if bb is None:
            continue
        # 整幅背景：bbox 撑满画布。方案 B 里背景由系统圆盘提供，这里丢掉
        if bb[0] <= TOLERANCE and bb[1] <= TOLERANCE and bb[2] >= ARTBOARD - TOLERANCE and bb[3] >= ARTBOARD - TOLERANCE:
            print(f"  skip background (bbox={tuple(round(v,1) for v in bb)})")
            continue
        # 超出画布：设计稿里的导出残留，画上去会变成边角的一小片
        if bb[2] > ARTBOARD + TOLERANCE or bb[3] > ARTBOARD + TOLERANCE:
            print(f"  skip out-of-artboard (bbox={tuple(round(v,1) for v in bb)}, {len(d)} chars)")
            continue
        out.append((fill, d, bb))
    return out


def write(path: pathlib.Path, body: str) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(body, encoding="utf-8", newline="\n")
    print(f"  wrote {path.name:32s} {len(body):6d} bytes")


def drawable_wrapped(width, height, viewport, paths, force_white=False, group=None):
    body = HEADER.format(w=width, h=height, vw=viewport, vh=viewport)
    indent = "    "
    if group:
        scale, tx = group
        body += (
            f'    <group android:scaleX="{scale}" android:scaleY="{scale}"\n'
            f"        android:translateX=\"{tx}\" android:translateY=\"{tx}\">\n"
        )
        indent = "        "
    for fill, d, _ in paths:
        color = "#FFFFFF" if force_white else fill
        body += f'{indent}<path\n{indent}    android:fillColor="{color}"\n'
        body += f'{indent}    android:pathData="{d}" />\n'
    if group:
        body += "    </group>\n"
    body += "</vector>\n"
    return body


def main() -> None:
    paths = load_paths()
    print(f"kept {len(paths)} paths")
    for fill, d, bb in paths:
        print(f"  {fill}  len={len(d):5d}  bbox={tuple(round(v,1) for v in bb)}")

    # 108dp 自适应图标画布。图形按到中心的半径收敛到自适应图标的 66dp 安全圆内
    # （源图形最大半径约 50.2，50.2×0.66≈33.1，正好落在半径 33 的安全圆里）
    scale = 0.66
    offset = (108 - 100 * scale) / 2
    write(
        RES / "drawable" / "ic_launcher_foreground.xml",
        drawable_wrapped(108, 108, 108, paths, group=(scale, offset)),
    )
    # 单色层给系统主题图标用，只取 alpha
    write(
        RES / "drawable" / "ic_launcher_monochrome.xml",
        drawable_wrapped(108, 108, 108, paths, force_white=True, group=(scale, offset)),
    )
    # 应用内 logo：红色正圆 + 图形。图形缩到 0.92，免得尖角正好顶在圆边上
    inner = 0.92
    body = drawable_wrapped(100, 100, 100, [], )
    body = body.replace("</vector>", "")
    body += (
        '    <path\n        android:fillColor="#FF5454"\n'
        '        android:pathData="M50,0a50,50 0 1,0 0,100a50,50 0 1,0 0,-100Z" />\n'
        f'    <group android:scaleX="{inner}" android:scaleY="{inner}"\n'
        f"        android:translateX=\"{50 * (1 - inner):.2f}\" android:translateY=\"{50 * (1 - inner):.2f}\">\n"
    )
    for fill, d, _ in paths:
        body += f'        <path\n            android:fillColor="{fill}"\n            android:pathData="{d}" />\n'
    body += "    </group>\n</vector>\n"
    write(RES / "drawable" / "ic_xiaocalc_logo.xml", body)


if __name__ == "__main__":
    main()
