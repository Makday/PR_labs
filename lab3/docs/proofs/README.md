# LAN chat — proof simulations

Nine small experiments that reproduce the situations from
`prerequisites/Lab 3 - A LAN chat.pdf` (Tasks 1–4). Every case is a folder with:

* `screenshot.png` — a rendered capture of the **real terminal sessions**;
* `transcript-*.txt` — raw (ANSI-stripped) output of each peer, including echoed commands;
* `lanchat-*.log` — the log files written by the application itself (time, direction, endpoint, kind, size);
* `README.md` — what was simulated and what the evidence shows.

Typing commands in green, joins/leaves in yellow, private messages in blue and
errors in red is only colouring of the captured text; no dialogue was invented.
The environment is headless, so the screenshots are rendered PTY captures
rather than screenshots of a GUI terminal.

Reproduce everything with:

```bash
# Java 25, Python 3 with Pillow, dependencies available in ~/.m2
python3 docs/proofs/simulate.py
```

Each peer is started as `java com.utm.lanchat.Main <name> <port> <passphrase>`.
All peers of one case use the same port and passphrase (except case 9, on
purpose). Cases use different ports (45201–45209) so they do not hear each
other. All peers here run on **one computer**; the two-computer requirement of
the defense is not replaced by these proofs.

| Case | Situation | Task |
| --- | --- | --- |
| [01-general-channel](01-general-channel/README.md) | One broadcast datagram reaches all peers; author sees own message once | 1 |
| [02-peer-discovery](02-peer-discovery/README.md) | Late peer learns who is online; `/users` | 2 |
| [03-private-message](03-private-message/README.md) | Unicast private message reaches only the named peer | 3 |
| [04-input-validation](04-input-validation/README.md) | Unknown recipient and 501-character input are rejected safely | 1, 3 |
| [05-duplicate-name](05-duplicate-name/README.md) | Two peers with the same name; the second is refused | 2 |
| [06-graceful-leave](06-graceful-leave/README.md) | `/quit` broadcasts LEAVE; others update immediately | 2 |
| [07-killed-peer-timeout](07-killed-peer-timeout/README.md) | SIGKILL: no goodbye, detected after the 15 s timeout | 2 |
| [08-invalid-datagrams](08-invalid-datagrams/README.md) | Garbage, foreign app and oversized datagrams are dropped | Requirements §1 |
| [09-wrong-passphrase](09-wrong-passphrase/README.md) | Different passphrase cannot read private messages; general is plain | 4 |
