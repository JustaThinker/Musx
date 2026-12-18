package com.musx.player.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.musx.player.data.local.dao.FavoriteDao
import com.musx.player.data.local.dao.HistoryDao
import com.musx.player.data.local.dao.PlaylistDao
import com.musx.player.data.local.dao.SongDao
import com.musx.player.data.local.entity.FavoriteEntity
import com.musx.player.data.local.entity.HistoryEntity
import com.musx.player.data.local.entity.PlaylistEntity
import com.musx.player.data.local.entity.PlaylistTrackEntity
import com.musx.player.data.local.entity.SongEntity

@Database(
    entities = [
        SongEntity::class,
        FavoriteEntity::class,
        HistoryEntity::class,
        PlaylistEntity::class,
        PlaylistTrackEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
abstract class MusxDatabase : RoomDatabase() {

    abstract fun songs(): SongDao
    abstract fun favorites(): FavoriteDao
    abstract fun history(): HistoryDao
    abstract fun playlists(): PlaylistDao

    companion object {
        const val NAME = "musx.db"

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS `eq_profiles`")
            }
        }

        @Volatile
        private var instance: MusxDatabase? = null

        fun get(context: Context): MusxDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MusxDatabase::class.java,
                    NAME,
                ).addMigrations(MIGRATION_1_2).build().also { instance = it }
            }
    }
}
