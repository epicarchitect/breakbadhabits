#!/usr/bin/env python3
"""Audit a uiautomator XML dump for touch-target size and missing labels (android-emulator-qa).

Usage:
    ui_tree_audit.py <ui.xml> [--density 420] [--package PKG] [--min-dp 48]
"""
import argparse
import re
import sys
import xml.etree.ElementTree as ET

BOUNDS_RE = re.compile(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]")


def parse_args():
    parser = argparse.ArgumentParser()
    parser.add_argument("xml")
    parser.add_argument("--density", type=float, default=420.0)
    parser.add_argument("--package", default="")
    parser.add_argument("--min-dp", type=float, default=48.0)
    return parser.parse_args()


def bounds_of(node):
    match = BOUNDS_RE.match(node.attrib.get("bounds", ""))
    if not match:
        return None
    x1, y1, x2, y2 = (int(value) for value in match.groups())
    return x1, y1, x2, y2


def collect_nodes(root):
    items = []
    parents = {}

    def walk(element, parent):
        for child in list(element):
            if child.tag != "node":
                continue
            parents[id(child)] = parent
            items.append(child)
            walk(child, child)

    walk(root, None)
    return items, parents


def own_label(node):
    attrs = node.attrib
    for key in ("text", "content-desc", "hint"):
        value = (attrs.get(key) or "").strip()
        if value:
            return value
    return ""


def subtree_label(node, parents, children_map):
    label = own_label(node)
    if label:
        return label
    for child in children_map.get(id(node), []):
        label = subtree_label(child, parents, children_map)
        if label:
            return label
    return ""


def main():
    args = parse_args()
    try:
        tree = ET.parse(args.xml)
    except ET.ParseError as error:
        print("ERROR: cannot parse XML: %s" % error)
        return 2

    root = tree.getroot()
    nodes, parents = collect_nodes(root)
    children_map = {}
    for node in nodes:
        parent = parents.get(id(node))
        if parent is not None:
            children_map.setdefault(id(parent), []).append(node)

    screen = None
    for node in nodes:
        box = bounds_of(node)
        if box and (screen is None or (box[2] > screen[2] or box[3] > screen[3])):
            screen = box
    if screen is None:
        print("ERROR: no node bounds found in %s" % args.xml)
        return 2
    screen_w, screen_h = screen[2], screen[3]
    density = args.density if args.density > 0 else 420.0
    px_per_dp = density / 160.0

    def to_dp(px):
        return px / px_per_dp

    clickable = []
    total_nodes = 0
    for node in nodes:
        attrs = node.attrib
        pkg = attrs.get("package", "")
        if args.package and pkg and pkg != args.package:
            continue
        total_nodes += 1
        is_clickable = attrs.get("clickable") == "true" or attrs.get("long-clickable") == "true"
        if is_clickable:
            clickable.append(node)

    findings = []
    for node in clickable:
        attrs = node.attrib
        box = bounds_of(node)
        if not box:
            continue
        x1, y1, x2, y2 = box
        width_px, height_px = x2 - x1, y2 - y1
        width_dp, height_dp = to_dp(width_px), to_dp(height_px)
        label = subtree_label(node, parents, children_map)
        short_label = (label[:60] + "...") if len(label) > 60 else label
        cls = attrs.get("class", "").split(".")[-1] or "?"
        base = "class=%s bounds=[%d,%d][%d,%d] size=%.1fx%.1fdp(%dx%dpx) label=%r" % (
            cls, x1, y1, x2, y2, width_dp, height_dp, width_px, height_px, short_label
        )
        if width_dp < args.min_dp - 0.5 or height_dp < args.min_dp - 0.5:
            findings.append(("SMALL_TARGET", base + " clickable=%s enabled=%s" % (
                attrs.get("clickable"), attrs.get("enabled"))))
        if not label:
            findings.append(("NO_LABEL", base + " clickable=%s enabled=%s" % (
                attrs.get("clickable"), attrs.get("enabled"))))
        if x2 <= 0 or y2 <= 0 or x1 >= screen_w or y1 >= screen_h:
            findings.append(("OFFSCREEN", base))

    print("UI tree audit: %s" % args.xml)
    print("screen=%dx%dpx (%.0fx%.0fdp) density=%.0f min_target=%.0fdp" % (
        screen_w, screen_h, to_dp(screen_w), to_dp(screen_h), density, args.min_dp))
    print("nodes=%d clickable=%d findings=%d" % (total_nodes, len(clickable), len(findings)))
    print("")
    if findings:
        print("FINDINGS")
        for kind, detail in findings:
            print("[%s] %s" % (kind, detail))
    else:
        print("No touch-target or label findings.")
    print("")
    print("Notes: NO_LABEL on icon-only controls is a project-level accessibility finding")
    print("(NoContentDescription forbids contentDescription; visible text is required).")
    print("SMALL_TARGET bounds may be clipped by the viewport; confirm on screenshot.")
    return 0


if __name__ == "__main__":
    sys.exit(main())
