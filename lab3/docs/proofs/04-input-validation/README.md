# Case 4 — Bad user input is rejected, not broadcast

**Task 1 / 3 edge case.** With `ana` and `ion` online on port `45204`, `ion`
types three lines: `/msg Ghost hello?`, a line of 501 `x` characters, and
`short and valid`.

**Evidence:** `screenshot.png`, `transcript-{ana,ion}.txt` (the 501-character
line is abbreviated in the screenshot but present in full in the transcript).

**Observed**

* `/msg Ghost hello?` → `error: user 'Ghost' is not online`. The unknown name
  is resolved locally, so no datagram is sent.
* The 501-character line → `error: message too long (501 > 500)`; still no
  datagram, and the chat keeps running.
* `short and valid` → `[general] ion: short and valid` appears on both peers.

**Why it matters:** input is checked before `sendto`; a local mistake does not
put an unusable datagram on the wire, and the CLI loop catches the exception
instead of terminating the process.
