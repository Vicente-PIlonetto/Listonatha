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
        AccountStash::class, ProgressEvent::class, ListActivityEntity::class, ActivitySyncState::class,
    ],
    version = 7,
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
    abstract fun listActivities(): ListActivityDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "lista-animes.db").addMigrations(*MIGRATIONS).build()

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

        /** v5: listas personalizadas da entrada (null até a próxima sincronização). */
        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `list_entry` ADD COLUMN `customListsJson` TEXT")
            }
        }

        /** v6: data completa de lançamento da obra (ordenar por lançamento, #150). Null até a próxima sincronização. */
        val MIGRATION_5_6 = object : androidx.room.migration.Migration(5, 6) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `media` ADD COLUMN `startDate` INTEGER")
            }
        }

        /** v7: tags da obra (filtro da lista e Estatísticas). Vazias até a próxima sincronização. */
        val MIGRATION_6_7 = object : androidx.room.migration.Migration(6, 7) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `media` ADD COLUMN `tags` TEXT NOT NULL DEFAULT '[]'")
            }
        }

        /** v4: histórico de atividades de lista do AniList, por conta (Annual Recap e histórico de episódios). */
        val MIGRATION_3_4 = object : androidx.room.migration.Migration(3, 4) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `list_activity` (`id` INTEGER NOT NULL, `accountId` INTEGER NOT NULL, `mediaId` INTEGER NOT NULL, `kind` TEXT NOT NULL, `status` TEXT NOT NULL, `progress` TEXT, `createdAt` INTEGER NOT NULL, `total` INTEGER, `duration` INTEGER, `titleRomaji` TEXT, `titleEnglish` TEXT, `cover` TEXT, PRIMARY KEY(`id`))")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_list_activity_accountId_createdAt` ON `list_activity` (`accountId`, `createdAt`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `activity_sync` (`accountId` INTEGER NOT NULL, `oldestAt` INTEGER, `newestAt` INTEGER, `reachedEnd` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`accountId`))")
            }
        }

        /** Todas, em ordem: quem pulou versões passa por cada uma. */
        val MIGRATIONS get() = arrayOf(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)
    }
}
