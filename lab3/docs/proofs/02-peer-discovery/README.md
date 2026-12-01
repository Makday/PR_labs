# Case 2 — Who is online

**Task 2.** `ana` and `maria` start on port `45202`; two seconds later `ion`
starts on the same port. One second after `ion` joined, `ion` and `ana` type
`/users`.

**Evidence:** `screenshot.png`, `transcript-{ana,ion,maria}.txt`, `lanchat-*-45202.log`.

**Observed**

* `ion` learns both existing peers within the 1 s join wait: its `/users`
  prints `* online: ana, maria` and it shows `* ana joined the chat` /
  `* maria joined the chat`.
* `ana` shows `* ion joined the chat` and its `/users` lists `maria, ion`.
* The logs contain the `JOIN` broadcast from the new peer and the unicast
  `WELCOME` replies from the peers that were already online.
* Each peer stores the sender's endpoint from the datagram, so `/users` shows
  names learned without any server.

**Notes:** a peer does not list itself in `/users`. Every 5 s the peers send a
`HEARTBEAT`, which refreshes the same table (case 7 shows what happens when
those heartbeats stop). A peer starting with an occupied name is handled in
case 5.
