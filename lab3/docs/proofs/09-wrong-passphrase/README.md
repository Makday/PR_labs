# Case 9 — Wrong passphrase breaks private messages only

**Task 4.** `ana` and `maria` use passphrase `team-secret-7`; `ion` uses
`wrong-secret-7`. All three are on port `45209`. `ion` sends
`/msg ana budget is 42`, then `ana` sends a general line and `maria` types
`/users`.

**Evidence:** `screenshot.png`, `transcript-{ana,ion,maria}.txt`,
`lanchat-*-45209.log`.

**Observed**

* `ana` prints `Dropped datagram from ...: decryption failed (wrong passphrase
  or tampered message)` and never shows the private text.
* `maria` sees no private message either (the datagram is unicast to `ana`).
* The general line from `ana` appears on both other peers, including `ion`,
  even though `ion` has the wrong passphrase.
* The log shows `SEND .../PRIVATE` from `ion` and `RECV .../PRIVATE` on `ana`.

**Why it works:** each peer derives a 256-bit AES key with
PBKDF2-HMAC-SHA256 (200 000 iterations) from the passphrase. Private messages
are encrypted with AES-GCM, a fresh 12-byte random IV per message, and the
type/author are authenticated as associated data. GCM's authentication tag
makes a wrong key or a modified ciphertext fail visibly. General-channel
messages are sent as plain JSON, as required. Anybody who knows the shared
passphrase could decrypt a private message they managed to receive; end-to-end
privacy between two people would require pairwise keys (for example, ECDH)
instead of one chat-wide passphrase.
