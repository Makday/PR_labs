# Case 1 — One datagram for everybody

**Task 1.** Three peers (`ana`, `ion`, `maria`) run on port `45201` with passphrase
`lan-pass-2026`. After joining, each types one general-channel line.

**Evidence:** `screenshot.png`, `transcript-{ana,ion,maria}.txt`, `lanchat-*-45201.log`.

**Observed**

* All three panes contain the same three `[general]` lines, each with its author.
* The author sees its own line exactly once: `ana` types `hello everyone` and
  then sees `[general] ana: hello everyone` only once.
* Join notifications appear on the other peers (`* ion joined the chat` etc.).
* The log shows `SEND 255.255.255.255:45201 CHAT` for each line, and one
  `RECV ... CHAT` per peer — one datagram for everybody, not one per peer.

**Why it works:** the shared socket is bound to `0.0.0.0:45201` with
`SO_REUSEADDR`; every copy receives the broadcast. The datagram carries a UUID
peer id, so a peer recognises its own broadcast coming back and prints it once
instead of treating it as a message from someone else. The 500-character limit
keeps a datagram below the usual MTU; a 100 000-character message would be
rejected locally and, if forced onto the wire, fragmented/dropped.
