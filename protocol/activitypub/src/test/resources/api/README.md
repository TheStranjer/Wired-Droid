# Mastodon API fixtures

All files are hand-written in the shape of the Mastodon API documentation, not recorded from a server.

- `account.json`: a locked account with a custom emoji, all counts, and two profile fields (one verified).
- `status-plain.json`: a public reply with HTML content holding a mention link and a hashtag link, one custom emoji and no media, plus an unknown extra key.
- `status-media-poll.json`: an edited, unlisted status with a content warning and `sensitive: true`, two images (one with `meta.original` sizes, one without `meta`) and an open multiple-choice poll with a null `votes_count` on one option.
- `status-reblog.json`: a boost wrapper whose `reblog` is a full status by another account.
- `status-minimal.json`: only `id`, `created_at` and an `account` with `id`, `username` and `acct`, plus `"sensitive": null`; every other field is missing.
- `chats.json`: two Pleroma-dialect chats, one with `unread: 2` and a text `last_message`, one with a null `last_message`.
- `chat-messages.json`: three chat messages, the last with `content: null` and an image attachment.
- `status-reactions.json`: a status whose `pleroma.emoji_reactions` holds `🔥` (count 3, mine) and a custom `blobcat` reaction with a `url`, plus other `pleroma` keys that are ignored.
