package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        GroupEntity::class,
        ProviderEntity::class,
        ProductEntity::class,
        ProductOptionEntity::class,
        ProviderPriceEntity::class,
        ProductImageEntity::class,
        ProductTagEntity::class,
        MuseHistoryEntity::class,
        ColorCacheEntity::class,
        DailySuggestionHistoryEntity::class,
        ProductFtsEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun catalogDao(): CatalogDao

    companion object {
        const val DB_NAME = "mi_coleccion.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE groups ADD COLUMN parentId TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE groups ADD COLUMN iconName TEXT NOT NULL DEFAULT 'Folder'")
                db.execSQL("ALTER TABLE providers ADD COLUMN iconName TEXT NOT NULL DEFAULT 'Store'")
                db.execSQL("ALTER TABLE providers ADD COLUMN accentHex TEXT")
                db.execSQL("ALTER TABLE products ADD COLUMN revision INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE products ADD COLUMN colorIdsJson TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE products ADD COLUMN legacyMetaJson TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE product_options ADD COLUMN costText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE product_options ADD COLUMN commissionText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE product_options ADD COLUMN legacyProviderId TEXT")
                db.execSQL("ALTER TABLE product_provider_prices ADD COLUMN costText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE product_provider_prices ADD COLUMN commissionText TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE muse_history ADD COLUMN deliveredAt INTEGER")
                db.execSQL("ALTER TABLE muse_history ADD COLUMN isArchived INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS color_cache (" +
                        "signature TEXT NOT NULL PRIMARY KEY, " +
                        "rgbHex TEXT NOT NULL, " +
                        "colorName TEXT NOT NULL, " +
                        "clustersJson TEXT NOT NULL, " +
                        "updatedAt INTEGER NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS daily_suggestion_history (" +
                        "dateKey TEXT NOT NULL, " +
                        "productId TEXT NOT NULL, " +
                        "PRIMARY KEY(dateKey, productId))"
                )
            }
        }

        fun create(context: Context): AppDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                DB_NAME
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
    }
}
