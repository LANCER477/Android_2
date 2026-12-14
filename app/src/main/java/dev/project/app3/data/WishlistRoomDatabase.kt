package dev.project.app3.data

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import dev.project.app3.WishItem
import kotlinx.coroutines.flow.Flow

// ============================================================================
// 1. ROOM ENTITIES (@Entity)
// ============================================================================

@Entity(tableName = "wishes")
data class WishEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    @ColumnInfo(name = "brand_tag")
    val brandTag: String,
    val category: String,
    val holiday: String,
    @ColumnInfo(name = "price_usd")
    val priceUsd: Int,
    @ColumnInfo(name = "price_label")
    val priceLabel: String,
    val description: String,
    @ColumnInfo(name = "image_url")
    val imageUrl: String,
    @ColumnInfo(name = "brand_color")
    val brandColorArgb: Int,
    @ColumnInfo(name = "is_fulfilled")
    val isFulfilled: Boolean = false
)

@Entity(tableName = "wallet_state")
data class WalletEntity(
    @PrimaryKey
    val id: Int = 1,
    @ColumnInfo(name = "saved_usd")
    val savedUsd: Int = 1650
)

fun WishEntity.toWishItem(): WishItem = WishItem(
    id = id,
    title = title,
    brandTag = brandTag,
    category = category,
    holiday = holiday,
    priceUsd = priceUsd,
    priceLabel = priceLabel,
    description = description,
    imageUrl = imageUrl,
    brandColor = Color(brandColorArgb),
    isFulfilled = isFulfilled
)

fun WishItem.toEntity(): WishEntity = WishEntity(
    id = id,
    title = title,
    brandTag = brandTag,
    category = category,
    holiday = holiday,
    priceUsd = priceUsd,
    priceLabel = priceLabel,
    description = description,
    imageUrl = imageUrl,
    brandColorArgb = brandColor.toArgb(),
    isFulfilled = isFulfilled
)

// ============================================================================
// 2. ROOM DAO (@Dao) — ПОВНИЙ CRUD + REACTIVE FLOW
// ============================================================================

@Dao
interface WishlistDao {

    @Query("SELECT * FROM wishes ORDER BY id ASC")
    fun observeAllWishes(): Flow<List<WishEntity>>

    @Query("SELECT COUNT(*) FROM wishes")
    suspend fun getWishesCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWish(wish: WishEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllWishes(wishes: List<WishEntity>)

    @Query("UPDATE wishes SET is_fulfilled = :isFulfilled WHERE id = :id")
    suspend fun updateFulfilled(id: Long, isFulfilled: Boolean)

    @Query("DELETE FROM wishes WHERE id = :id")
    suspend fun deleteWishById(id: Long)

    @Query("DELETE FROM wishes")
    suspend fun clearAllWishes()

    @Query("SELECT saved_usd FROM wallet_state WHERE id = 1")
    fun observeSavedUsd(): Flow<Int?>

    @Query("SELECT saved_usd FROM wallet_state WHERE id = 1")
    suspend fun getSavedUsd(): Int?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWallet(wallet: WalletEntity)
}

// ============================================================================
// 3. ROOM DATABASE (@Database) + SEED / RESET
// ============================================================================

@Database(
    entities = [WishEntity::class, WalletEntity::class],
    version = 1,
    exportSchema = false
)
abstract class WishlistDatabase : RoomDatabase() {

    abstract fun wishlistDao(): WishlistDao

    companion object {
        private const val DATABASE_NAME = "wishlist_room.db"

        @Volatile
        private var INSTANCE: WishlistDatabase? = null

        fun getInstance(context: Context): WishlistDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    WishlistDatabase::class.java,
                    DATABASE_NAME
                ).build().also { INSTANCE = it }
            }
        }

        val DEFAULT_WISHES: List<WishEntity> = listOf(
            WishItem(
                title = "NVIDIA GeForce RTX 5090 Founders Edition",
                brandTag = "NVIDIA • 32GB GDDR7",
                category = "Залізо",
                holiday = "Новий рік 2027",
                priceUsd = 2199,
                priceLabel = "$2,199",
                description = "Флагманська відеокарта на архітектурі Blackwell із 32 ГБ пам'яті GDDR7 та підтримкою DLSS 4. Максимальний FPS у 4K з повним трасуванням променів.",
                imageUrl = "https://images.unsplash.com/photo-1591488320449-011701bb6704?auto=format&fit=crop&w=800&q=80",
                brandColor = Color(0xFF76B900),
                isFulfilled = false
            ).toEntity(),
            WishItem(
                title = "Підписка Claude Max (20x Pro Usage)",
                brandTag = "ANTHROPIC • AI MAX",
                category = "Софт та ШІ",
                holiday = "Новий рік 2027",
                priceUsd = 200,
                priceLabel = "$200 / міс",
                description = "Найпотужніший тарифний план Anthropic із максимальними лімітами запитів, пріоритетним доступом до флагманських моделей та роботою з великими проєктами.",
                imageUrl = "https://images.unsplash.com/photo-1677442136019-21780ecad995?auto=format&fit=crop&w=800&q=80",
                brandColor = Color(0xFFD97757),
                isFulfilled = true
            ).toEntity(),
            WishItem(
                title = "VIP-квиток на WWE WrestleMania (Ringside)",
                brandTag = "WWE • RINGSIDE VIP",
                category = "Івенти",
                holiday = "День народження",
                priceUsd = 1450,
                priceLabel = "$1,450",
                description = "Місце біля самого рингу на головному шоу року WWE. Жива енергетика арени, виходи суперзірок, піротехніка та колекційний мерч у VIP-пакеті.",
                imageUrl = "https://images.unsplash.com/photo-1540747913346-19e32dc3e97e?auto=format&fit=crop&w=800&q=80",
                brandColor = Color(0xFFE11D48),
                isFulfilled = false
            ).toEntity(),
            WishItem(
                title = "ASUS ROG Swift OLED PG32UCDM (32\" 4K)",
                brandTag = "ASUS ROG • 240Hz OLED",
                category = "Залізо",
                holiday = "Новий рік 2027",
                priceUsd = 1299,
                priceLabel = "$1,299",
                description = "32-дюймовий QD-OLED монітор у пару до RTX 5090: роздільна здатність 4K, частота оновлення 240 Гц, відгук 0.03 мс та ідеальний чорний колір.",
                imageUrl = "https://images.unsplash.com/photo-1527443224154-c4a3942d3acf?auto=format&fit=crop&w=800&q=80",
                brandColor = Color(0xFF2563EB),
                isFulfilled = false
            ).toEntity(),
            WishItem(
                title = "Крісло Herman Miller × Logitech G Embody",
                brandTag = "HERMAN MILLER • PRO",
                category = "Комфорт",
                holiday = "День народження",
                priceUsd = 1795,
                priceLabel = "$1,795",
                description = "Ергономічне крісло преміум-класу з динамічною підтримкою хребта та охолоджуючою піною для багатогодинного кодингу та ігрових сесій без втоми.",
                imageUrl = "https://images.unsplash.com/photo-1505843490538-5133c6c7d0e1?auto=format&fit=crop&w=800&q=80",
                brandColor = Color(0xFF0891B2),
                isFulfilled = false
            ).toEntity()
        )

        suspend fun seedIfEmpty(dao: WishlistDao) {
            if (dao.getSavedUsd() == null) {
                dao.upsertWallet(WalletEntity(id = 1, savedUsd = 1650))
            }
            if (dao.getWishesCount() == 0) {
                dao.insertAllWishes(DEFAULT_WISHES)
            }
        }

        suspend fun resetToDefaults(dao: WishlistDao) {
            dao.clearAllWishes()
            dao.upsertWallet(WalletEntity(id = 1, savedUsd = 1650))
            dao.insertAllWishes(DEFAULT_WISHES)
        }
    }
}
