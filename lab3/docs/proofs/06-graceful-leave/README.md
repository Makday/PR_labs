# Case 6 — Graceful departure

**Task 2.** `ana`, `ion` and `maria` are online on port `45206`. `ion` types
`/quit`; afterwards `maria` types `/users` and `ana` sends a general message.

**Evidence:** `screenshot.png`, `transcript-{ana,ion,maria}.txt`,
`lanchat-*-45206.log`.

**Observed**

* `ana` and `maria` immediately print `* ion left the chat`.
* `maria`'s `/users` now lists only `ana`.
* `ana`'s following message is still delivered normally.
* The logs contain `SEND 255.255.255.255:45206 LEAVE` from `ion` and the
  corresponding `RECV ... LEAVE` entries on the two remaining peers.

**Why it works:** `/quit` broadcasts a `LEAVE` datagram before closing the
sockets. The remaining peers remove the exact (name, id) pair and notify the
user, so the list updates immediately instead of waiting for the 15 s timeout.
