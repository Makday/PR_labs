#!/usr/bin/env python3
"""Reproduce the LAN-chat experiments and render their terminal screenshots.

Each peer is a real `java com.utm.lanchat.Main <name> <port> <passphrase>`
process attached to a pseudo-terminal. Commands typed by this script are
echoed by the tty, so the transcripts/screenshots are live captures and not
hand-written dialogue. Run from anywhere:

    python3 docs/proofs/simulate.py

Requires the PIL package and a local Maven repository (the build is offline).
"""

from __future__ import annotations

import os
import pty
import re
import signal
import subprocess
import threading
import time
from pathlib import Path

from PIL import Image, ImageDraw, ImageFont

ROOT = Path(__file__).resolve().parents[2]
PROOFS = ROOT / "docs" / "proofs"
CP_FILE = PROOFS / ".classpath"
JAR = ROOT / "target" / "lanchat.jar"

ANSI = re.compile(r"\x1b\[[0-9;]*[A-Za-z]")
FONT_PATH = "/usr/share/fonts/truetype/dejavu/DejaVuSansMono.ttf"
BOLD_PATH = "/usr/share/fonts/truetype/dejavu/DejaVuSansMono-Bold.ttf"

BG = "#0b1020"
BAR = "#1b2437"
BAR2 = "#243049"
FG = "#d7e0f0"
GRAY = "#8593ad"
YELLOW = "#ffd166"
BLUE = "#7dcfff"
RED = "#ff7b7b"
GREEN = "#8ce99a"
CYAN = "#9ad7e0"


def build() -> str:
    subprocess.run(
        [str(ROOT / "mvnw"), "-q", "-o", "package", "dependency:build-classpath",
         "-Dmdep.outputFile=" + str(CP_FILE)],
        cwd=ROOT, check=True,
    )
    return CP_FILE.read_text().strip()


CLASSPATH = build()


class Peer:
    def __init__(self, case_dir: Path, name: str, port: int, passphrase: str,
                 label: str | None = None, tag: str | None = None):
        self.name = name
        self.port = port
        self.tag = tag or name
        self.label = label or f"{name} (port {port})"
        self.commands: list[str] = []
        self.raw = bytearray()
        self._lock = threading.Lock()
        self.master, slave = pty.openpty()
        self.proc = subprocess.Popen(
            ["java", "-cp", f"{JAR}:{CLASSPATH}", "com.utm.lanchat.Main", name, str(port), passphrase],
            stdin=slave, stdout=slave, stderr=slave, cwd=case_dir,
        )
        os.close(slave)
        self._reader = threading.Thread(target=self._drain, daemon=True)
        self._reader.start()

    def _drain(self) -> None:
        while True:
            try:
                chunk = os.read(self.master, 65536)
            except OSError:
                break
            if not chunk:
                break
            with self._lock:
                self.raw.extend(chunk)

    def send(self, line: str) -> None:
        with self._lock:
            os.write(self.master, (line + "\n").encode())
        self.commands.append(line)

    def kill(self) -> None:
        self.proc.kill()

    def finish(self, graceful: bool = True, case_dir: Path | None = None) -> None:
        if graceful and self.proc.poll() is None:
            try:
                self.send("/quit")
                self.proc.wait(timeout=3)
            except (OSError, subprocess.TimeoutExpired):
                self.proc.kill()
        else:
            self.proc.kill()
        try:
            self.proc.wait(timeout=3)
        except subprocess.TimeoutExpired:
            pass
        self._reader.join(timeout=2)
        os.close(self.master)
        if case_dir is not None:
            (case_dir / f"transcript-{self.tag}.txt").write_text(self.text())

    def text(self) -> str:
        with self._lock:
            raw = bytes(self.raw)
        return ANSI.sub("", raw.decode("utf-8", "replace")).replace("\r", "")

    def lines(self) -> list[str]:
        return [line.rstrip() for line in self.text().splitlines() if line.strip()]


def clean_case_dir(case_dir: Path) -> None:
    case_dir.mkdir(parents=True, exist_ok=True)
    for pattern in ("*.log", "*.txt", "*.png"):
        for file in case_dir.glob(pattern):
            file.unlink()


def wait(seconds: float) -> None:
    time.sleep(seconds)


def log_excerpt(case_dir: Path, port: int, keywords: tuple[str, ...], limit: int = 14) -> list[str]:
    lines: list[str] = []
    for log in sorted(case_dir.glob(f"lanchat-*-{port}.log")):
        for line in log.read_text().splitlines():
            if any(k in line for k in keywords):
                lines.append(re.sub(r"\s+", " ", line))
    return lines[:limit]


def color_for(line: str, commands: set[str]) -> str:
    stripped = line.strip()
    if stripped in commands or any(cmd.startswith(stripped) and len(stripped) > 10
                                   for cmd in commands):
        return GREEN
    if stripped.startswith("*") or " joined the chat" in line or " left the chat" in line:
        return YELLOW
    if "[private]" in line:
        return BLUE
    if "error:" in line or "Dropped" in line or "failed" in line.lower() or "DROP" in line:
        return RED
    if stripped.startswith("2026-") or re.match(r"^\d{4}-\d\d-\d\d ", stripped):
        return CYAN
    if "lanchat starting" in line:
        return GRAY
    return FG


def render(case_dir: Path, title: str, subtitle: str, panes: list[dict]) -> None:
    """Render captured terminal panes into one PNG screenshot."""
    font = ImageFont.truetype(FONT_PATH, 16)
    bold = ImageFont.truetype(BOLD_PATH, 17)
    title_font = ImageFont.truetype(BOLD_PATH, 22)
    small = ImageFont.truetype(FONT_PATH, 14)

    width = 1240
    pad = 22
    inner = width - 2 * pad
    char_w = font.getlength("M")
    cols = int(inner // char_w) - 2
    line_h = 23
    bar_h = 32

    prepared = []
    for pane in panes:
        lines: list[str] = []
        for raw in pane["lines"]:
            if len(raw) > 220:
                raw = raw[:100] + " ... [truncated; full line is in transcript-*.txt]"
            wrapped = re.findall(r".{1,%d}(?:\s|$)|.{1,%d}" % (cols, cols), raw) or [""]
            lines.extend(w for w in wrapped if w)
        if len(lines) > 26:
            lines = lines[:25] + ["... (more lines in the transcript)"]
        prepared.append((pane["title"], lines, pane.get("commands", set())))

    height = 92 + sum(bar_h + len(lines) * line_h + 16 for _, lines, _ in prepared) + 18
    img = Image.new("RGB", (width, height), BG)
    draw = ImageDraw.Draw(img)

    draw.text((pad, 18), title, font=title_font, fill=FG)
    draw.text((pad, 50), subtitle, font=small, fill=GRAY)
    draw.line((pad, 78, width - pad, 78), fill=BAR2, width=2)

    y = 92
    for pane_title, lines, commands in prepared:
        pane_h = bar_h + max(1, len(lines)) * line_h + 12
        draw.rounded_rectangle((pad, y, width - pad, y + pane_h), radius=8, fill=BAR, outline=BAR2)
        draw.rectangle((pad, y, width - pad, y + bar_h), fill=BAR2)
        draw.text((pad + 12, y + 7), pane_title, font=bold, fill=FG)
        ty = y + bar_h + 8
        for line in lines:
            draw.text((pad + 12, ty), line, font=font, fill=color_for(line, commands))
            ty += line_h
        y += pane_h + 16

    img.save(case_dir / "screenshot.png")


def scenario(title: str, case_id: str, port: int):
    case_dir = PROOFS / case_id
    clean_case_dir(case_dir)
    peers: list[Peer] = []

    def peer(name: str, pw: str = "lan-pass-2026", label: str | None = None,
             tag: str | None = None) -> Peer:
        p = Peer(case_dir, name, port, pw, label, tag)
        peers.append(p)
        return p

    return case_dir, peers, peer


def finalize(case_dir: Path, peers: list[Peer], title: str, port: int,
             extra_panes: list[dict] | None = None, graceful: bool = True) -> None:
    panes: list[dict] = []
    for p in peers:
        p.finish(graceful=graceful, case_dir=case_dir)
        panes.append({"title": p.label, "lines": p.lines(), "commands": set(p.commands)})
    if extra_panes:
        panes.extend(extra_panes)
    render(case_dir, title,
           "Live terminal capture (PTY) - commands in green, joins/leaves in yellow, private in blue, errors in red",
           panes)


def case_01() -> None:
    title = "Case 1 - One datagram for everybody (general channel)"
    case_dir, peers, peer = scenario(title, "01-general-channel", 45201)
    ana, ion, maria = peer("ana"), peer("ion"), peer("maria")
    wait(2.2)
    ana.send("hello everyone")
    wait(0.8)
    ion.send("hi Ana, this is Ion")
    wait(0.8)
    maria.send("third peer here")
    wait(0.9)
    finalize(case_dir, peers, title, 45201)


def case_02() -> None:
    title = "Case 2 - Peer discovery without a server (/users)"
    case_dir, peers, peer = scenario(title, "02-peer-discovery", 45202)
    ana, maria = peer("ana"), peer("maria")
    wait(2.0)
    ion = peer("ion")
    wait(2.0)
    ion.send("/users")
    wait(0.5)
    ana.send("/users")
    wait(0.6)
    finalize(case_dir, peers, title, 45202)


def case_03() -> None:
    title = "Case 3 - Private message reaches one peer only"
    case_dir, peers, peer = scenario(title, "03-private-message", 45203)
    ana, ion, maria = peer("ana"), peer("ion"), peer("maria")
    wait(2.2)
    ion.send("/msg ana meet me at five")
    wait(0.9)
    ana.send("/msg ion got it")
    wait(0.9)
    maria.send("general channel still works")
    wait(0.9)
    extra = [{"title": "Log excerpt - PRIVATE datagrams (unicast, not broadcast)",
              "lines": log_excerpt(case_dir, 45203, ("PRIVATE",), limit=16)}]
    finalize(case_dir, peers, title, 45203, extra)


def case_04() -> None:
    title = "Case 4 - Input validation: unknown recipient and 501 characters"
    case_dir, peers, peer = scenario(title, "04-input-validation", 45204)
    ana, ion = peer("ana"), peer("ion")
    wait(2.0)
    ion.send("/msg Ghost hello?")
    wait(0.5)
    ion.send("x" * 501)
    wait(0.5)
    ion.send("short and valid")
    wait(0.9)
    finalize(case_dir, peers, title, 45204)


def case_05() -> None:
    title = "Case 5 - Duplicate name is rejected"
    case_dir, peers, peer = scenario(title, "05-duplicate-name", 45205)
    ana = peer("ana", tag="ana-first", label="ana (first process)")
    wait(2.0)
    ana_twin = peer("ana", label="ana (second process, same name)", tag="ana-second")
    wait(2.0)
    ana.send("/users")
    wait(0.7)
    finalize(case_dir, peers, title, 45205)


def case_06() -> None:
    title = "Case 6 - Graceful leave with /quit"
    case_dir, peers, peer = scenario(title, "06-graceful-leave", 45206)
    ana, ion, maria = peer("ana"), peer("ion"), peer("maria")
    wait(2.2)
    ion.send("/quit")
    wait(1.2)
    maria.send("/users")
    wait(0.6)
    ana.send("bye Ion")
    wait(0.8)
    extra = [{"title": "Log excerpt - LEAVE datagram",
              "lines": log_excerpt(case_dir, 45206, ("LEAVE",), limit=14)}]
    finalize(case_dir, peers, title, 45206, extra)


def case_07() -> None:
    title = "Case 7 - Killed peer is detected by the 15 s timeout"
    case_dir, peers, peer = scenario(title, "07-killed-peer-timeout", 45207)
    ana, ion, maria = peer("ana"), peer("ion"), peer("maria")
    wait(2.2)
    maria.kill()
    wait(21.0)
    ana.send("/users")
    wait(0.6)
    ion.send("Maria stopped heartbeats")
    wait(0.8)
    extra = [{"title": "Timeline", "lines": [
        "t = 0 s   three peers start; heartbeats are sent every 5 s",
        "t = 2 s   Maria is killed with SIGKILL (no LEAVE datagram)",
        "t = 21 s  Ana and Ion have not heard from Maria for > 15 s",
        "          their heartbeat tick removes Maria and prints '* Maria left the chat'",
    ]}]
    finalize(case_dir, peers, title, 45207, extra, graceful=False)


def case_08() -> None:
    import socket
    title = "Case 8 - Garbage and oversized datagrams are dropped, chat survives"
    case_dir, peers, peer = scenario(title, "08-invalid-datagrams", 45208)
    ana, ion = peer("ana"), peer("ion")
    wait(2.0)

    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.setsockopt(socket.SOL_SOCKET, socket.SO_BROADCAST, 1)
    destination = ("255.255.255.255", 45208)
    sock.sendto(b"\x00\x01\x02this-is-not-a-lanchat-message", destination)
    wait(0.4)
    sock.sendto(b'{"app":"otherapp","type":"CHAT","id":"x","author":"Eve","text":"hi"}',
                destination)
    wait(0.4)
    oversized = ('{"app":"lanchat","type":"CHAT","id":"x","author":"Eve","text":"'
                 + "A" * 600 + '"}').encode()
    sock.sendto(oversized, destination)
    sock.close()
    wait(1.0)
    ana.send("still working after the garbage")
    wait(0.8)
    ion.send("/users")
    wait(0.7)
    extra = [{"title": "Log excerpt - DROP lines",
              "lines": log_excerpt(case_dir, 45208, ("DROP",), limit=16)}]
    finalize(case_dir, peers, title, 45208, extra)


def case_09() -> None:
    title = "Case 9 - Wrong passphrase cannot read an encrypted private message"
    case_dir, peers, peer = scenario(title, "09-wrong-passphrase", 45209)
    ana = peer("ana", "team-secret-7")
    maria = peer("maria", "team-secret-7")
    ion = peer("ion", "wrong-secret-7", label="ion (wrong passphrase)")
    wait(2.2)
    ion.send("/msg ana budget is 42")
    wait(1.0)
    ana.send("general channel is not encrypted")
    wait(0.8)
    maria.send("/users")
    wait(0.7)
    extra = [{"title": "Log excerpt - encrypted PRIVATE sent, dropped by Ana",
              "lines": log_excerpt(case_dir, 45209, ("PRIVATE", "DROP"), limit=16)}]
    finalize(case_dir, peers, title, 45209, extra)


if __name__ == "__main__":
    for fn in (case_01, case_02, case_03, case_04, case_05,
               case_06, case_07, case_08, case_09):
        print(f"running {fn.__name__} ...", flush=True)
        fn()
    print("done")
