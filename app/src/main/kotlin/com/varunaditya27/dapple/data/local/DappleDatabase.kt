package com.varunaditya27.dapple.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import kotlinx.coroutines.Dispatchers

@Database(
    entities = [
        EntryEntity::class,
        AudioAssetEntity::class,
        TranscriptRevisionEntity::class,
        EntryEventEntity::class,
        TranscriptionJobEntity::class,
        RecordingDraftEntity::class,
    ],
    version = SCHEMA_VERSION,
    exportSchema = true,
)
abstract class DappleDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao

    companion object {
        const val FILE_NAME = "dapple.db"

        // Room cannot declare FTS5 tables, so the index is plain SQL. The bundled driver is
        // required because the phone's own SQLite may lack FTS5.
        private const val CREATE_FTS = """
            CREATE VIRTUAL TABLE IF NOT EXISTS entry_fts USING fts5(
                entry_id UNINDEXED, title, body, tokenize = 'unicode61 remove_diacritics 2'
            )
        """

        // Triggers keep the index in the same transaction as the write that changes it.
        private val FTS_TRIGGERS = listOf(
            """
            CREATE TRIGGER IF NOT EXISTS fts_revision_insert AFTER INSERT ON transcript_revisions BEGIN
                DELETE FROM entry_fts WHERE entry_id = NEW.entryId;
                INSERT INTO entry_fts(entry_id, title, body)
                    SELECT id, COALESCE(title, ''), NEW.text FROM entries WHERE id = NEW.entryId;
            END
            """,
            """
            CREATE TRIGGER IF NOT EXISTS fts_title_update AFTER UPDATE OF title ON entries BEGIN
                UPDATE entry_fts SET title = COALESCE(NEW.title, '') WHERE entry_id = NEW.id;
            END
            """,
            """
            CREATE TRIGGER IF NOT EXISTS fts_entry_delete AFTER DELETE ON entries BEGIN
                DELETE FROM entry_fts WHERE entry_id = OLD.id;
            END
            """,
        )

        private fun createSearchIndex(connection: SQLiteConnection) {
            connection.execSQL(CREATE_FTS)
            FTS_TRIGGERS.forEach { connection.execSQL(it) }
        }

        fun build(context: Context): DappleDatabase =
            Room.databaseBuilder(context, DappleDatabase::class.java, FILE_NAME)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .addCallback(object : Callback() {
                    override fun onCreate(connection: SQLiteConnection) {
                        createSearchIndex(connection)
                    }
                })
                .build()

        fun buildInMemory(context: Context): DappleDatabase =
            Room.inMemoryDatabaseBuilder(context, DappleDatabase::class.java)
                .setDriver(BundledSQLiteDriver())
                .setQueryCoroutineContext(Dispatchers.IO)
                .addCallback(object : Callback() {
                    override fun onCreate(connection: SQLiteConnection) {
                        createSearchIndex(connection)
                    }
                })
                .build()
    }
}
