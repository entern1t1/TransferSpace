# TransferSpace TS01 interoperability

Pair two trusted devices by exchanging a cryptographically random 32-byte shared secret (43-character unpadded base64url), and verifying both persistent random 16-byte device identifiers (32 lowercase hexadecimal characters). A room is private to trusted participants; anyone who obtains the secret can impersonate a participant. Room ID is the first 16 bytes of SHA-256(secret), lowercase hex. Never log or publish secrets.

## Record envelope

All integers are unsigned big-endian. Header = 4 bytes ASCII TS01 + 16 raw random message ID bytes. Fresh message ID for each newly encrypted envelope; retransmit the identical bytes if retrying that message. Key = HKDF-SHA256(secret, salt=message ID, info ASCII TransferSpace v1), 32 bytes (RFC 5869 extraction and one expansion block with final byte 0x01). Each frame comprises 4 bytes plaintext length, ciphertext of same size, 16-byte AES-256-GCM authentication tag. Nonce = four zero bytes + uint64 frame index starting from zero; AAD = raw 20-byte header + uint64 frame index + uint32 plaintext length.

Frame 0 is UTF-8 JSON object, <=4096 bytes: id, from, to (32 lowerhex identifiers), type (text/file), name (safe basename), mime, size (integer payload bytes), sender (display name). ID matches header, from/to verified against paired peer/local identity. Text <=65536 bytes; file <=512 MiB. Frames 1...N plaintext exactly min(65536, remaining payload length). Final empty frame is mandatory and authenticated. Exact end-of-stream required. Reject malformed header, wrong identity/key, altered/truncated frames, excess bytes, invalid sizes and unsafe names. Stage in private temporary destination; expose only after complete authenticated verification. Track message IDs persistently to prevent replay. Receiver never executes or installs data automatically.

## LAN

UDP 39171 broadcast UTF-8 JSON {v:1,name,port:39172,room,id}; discovery is only an untrusted hint, user must check ID. Local private IPv4 TCP 39172, HTTP POST /v1/send, Content-Type application/octet-stream, Content-Length required; 200 means verified/staged, 409 verified duplicate, other/error means not confirmed. Receiver is foreground and user-enabled only. Wi-Fi or hotspot association required; no internet needed. AP client isolation/firewall can prevent transfer, manual local IPv4 available.

## Cloud

Optional manual HTTPS WebDAV configured by user, dedicated existing parent collection. Direct child roomID/ is created only on request; encrypted objects named toID-messageID.ts1. Conditional PUT If-None-Match: * (never overwrite); PROPFIND Depth: 1, only GET exact addressed child; verify header and paired sender, keep persistent dedup. Clients leave cloud objects intact unless user separately clears them. No relay configured by default, no HTTP/redirect/TLS bypass. Cloud providers can see ciphertext size/time/device IDs in filenames; payload and metadata encrypted. User controls quota and removes old encrypted messages when appropriate.

## Bluetooth (Android to Android)

Secure RFCOMM bonded devices, UUID 69bf92b2-b2c1-4dd4-9b93-27a5f6cde371. Receiver user-enabled foreground. Stream starts with uint64 big-endian envelope byte count followed by exact TS01 envelope. Single-byte ack 1=verified/staged, 2=verified duplicate. Paired peer ID and room secret still checked. Windows system Bluetooth share fallback is not this protocol and does not provide direct chat.
