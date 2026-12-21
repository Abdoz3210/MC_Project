# Data model

Firestore is shared in the cloud. Room is the local copy that the UI reads.

```mermaid
erDiagram
    USER ||--o{ MESSAGE : sends
    USER ||--o{ CONVERSATION_MEMBER : "is in"
    CONVERSATION ||--o{ CONVERSATION_MEMBER : has
    CONVERSATION ||--o{ MESSAGE : contains

    USER {
        string id PK
        string name
        string username
        string avatarUrl
        string status
    }
    CONVERSATION {
        string id PK
        string type
        string title
        string lastMessageText
        long lastMessageAt
    }
    CONVERSATION_MEMBER {
        string conversationId PK, FK
        string userId PK, FK
    }
    MESSAGE {
        string id PK
        string conversationId FK
        string senderId FK
        string body
        string status
        long createdAt
    }
```

## Firestore structure
- `users/{uid}`: public profile, plus `presence` ("online" / "away") and `lastSeen` (ms) for the presence dot
- `conversations/{conversationId}`: direct chats use the sorted user IDs joined by `_`; groups use a random ID.
  The map `typing` (uid -> ms of the last key press) drives "typing..."; an entry is removed when the message is sent
- `conversations/{conversationId}/messages/{messageId}`: the ID is created on the phone (retry-safe)
- `board/{itemId}`: family board item, written by the Flutter app: `kind` (note / shopping / event), `text`,
  `members` (copied from the chat it is shared with), `conversationId`, `createdBy`, `createdByName`, `createdAt`,
  `done` (shopping) and `eventAt` (optional day of an event)

## Rules
- The UI reads only from Room; the repository syncs Firestore into Room.
- Message status: QUEUED, SENDING, SENT, DELIVERED, READ, FAILED.
- Presence and typing are never stored in Room: they only mean something while online.
  Online = "online" with a heartbeat in the last 2 minutes; away = up to 10 minutes; then offline.
  "typing..." lasts 5 seconds after the last key press (see `PresenceRules`).
- The board lives only in Firestore (no Room table): La Familia sends a message to it with an explicit
  `ACTION_SEND` intent, and the Flutter app saves it. Only the person who added an item may delete it.
