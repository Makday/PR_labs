# Case 5 — Duplicate name

**Task 2.** `ana` starts on port `45205`. A second process is then started with
the same name `ana` and the same port.

**Evidence:** `screenshot.png`, `transcript-ana-first.txt`,
`transcript-ana-second.txt`, `lanchat-ana-45205.log`.

**Observed**

* The first peer remains online; its `/users` prints `* nobody else is online`.
* The second peer prints `error: name 'ana' is already in use` and exits.
* The first peer's log shows the `JOIN` from the same author and the unicast
  `NAME_TAKEN` reply sent back to it.

**Why it works:** a new peer broadcasts `JOIN` and waits 1 s for replies. An
existing peer with that name answers directly with `NAME_TAKEN`; the newcomer
sets a flag, closes its sockets and refuses to join. If two peers start at the
same moment, both see the other's `JOIN` and both receive `NAME_TAKEN`, so both
exit and the name stays free. IDs (UUIDs) are also stored, so a message from a
different process using the same name is never mistaken for the original peer.
