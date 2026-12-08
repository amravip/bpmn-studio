#!/usr/bin/env python3
"""Generates the BPMN Studio toolbar and element-type icons.

Every icon is drawn once on a 16 x 16 unit grid at 8x supersampling and downsampled with LANCZOS,
producing a 16 px PNG and a 32 px @2x PNG (same drawing, twice the resolution). Output goes to
plugins/com.bpmnstudio.ui/icons/etool16/ (toolbar) and icons/obj16/ (element types).

Run from anywhere: python releng/icons/generate_icons.py
"""
import math
import os

from PIL import Image, ImageDraw

SUPERSAMPLE = 8
ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
ICON_ROOT = os.path.join(ROOT, "plugins", "com.bpmnstudio.ui", "icons")

# Mid-tone palette: readable on both the light and the dark Eclipse theme.
INK = (84, 112, 146, 255)          # outline and glyph colour (mid steel: reads on light and dark)
NONE = None
TASK = (122, 172, 222, 255)        # blue activities
PROCESS = (206, 222, 238, 255)     # pale blue containers
START = (112, 184, 128, 255)       # green start events
END = (222, 110, 98, 255)          # red end events
GATE = (236, 180, 88, 255)         # amber gateways
INTER = (244, 214, 150, 255)       # light amber intermediate events
PAPER = (244, 247, 250, 255)       # data objects and boundary events
DATA = (168, 196, 224, 255)        # data stores
GREY = (150, 160, 172, 255)
GREEN = (52, 140, 78, 255)
WHITE = (255, 255, 255, 255)


class Canvas:
    """Coordinates are in a 16 x 16 unit grid; one unit is one pixel of the 16 px icon."""

    def __init__(self, size):
        self.size = size
        self.cs = size * SUPERSAMPLE
        self.u = self.cs / 16.0
        self.img = Image.new("RGBA", (self.cs, self.cs), (0, 0, 0, 0))
        self.d = ImageDraw.Draw(self.img)

    def _w(self, w):
        return max(1, round(w * self.u))

    def _box(self, x0, y0, x1, y1):
        return [x0 * self.u, y0 * self.u, x1 * self.u, y1 * self.u]

    def rect(self, x0, y0, x1, y1, fill=NONE, line=INK, w=1.0, r=0):
        if r:
            self.d.rounded_rectangle(self._box(x0, y0, x1, y1), radius=r * self.u, fill=fill,
                                     outline=line, width=self._w(w))
        else:
            self.d.rectangle(self._box(x0, y0, x1, y1), fill=fill, outline=line, width=self._w(w))

    def ellipse(self, x0, y0, x1, y1, fill=NONE, line=INK, w=1.0):
        self.d.ellipse(self._box(x0, y0, x1, y1), fill=fill, outline=line, width=self._w(w))

    def poly(self, pts, fill=NONE, line=INK, w=1.0):
        scaled = [(x * self.u, y * self.u) for x, y in pts]
        if fill is not None:
            self.d.polygon(scaled, fill=fill)
        if line is not None and w > 0:
            self.d.line(scaled + [scaled[0]], fill=line, width=self._w(w), joint="curve")

    def line(self, pts, line=INK, w=1.0):
        scaled = [(x * self.u, y * self.u) for x, y in pts]
        self.d.line(scaled, fill=line, width=self._w(w), joint="curve")

    def arc(self, x0, y0, x1, y1, start, end, line=INK, w=1.0):
        self.d.arc(self._box(x0, y0, x1, y1), start, end, fill=line, width=self._w(w))

    def dashed_ellipse(self, x0, y0, x1, y1, line=INK, w=1.0, fill=NONE):
        if fill is not None:
            self.ellipse(x0, y0, x1, y1, fill=fill, line=None)
        for start in range(0, 360, 36):
            self.arc(x0, y0, x1, y1, start, start + 20, line=line, w=w)

    def dashed_line(self, x0, x1, y, line=INK, w=1.0, dash=2.0, gap=1.5):
        x = x0
        while x < x1:
            self.line([(x, y), (min(x + dash, x1), y)], line=line, w=w)
            x += dash + gap


# ---------------------------------------------------------------- toolbar (etool16)

def icon_validate(c):
    # Shield with a check: distinct from the checkbox-like clipboard and from the green "valid" status icon.
    c.poly([(8, 1.5), (13.5, 3.5), (13.5, 8.0), (8, 14.5), (2.5, 8.0), (2.5, 3.5)], fill=PAPER, line=INK, w=1)
    c.line([(5.3, 8.2), (7.3, 10.2), (10.9, 5.8)], line=GREEN, w=1.7)


def icon_undo(c):
    c.arc(3, 4, 13, 12, 180, 330, w=1.4)
    c.poly([(1.5, 6.5), (6.0, 6.5), (3.8, 10.2)], fill=INK, line=None)


def icon_redo(c):
    c.arc(3, 4, 13, 12, 210, 360, w=1.4)
    c.poly([(14.5, 6.5), (10.0, 6.5), (12.2, 10.2)], fill=INK, line=None)


def _magnifier(c, glyph):
    c.ellipse(2, 2, 10.5, 10.5, fill=PAPER, w=1.5)
    c.line([(9.6, 9.6), (13.5, 13.5)], w=2.2)
    glyph(c)


def icon_zoom_in(c):
    def plus(cc):
        cc.line([(6.25, 4.25), (6.25, 8.25)], w=1.4)
        cc.line([(4.25, 6.25), (8.25, 6.25)], w=1.4)
    _magnifier(c, plus)


def icon_zoom_out(c):
    def minus(cc):
        cc.line([(4.25, 6.25), (8.25, 6.25)], w=1.4)
    _magnifier(c, minus)


def icon_fit(c):
    for (x, y, dx, dy) in [(2.5, 2.5, 1, 1), (13.5, 2.5, -1, 1), (2.5, 13.5, 1, -1), (13.5, 13.5, -1, -1)]:
        c.line([(x + dx * 3.5, y), (x, y), (x, y + dy * 3.5)], w=1.5)
    c.rect(5.5, 5.5, 10.5, 10.5, fill=TASK, w=1)


def icon_actual_size(c):
    # Magnifier containing "1:1", so it cannot be mistaken for zoom in.
    def one_to_one(cc):
        cc.line([(4.0, 5.3), (4.8, 4.8), (4.8, 7.9)], w=1.1)
        cc.ellipse(5.6, 4.5, 6.4, 5.3, fill=INK, line=None)
        cc.ellipse(5.6, 6.7, 6.4, 7.5, fill=INK, line=None)
        cc.line([(7.2, 5.3), (8.0, 4.8), (8.0, 7.9)], w=1.1)
    _magnifier(c, one_to_one)


def icon_layout(c):
    c.line([(8.5, 5.0), (8.5, 7.5)], w=1.2)
    c.line([(4.5, 7.5), (12.5, 7.5)], w=1.2)
    c.line([(4.5, 7.5), (4.5, 10.0)], w=1.2)
    c.line([(12.5, 7.5), (12.5, 10.0)], w=1.2)
    c.rect(5, 1, 12, 5, fill=TASK, r=1)
    c.rect(1, 10, 8, 14, fill=TASK, r=1)
    c.rect(9, 10, 16, 14, fill=TASK, r=1)


def icon_export(c):
    c.line([(2.5, 9.0), (2.5, 14.0), (13.5, 14.0), (13.5, 9.0)], w=1.4)
    c.line([(8.5, 2.0), (8.5, 10.0)], w=1.4)
    c.poly([(8.5, 1.0), (12.0, 5.5), (5.0, 5.5)], fill=INK, line=None)


def icon_valid(c):
    c.ellipse(1, 1, 15, 15, fill=GREEN, line=INK, w=1)
    c.line([(4.8, 8.5), (7.2, 10.9), (11.4, 5.9)], line=WHITE, w=1.8)


# ---------------------------------------------------------------- element types (obj16)

def _task_frame(c, fill=TASK):
    c.rect(1, 3, 15, 13, fill=fill, r=2)


def icon_process(c):
    c.rect(1, 2, 15, 14, fill=PROCESS, r=2)
    c.rect(1, 2, 15, 5, fill=TASK, r=2)
    c.line([(4.5, 5.5), (4.5, 13.5)], w=1)


def icon_task(c):
    _task_frame(c)


def icon_user_task(c):
    _task_frame(c)
    c.ellipse(6.3, 4.2, 9.7, 7.6, fill=INK, line=None)
    c.d.pieslice(c._box(4.5, 8.0, 11.5, 15.0), 180, 360, fill=INK)


def icon_service_task(c):
    _task_frame(c)
    for k in range(8):
        a = math.radians(k * 45)
        x, y = 8 + 3.4 * math.cos(a), 8 + 3.4 * math.sin(a)
        x2, y2 = 8 + 4.9 * math.cos(a), 8 + 4.9 * math.sin(a)
        c.line([(x, y), (x2, y2)], w=1.6)
    c.ellipse(5.2, 5.2, 10.8, 10.8, fill=INK, line=None)
    c.ellipse(7.0, 7.0, 9.0, 9.0, fill=TASK, line=None)


def icon_script_task(c):
    _task_frame(c)
    for y in (6.0, 8.0, 10.0):
        c.line([(5.0, y), (11.0, y)], w=1)


def icon_send_task(c):
    _task_frame(c)
    c.rect(4, 6, 12, 11, fill=INK, line=INK, w=1)
    c.line([(4.5, 6.5), (8, 9.0), (11.5, 6.5)], line=TASK, w=1)


def icon_receive_task(c):
    _task_frame(c)
    c.rect(4, 6, 12, 11, fill=PAPER, line=INK, w=1)
    c.line([(4.5, 6.5), (8, 9.0), (11.5, 6.5)], line=INK, w=1)


def icon_manual_task(c):
    _task_frame(c)
    c.rect(4.5, 8.0, 11.5, 12.0, fill=INK, line=None, r=1)
    for x in (4.5, 6.8, 9.1):
        c.rect(x, 5.0, x + 1.7, 9.0, fill=INK, line=None, r=0.8)


def icon_business_rule_task(c):
    _task_frame(c)
    c.rect(4, 5, 12, 11, fill=PAPER, line=INK, w=1)
    c.line([(4, 7.5), (12, 7.5)], w=1)
    c.line([(8, 5), (8, 11)], w=1)


def icon_call_activity(c):
    c.rect(1, 3, 15, 13, fill=TASK, r=2, w=2.2)


def icon_sub_process(c):
    _task_frame(c)
    c.line([(8.5, 8.8), (8.5, 11.6)], w=1.2)
    c.line([(7.1, 10.2), (9.9, 10.2)], w=1.2)


def icon_start_event(c):
    c.ellipse(1, 1, 15, 15, fill=START, line=INK, w=1.2)


def icon_end_event(c):
    c.ellipse(1, 1, 15, 15, fill=END, line=INK, w=2.4)


def icon_intermediate_event(c):
    c.ellipse(1, 1, 15, 15, fill=INTER, line=INK, w=1)
    c.ellipse(3.6, 3.6, 12.4, 12.4, fill=None, line=INK, w=1)


def icon_boundary_event(c):
    c.dashed_ellipse(1.5, 1.5, 14.5, 14.5, line=INK, w=1.1, fill=PAPER)
    c.ellipse(4.4, 4.4, 11.6, 11.6, fill=None, line=INK, w=0.8)


def _diamond(c, fill=GATE):
    c.poly([(8, 1), (15, 8), (8, 15), (1, 8)], fill=fill, line=INK, w=1)


def icon_exclusive_gateway(c):
    _diamond(c)
    c.line([(5.4, 5.4), (10.6, 10.6)], w=1.5)
    c.line([(10.6, 5.4), (5.4, 10.6)], w=1.5)


def icon_parallel_gateway(c):
    _diamond(c)
    c.line([(8, 4.6), (8, 11.4)], w=1.8)
    c.line([(4.6, 8), (11.4, 8)], w=1.8)


def icon_inclusive_gateway(c):
    _diamond(c)
    c.ellipse(4.8, 4.8, 11.2, 11.2, fill=None, line=INK, w=1.5)


def icon_event_based_gateway(c):
    _diamond(c)
    c.ellipse(4.6, 4.6, 11.4, 11.4, fill=None, line=INK, w=1)
    c.ellipse(6.6, 6.6, 9.4, 9.4, fill=None, line=INK, w=1)


def icon_complex_gateway(c):
    _diamond(c)
    c.line([(4.8, 8), (11.2, 8)], w=1.5)
    c.line([(5.8, 5.2), (10.2, 10.8)], w=1.5)
    c.line([(5.8, 10.8), (10.2, 5.2)], w=1.5)


def icon_sequence_flow(c):
    c.line([(1.5, 8.5), (11.0, 8.5)], w=1.5)
    c.poly([(15, 8.5), (10.5, 5.5), (10.5, 11.5)], fill=INK, line=None)


def icon_message_flow(c):
    c.dashed_line(3.5, 11.0, 8.5, w=1.2, dash=2.2, gap=1.6)
    c.ellipse(1.2, 6.8, 4.8, 10.2, fill=PAPER, line=INK, w=1.1)
    c.poly([(15, 8.5), (10.8, 5.8), (10.8, 11.2)], fill=INK, line=None)


def icon_participant(c):
    c.rect(1, 2, 15, 14, fill=PROCESS, line=INK, w=1)
    c.line([(4.5, 2.5), (4.5, 13.5)], w=1)


def icon_data_object(c):
    c.poly([(3.5, 1.5), (10.5, 1.5), (13.0, 4.0), (13.0, 14.5), (3.5, 14.5)], fill=PAPER, line=INK, w=1)
    c.line([(10.5, 1.5), (10.5, 4.0), (13.0, 4.0)], w=1)


def icon_data_store(c):
    c.ellipse(2.5, 9.5, 13.5, 14.5, fill=DATA, line=INK, w=1)
    c.rect(2.5, 4.0, 13.5, 12.0, fill=DATA, line=None)
    c.line([(2.5, 4.0), (2.5, 12.0)], w=1)
    c.line([(13.5, 4.0), (13.5, 12.0)], w=1)
    c.ellipse(2.5, 2.0, 13.5, 6.0, fill=DATA, line=INK, w=1)


def icon_text_annotation(c):
    c.line([(6.5, 2.0), (3.5, 2.0), (3.5, 14.0), (6.5, 14.0)], w=1)
    c.line([(7.5, 5.5), (12.5, 5.5)], w=1)
    c.line([(7.5, 8.0), (12.5, 8.0)], w=1)
    c.line([(7.5, 10.5), (11.0, 10.5)], w=1)


def icon_definitions(c):
    c.poly([(3.5, 1.5), (10.5, 1.5), (13.0, 4.0), (13.0, 14.5), (3.5, 14.5)], fill=PROCESS, line=INK, w=1)
    for y in (6.5, 9.0, 11.5):
        c.line([(5.5, y), (11.0, y)], w=1)


def icon_fallback(c):
    c.rect(2, 2, 14, 14, fill=NONE, line=GREY, w=1.5, r=3)
    c.ellipse(6.5, 6.5, 9.5, 9.5, fill=GREY, line=None)


LOGO_BLUE = (38, 103, 176, 255)    # logo.svg primary
LOGO_ORANGE = (245, 166, 35, 255)  # logo.svg accent


def icon_bpmn_file(c):
    c.poly([(2.5, 1.5), (10.0, 1.5), (13.5, 5.0), (13.5, 14.5), (2.5, 14.5)], fill=PAPER, line=LOGO_BLUE, w=1)
    c.line([(10.0, 1.5), (10.0, 5.0), (13.5, 5.0)], line=LOGO_BLUE, w=1)
    # start event -> task -> gateway, spaced so each shape reads on its own at 16 px
    c.ellipse(3.2, 7.4, 5.4, 9.6, fill=LOGO_BLUE, line=None)
    c.line([(5.4, 8.5), (6.6, 8.5)], line=LOGO_BLUE, w=1)
    c.rect(6.6, 6.9, 9.6, 10.1, fill=PAPER, line=LOGO_BLUE, w=1, r=1)
    c.line([(9.6, 8.5), (10.4, 8.5)], line=LOGO_BLUE, w=1)
    c.poly([(11.7, 6.7), (13.0, 8.0), (11.7, 9.3), (10.4, 8.0)], fill=LOGO_ORANGE, line=None)

def icon_grid(c):
    # Framed 3x3 dot matrix: the background grid toggle.
    c.rect(1.5, 1.5, 14.5, 14.5, fill=PAPER, line=INK, w=1, r=1)
    for x in (4.5, 8.0, 11.5):
        for y in (4.5, 8.0, 11.5):
            c.ellipse(x - 1.0, y - 1.0, x + 1.0, y + 1.0, fill=INK, line=None)

# Icon name -> drawing function. Names double as file names (<name>.png, <name>@2x.png).
TOOLBAR_ICONS = {
    "validate": icon_validate, "undo": icon_undo, "redo": icon_redo,
    "zoom_in": icon_zoom_in, "zoom_out": icon_zoom_out, "fit": icon_fit,
    "actual_size": icon_actual_size, "layout": icon_layout, "export": icon_export,
    "valid": icon_valid, "grid": icon_grid,
}
ELEMENT_ICONS = {
    "process": icon_process, "task": icon_task, "user_task": icon_user_task,
    "service_task": icon_service_task, "script_task": icon_script_task, "send_task": icon_send_task,
    "receive_task": icon_receive_task, "manual_task": icon_manual_task,
    "business_rule_task": icon_business_rule_task, "call_activity": icon_call_activity,
    "sub_process": icon_sub_process, "start_event": icon_start_event, "end_event": icon_end_event,
    "intermediate_event": icon_intermediate_event, "boundary_event": icon_boundary_event,
    "exclusive_gateway": icon_exclusive_gateway, "parallel_gateway": icon_parallel_gateway,
    "inclusive_gateway": icon_inclusive_gateway, "event_based_gateway": icon_event_based_gateway,
    "complex_gateway": icon_complex_gateway, "sequence_flow": icon_sequence_flow,
    "message_flow": icon_message_flow, "participant": icon_participant,
    "data_object": icon_data_object, "data_store": icon_data_store,
    "text_annotation": icon_text_annotation, "definitions": icon_definitions,
    "fallback": icon_fallback, "bpmn_file": icon_bpmn_file,
}


def render(draw_fn, size):
    canvas = Canvas(size)
    draw_fn(canvas)
    return canvas.img.resize((size, size), Image.LANCZOS)


def write_set(folder, icons):
    os.makedirs(folder, exist_ok=True)
    for name, draw_fn in icons.items():
        render(draw_fn, 16).save(os.path.join(folder, name + ".png"), optimize=True)
        render(draw_fn, 32).save(os.path.join(folder, name + "@2x.png"), optimize=True)
    print(f"{len(icons)} icons -> {folder}")


if __name__ == "__main__":
    write_set(os.path.join(ICON_ROOT, "etool16"), TOOLBAR_ICONS)
    write_set(os.path.join(ICON_ROOT, "obj16"), ELEMENT_ICONS)
