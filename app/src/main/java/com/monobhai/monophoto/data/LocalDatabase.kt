package com.monobhai.monophoto.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.monobhai.monophoto.ui.theme.BackdropMode
import com.monobhai.monophoto.ui.theme.CardStyle
import com.monobhai.monophoto.ui.theme.MonoGlassSettings
import com.monobhai.monophoto.ui.theme.SortOrder
import com.monobhai.monophoto.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import java.security.MessageDigest
import java.security.SecureRandom

@Entity(tableName = "favorites")
data class FavoriteEntity(
    @PrimaryKey val uriKey: String,
    val addedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "imported_media")
data class ImportedMediaEntity(
    @PrimaryKey val uriKey: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val durationMillis: Long,
    val isVideo: Boolean,
    val addedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Local item organization state: "HIDDEN", "PRIVATE", "TRASHED", or "RESTORED".
 */
@Entity(tableName = "media_states")
data class MediaStateEntity(
    @PrimaryKey val uriKey: String,
    val status: String,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

/**
 * Virtual album Move / Copy overrides so organization works smoothly without destructive writes.
 */
@Entity(tableName = "album_assignments", primaryKeys = ["uriKey", "albumName"])
data class AlbumAssignmentEntity(
    val uriKey: String,
    val albumName: String,
    val isMoved: Boolean,
    val assignedAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "people")
data class PersonEntity(
    @PrimaryKey val personId: String,
    val name: String,
    val coverUriKey: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis(),
)

@Entity(tableName = "person_tags", primaryKeys = ["personId", "uriKey"])
data class PersonTagEntity(
    val personId: String,
    val uriKey: String,
)

/**
 * User-edited metadata overrides (title, capture date, location tag) stored safely per URI.
 */
@Entity(tableName = "media_metadata_overrides")
data class MediaMetadataOverrideEntity(
    @PrimaryKey val uriKey: String,
    val title: String? = null,
    val dateTakenMillis: Long? = null,
    val locationName: String? = null,
    val updatedAtMillis: Long = System.currentTimeMillis(),
)

@Dao
interface GalleryMetaDao {
    @Query("SELECT uriKey FROM favorites ORDER BY addedAtMillis DESC")
    fun observeFavoriteUriKeys(): Flow<List<String>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(entity: FavoriteEntity)

    @Query("DELETE FROM favorites WHERE uriKey = :uriKey")
    suspend fun deleteFavorite(uriKey: String)

    @Query("SELECT * FROM imported_media ORDER BY addedAtMillis DESC")
    fun observeImportedMedia(): Flow<List<ImportedMediaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertImported(items: List<ImportedMediaEntity>)

    @Query("DELETE FROM imported_media WHERE uriKey = :uriKey")
    suspend fun deleteImported(uriKey: String)

    @Query("SELECT * FROM media_states")
    fun observeMediaStates(): Flow<List<MediaStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMediaStates(items: List<MediaStateEntity>)

    @Query("DELETE FROM media_states WHERE uriKey IN (:uriKeys)")
    suspend fun clearMediaStates(uriKeys: List<String>)

    @Query("SELECT * FROM album_assignments")
    fun observeAlbumAssignments(): Flow<List<AlbumAssignmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAlbumAssignments(items: List<AlbumAssignmentEntity>)

    @Query("DELETE FROM album_assignments WHERE uriKey IN (:uriKeys)")
    suspend fun clearAlbumAssignments(uriKeys: List<String>)

    @Query("DELETE FROM album_assignments WHERE uriKey IN (:uriKeys) AND isMoved = 1")
    suspend fun clearMovedAssignments(uriKeys: List<String>)

    @Query("SELECT * FROM people ORDER BY createdAtMillis ASC")
    fun observePeople(): Flow<List<PersonEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPerson(person: PersonEntity)

    @Query("DELETE FROM people WHERE personId IN (:personIds)")
    suspend fun deletePeople(personIds: List<String>)

    @Query("SELECT * FROM person_tags")
    fun observePersonTags(): Flow<List<PersonTagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPersonTags(tags: List<PersonTagEntity>)

    @Query("DELETE FROM person_tags WHERE personId IN (:personIds)")
    suspend fun deleteTagsForPeople(personIds: List<String>)

    @Query("SELECT * FROM media_metadata_overrides")
    fun observeMetadataOverrides(): Flow<List<MediaMetadataOverrideEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMetadataOverride(entity: MediaMetadataOverrideEntity)

    @Query("DELETE FROM media_metadata_overrides WHERE uriKey = :uriKey")
    suspend fun deleteMetadataOverride(uriKey: String)
}

@Database(
    entities = [
        FavoriteEntity::class,
        ImportedMediaEntity::class,
        MediaStateEntity::class,
        AlbumAssignmentEntity::class,
        PersonEntity::class,
        PersonTagEntity::class,
        MediaMetadataOverrideEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class MonoPhotoDatabase : RoomDatabase() {
    abstract fun galleryMetaDao(): GalleryMetaDao

    companion object {
        const val STATUS_HIDDEN = "HIDDEN"
        const val STATUS_PRIVATE = "PRIVATE"
        const val STATUS_TRASHED = "TRASHED"
        const val STATUS_RESTORED = "RESTORED"

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `media_metadata_overrides` (
                        `uriKey` TEXT NOT NULL,
                        `title` TEXT,
                        `dateTakenMillis` INTEGER,
                        `locationName` TEXT,
                        `updatedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`uriKey`)
                    )
                    """.trimIndent(),
                )
            }
        }

        @Volatile
        private var instance: MonoPhotoDatabase? = null

        fun getInstance(context: Context): MonoPhotoDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MonoPhotoDatabase::class.java,
                    "mono_photo_meta.db",
                ).addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

class LocalMetadataRepository(private val dao: GalleryMetaDao) {
    val favoriteUriKeys: Flow<List<String>> = dao.observeFavoriteUriKeys()
    val importedMedia: Flow<List<ImportedMediaEntity>> = dao.observeImportedMedia()
    val mediaStates: Flow<List<MediaStateEntity>> = dao.observeMediaStates()
    val albumAssignments: Flow<List<AlbumAssignmentEntity>> = dao.observeAlbumAssignments()
    val people: Flow<List<PersonEntity>> = dao.observePeople()
    val personTags: Flow<List<PersonTagEntity>> = dao.observePersonTags()
    val metadataOverrides: Flow<List<MediaMetadataOverrideEntity>> = dao.observeMetadataOverrides()

    suspend fun toggleFavorite(uriKey: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.deleteFavorite(uriKey)
        } else {
            dao.insertFavorite(FavoriteEntity(uriKey = uriKey))
        }
    }

    suspend fun removeFavorite(uriKey: String) {
        dao.deleteFavorite(uriKey)
    }

    suspend fun addImported(items: List<ImportedMediaEntity>) {
        if (items.isNotEmpty()) dao.insertImported(items)
    }

    suspend fun removeImported(uriKey: String) {
        dao.deleteImported(uriKey)
    }

    suspend fun setMediaStatus(uriKeys: List<String>, status: String) {
        if (uriKeys.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.upsertMediaStates(uriKeys.map { MediaStateEntity(it, status, now) })
    }

    suspend fun clearMediaStates(uriKeys: List<String>) {
        if (uriKeys.isNotEmpty()) dao.clearMediaStates(uriKeys)
    }

    suspend fun assignToAlbum(uriKeys: List<String>, album: AlbumType, isMove: Boolean) {
        if (uriKeys.isEmpty()) return
        if (isMove) dao.clearMovedAssignments(uriKeys)
        val now = System.currentTimeMillis()
        dao.upsertAlbumAssignments(
            uriKeys.map {
                AlbumAssignmentEntity(
                    uriKey = it,
                    albumName = album.name,
                    isMoved = isMove,
                    assignedAtMillis = now,
                )
            },
        )
    }

    suspend fun clearAlbumAssignments(uriKeys: List<String>) {
        if (uriKeys.isNotEmpty()) dao.clearAlbumAssignments(uriKeys)
    }

    suspend fun addPerson(personId: String, name: String, coverUriKey: String?, taggedUris: List<String>) {
        dao.upsertPerson(PersonEntity(personId = personId, name = name, coverUriKey = coverUriKey))
        if (taggedUris.isNotEmpty()) {
            dao.upsertPersonTags(taggedUris.map { PersonTagEntity(personId = personId, uriKey = it) })
        }
    }

    suspend fun deletePeople(personIds: List<String>) {
        if (personIds.isEmpty()) return
        dao.deleteTagsForPeople(personIds)
        dao.deletePeople(personIds)
    }

    suspend fun saveMetadataOverride(
        uriKey: String,
        title: String?,
        dateTakenMillis: Long?,
        locationName: String?,
    ) {
        dao.upsertMetadataOverride(
            MediaMetadataOverrideEntity(
                uriKey = uriKey,
                title = title,
                dateTakenMillis = dateTakenMillis,
                locationName = locationName,
                updatedAtMillis = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun clearMetadataOverride(uriKey: String) {
        dao.deleteMetadataOverride(uriKey)
    }
}

class GalleryPreferences(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "mono_photo_prefs",
        Context.MODE_PRIVATE,
    )

    fun loadGlassSettings(): MonoGlassSettings {
        val theme = ThemeMode.entries.firstOrNull {
            it.name == prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        } ?: ThemeMode.SYSTEM

        return MonoGlassSettings(
            themeMode = theme,
            backdropMode = BackdropMode.AMBIENT_AURORA,
            blurIntensity = 0.72f,
            backdropOpacity = 0.85f,
            glassTransparency = 0.58f,
            specularHighlight = 1.0f,
            glowOnTouch = true,
            gridColumns = prefs.getInt(KEY_GRID_COLUMNS, 3).coerceIn(3, 5),
            cardStyle = CardStyle.LIQUID_3D,
            sortOrder = SortOrder.NEWEST,
        )
    }

    fun saveGlassSettings(settings: MonoGlassSettings) {
        prefs.edit()
            .putString(KEY_THEME_MODE, settings.themeMode.name)
            .putString(KEY_BACKDROP_MODE, settings.backdropMode.name)
            .putFloat(KEY_BLUR, settings.blurIntensity)
            .putFloat(KEY_BACKDROP_OPACITY, settings.backdropOpacity)
            .putFloat(KEY_GLASS_TRANSPARENCY, settings.glassTransparency)
            .putFloat(KEY_SPECULAR_HIGHLIGHT, settings.specularHighlight)
            .putBoolean(KEY_GLOW_ON_TOUCH, settings.glowOnTouch)
            .putInt(KEY_GRID_COLUMNS, settings.gridColumns)
            .putString(KEY_CARD_STYLE, settings.cardStyle.name)
            .putString(KEY_SORT_ORDER, settings.sortOrder.name)
            .apply()
    }

    fun loadRecentSearches(): List<String> {
        val raw = prefs.getString(KEY_RECENT_SEARCHES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(SEP).map { it.trim() }.filter { it.isNotEmpty() }.take(8)
    }

    fun saveRecentSearches(items: List<String>) {
        prefs.edit()
            .putString(KEY_RECENT_SEARCHES, items.take(8).joinToString(SEP))
            .apply()
    }

    fun hasPrivatePin(): Boolean = !prefs.getString(KEY_PRIVATE_PIN_HASH, null).isNullOrBlank()

    fun savePrivatePin(pin: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltStr = android.util.Base64.encodeToString(salt, android.util.Base64.NO_WRAP)
        val hashStr = hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PRIVATE_PIN_SALT, saltStr)
            .putString(KEY_PRIVATE_PIN_HASH, hashStr)
            .apply()
    }

    fun verifyPrivatePin(pin: String): Boolean {
        val saltStr = prefs.getString(KEY_PRIVATE_PIN_SALT, null) ?: return false
        val savedHash = prefs.getString(KEY_PRIVATE_PIN_HASH, null) ?: return false
        val salt = android.util.Base64.decode(saltStr, android.util.Base64.NO_WRAP)
        return hashPin(pin, salt) == savedHash
    }

    fun loadHasRequestedPermission(): Boolean =
        prefs.getBoolean(KEY_PERMISSION_REQUESTED, false)

    fun saveHasRequestedPermission(requested: Boolean) {
        prefs.edit().putBoolean(KEY_PERMISSION_REQUESTED, requested).apply()
    }

    fun loadCloudSyncOptIn(): Boolean =
        prefs.getBoolean(KEY_CLOUD_SYNC_OPT_IN, false)

    fun saveCloudSyncOptIn(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_CLOUD_SYNC_OPT_IN, enabled).apply()
    }

    fun clearAllData() {
        prefs.edit().clear().apply()
    }

    private fun hashPin(pin: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(pin.toByteArray(Charsets.UTF_8))
        return android.util.Base64.encodeToString(hashed, android.util.Base64.NO_WRAP)
    }

    companion object {
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_BACKDROP_MODE = "backdrop_mode"
        private const val KEY_BLUR = "blur_intensity"
        private const val KEY_BACKDROP_OPACITY = "backdrop_opacity"
        private const val KEY_GLASS_TRANSPARENCY = "glass_transparency"
        private const val KEY_SPECULAR_HIGHLIGHT = "specular_highlight"
        private const val KEY_GLOW_ON_TOUCH = "glow_on_touch"
        private const val KEY_GRID_COLUMNS = "grid_columns"
        private const val KEY_CARD_STYLE = "card_style"
        private const val KEY_SORT_ORDER = "sort_order"
        private const val KEY_RECENT_SEARCHES = "recent_searches"
        private const val KEY_PRIVATE_PIN_HASH = "private_pin_hash"
        private const val KEY_PRIVATE_PIN_SALT = "private_pin_salt"
        private const val KEY_PERMISSION_REQUESTED = "permission_requested_once"
        private const val KEY_CLOUD_SYNC_OPT_IN = "cloud_sync_opt_in"
        private const val SEP = "|||"
    }
}
