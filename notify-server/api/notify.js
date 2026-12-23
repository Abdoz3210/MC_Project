// Sends a push for one new message to the other members of its chat.
// The app calls it after the message is saved: POST { conversationId, messageId }
// with "Authorization: Bearer <Firebase ID token>". Only the sender of that message,
// who must be a member of the chat, can trigger it, and only once per message.
// Needs one environment variable on Vercel: FIREBASE_SERVICE_ACCOUNT (the service account JSON).
const admin = require('firebase-admin');

if (!admin.apps.length) {
  admin.initializeApp({ credential: admin.credential.cert(JSON.parse(process.env.FIREBASE_SERVICE_ACCOUNT)) });
}

const validId = (v) => typeof v === 'string' && v.length > 0 && v.length <= 128 && !v.includes('/');

module.exports = async (req, res) => {
  if (req.method !== 'POST') return res.status(405).json({ error: 'POST only' });

  const match = /^Bearer (.+)$/.exec(req.headers.authorization || '');
  if (!match) return res.status(401).json({ error: 'no token' });
  let uid;
  try {
    uid = (await admin.auth().verifyIdToken(match[1])).uid;
  } catch (e) {
    return res.status(401).json({ error: 'bad token' });
  }

  const { conversationId, messageId } = req.body || {};
  if (!validId(conversationId) || !validId(messageId)) return res.status(400).json({ error: 'bad ids' });

  const db = admin.firestore();
  const chatRef = db.collection('conversations').doc(conversationId);
  const messageRef = chatRef.collection('messages').doc(messageId);
  const [chat, message] = await Promise.all([chatRef.get(), messageRef.get()]);
  if (!chat.exists || !message.exists) return res.status(404).json({ error: 'not found' });

  const c = chat.data();
  const m = message.data();
  const members = Array.isArray(c.members) ? c.members : [];
  if (!members.includes(uid) || m.senderId !== uid) return res.status(403).json({ error: 'not yours' });

  // Once per message, even if the phone retries.
  const first = await db.runTransaction(async (t) => {
    const fresh = await t.get(messageRef);
    if (fresh.get('notifiedAt')) return false;
    t.update(messageRef, { notifiedAt: Date.now() });
    return true;
  });
  if (!first) return res.status(200).json({ sent: 0, already: true });

  const muted = new Set(Array.isArray(c.mutedBy) ? c.mutedBy : []);
  const recipients = members.filter((id) => id !== uid && !muted.has(id));
  if (recipients.length === 0) {
    console.log('notify: nobody to tell (all muted or alone)');
    return res.status(200).json({ sent: 0 });
  }

  const users = await db.getAll(...recipients.map((id) => db.collection('users').doc(id)));
  const owners = [];
  const tokens = [];
  users.forEach((u) => (u.get('fcmTokens') || []).forEach((t) => { tokens.push(t); owners.push(u.ref); }));
  if (tokens.length === 0) {
    console.log(`notify: ${recipients.length} member(s), none with a phone registered`);
    return res.status(200).json({ sent: 0 });
  }

  const names = c.memberNames || {};
  const data = {
    conversationId,
    messageId,
    senderId: uid,
    senderName: String(names[uid] || ''),
    groupName: c.isGroup ? String(c.name || '') : '',
    isGroup: c.isGroup ? 'true' : 'false',
    kind: String(m.kind || 'TEXT'),
    body: String(m.body || '').slice(0, 300),
    durationMs: String((m.media && m.media.durationMs) || 0),
    sentAt: String(m.createdAt || Date.now()),
  };
  const result = await admin.messaging().sendEachForMulticast({ tokens, data, android: { priority: 'high', ttl: 86400000 } });

  // Forget phones that no longer exist.
  const gone = [];
  result.responses.forEach((r, i) => {
    const code = r.error && r.error.code;
    if (code === 'messaging/registration-token-not-registered' || code === 'messaging/invalid-registration-token') {
      gone.push(owners[i].update({ fcmTokens: admin.firestore.FieldValue.arrayRemove(tokens[i]) }));
    }
  });
  await Promise.all(gone);
  // Counts only: no names, ids or message text in the logs.
  console.log(`notify: ${m.kind || 'TEXT'} to ${tokens.length} phone(s), ${result.successCount} delivered, ${gone.length} old removed`);
  return res.status(200).json({ sent: result.successCount });
};
