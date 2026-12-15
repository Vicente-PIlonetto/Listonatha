package dev.viko.listaanimes.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import dev.viko.listaanimes.domain.ListEntry
import dev.viko.listaanimes.domain.Media

@Database(
    entities = [
        Media::class, ListEntry::class, SpecialScore::class, PendingChange::class, ReviewDraft::class,
        ReviewEntity::class, AiringEntity::class, CacheBlob::class, NotifiedEpisode::class,
        AccountStash::class, ProgressEvent::class,
    ],
    version = 3,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun media(): MediaDao
    abstract fun entries(): EntryDao
    abstract fun specials(): SpecialDao
    abstract fun pending(): PendingDao
    abstract fun reviews(): ReviewDao
    abstract fun drafts(): DraftDao
    abstract fun airing(): AiringDao
    abstract fun cache(): CacheDao
    abstract fun notified(): NotifiedDao
    abstract fun stash(): StashDao
    abstract fun progressEvents(): ProgressEventDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "lista-animes.db").addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()

        /** v2: coluna isAdult (obras 18+). */
        val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE media ADD COLUMN isAdult INTEGER NOT NULL DEFAULT 0")
            }
        }

        /** v3: dados guardados das contas inativas e histórico de progresso. As linhas atuais seguem sendo da conta ativa. */
        val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `account_stash` (`accountId` INTEGER NOT NULL, `kind` TEXT NOT NULL, `json` TEXT NOT NULL, PRIMARY KEY(`accountId`, `kind`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `progress_event` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `accountId` INTEGER NOT NULL, `mediaId` INTEGER NOT NULL, `kind` TEXT NOT NULL, `from` INTEGER NOT NULL, `to` INTEGER NOT NULL, `at` INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_progress_event_accountId_mediaId` ON `progress_event` (`accountId`, `mediaId`)")
            }
        }
    }
}
