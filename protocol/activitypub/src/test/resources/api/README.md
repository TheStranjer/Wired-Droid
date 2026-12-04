# Mastodon API fixtures

All files are hand-written in the shape of the Mastodon API documentation, not recorded from a server, except where an entry says it was.

- `account.json`: a locked account with a custom emoji, all counts, and two profile fields (one verified).
- `status-plain.json`: a public reply with HTML content holding a mention link and a hashtag link, one custom emoji and no media, plus an unknown extra key.
- `status-media-poll.json`: an edited, unlisted status with a content warning and `sensitive: true`, two images (one with `meta.original` sizes, one without `meta`) and an open multiple-choice poll with a null `votes_count` on one option.
- `status-reblog.json`: a boost wrapper whose `reblog` is a full status by another account.
- `status-minimal.json`: only `id`, `created_at` and an `account` with `id`, `username` and `acct`, plus `"sensitive": null`; every other field is missing.
- `status-pinned.json`: `status-plain.json` with `"pinned": true`, as a server marks one of the reader's own pinned statuses.
- `status-filtered-mastodon.json`: `status-plain.json` with a `filtered` array: a `warn`, a `hide` (with a mixed-case and an unknown context) and a `blur` filter, then an entry without a `filter`.
- `status-filtered-wired.json`: the same status with the same three filters in Wired's shape, each `filter` also carrying `keywords` and `statuses`.
- `status-reblog-filtered.json`: `status-reblog.json` with one `filtered` match on the wrapper, and the same one plus another on the inner status.
- `chats.json`: two Pleroma-dialect chats, one with `unread: 2` and a text `last_message`, one with a null `last_message`.
- `chat-messages.json`: three chat messages, the last with `content: null` and an image attachment.
- `status-reactions.json`: a status whose `pleroma.emoji_reactions` holds `🔥` (count 3, mine) and a custom `blobcat` reaction with a `url`, plus other `pleroma` keys that are ignored.
- `notifications.json`: five notifications: `mention`, `reblog` and `favourite` with a status, a `follow` without one, and a `pleroma:emoji_reaction` with a status and `"emoji": "🔥"`.
- `unread-count.json`: the unread notification count, three.
- `markers-pleroma.json`: a notifications read marker with a `last_read_id` and the Pleroma block's `unread_count: 5`.
- `markers-mastodon.json`: the same marker without the `pleroma` block.
- `conversations.json`: two conversations: an unread one with two accounts and a `direct` `last_status`, and a read one with a null `last_status`.
- `relationships.json`: one relationship (following and followed back) with extra keys the entity ignores.
- `context.json`: a thread with two ancestors and one descendant.
- `search.json`: search results with one account, one status and two hashtags.
- `timeline-home.json`: a home timeline of three statuses: a local one by `ada`, an unlisted favourited one by `bob@social.example`, and a boost by `ada` of a status by `grace@social.example`.
- `quote-wired.json`: a status quoting another, with both Mastodon's `quote` (state `accepted`) and the Pleroma block's `quote`, `quote_id`, `quote_url` and `quote_visible`.
- `quote-mastodon.json`: a status with only Mastodon's `quote` (state `accepted` with a `quoted_status`).
- `quote-pleroma.json`: a status with only the `pleroma` block's quote keys.
- `custom_emojis_wired.json`, `custom_emojis_pleroma.json`, `custom_emojis_mastodon.json`: the `GET /api/v1/custom_emojis` answers of the three server families, in the shapes seen on FedLab: Wired with one categorised emoji, Pleroma with two in a `pack:` category, Mastodon with three uncategorised ones (one hidden from the picker).
- `notification-quote.json`: one `quote` notification with the quoting status.
- `notification-chat-mention.json`: one `pleroma:chat_mention` notification without a status.
- `verify-credentials.json`: the signed-in account as `verify_credentials` and `update_credentials` answer it: HTML `note` and field values at the top level, and a `source` object with the plain-text `note` (two lines) and two plain-text fields, plus extra `source` keys the entity ignores.
- `favourited-by.json`: a `favourited_by` answer of two accounts: the local `ada` and the remote `bob@social.example`.
- `reactions-pleroma.json`: a status's reaction list: `🔥` (count 2, mine) with two accounts and a custom `blobcat` with a `url` and one account.
- `scrobble.json`: the `POST /api/v1/pleroma/scrobble` answer, recorded from FedLab's Pleroma with the account trimmed: a listen with every field set and both link spellings.
- `scrobbles.json`: an account's scrobble list, recorded from FedLab's Pleroma with the accounts trimmed: the listen above, then one edited by hand to test the null and camel-case paths (null `artist`, `album`, `length` and `external_link`, only `externalLink` set).
- `scheduled-status-mastodon.json`: the answer to a post sent with `scheduled_at`, as Mastodon's `ScheduledStatus`: `id`, `scheduled_at`, `params` in Mastodon's shape (`text`, null `media_ids` and `poll`) and no media.
- `scheduled-status-pleroma.json`: the same schedule with `params` in the Pleroma shape (`status`, a null `in_reply_to_id`).
