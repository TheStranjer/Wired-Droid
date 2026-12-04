# Instance document fixtures

All files are hand-written in the shape of the Mastodon and Pleroma instance documents, not recorded from a server.

- `mastodon-v2.json`: a v2 document with a full `configuration`, using distinctive limits (1000, 6, 8, 80, 600, 604800).
- `pleroma-v2.json`: a v2 document trimmed from the shape Pleroma 2.10 answers, naming its own host as the streaming origin.
- `pleroma-v1.json`: a v1 document with no `configuration`, only `max_toot_chars: 5000` and `poll_limits`.
- `partial-v2.json`: a v2 document whose `configuration` holds only `statuses.max_characters`.
