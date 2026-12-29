package com.lafamilia.app

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.google.firebase.firestore.FirebaseFirestore
import com.lafamilia.app.agent.ChatAgent
import com.lafamilia.app.agent.ChatAiTools
import com.lafamilia.app.agent.FirebaseLlmClient
import com.lafamilia.app.data.local.MessageExtrasStore
import com.lafamilia.app.data.RoomChatRepository
import com.lafamilia.app.data.RoomGroupRepository
import com.lafamilia.app.data.auth.AuthRepository
import com.lafamilia.app.data.local.AppDatabase
import com.lafamilia.app.data.remote.FirestoreBoardFeed
import com.lafamilia.app.data.remote.FirestoreLiveStatus
import com.lafamilia.app.data.remote.FirestoreSync
import com.lafamilia.app.data.remote.MessageSender
import com.lafamilia.app.data.remote.FirestoreAvatars
import com.lafamilia.app.data.remote.MediaFiles
import com.lafamilia.app.domain.Avatars
import com.lafamilia.app.domain.BoardFeed
import com.lafamilia.app.domain.NoAvatars
import com.lafamilia.app.domain.ChatRepository
import com.lafamilia.app.domain.GroupRepository
import com.lafamilia.app.domain.LiveStatus
import com.lafamilia.app.domain.NoBoard
import com.lafamilia.app.domain.NoGroups
import com.lafamilia.app.domain.NoLiveStatus
import com.lafamilia.app.domain.SyncStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import com.lafamilia.app.push.NotifyClient
import com.lafamilia.app.push.PushTokens

/**
 * Builds and holds the shared objects. Screens ask it for a repository and never
 * know whether it is the in-memory fake or the real Room + Firestore one.
 */
object AppGraph {

    val authRepository: AuthRepository by lazy { AuthRepository() }

    lateinit var database: AppDatabase
        private set
    lateinit var messageSender: MessageSender
        private set
    lateinit var chatRepository: ChatRepository

    /** Work that must finish even after the screen that started it has closed. */
    lateinit var appScope: kotlinx.coroutines.CoroutineScope
        private set

    /** Did the last Firestore sync work? The chat list shows an error with Retry when it did not. */
    val syncStatus = SyncStatus()

    /** Presence dots and "typing..." (issue #60). Nobody is online until init() sets the real one. */
    var liveStatus: LiveStatus = NoLiveStatus
        private set

    /** Group admins, members and settings. Nothing to manage until init() sets the real one. */
    var groupRepository: GroupRepository = NoGroups
        private set

    /** Profile photos. Nobody has one until init() sets the real store. */
    var avatars: Avatars = NoAvatars
        private set

    /** The ticks next to names of people who verified their email or phone. */
    var verifiedMarks: com.lafamilia.app.domain.VerifiedMarks = com.lafamilia.app.domain.NoVerifiedMarks
        private set

    /** Family board items for the notes on top of the chat list. Empty until init() sets the real one. */
    var boardFeed: BoardFeed = NoBoard
        private set

    /** The in-app assistant (Phase 2, agentic support). Uses the same repository as the screens. */
    val chatAgent: ChatAgent by lazy { ChatAgent(chatRepository, FirebaseLlmClient(), groups = groupRepository) }

    /** Chat helpers for summaries, translation, tone rewrite, search, and voice transcription. */
    val chatAiTools: ChatAiTools by lazy { ChatAiTools(FirebaseLlmClient()) }

    /** Persisted reactions and reply quotes per message. */
    var messageExtras: MessageExtrasStore = MessageExtrasStore()
        private set

    fun init(context: Context) {
        val app = context.applicationContext
        val firestore = FirebaseFirestore.getInstance()
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        appScope = scope
        messageExtras = MessageExtrasStore(
            prefs = app.getSharedPreferences("lafamilia_extras", Context.MODE_PRIVATE),
            firestore = firestore
        )

        database = Room.databaseBuilder(app, AppDatabase::class.java, "lafamilia.db")
            .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3, AppDatabase.MIGRATION_3_4, AppDatabase.MIGRATION_4_5)
            .build()
        val mediaFiles = MediaFiles(firestore, database, java.io.File(app.filesDir, "media"))
        messageSender = MessageSender(database, firestore, mediaFiles, NotifyClient::messageSent)
        val sync = FirestoreSync(database, firestore, scope, syncStatus)
        syncStatus.onRetry { sync.restart() }
        liveStatus = FirestoreLiveStatus(firestore, { authRepository.userId }, scope)
        boardFeed = FirestoreBoardFeed(firestore) { authRepository.userId }
        groupRepository = RoomGroupRepository(database, firestore, authRepository)
        // This phone's push address follows whoever is signed in.
        com.google.firebase.auth.FirebaseAuth.getInstance().addAuthStateListener { auth ->
            auth.currentUser?.uid?.let { uid -> scope.launch { PushTokens.register(uid) } }
        }
        avatars = FirestoreAvatars(firestore, database, java.io.File(app.filesDir, "avatars"), { authRepository.userId }, scope)
        verifiedMarks = com.lafamilia.app.data.remote.FirestoreVerified(firestore, database, { authRepository.userId }, scope)
        chatRepository = RoomChatRepository(
            database = database,
            firestore = firestore,
            authRepository = authRepository,
            sync = sync,
            workManager = WorkManager.getInstance(app),
            prefs = app.getSharedPreferences("lafamilia_sync", Context.MODE_PRIVATE),
            scope = scope,
            mediaFiles = mediaFiles
        )
    }
}
