# Case 8 — Invalid datagrams are dropped, the chat survives

**Requirements §1.** With `ana` and `ion` online on port `45208`, a separate
Python socket broadcasts three hostile datagrams to that port:

1. 32 bytes of random bytes (`00 01 02 ...`) — not JSON at all;
2. a JSON message with `app` different from `lanchat`;
3. a JSON `CHAT` message whose text is 600 characters.

Then `ana` sends a normal line and `ion` types `/users`.

**Evidence:** `screenshot.png`, `transcript-{ana,ion}.txt`, `lanchat-*-45208.log`.

**Observed**

* Both peers print three `Dropped datagram from ...` lines with the reasons
  *illegal control character*, *not a lanchat message* and
  *message too long (600 > 500)*.
* Their logs contain matching `DROP ... INVALID <size>` records with the
  sender endpoint and a short reason.
* Neither process crashes: the following general message and `/users` work.

**Why it works:** `JsonCodec.decode` validates the app tag, type, id, author
and length; `EncryptCodec` additionally authenticates private messages. Bad
input is turned into an exception, caught by `Chat.onDatagram`, reported and
ignored. A 100 000-character message would be rejected the same way.
