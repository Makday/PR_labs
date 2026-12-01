# Case 7 — A killed peer is detected by timeout

**Task 2.** `ana`, `ion` and `maria` are online on port `45207`. After 2 s
`maria` is killed with `SIGKILL`, so it cannot send a `LEAVE` datagram. The
other peers are left running for 21 s; then `ana` types `/users` and `ion`
sends a line.

**Evidence:** `screenshot.png`, `transcript-{ana,ion,maria}.txt`.

**Observed**

* `maria`'s transcript stops after the two join notices; there is no goodbye.
* During the silence the other peers keep sending heartbeats every 5 s.
* About 15 s after the last datagram from `maria`, both `ana` and `ion` print
  `* maria left the chat`, and `ana`'s `/users` lists only `ion`.
* The chat is still usable afterwards (`ion`'s message appears on `ana`).

**Why it works:** UDP has no connection and therefore no close event to notice.
Liveness is inferred from heartbeats: each entry stores `lastHeard`, and the
scheduled tick removes entries older than 15 s. Detection is necessarily
delayed, unlike a TCP server that sees a closed connection.
