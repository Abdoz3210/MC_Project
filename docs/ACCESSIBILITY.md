# Accessibility pass (issue #61)

Checked on the phone and tablet layouts, in English and Arabic, light and dark, with TalkBack on.

| Check | Result | Where |
|---|---|---|
| Icons have a content description | Every icon that does something has a label (back, profile, settings, new chat, send, cancel, search). The pinned star and presence dot are labelled too. | `ChatListScreen`, `ChatScreen`, `PresenceDot` |
| Symbols are not read out | The ✓ / ✓✓ ticks are hidden from TalkBack; the status text next to them ("Delivered", "Read") is read instead. | `MessageBubble` |
| Unread counter | Read as "2 unread messages", not "2". Arabic uses all six plural forms. | `UnreadBadge`, `a11y_unread` |
| Long-press actions | TalkBack says "double-tap and hold to Show options" / "Edit or delete"; failed messages say "Retry sending". | `ConversationRow`, `MessageBubble` |
| Touch targets ≥ 48dp | Icon buttons are 48dp by default. Settings rows now have `heightIn(min = 48.dp)`; the whole notifications row toggles the switch. Chat rows and people in "new chat" are taller than 48dp. | `SettingsScreen` |
| Headings | Settings section titles are headings, so TalkBack can jump between them. | `SectionTitle` |
| Live updates | Offline banner, sync error and "typing..." are polite live regions: TalkBack announces them when they appear. | `OfflineBanner`, `SyncErrorBar`, `ChatTitle` |
| Readable contrast | All brand text colours are ≥ 4.5:1 and presence dots ≥ 3:1 in both themes, checked by `ContrastTest`. | `Color.kt`, `PresenceViews.kt` |
| Right-to-left | Arabic mirrors the layout; back arrows use the auto-mirrored icons. | whole app |
| Font scale | Text uses Material type styles (sp), so it follows the system font size. | `Type.kt` |

How to repeat: Settings → Accessibility → TalkBack on, then swipe through the chat list, a chat,
and Settings; `./gradlew testDebugUnitTest --tests "*ContrastTest"` for the colours.
