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
        boolean isGroup
        string title
        string description
        string createdBy
        boolean onlyAdminsEdit
        boolean onlyAdminsSend
        string lastMessageText
        long lastMessageAt
    }
    CONVERSATION_MEMBER {
        string conversationId PK, FK
        string userId PK, FK
        string name
        boolean isAdmin
        int position
    }
    MESSAGE {
        string id PK
        string conversationId FK
        string senderId FK
        string body
        string status
        long createdAt
        string event
    }
```

## Firestore structure
- `users/{uid}`: public profile, plus `presence` ("online" / "away") and `lastSeen` (ms) for the presence dot
- `conversations/{conversationId}`: direct chats use the sorted user IDs joined by `_`; groups use a random ID
  and also store `isGroup: true`, `name`, `description`, `createdBy`, `createdAt`, `admins` (uid list)
  and the settings `onlyAdminsEdit` / `onlyAdminsSend`. Groups made before admins existed have no
  `admins` list; their creator counts as the admin.
  The map `typing` (uid -> ms of the last key press) drives "typing..."; an entry is removed when the message is sent
- `conversations/{conversationId}/messages/{messageId}`: the ID is created on the phone (retry-safe).
  Direct chats use `deliveredAt` / `readAt`; groups use the maps `deliveredTo` and `readBy` (uid -> ms),
  where each member may only add their own entry
- `board/{itemId}`: family board item, written by the Flutter app: `kind` (note / shopping / event), `text`,
  `members` (copied from the chat it is shared with), `conversationId`, `createdBy`, `createdByName`, `createdAt`,
  `done` (shopping) and `eventAt` (optional day of an event)

## Rules
- The UI reads only from Room; the repository syncs Firestore into Room.
- Message status: QUEUED, SENDING, SENT, DELIVERED, READ, FAILED.
- Groups: the members table (Room version 3) keeps who is in each chat and their names, so bubbles
  show the sender. A group message is Delivered when every other member has it and Read when every
  other member has read it. Groups have no presence dot; "typing..." shows when anyone else types.
- Group administration (Room version 4): the creator is the first admin. Admins add and remove
  members, make or dismiss admins, and turn on "only admins can edit group info" and "only admins
  can send messages". If the last admin leaves, the member who joined first after them takes over.
  Every change also writes a notice message with an `event` map (`type`, `actor`, `target`, `value`)
  and an English `body`; La Familia shows it translated as a centered line, other apps show the body.
  The Firestore rules check the same permissions on the server.
- Presence and typing are never stored in Room: they only mean something while online.
  Online = "online" with a heartbeat in the last 2 minutes; away = up to 10 minutes; then offline.
  "typing..." lasts 5 seconds after the last key press (see `PresenceRules`).
- The board lives only in Firestore (no Room table): La Familia sends a message to it with an explicit
  `ACTION_SEND` intent, and the Flutter app saves it. Only the person who added an item may delete it.
