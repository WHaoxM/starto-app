#!/usr/bin/env python3
"""
Extracts 1:1 lossless public assets from prototype/xingtu_trace_prototype.html into:
  - assets/icons/*.svg          (Cross-platform SVG icon source of truth)
  - assets/media/*.jpg          (Cross-platform decoded raster media source of truth)
  - assets/tokens/design-tokens.json
And syncs them to:
  - androidApp/designsystem/src/main/res/drawable/ic_starto_*.xml
  - androidApp/designsystem/src/main/res/drawable/img_starto_*.jpg
"""
import base64
import json
import os
import re
import shutil
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PROTO = ROOT / "prototype" / "xingtu_trace_prototype.html"
ASSETS_ICONS = ROOT / "assets" / "icons"
ASSETS_MEDIA = ROOT / "assets" / "media"
ASSETS_TOKENS = ROOT / "assets" / "tokens"
ANDROID_DRAWABLE = ROOT / "androidApp" / "designsystem" / "src" / "main" / "res" / "drawable"


def to_snake(name: str) -> str:
    return re.sub(r"([a-z0-9])([A-Z])", r"\1_\2", name).lower()


def rect_to_path(x: float, y: float, w: float, h: float, rx: float = 0.0) -> str:
    rx = min(rx, w / 2.0, h / 2.0)
    if rx <= 0.0:
        return f"M{x},{y}h{w}v{h}h{-w}z"
    return (
        f"M{x + rx},{y}"
        f"h{w - 2 * rx}"
        f"a{rx},{rx} 0 0 1 {rx},{rx}"
        f"v{h - 2 * rx}"
        f"a{rx},{rx} 0 0 1 {-rx},{rx}"
        f"h{-(w - 2 * rx)}"
        f"a{rx},{rx} 0 0 1 {-rx},{-rx}"
        f"v{-(h - 2 * rx)}"
        f"a{rx},{rx} 0 0 1 {rx},{-rx}z"
    )


def circle_to_path(cx: float, cy: float, r: float) -> str:
    return (
        f"M{cx - r},{cy}"
        f"a{r},{r} 0 1,0 {2 * r},0"
        f"a{r},{r} 0 1,0 {-2 * r},0z"
    )


def line_to_path(x1: float, y1: float, x2: float, y2: float) -> str:
    return f"M{x1},{y1}L{x2},{y2}"


def points_to_path(points: str, close: bool) -> str:
    nums = [p for p in re.split(r"[\s,]+", points.strip()) if p]
    pairs = [(nums[i], nums[i + 1]) for i in range(0, len(nums) - 1, 2)]
    if not pairs:
        return ""
    d = f"M{pairs[0][0]},{pairs[0][1]}" + "".join(f"L{x},{y}" for x, y in pairs[1:])
    return d + ("Z" if close else "")


def svg_to_vector_drawable(svg_content: str) -> str:
    root = ET.fromstring(svg_content)
    lines = [
        '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
        '    android:width="24dp"',
        '    android:height="24dp"',
        '    android:viewportWidth="24"',
        '    android:viewportHeight="24">',
    ]
    for el in root:
        tag = el.tag.split("}")[-1]
        d = None
        if tag == "path":
            d = el.attrib.get("d", "")
        elif tag == "rect":
            d = rect_to_path(
                float(el.attrib.get("x", 0)),
                float(el.attrib.get("y", 0)),
                float(el.attrib.get("width", 0)),
                float(el.attrib.get("height", 0)),
                float(el.attrib.get("rx", 0)),
            )
        elif tag == "circle":
            d = circle_to_path(
                float(el.attrib.get("cx", 0)),
                float(el.attrib.get("cy", 0)),
                float(el.attrib.get("r", 0)),
            )
        elif tag == "line":
            d = line_to_path(
                float(el.attrib.get("x1", 0)),
                float(el.attrib.get("y1", 0)),
                float(el.attrib.get("x2", 0)),
                float(el.attrib.get("y2", 0)),
            )
        elif tag in ("polygon", "polyline"):
            d = points_to_path(el.attrib.get("points", ""), close=(tag == "polygon"))

        if not d:
            continue

        fill_attr = el.attrib.get("fill", "none")
        fill_opacity = el.attrib.get("fill-opacity", "1")
        stroke_attr = el.attrib.get("stroke", "currentColor")
        stroke_width = el.attrib.get("stroke-width", "1.6")
        stroke_opacity = el.attrib.get("stroke-opacity", "1")
        line_cap = el.attrib.get("stroke-linecap", "round")
        line_join = el.attrib.get("stroke-linejoin", "round")

        attrs = [f'        android:pathData="{d}"']
        if fill_attr and fill_attr != "none":
            attrs.append('        android:fillColor="#FF161A2B"')
            if fill_opacity != "1":
                attrs.append(f'        android:fillAlpha="{fill_opacity}"')
        if stroke_attr and stroke_attr != "none":
            attrs.append('        android:strokeColor="#FF161A2B"')
            attrs.append(f'        android:strokeWidth="{stroke_width}"')
            attrs.append(f'        android:strokeLineCap="{line_cap}"')
            attrs.append(f'        android:strokeLineJoin="{line_join}"')
            if stroke_opacity != "1":
                attrs.append(f'        android:strokeAlpha="{stroke_opacity}"')

        lines.append("    <path")
        lines.extend(attrs[:-1])
        lines.append(attrs[-1] + " />")

    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def main():
    html = PROTO.read_text(encoding="utf-8")
    ASSETS_ICONS.mkdir(parents=True, exist_ok=True)
    ASSETS_MEDIA.mkdir(parents=True, exist_ok=True)
    ASSETS_TOKENS.mkdir(parents=True, exist_ok=True)
    ANDROID_DRAWABLE.mkdir(parents=True, exist_ok=True)

    # 1. Extract all SVG icons from const IC = { ... };
    m = re.search(r"const\s+IC\s*=\s*\{(.*?)\n\};", html, re.S)
    if not m:
        raise RuntimeError("Could not find const IC = {...} in prototype")
    icon_pairs = re.findall(r"(\w+)\s*:\s*'([^']+)'", m.group(1))
    print(f"Extracted {len(icon_pairs)} SVG icons from prototype")

    for name, inner in icon_pairs:
        snake = to_snake(name)
        svg_str = (
            '<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 24 24" '
            'fill="none" stroke="currentColor" stroke-width="1.6" '
            f'stroke-linecap="round" stroke-linejoin="round">{inner}</svg>\n'
        )
        (ASSETS_ICONS / f"{snake}.svg").write_text(svg_str, encoding="utf-8")
        vd_xml = svg_to_vector_drawable(svg_str)
        (ANDROID_DRAWABLE / f"ic_starto_{snake}.xml").write_text(vd_xml, encoding="utf-8")

    # 2. Extract distinct raster media images from prototype
    b64_matches = list(re.finditer(r"data:image/(jpeg|png|webp);base64,([A-Za-z0-9+/=]+)", html))
    media_names = {
        0: "task_cover",
        1: "mentor_banner",
        4: "agent_avatar",
        5: "cover_blog",
        6: "cover_course",
    }
    for idx, media_key in media_names.items():
        if idx < len(b64_matches):
            ext = "jpg" if b64_matches[idx].group(1) == "jpeg" else b64_matches[idx].group(1)
            raw = base64.b64decode(b64_matches[idx].group(2))
            src_file = ASSETS_MEDIA / f"{media_key}.{ext}"
            src_file.write_bytes(raw)
            dst_file = ANDROID_DRAWABLE / f"img_starto_{media_key}.{ext}"
            shutil.copyfile(src_file, dst_file)
            print(f"Extracted media: {src_file.name} ({len(raw)} bytes) -> {dst_file.name}")

    # 3. Write shared design tokens JSON (Android & iOS single source of truth)
    tokens = {
        "light": {
            "paper": "#F6F2EA",
            "paperSecondary": "#EFE9DD",
            "ink": "#161A2B",
            "inkSecondary": "#474D61",
            "inkMuted": "#878A98",
            "cobalt": "#2E49A6",
            "amber": "#C97D16",
            "sage": "#169873",
            "danger": "#B5453A",
        },
        "dark": {
            "paper": "#10121C",
            "paperSecondary": "#191C29",
            "ink": "#F1EEE6",
            "inkSecondary": "#B8BAC9",
            "inkMuted": "#7D8194",
            "cobalt": "#93AAFA",
            "amber": "#EBB257",
            "sage": "#6FD3B2",
            "danger": "#E58A80",
        },
        "radius": {"card": 28, "innerCard": 18, "pill": 999},
    }
    (ASSETS_TOKENS / "design-tokens.json").write_text(
        json.dumps(tokens, indent=2, ensure_ascii=False) + "\n", encoding="utf-8"
    )
    print("Synced design-tokens.json and all Android drawables successfully.")


if __name__ == "__main__":
    main()
