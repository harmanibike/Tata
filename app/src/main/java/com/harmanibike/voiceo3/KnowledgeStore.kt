package com.harmanibike.voiceo3

import android.content.ContentValues
import android.content.Context
import net.zetetic.database.sqlcipher.SQLiteDatabase
import net.zetetic.database.sqlcipher.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject

data class ChatSession(val id: Long, val title: String, val updatedAt: Long)

data class KnowledgeEntry(
    val question: String,
    val keywords: List<String>,
    val answer: String,
    val source: String = ""
)

data class MasterKnowledgeItem(
    val question: String,
    val keywords: List<String>,
    val answer: String,
    val source: String,
    val category: String,
    val origin: String = MasterDatabaseOrigin.TATA_OFFICIAL.wireValue,
    val publisherName: String = "Tata AI",
    val verificationStatus: String = MasterVerificationStatus.UNVERIFIED.wireValue,
    val verifiedBy: String = "",
    val verifiedAt: Long = 0L,
    val sourceUrl: String = ""
)

data class KnowledgeRevision(val id: Long, val knowledgeId: Long, val question: String, val keywords: String, val answer: String, val revisionType: String, val createdAt: Long)

data class NewsSource(
    val id: Long,
    val name: String,
    val feedUrl: String,
    val enabled: Boolean
)

data class LearningRecord(
    val id: Long,
    val question: String,
    val correction: String,
    val source: String,
    val status: String,
    val createdAt: Long,
    val trainingConsent: Boolean = false,
    val trainingConsentAt: Long = 0L
)

data class AssistantCapability(
    val key: String,
    val displayName: String,
    val description: String,
    val version: Int,
    val enabled: Boolean
)

/**
 * Penyimpanan lokal baru Tata AI.
 * Database dibuat bersih pada instalasi baru; data contoh/JSON lama tidak dimigrasikan.
 */
class KnowledgeStore private constructor(
    context: Context,
    private val securityBootstrap: DatabaseSecurityBootstrap
) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    securityBootstrap.passphrase,
    null,
    DATABASE_VERSION,
    0,
    null,
    null,
    true
) {
    constructor(context: Context) : this(
        context.applicationContext,
        DatabaseSecurity.prepare(context.applicationContext)
    )

    init {
        // Keep any legacy JSON file untouched; never import or delete user data automatically.
        val db = writableDatabase
        migrateLegacyDatabaseIfNeeded(db, securityBootstrap.legacyDatabase)
        ensureDefaultCapabilities()
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        // Clear sensitive SQLite/SQLCipher working memory and overwrite deleted database cells.
        // PRAGMA statements can return result rows. SQLCipher's execSQL rejects
        // row-producing statements, so consume them through rawQuery instead.
        db.rawQuery("PRAGMA cipher_memory_security = ON", null).use { }
        db.rawQuery("PRAGMA secure_delete = ON", null).use { }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE knowledge (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                question TEXT NOT NULL,
                keywords TEXT NOT NULL DEFAULT '',
                answer TEXT NOT NULL,
                source TEXT NOT NULL DEFAULT '',
                created_at INTEGER NOT NULL
            )""".trimIndent()
        )
        createChatSessionTables(db)
        db.execSQL(
            """CREATE TABLE chat_messages (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                role TEXT NOT NULL,
                message TEXT NOT NULL,
                created_at INTEGER NOT NULL,
                session_id INTEGER NOT NULL DEFAULT 1
            )""".trimIndent()
        )
        db.execSQL("CREATE TABLE master_knowledge (id INTEGER PRIMARY KEY AUTOINCREMENT, question TEXT NOT NULL, keywords TEXT NOT NULL DEFAULT '', answer TEXT NOT NULL, source TEXT NOT NULL, category TEXT NOT NULL DEFAULT 'umum', pack_version INTEGER NOT NULL DEFAULT 1, origin TEXT NOT NULL DEFAULT 'tata_official', publisher_name TEXT NOT NULL DEFAULT 'Tata AI', verification_status TEXT NOT NULL DEFAULT 'unverified', verified_by TEXT NOT NULL DEFAULT '', verified_at INTEGER NOT NULL DEFAULT 0, source_url TEXT NOT NULL DEFAULT '', UNIQUE(question, pack_version))")
        db.execSQL("CREATE INDEX idx_master_knowledge_question ON master_knowledge(question)")
        db.execSQL("CREATE INDEX idx_knowledge_question ON knowledge(question)")
        db.execSQL("CREATE INDEX idx_chat_created ON chat_messages(created_at)")
        db.execSQL("CREATE INDEX idx_chat_session ON chat_messages(session_id, id)")
        db.execSQL(
            """CREATE TABLE app_settings (
                setting_key TEXT PRIMARY KEY,
                setting_value TEXT NOT NULL
            )""".trimIndent()
        )
        createDynamicCapabilityTables(db)
        createLearningTable(db)
        createKnowledgeRevisionTable(db)
        createSecurityMetaTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Migrasi bersifat aditif: seluruh pengetahuan dan riwayat lama tetap dipertahankan.
        if (oldVersion < 2) createDynamicCapabilityTables(db)
        if (oldVersion < 3) createLearningTable(db)
        if (oldVersion < 4) createKnowledgeRevisionTable(db)
        if (oldVersion < 5) insertDefaultNewsSources(db)
        if (oldVersion < 6) createSecurityMetaTable(db)
        if (oldVersion < 7) db.execSQL("ALTER TABLE knowledge ADD COLUMN source TEXT NOT NULL DEFAULT ''")
        // Versions before 3 create the table with the current schema above; only existing
        // Learning Lab tables from versions 3 through 7 need these additive columns.
        if (shouldAddLearningConsentColumns(oldVersion)) {
            db.execSQL("ALTER TABLE learning_records ADD COLUMN training_consent INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE learning_records ADD COLUMN training_consent_at INTEGER NOT NULL DEFAULT 0")
        }
        if (oldVersion < 9) migrateChatSessions(db)
        if (oldVersion < 10) {
            db.execSQL("CREATE TABLE IF NOT EXISTS master_knowledge (id INTEGER PRIMARY KEY AUTOINCREMENT, question TEXT NOT NULL, keywords TEXT NOT NULL DEFAULT '', answer TEXT NOT NULL, source TEXT NOT NULL, category TEXT NOT NULL DEFAULT 'umum', pack_version INTEGER NOT NULL DEFAULT 1, UNIQUE(question, pack_version))")
            db.execSQL("CREATE INDEX IF NOT EXISTS idx_master_knowledge_question ON master_knowledge(question)")
        }
        if (oldVersion < 11) {
            db.execSQL("ALTER TABLE master_knowledge ADD COLUMN origin TEXT NOT NULL DEFAULT 'tata_official'")
            db.execSQL("ALTER TABLE master_knowledge ADD COLUMN publisher_name TEXT NOT NULL DEFAULT 'Tata AI'")
            db.execSQL("ALTER TABLE master_knowledge ADD COLUMN verification_status TEXT NOT NULL DEFAULT 'unverified'")
            db.execSQL("ALTER TABLE master_knowledge ADD COLUMN verified_by TEXT NOT NULL DEFAULT ''")
            db.execSQL("ALTER TABLE master_knowledge ADD COLUMN verified_at INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE master_knowledge ADD COLUMN source_url TEXT NOT NULL DEFAULT ''")
        }
    }

    private fun createChatSessionTables(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE chat_sessions (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL DEFAULT 'Percakapan baru',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )""".trimIndent()
        )
        val now = System.currentTimeMillis()
        db.execSQL(
            "INSERT INTO chat_sessions(id, title, created_at, updated_at) VALUES(1, ?, ?, ?)",
            arrayOf("Percakapan baru", now, now)
        )
    }

    private fun migrateChatSessions(db: SQLiteDatabase) {
        createChatSessionTables(db)
        db.execSQL("ALTER TABLE chat_messages ADD COLUMN session_id INTEGER NOT NULL DEFAULT 1")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_chat_session ON chat_messages(session_id, id)")
        db.rawQuery("SELECT MIN(created_at), MAX(created_at) FROM chat_messages", null).use { cursor ->
            if (cursor.moveToFirst() && !cursor.isNull(0)) {
                val firstAt = cursor.getLong(0)
                val lastAt = cursor.getLong(1)
                db.execSQL(
                    "UPDATE chat_sessions SET title=?, created_at=?, updated_at=? WHERE id=1",
                    arrayOf("Riwayat sebelumnya", firstAt, lastAt)
                )
                db.execSQL(
                    """UPDATE chat_sessions
                       SET title=COALESCE((SELECT substr(message, 1, 64) FROM chat_messages
                           WHERE session_id=1 AND role IN ('Anda','user') ORDER BY id ASC LIMIT 1), title)
                       WHERE id=1"""
                )
            }
        }
    }

    private fun createSecurityMetaTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS security_meta (meta_key TEXT PRIMARY KEY, meta_value TEXT NOT NULL)")
    }

    /** Copy old plain SQLite rows into the encrypted database in one transaction. */
    private fun migrateLegacyDatabaseIfNeeded(db: SQLiteDatabase, legacyFile: java.io.File?) {
        if (legacyFile == null || !legacyFile.exists()) return

        val completed = db.rawQuery(
            "SELECT meta_value FROM security_meta WHERE meta_key=?",
            arrayOf("plaintext_migration_v1")
        ).use { it.moveToFirst() && it.getString(0) == "complete" }
        if (completed) {
            deleteLegacyDatabaseFiles(legacyFile)
            return
        }

        val path = legacyFile.absolutePath.replace("'", "''")
        db.execSQL("ATTACH DATABASE '$path' AS legacy KEY ''")
        try {
            db.beginTransaction()
            try {
                val tables = listOf(
                    "knowledge", "chat_sessions", "chat_messages", "app_settings",
                    "assistant_capabilities", "news_sources",
                    "learning_records", "knowledge_revisions"
                )
                tables.forEach { table ->
                    val sourceColumns = tableColumns(db, "legacy", table)
                    val targetColumns = tableColumns(db, "main", table)
                    val common = sourceColumns.filter { it in targetColumns }
                    if (common.isNotEmpty()) {
                        val columns = common.joinToString(", ") { "\"$it\"" }
                        db.execSQL(
                            "INSERT OR REPLACE INTO main.\"$table\" ($columns) " +
                                "SELECT $columns FROM legacy.\"$table\""
                        )
                    }
                }
                db.execSQL(
                    "INSERT OR REPLACE INTO security_meta(meta_key, meta_value) VALUES(?, ?)",
                    arrayOf("plaintext_migration_v1", "complete")
                )
                db.setTransactionSuccessful()
            } finally {
                db.endTransaction()
            }
        } finally {
            db.execSQL("DETACH DATABASE legacy")
        }
        deleteLegacyDatabaseFiles(legacyFile)
    }

    private fun tableColumns(db: SQLiteDatabase, schema: String, table: String): Set<String> {
        val columns = linkedSetOf<String>()
        db.rawQuery("PRAGMA $schema.table_info('$table')", null).use { cursor ->
            while (cursor.moveToNext()) columns += cursor.getString(1)
        }
        return columns
    }

    private fun deleteLegacyDatabaseFiles(legacyFile: java.io.File) {
        listOf(legacyFile, java.io.File(legacyFile.path + "-wal"), java.io.File(legacyFile.path + "-shm"))
            .forEach { file ->
                check(!file.exists() || file.delete()) {
                    "Migrasi selesai, tetapi salinan database lama belum dapat dihapus."
                }
            }
    }

    private fun createKnowledgeRevisionTable(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS knowledge_revisions (id INTEGER PRIMARY KEY AUTOINCREMENT, knowledge_id INTEGER NOT NULL, question TEXT NOT NULL, keywords TEXT NOT NULL DEFAULT '', answer TEXT NOT NULL, revision_type TEXT NOT NULL, created_at INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_knowledge_revisions_created ON knowledge_revisions(created_at DESC)")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_knowledge_revisions_item ON knowledge_revisions(knowledge_id, created_at DESC)")
    }

    private fun createLearningTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS learning_records (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                question TEXT NOT NULL,
                correction TEXT NOT NULL,
                source TEXT NOT NULL DEFAULT '',
                status TEXT NOT NULL DEFAULT 'perlu_ditinjau',
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL,
                training_consent INTEGER NOT NULL DEFAULT 0,
                training_consent_at INTEGER NOT NULL DEFAULT 0
            )""".trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_learning_created ON learning_records(created_at DESC)")
    }

    private fun createDynamicCapabilityTables(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS assistant_capabilities (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                capability_key TEXT NOT NULL UNIQUE,
                display_name TEXT NOT NULL,
                description TEXT NOT NULL DEFAULT '',
                version INTEGER NOT NULL DEFAULT 1,
                enabled INTEGER NOT NULL DEFAULT 1,
                config_json TEXT NOT NULL DEFAULT '{}',
                updated_at INTEGER NOT NULL
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS news_sources (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                feed_url TEXT NOT NULL UNIQUE,
                enabled INTEGER NOT NULL DEFAULT 1,
                created_at INTEGER NOT NULL
            )""".trimIndent()
        )
        db.execSQL(
            "INSERT OR IGNORE INTO assistant_capabilities " +
                "(capability_key, display_name, description, version, enabled, config_json, updated_at) " +
                "VALUES ('news_reader', 'Pembaca berita', 'Mengambil dan membacakan berita dari sumber RSS yang diaktifkan.', 1, 1, '{}', ?)",
            arrayOf(System.currentTimeMillis())
        )
        insertDefaultNewsSources(db)
    }

    /** Seed only missing defaults; never overwrites or disables sources configured by the user. */
    private fun insertDefaultNewsSources(db: SQLiteDatabase) {
        val defaults = listOf(
            "ANTARA" to "https://www.antaranews.com/rss/terkini.xml",
            "CNA Indonesia" to "https://www.cna.id/api/v1/rss-outbound-feed?_format=xml",
            "CNN Indonesia" to "https://www.cnnindonesia.com/rss",
            "CNN Indonesia" to "https://www.cnnindonesia.com/nasional/rss"
        )
        defaults.forEach { (name, url) ->
            db.execSQL(
                "INSERT OR IGNORE INTO news_sources (name, feed_url, enabled, created_at) VALUES (?, ?, 1, ?)",
                arrayOf(name, url, System.currentTimeMillis())
            )
        }
    }

    @Synchronized
    private fun ensureDefaultCapabilities() {
        val defaults = listOf(
            Triple("self_identity", "Identitas Tata", "Tata AI adalah asisten digital Android berbasis Kotlin. AI berarti Artificial Intelligence atau kecerdasan buatan."),
            Triple("emotional_intelligence", "Kecerdasan emosional", "Mengenali petunjuk emosi dari teks seperti sedih, senang, marah, cemas, kecewa, dan kesepian; merespons dengan empati tanpa menghakimi."),
            Triple("offline_conversation", "Percakapan offline", "Percakapan lokal berbasis pola dan pengetahuan yang disimpan pengguna; bukan model bahasa generatif."),
            Triple("temporary_research", "Riset sementara", "Membuka pencarian internet atau AI lain secara manual dan merangkum teks tempelan sementara tanpa menyimpannya."),
            Triple("local_reasoning", "Penalaran hitung lokal", "Menghitung ekspresi aritmetika dasar secara lokal dari script aplikasi, tanpa API dan tanpa menyimpan hasil ke database."),
            Triple("local_llm", "Model bahasa generatif lokal", "Menjalankan percakapan terbuka menggunakan model GGUF yang dipilih pengguna dan diproses langsung di perangkat melalui llama.cpp; tidak memakai API AI eksternal.")
        )
        val db = writableDatabase
        defaults.forEach { (key, name, description) ->
            val values = ContentValues().apply {
                put("capability_key", key)
                put("display_name", name)
                put("description", description)
                put("version", 1)
                put("enabled", 1)
                put("config_json", "{}")
                put("updated_at", System.currentTimeMillis())
            }
            db.insertWithOnConflict("assistant_capabilities", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    @Synchronized
    fun getAssistantCapabilities(): List<AssistantCapability> {
        val items = mutableListOf<AssistantCapability>()
        readableDatabase.rawQuery(
            "SELECT capability_key, display_name, description, version, enabled FROM assistant_capabilities ORDER BY id ASC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                items += AssistantCapability(
                    cursor.getString(0), cursor.getString(1), cursor.getString(2),
                    cursor.getInt(3), cursor.getInt(4) == 1
                )
            }
        }
        return items
    }

    @Synchronized
    fun updateCapabilityDescription(key: String, description: String) {
        require(description.isNotBlank()) { "Deskripsi kemampuan tidak boleh kosong." }
        val currentVersion = readableDatabase.rawQuery(
            "SELECT version FROM assistant_capabilities WHERE capability_key=?",
            arrayOf(key)
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getInt(0) else 0 }
        val values = ContentValues().apply {
            put("description", description.trim())
            put("version", currentVersion + 1)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("assistant_capabilities", values, "capability_key=?", arrayOf(key))
    }

    @Synchronized
    fun getAll(): List<KnowledgeEntry> {
        val result = mutableListOf<KnowledgeEntry>()
        readableDatabase.rawQuery(
            "SELECT question, keywords, answer, source FROM knowledge ORDER BY id ASC", null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result += KnowledgeEntry(
                    cursor.getString(0),
                    cursor.getString(1).split("|").filter { it.isNotBlank() },
                    cursor.getString(2),
                    cursor.getString(3)
                )
            }
        }
        return result
    }

    @Synchronized
    fun search(query: String): String? =
        searchRelevant(query, 1).firstOrNull()?.answer

    /**
     * Returns only sufficiently supported matches from approved active knowledge.
     * Pending/rejected Learning Lab records are stored elsewhere and are never searched here.
     */
    @Synchronized
    fun searchRelevant(query: String, limit: Int = 3): List<KnowledgeEntry> {
        // Pengetahuan pribadi yang disetujui mengungguli entri Master dengan pertanyaan sama.
        val combined = (getAll() + getMasterKnowledge()).distinctBy {
            normalize(it.question)
        }
        return KnowledgeMatcher.rank(query, combined, limit).map { it.entry }
    }

    @Synchronized
    fun seedMasterKnowledge(items: List<MasterKnowledgeItem>, packVersion: Int): Int {
        require(packVersion > 0)
        val db = writableDatabase
        db.beginTransaction()
        try {
            var inserted = 0
            items.forEach { item ->
                if (item.question.isBlank() || item.answer.isBlank()) return@forEach
                val values = ContentValues().apply {
                    put("question", item.question.trim())
                    put("keywords", item.keywords.joinToString("|") { it.trim() }.trim('|'))
                    put("answer", item.answer.trim())
                    put("source", item.source.trim().take(1000))
                    put("category", item.category.trim().ifBlank { "umum" })
                    put("pack_version", packVersion)
                    put("origin", item.origin)
                    put("publisher_name", item.publisherName)
                    put("verification_status", item.verificationStatus)
                    put("verified_by", item.verifiedBy)
                    put("verified_at", item.verifiedAt)
                    put("source_url", item.sourceUrl)
                }
                val row = db.insertWithOnConflict(
                    "master_knowledge", null, values, SQLiteDatabase.CONFLICT_IGNORE
                )
                if (row != -1L) inserted++
            }
            db.setTransactionSuccessful()
            return inserted
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun getMasterKnowledge(): List<KnowledgeEntry> {
        val result = mutableListOf<KnowledgeEntry>()
        val seenQuestions = HashSet<String>()
        // For legacy duplicates, prefer the existing Verified entry first.
        readableDatabase.rawQuery(
            """SELECT question, keywords, answer, source
               FROM master_knowledge
               WHERE verification_status <> 'rejected'
               ORDER BY CASE verification_status
                   WHEN 'verified' THEN 0
                   WHEN 'reviewed' THEN 1
                   WHEN 'unverified' THEN 2
                   ELSE 3 END ASC, id ASC""", null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val question = cursor.getString(0)
                val identity = normalize(question)
                if (identity.isNotBlank() && seenQuestions.add(identity)) {
                    result += KnowledgeEntry(
                        question,
                        cursor.getString(1).split("|").filter { it.isNotBlank() },
                        cursor.getString(2),
                        cursor.getString(3)
                    )
                }
            }
        }
        return result
    }

    /** Ekspor Master beserta asal penerbit dan metadata verifikasi setiap entri. */
    @Synchronized
    fun getMasterKnowledgeTransferRecords(): List<MasterDatabaseTransferRecord> {
        val records = mutableListOf<MasterDatabaseTransferRecord>()
        readableDatabase.rawQuery(
            """SELECT question, keywords, answer, source, category, verification_status,
                      verified_by, verified_at, source_url
               FROM master_knowledge ORDER BY id ASC""", null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                records += MasterDatabaseTransferRecord(
                    question = cursor.getString(0),
                    keywords = cursor.getString(1).split("|").filter { it.isNotBlank() },
                    answer = cursor.getString(2),
                    source = cursor.getString(3),
                    category = cursor.getString(4),
                    verificationStatus = MasterVerificationStatus.fromWire(cursor.getString(5)),
                    verifiedBy = cursor.getString(6),
                    verifiedAt = cursor.getLong(7),
                    sourceUrl = cursor.getString(8)
                )
            }
        }
        return records
    }

    /** Impor hanya menambah entri baru; tidak menimpa data lama dan tidak mengubah data personal. */
    @Synchronized
    fun importMasterKnowledgeTransfer(preview: MasterDatabaseImportPreview): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            var inserted = 0
            // Never clear or replace existing master/personal databases during import.
            // Existing entries always win on duplicate questions; verified legacy entries
            // remain the preferred answer in getMasterKnowledge().
            val existingQuestions = HashSet<String>()
            db.rawQuery("SELECT question FROM master_knowledge", null).use { cursor ->
                while (cursor.moveToNext()) {
                    val identity = normalize(cursor.getString(0))
                    if (identity.isNotBlank()) existingQuestions += identity
                }
            }
            preview.records.forEach { record ->
                val identity = normalize(record.question)
                if (identity.isBlank() || !existingQuestions.add(identity)) {
                    return@forEach
                }
                val officialTrusted = preview.declaredOrigin == MasterDatabaseOrigin.TATA_OFFICIAL &&
                    preview.publisherAuthenticityVerified
                val origin = if (preview.declaredOrigin == MasterDatabaseOrigin.TATA_OFFICIAL && !officialTrusted) {
                    MasterDatabaseOrigin.UNKNOWN.wireValue
                } else preview.declaredOrigin.wireValue
                val status = if (preview.declaredOrigin == MasterDatabaseOrigin.TATA_OFFICIAL && !officialTrusted) {
                    MasterVerificationStatus.UNVERIFIED.wireValue
                } else record.verificationStatus.wireValue
                val values = ContentValues().apply {
                    put("question", record.question.trim())
                    put("keywords", record.keywords.joinToString("|"))
                    put("answer", record.answer.trim())
                    put("source", record.source.take(1000))
                    put("category", record.category.ifBlank { "umum" })
                    put("pack_version", 1)
                    put("origin", origin)
                    put("publisher_name", preview.publisherName.take(120))
                    put("verification_status", status)
                    put("verified_by", record.verifiedBy.take(120))
                    put("verified_at", record.verifiedAt)
                    put("source_url", record.sourceUrl.take(2000))
                }
                if (db.insertWithOnConflict("master_knowledge", null, values, SQLiteDatabase.CONFLICT_IGNORE) != -1L) {
                    inserted++
                }
            }
            db.setTransactionSuccessful()
            return inserted
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun getMasterKnowledgeCount(): Int =
        readableDatabase.rawQuery("SELECT COUNT(*) FROM master_knowledge", null).use {
            if (it.moveToFirst()) it.getInt(0) else 0
        }

    /** Menghapus Master Database saja. Pengetahuan pribadi, Learning Lab, chat, dan pengaturan tetap utuh. */
    @Synchronized
    fun clearMasterKnowledge(): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val count = getMasterKnowledgeCount()
            db.delete("master_knowledge", null, null)
            // Marker seed sengaja dipertahankan agar data yang dihapus tidak muncul kembali otomatis.
            db.setTransactionSuccessful()
            return count
        } finally {
            db.endTransaction()
        }
    }

    /** Mengganti seluruh Master Database secara atomik dengan snapshot APK yang dipilih. */
    @Synchronized
    fun replaceMasterKnowledge(items: List<MasterKnowledgeItem>, packVersion: Int): Int {
        require(packVersion > 0)
        require(items.all { it.question.isNotBlank() && it.answer.isNotBlank() })
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("master_knowledge", null, null)
            var inserted = 0
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("question", item.question.trim())
                    put("keywords", item.keywords.joinToString("|") { it.trim() }.trim('|'))
                    put("answer", item.answer.trim())
                    put("source", item.source.trim().take(1000))
                    put("category", item.category.trim().ifBlank { "umum" })
                    put("pack_version", packVersion)
                }
                if (db.insertOrThrow("master_knowledge", null, values) != -1L) inserted++
            }
            db.setTransactionSuccessful()
            return inserted
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun findKnowledgeByQuestion(question: String): List<KnowledgeEntry> {
        val target = normalize(question)
        if (target.isBlank()) return emptyList()
        return getAll().filter { normalize(it.question) == target }
    }

    /**
     * Finds likely topic duplicates without changing or merging any approved entry.
     * A conservative token-overlap threshold is used only to warn the reviewer.
     */
    @Synchronized
    fun findSimilarKnowledge(question: String, keywords: List<String>, limit: Int = 5): List<KnowledgeEntry> {
        val incoming = (normalize(question).split(" ") + keywords.map { normalize(it) })
            .filter { it.length >= 3 }
            .toSet()
        if (incoming.size < 2) return emptyList()
        return getAll().mapNotNull { entry ->
            if (normalize(entry.question) == normalize(question)) return@mapNotNull null
            val existing = (normalize(entry.question).split(" ") + entry.keywords.map { normalize(it) })
                .filter { it.length >= 3 }
                .toSet()
            val shared = incoming.intersect(existing).size
            val union = incoming.union(existing).size.coerceAtLeast(1)
            val score = shared.toDouble() / union
            if (shared >= 2 && score >= 0.35) score to entry else null
        }.sortedByDescending { it.first }.take(limit).map { it.second }
    }

    @Synchronized
    fun add(question: String, keywords: List<String>, answer: String, source: String = "") {
        val values = ContentValues().apply {
            put("question", question.trim())
            put("keywords", keywords.joinToString("|") { it.trim() }.trim('|'))
            put("answer", answer.trim())
            put("source", source.trim().take(1000))
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertOrThrow("knowledge", null, values)
    }

    /**
     * Atomically adds an approved Learning Lab correction to active knowledge
     * and marks its source record as applied. A failed status transition rolls
     * back the knowledge insert so the two stores cannot drift apart.
     */
    @Synchronized
    fun activateLearningRecord(
        learningRecordId: Long,
        question: String,
        keywords: List<String>,
        answer: String,
        source: String = ""
    ): Boolean {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val currentStatus = db.rawQuery(
                "SELECT status FROM learning_records WHERE id=?",
                arrayOf(learningRecordId.toString())
            ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                ?: return false
            if (!LearningStatusPolicy.canTransition(currentStatus, "diterapkan")) return false

            val values = ContentValues().apply {
                put("question", question.trim())
                put("keywords", keywords.joinToString("|") { it.trim() }.trim('|'))
                put("answer", answer.trim())
                put("source", source.trim().take(1000))
                put("created_at", System.currentTimeMillis())
            }
            db.insertOrThrow("knowledge", null, values)

            val statusValues = ContentValues().apply {
                put("status", "diterapkan")
                put("updated_at", System.currentTimeMillis())
            }
            val changed = db.update(
                "learning_records", statusValues, "id=? AND status=?",
                arrayOf(learningRecordId.toString(), currentStatus)
            )
            if (changed != 1) return false

            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun update(index: Int, question: String, keywords: List<String>, answer: String) {
        val id = getIdAt(index) ?: return
        val db = writableDatabase
        val previous = getKnowledgeSnapshot(id) ?: return
        val nextQuestion = question.trim()
        val nextKeywords = keywords.joinToString("|") { it.trim() }.trim('|')
        val nextAnswer = answer.trim()
        if (previous.question != nextQuestion || previous.keywords != nextKeywords || previous.answer != nextAnswer) {
            saveKnowledgeRevision(db, id, previous.question, previous.keywords, previous.answer, "sebelum_diedit")
        }
        val values = ContentValues().apply {
            put("question", nextQuestion)
            put("keywords", nextKeywords)
            put("answer", nextAnswer)
        }
        db.update("knowledge", values, "id=?", arrayOf(id.toString()))
    }

    @Synchronized
    fun delete(index: Int) {
        val id = getIdAt(index) ?: return
        val db = writableDatabase
        val previous = getKnowledgeSnapshot(id) ?: return
        saveKnowledgeRevision(db, id, previous.question, previous.keywords, previous.answer, "sebelum_dihapus")
        db.delete("knowledge", "id=?", arrayOf(id.toString()))
    }

    private data class KnowledgeSnapshot(val question: String, val keywords: String, val answer: String)

    private fun getKnowledgeSnapshot(id: Long): KnowledgeSnapshot? =
        readableDatabase.rawQuery("SELECT question, keywords, answer FROM knowledge WHERE id=?", arrayOf(id.toString())).use { cursor ->
            if (cursor.moveToFirst()) KnowledgeSnapshot(cursor.getString(0), cursor.getString(1), cursor.getString(2)) else null
        }

    private fun saveKnowledgeRevision(db: SQLiteDatabase, knowledgeId: Long, question: String, keywords: String, answer: String, type: String) {
        val values = ContentValues().apply {
            put("knowledge_id", knowledgeId); put("question", question); put("keywords", keywords)
            put("answer", answer); put("revision_type", type); put("created_at", System.currentTimeMillis())
        }
        db.insertOrThrow("knowledge_revisions", null, values)
    }

    @Synchronized
    fun getKnowledgeRevisions(): List<KnowledgeRevision> {
        val result = mutableListOf<KnowledgeRevision>()
        readableDatabase.rawQuery("SELECT id, knowledge_id, question, keywords, answer, revision_type, created_at FROM knowledge_revisions ORDER BY created_at DESC, id DESC", null).use { cursor ->
            while (cursor.moveToNext()) result += KnowledgeRevision(cursor.getLong(0), cursor.getLong(1), cursor.getString(2), cursor.getString(3), cursor.getString(4), cursor.getString(5), cursor.getLong(6))
        }
        return result
    }

    @Synchronized
    fun restoreKnowledgeRevision(revisionId: Long): Boolean {
        val revision = getKnowledgeRevisions().firstOrNull { it.id == revisionId } ?: return false
        val db = writableDatabase
        db.beginTransaction()
        try {
            val current = getKnowledgeSnapshot(revision.knowledgeId)
            if (current != null) {
                saveKnowledgeRevision(db, revision.knowledgeId, current.question, current.keywords, current.answer, "sebelum_pemulihan")
                val values = ContentValues().apply { put("question", revision.question); put("keywords", revision.keywords); put("answer", revision.answer) }
                db.update("knowledge", values, "id=?", arrayOf(revision.knowledgeId.toString()))
            } else {
                val values = ContentValues().apply {
                    put("question", revision.question); put("keywords", revision.keywords); put("answer", revision.answer)
                    put("created_at", System.currentTimeMillis())
                }
                db.insertOrThrow("knowledge", null, values)
            }
            db.setTransactionSuccessful()
            return true
        } finally {
            db.endTransaction()
        }
    }

    /** Catatan koreksi hanya dibuat setelah pengguna menekan Simpan di Learning Lab. */
    @Synchronized
    fun addLearningRecord(question: String, correction: String, source: String = ""): Long {
        require(question.isNotBlank() && correction.isNotBlank()) { "Pertanyaan dan koreksi wajib diisi." }
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("question", question.trim().take(2000))
            put("correction", correction.trim().take(6000))
            put("source", source.trim().take(1000))
            put("status", "perlu_ditinjau")
            put("created_at", now)
            put("updated_at", now)
        }
        return writableDatabase.insertOrThrow("learning_records", null, values)
    }

    @Synchronized
    fun getLearningRecords(): List<LearningRecord> {
        val records = mutableListOf<LearningRecord>()
        readableDatabase.rawQuery(
            "SELECT id, question, correction, source, status, created_at, training_consent, training_consent_at FROM learning_records ORDER BY id DESC", null
        ).use { cursor ->
            while (cursor.moveToNext()) records += LearningRecord(
                cursor.getLong(0), cursor.getString(1), cursor.getString(2),
                cursor.getString(3), cursor.getString(4), cursor.getLong(5),
                cursor.getInt(6) == 1, cursor.getLong(7)
            )
        }
        return records
    }

    /**
     * Menggabungkan catatan impor tanpa menimpa data lama. Duplikat identik dilewati;
     * konflik tetap menjadi catatan terpisah berstatus perlu ditinjau.
     */
    @Synchronized
    fun mergeLearningRecords(records: List<TransferLearningRecord>): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val known = getLearningRecords()
                .map { LearningLabTransfer.fingerprint(it.question, it.correction) }
                .toMutableSet()
            var inserted = 0
            records.forEach { record ->
                val fingerprint = LearningLabTransfer.fingerprint(record)
                if (known.add(fingerprint)) {
                    val now = System.currentTimeMillis()
                    val values = ContentValues().apply {
                        put("question", record.question.trim().take(2000))
                        put("correction", record.correction.trim().take(6000))
                        put("source", record.source.trim().take(1000))
                        put("status", "perlu_ditinjau")
                        put("created_at", record.createdAt.takeIf { it > 0L } ?: now)
                        put("updated_at", now)
                    }
                    db.insertOrThrow("learning_records", null, values)
                    inserted++
                }
            }
            db.setTransactionSuccessful()
            return inserted
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun updateLearningRecord(id: Long, question: String, correction: String, source: String) {
        require(question.isNotBlank() && correction.isNotBlank()) { "Pertanyaan dan koreksi wajib diisi." }
        val nextQuestion = question.trim().take(2000)
        val nextCorrection = correction.trim().take(6000)
        val nextSource = source.trim().take(1000)
        val previous = readableDatabase.rawQuery(
            "SELECT question, correction, source FROM learning_records WHERE id=?",
            arrayOf(id.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) Triple(cursor.getString(0), cursor.getString(1), cursor.getString(2)) else null
        } ?: return
        val changed = previous.first != nextQuestion ||
            previous.second != nextCorrection || previous.third != nextSource
        val values = ContentValues().apply {
            put("question", nextQuestion)
            put("correction", nextCorrection)
            put("source", nextSource)
            // Setiap perubahan isi membatalkan persetujuan/pengujian sebelumnya.
            if (changed) {
                put("status", "perlu_ditinjau")
                put("training_consent", 0)
                put("training_consent_at", 0L)
            }
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.update("learning_records", values, "id=?", arrayOf(id.toString()))
    }

    /**
     * Apply only an allowed status transition. The old status is included in the
     * UPDATE predicate so a stale review screen cannot overwrite a newer decision.
     */
    @Synchronized
    fun updateLearningStatus(id: Long, status: String): Boolean {
        val current = readableDatabase.rawQuery(
            "SELECT status FROM learning_records WHERE id=?",
            arrayOf(id.toString())
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null } ?: return false
        if (!LearningStatusPolicy.canTransition(current, status)) return false

        val values = ContentValues().apply {
            put("status", status)
            if (!LearningTrainingConsentPolicy.canGrant(status)) {
                put("training_consent", 0)
                put("training_consent_at", 0L)
            }
            put("updated_at", System.currentTimeMillis())
        }
        return writableDatabase.update(
            "learning_records", values, "id=? AND status=?",
            arrayOf(id.toString(), current)
        ) == 1
    }

    /** Persetujuan pelatihan dicatat per catatan dan dapat dicabut kapan saja. */
    @Synchronized
    fun setLearningTrainingConsent(id: Long, granted: Boolean): Boolean {
        val status = readableDatabase.rawQuery(
            "SELECT status FROM learning_records WHERE id=?", arrayOf(id.toString())
        ).use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null } ?: return false
        if (granted && !LearningTrainingConsentPolicy.canGrant(status)) return false
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("training_consent", if (granted) 1 else 0)
            put("training_consent_at", if (granted) now else 0L)
            put("updated_at", now)
        }
        return writableDatabase.update("learning_records", values, "id=?", arrayOf(id.toString())) == 1
    }

    @Synchronized
    fun deleteLearningRecord(id: Long) {
        writableDatabase.delete("learning_records", "id=?", arrayOf(id.toString()))
    }

    @Synchronized
    fun getLearningRecordCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM learning_records", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    @Synchronized
    fun getSetting(key: String): String? {
        readableDatabase.rawQuery(
            "SELECT setting_value FROM app_settings WHERE setting_key=?", arrayOf(key)
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }

    @Synchronized
    fun setSetting(key: String, value: String) {
        val values = ContentValues().apply {
            put("setting_key", key)
            put("setting_value", value)
        }
        writableDatabase.insertWithOnConflict(
            "app_settings", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    @Synchronized
    fun getKnowledgeCount(): Int {
        readableDatabase.rawQuery("SELECT COUNT(*) FROM knowledge", null).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    /** Menghapus hanya pengetahuan yang dipelajari; riwayat chat dan pengaturan tidak disentuh. */
    @Synchronized
    fun getLearnedDataCount(): Int {
        val db = readableDatabase
        fun countRows(table: String): Int =
            db.rawQuery("SELECT COUNT(*) FROM $table", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        return countRows("knowledge") + countRows("learning_records") +
            countRows("knowledge_revisions")
    }

    /** Menghapus pengetahuan aktif, catatan Learning Lab, dan revisinya; chat/pengaturan tetap aman. */
    @Synchronized
    fun clearAllLearnedKnowledge(): Int {
        val db = writableDatabase
        db.beginTransaction()
        try {
            val count = getLearnedDataCount()
            db.delete("knowledge", null, null)
            db.delete("learning_records", null, null)
            db.delete("knowledge_revisions", null, null)
            db.setTransactionSuccessful()
            return count
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun getAllNewsSources(): List<NewsSource> {
        val sources = mutableListOf<NewsSource>()
        readableDatabase.rawQuery(
            "SELECT id, name, feed_url, enabled FROM news_sources ORDER BY id ASC", null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                sources += NewsSource(
                    cursor.getLong(0), cursor.getString(1), cursor.getString(2), cursor.getInt(3) == 1
                )
            }
        }
        return sources
    }

    @Synchronized
    fun addNewsSource(name: String, feedUrl: String) {
        val normalizedUrl = feedUrl.trim()
        require(normalizedUrl.startsWith("https://") || normalizedUrl.startsWith("http://")) {
            "Alamat sumber harus menggunakan HTTP atau HTTPS."
        }
        val values = ContentValues().apply {
            put("name", name.trim())
            put("feed_url", normalizedUrl)
            put("enabled", 1)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insertOrThrow("news_sources", null, values)
    }

    @Synchronized
    fun setNewsSourceEnabled(id: Long, enabled: Boolean) {
        val values = ContentValues().apply { put("enabled", if (enabled) 1 else 0) }
        writableDatabase.update("news_sources", values, "id=?", arrayOf(id.toString()))
    }

    @Synchronized
    fun deleteNewsSource(id: Long) {
        writableDatabase.delete("news_sources", "id=?", arrayOf(id.toString()))
    }

    @Synchronized
    fun getEnabledNewsSources(): List<Pair<String, String>> {
        val sources = mutableListOf<Pair<String, String>>()
        readableDatabase.rawQuery(
            "SELECT name, feed_url FROM news_sources WHERE enabled=1 ORDER BY id ASC", null
        ).use { cursor ->
            while (cursor.moveToNext()) sources += cursor.getString(0) to cursor.getString(1)
        }
        return sources
    }

    @Synchronized
    fun createChatSession(): Long {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("title", "Percakapan baru")
            put("created_at", now)
            put("updated_at", now)
        }
        return writableDatabase.insertOrThrow("chat_sessions", null, values)
    }

    /** Permanently remove one conversation and all of its messages from local storage. */
    @Synchronized
    fun deleteChatSession(sessionId: Long): Int {
        val db = writableDatabase
        db.beginTransaction()
        return try {
            db.delete("chat_messages", "session_id=?", arrayOf(sessionId.toString()))
            val deleted = db.delete("chat_sessions", "id=?", arrayOf(sessionId.toString()))
            db.setTransactionSuccessful()
            deleted
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun getRecentChatSessions(limit: Int = 40): List<ChatSession> {
        val sessions = mutableListOf<ChatSession>()
        readableDatabase.rawQuery(
            "SELECT id, title, updated_at FROM chat_sessions ORDER BY updated_at DESC, id DESC LIMIT ?",
            arrayOf(limit.coerceIn(1, 100).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                sessions += ChatSession(cursor.getLong(0), cursor.getString(1), cursor.getLong(2))
            }
        }
        return sessions
    }

    @Synchronized
    fun getLatestChatSession(): ChatSession? = getRecentChatSessions(1).firstOrNull()

    @Synchronized
    fun searchChatSessions(query: String, limit: Int = 40): List<ChatSession> {
        val term = query.trim().lowercase()
        if (term.isBlank()) return getRecentChatSessions(limit)
        val sessions = mutableListOf<ChatSession>()
        readableDatabase.rawQuery(
            """SELECT s.id, s.title, s.updated_at
               FROM chat_sessions s
               WHERE instr(lower(s.title), ?) > 0
                  OR EXISTS (
                      SELECT 1 FROM chat_messages m
                      WHERE m.session_id=s.id AND instr(lower(m.message), ?) > 0
                  )
               ORDER BY s.updated_at DESC, s.id DESC LIMIT ?""",
            arrayOf(term, term, limit.coerceIn(1, 100).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                sessions += ChatSession(cursor.getLong(0), cursor.getString(1), cursor.getLong(2))
            }
        }
        return sessions
    }

    @Synchronized
    fun getChatSessionMessages(sessionId: Long, limit: Int = 300): List<Pair<String, String>> {
        val rows = mutableListOf<Pair<String, String>>()
        readableDatabase.rawQuery(
            "SELECT role, message FROM chat_messages WHERE session_id=? ORDER BY id DESC LIMIT ?",
            arrayOf(sessionId.toString(), limit.coerceIn(1, 300).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) rows += cursor.getString(0) to cursor.getString(1)
        }
        return rows.asReversed()
    }

    @Synchronized
    fun saveChat(role: String, message: String, sessionId: Long) {
        val now = System.currentTimeMillis()
        val values = ContentValues().apply {
            put("role", role.take(24))
            put("message", message)
            put("created_at", now)
            put("session_id", sessionId)
        }
        writableDatabase.insert("chat_messages", null, values)
        if (role.equals("Anda", true) || role.equals("user", true)) {
            writableDatabase.execSQL(
                """UPDATE chat_sessions SET
                    title=CASE WHEN title='Percakapan baru' THEN substr(?, 1, 64) ELSE title END,
                    updated_at=? WHERE id=?""",
                arrayOf(message.trim(), now, sessionId)
            )
        } else {
            writableDatabase.execSQL(
                "UPDATE chat_sessions SET updated_at=? WHERE id=?",
                arrayOf(now, sessionId)
            )
        }
        writableDatabase.execSQL(
            "DELETE FROM chat_messages WHERE id NOT IN (SELECT id FROM chat_messages ORDER BY id DESC LIMIT 300)"
        )
        writableDatabase.execSQL(
            "DELETE FROM chat_sessions WHERE id NOT IN (SELECT DISTINCT session_id FROM chat_messages) AND id != ?",
            arrayOf(sessionId)
        )
    }

    @Synchronized
    fun getRecentChat(limit: Int = 60): List<Pair<String, String>> {
        val rows = mutableListOf<Pair<String, String>>()
        readableDatabase.rawQuery(
            "SELECT role, message FROM chat_messages ORDER BY id DESC LIMIT ?",
            arrayOf(limit.coerceIn(1, 300).toString())
        ).use { cursor ->
            while (cursor.moveToNext()) rows += cursor.getString(0) to cursor.getString(1)
        }
        return rows.asReversed()
    }

    @Synchronized
    fun clearChat() {
        val db = writableDatabase
        db.delete("chat_messages", null, null)
        db.delete("chat_sessions", null, null)
    }

    @Synchronized
    fun exportJson(): String {
        val array = JSONArray()
        getAll().forEach { array.put(toJson(it.question, it.keywords, it.answer, it.source)) }
        return array.toString(2)
    }

    /**
     * Merge imported active knowledge without deleting existing entries.
     * Exact question+answer duplicates are skipped; different answers remain reviewable facts.
     */
    @Synchronized
    fun mergeKnowledgeJson(json: String): Int {
        val source = JSONArray(json)
        require(source.length() <= 10_000) { "Jumlah data dalam cadangan terlalu banyak." }
        val validated = mutableListOf<KnowledgeEntry>()
        for (i in 0 until source.length()) {
            val item = source.optJSONObject(i)
                ?: throw IllegalArgumentException("Format data ke-${i + 1} tidak valid.")
            val question = item.optString("question").trim()
            val answer = item.optString("answer").trim()
            require(question.isNotBlank() && answer.isNotBlank()) {
                "Pertanyaan atau jawaban pada data ke-${i + 1} kosong."
            }
            // Abaikan kata kunci lama; selalu bangun ulang dari pertanyaan dan jawaban.
            val keywords = LearningKeywordExtractor.extract(question, answer)
            validated += KnowledgeEntry(question, keywords, answer, item.optString("source").trim().take(1000))
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            val existing = getAll().map {
                normalize(it.question) + "\u0000" + normalize(it.answer)
            }.toMutableSet()
            var inserted = 0
            validated.forEach { entry ->
                val identity = normalize(entry.question) + "\u0000" + normalize(entry.answer)
                if (existing.add(identity)) {
                    val values = ContentValues().apply {
                        put("question", entry.question)
                        put("keywords", entry.keywords.joinToString("|"))
                        put("answer", entry.answer)
                        put("source", entry.source)
                        put("created_at", System.currentTimeMillis())
                    }
                    db.insertOrThrow("knowledge", null, values)
                    inserted++
                }
            }
            db.setTransactionSuccessful()
            return inserted
        } finally {
            db.endTransaction()
        }
    }

    @Synchronized
    fun importJson(json: String): Int {
        val source = JSONArray(json)
        val validated = mutableListOf<KnowledgeEntry>()
        for (i in 0 until source.length()) {
            val item = source.optJSONObject(i)
                ?: throw IllegalArgumentException("Format data ke-${i + 1} tidak valid.")
            val question = item.optString("question").trim()
            val answer = item.optString("answer").trim()
            require(question.isNotBlank() && answer.isNotBlank()) {
                "Pertanyaan dan jawaban pada data ke-${i + 1} wajib diisi."
            }
            // Abaikan kata kunci lama; selalu bangun ulang dari pertanyaan dan jawaban.
            val keywords = LearningKeywordExtractor.extract(question, answer)
            validated += KnowledgeEntry(question, keywords, answer, item.optString("source").trim().take(1000))
        }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("knowledge", null, null)
            validated.forEach { entry ->
                val values = ContentValues().apply {
                    put("question", entry.question)
                    put("keywords", entry.keywords.joinToString("|"))
                    put("answer", entry.answer)
                    put("source", entry.source)
                    put("created_at", System.currentTimeMillis())
                }
                db.insertOrThrow("knowledge", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return validated.size
    }

    /**
     * Replaces all transferable Tata data from one validated full backup in a single DB transaction.
     * Conversations, device settings, capabilities and news sources are intentionally preserved.
     */
    @Synchronized
    fun replaceBackupData(knowledgeJson: String, learningRecords: List<TransferLearningRecord>): Pair<Int, Int> {
        val source = JSONArray(knowledgeJson)
        require(source.length() <= 10_000) { "Jumlah pengetahuan dalam cadangan terlalu banyak." }
        val validatedKnowledge = mutableListOf<KnowledgeEntry>()
        for (i in 0 until source.length()) {
            val item = source.optJSONObject(i)
                ?: throw IllegalArgumentException("Format pengetahuan ke-${i + 1} tidak valid.")
            val question = item.optString("question").trim()
            val answer = item.optString("answer").trim()
            require(question.isNotBlank() && answer.isNotBlank()) {
                "Pertanyaan atau jawaban pengetahuan ke-${i + 1} wajib diisi."
            }
            // Kata kunci dari backup bisa berasal dari algoritma lama; jangan dipakai lagi.
            val keywords = LearningKeywordExtractor.extract(question, answer)
            validatedKnowledge += KnowledgeEntry(
                question, keywords, answer, item.optString("source").trim().take(1000)
            )
        }
        require(learningRecords.size <= LearningLabTransfer.MAX_RECORDS) {
            "Jumlah catatan Learning Lab dalam cadangan terlalu banyak."
        }
        learningRecords.forEachIndexed { index, record ->
            require(record.question.isNotBlank() && record.correction.isNotBlank()) {
                "Catatan Learning Lab ke-${index + 1} tidak valid."
            }
        }

        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("knowledge", null, null)
            db.delete("learning_records", null, null)
            db.delete("knowledge_revisions", null, null)

            validatedKnowledge.forEach { entry ->
                val values = ContentValues().apply {
                    put("question", entry.question)
                    put("keywords", entry.keywords.joinToString("|"))
                    put("answer", entry.answer)
                    put("source", entry.source)
                    put("created_at", System.currentTimeMillis())
                }
                db.insertOrThrow("knowledge", null, values)
            }

            learningRecords.forEach { record ->
                val now = System.currentTimeMillis()
                val values = ContentValues().apply {
                    put("question", record.question.trim().take(2000))
                    put("correction", record.correction.trim().take(6000))
                    put("source", record.source.trim().take(1000))
                    put("status", "perlu_ditinjau")
                    put("created_at", record.createdAt.takeIf { it > 0L } ?: now)
                    put("updated_at", now)
                    put("training_consent", 0)
                    put("training_consent_at", 0L)
                }
                db.insertOrThrow("learning_records", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return validatedKnowledge.size to learningRecords.size
    }

    private fun getIdAt(index: Int): Long? {
        if (index < 0) return null
        readableDatabase.rawQuery(
            "SELECT id FROM knowledge ORDER BY id ASC LIMIT 1 OFFSET ?", arrayOf(index.toString())
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getLong(0) else null
        }
    }

    private fun toJson(question: String, keywords: List<String>, answer: String, source: String) =
        JSONObject().put("question", question).put("keywords", JSONArray(keywords)).put("answer", answer).put("source", source)

    private fun normalize(value: String): String =
        value.lowercase().replace(Regex("[^a-z0-9 ]"), " ").replace(Regex("\\s+"), " ").trim()

    companion object {
        private const val DATABASE_NAME = "tata_ai.db"
        private const val DATABASE_VERSION = 11
    }
}
