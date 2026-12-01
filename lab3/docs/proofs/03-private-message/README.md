# Case 3 — Private messages

**Task 3.** Three peers on port `45203`. `ion` sends `/msg ana meet me at five`,
`ana` replies `/msg ion got it`, and `maria` sends an ordinary general message.

**Evidence:** `screenshot.png`, `transcript-{ana,ion,maria}.txt`, `lanchat-*-45203.log`.

**Observed**

* `ana` prints `[private] ion: meet me at five`; `ion` prints
  `[private] ana: got it`.
* `maria`'s transcript contains no private lines at all — it only sees the
  general channel.
* The logs show `SEND .../PRIVATE` only to the other peer's endpoint, never to
  `255.255.255.255`. The destination is the sender's ephemeral port learned
  earlier from a datagram, not the shared chat port.

**Why it works:** each process has two sockets: a shared socket bound to the
chat port for broadcasts and an ephemeral socket used for sending and for
unicast replies. The receiver's endpoint came from its previous datagram, and
because that endpoint is unique per process, the private datagram reaches the
right peer even on the same computer. Broadcasting it with the receiver's name
inside would expose the text (and the name) to everybody, including peers with
a different passphrase. Names are matched exactly, so the lowercase names used
when starting the peers are used in `/msg`.
