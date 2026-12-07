package com.example.expathousing.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.expathousing.model.Apartment
import com.example.expathousing.model.Review
import com.example.expathousing.model.User
import com.example.expathousing.util.SecurityUtils
import java.util.Locale

class HousingDatabaseHelper private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    enum class AvailabilityFilter {
        ALL, AVAILABLE, UNAVAILABLE
    }

    sealed class RegisterResult {
        data class Success(val user: User) : RegisterResult()
        object DuplicateUsername : RegisterResult()
        object Error : RegisterResult()
    }

    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_USERS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_FULL_NAME TEXT NOT NULL,
                $COL_USERNAME TEXT NOT NULL UNIQUE,
                $COL_PASSWORD_HASH TEXT NOT NULL,
                $COL_SALT TEXT NOT NULL,
                $COL_PHONE TEXT NOT NULL,
                $COL_UNIVERSITY TEXT NOT NULL,
                $COL_AVATAR_PATH TEXT
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_APARTMENTS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_OWNER_ID INTEGER NOT NULL,
                $COL_TITLE TEXT NOT NULL,
                $COL_UNIVERSITY TEXT NOT NULL,
                $COL_PRICE REAL NOT NULL,
                $COL_IS_AVAILABLE INTEGER NOT NULL DEFAULT 1,
                $COL_HAS_WIFI INTEGER NOT NULL DEFAULT 0,
                $COL_HAS_AC INTEGER NOT NULL DEFAULT 0,
                $COL_HAS_WASHER INTEGER NOT NULL DEFAULT 0,
                $COL_BEDS INTEGER NOT NULL DEFAULT 1,
                $COL_DESCRIPTION TEXT NOT NULL,
                $COL_LANDLORD_PHONE TEXT NOT NULL,
                $COL_IMAGE_PATHS TEXT NOT NULL,
                $COL_AVG_RATING REAL NOT NULL DEFAULT 0.0,
                $COL_CREATED_AT INTEGER NOT NULL,
                FOREIGN KEY($COL_OWNER_ID) REFERENCES $TABLE_USERS($COL_ID) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_FAVORITES (
                $COL_USER_ID INTEGER NOT NULL,
                $COL_APARTMENT_ID INTEGER NOT NULL,
                PRIMARY KEY ($COL_USER_ID, $COL_APARTMENT_ID),
                FOREIGN KEY($COL_USER_ID) REFERENCES $TABLE_USERS($COL_ID) ON DELETE CASCADE,
                FOREIGN KEY($COL_APARTMENT_ID) REFERENCES $TABLE_APARTMENTS($COL_ID) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE $TABLE_REVIEWS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_APARTMENT_ID INTEGER NOT NULL,
                $COL_USER_ID INTEGER NOT NULL,
                $COL_USER_NAME TEXT NOT NULL,
                $COL_RATING INTEGER NOT NULL CHECK($COL_RATING >= 1 AND $COL_RATING <= 5),
                $COL_COMMENT TEXT NOT NULL,
                $COL_CREATED_AT INTEGER NOT NULL,
                FOREIGN KEY($COL_APARTMENT_ID) REFERENCES $TABLE_APARTMENTS($COL_ID) ON DELETE CASCADE,
                FOREIGN KEY($COL_USER_ID) REFERENCES $TABLE_USERS($COL_ID) ON DELETE CASCADE
            )
            """.trimIndent()
        )

        seedInitialData(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_REVIEWS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_FAVORITES")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_APARTMENTS")
        db.execSQL("DROP TABLE IF EXISTS $TABLE_USERS")
        onCreate(db)
    }

    private fun seedInitialData(db: SQLiteDatabase) {
        val now = System.currentTimeMillis()
        val salt = SecurityUtils.generateSalt()
        val passwordHash = SecurityUtils.hashPassword("123456", salt)

        val demoUserValues = ContentValues().apply {
            put(COL_FULL_NAME, "أحمد محمد علي")
            put(COL_USERNAME, "student")
            put(COL_PASSWORD_HASH, passwordHash)
            put(COL_SALT, salt)
            put(COL_PHONE, "01012345678")
            put(COL_UNIVERSITY, "جامعة الإسكندرية")
            putNull(COL_AVATAR_PATH)
        }
        val demoUserId = db.insert(TABLE_USERS, null, demoUserValues)

        data class SeedApartment(
            val title: String,
            val university: String,
            val price: Double,
            val isAvailable: Boolean,
            val hasWifi: Boolean,
            val hasAc: Boolean,
            val hasWasher: Boolean,
            val beds: Int,
            val description: String,
            val phone: String,
            val images: String
        )

        val seedApartments = listOf(
            SeedApartment(
                title = "شقة فاخرة قريبة من مجمع الكليات بالشاطبي",
                university = "جامعة الإسكندرية",
                price = 3200.0,
                isAvailable = true,
                hasWifi = true,
                hasAc = true,
                hasWasher = true,
                beds = 3,
                description = "شقة مشمسة ومفروشة بالكامل على بُعد 5 دقائق سيراً من المجمع النظري بالشاطبي، تتضمن إنترنت فايبر فائق السرعة ومكتب دراسة لكل طالب.",
                phone = "01098765432",
                images = "drawable://apt_alex|drawable://apt_interior_living|drawable://apt_interior_room"
            ),
            SeedApartment(
                title = "سكن طلابي هادئ بالعباسية بجوار المترو",
                university = "جامعة عين شمس",
                price = 2800.0,
                isAvailable = true,
                hasWifi = true,
                hasAc = true,
                hasWasher = false,
                beds = 2,
                description = "شقة مجددة بالكامل قريبة من البوابة الرئيسية لجامعة عين شمس ومحطة مترو العباسية، مناسبة لطلاب الهندسة والطب الباحثين عن الهدوء.",
                phone = "01123456789",
                images = "drawable://apt_ain_shams|drawable://apt_interior_room|drawable://apt_interior_living"
            ),
            SeedApartment(
                title = "شقة مفروشة بالكامل بشارع الجامعة الرئيسي",
                university = "جامعة كفر الشيخ",
                price = 2100.0,
                isAvailable = true,
                hasWifi = true,
                hasAc = false,
                hasWasher = true,
                beds = 3,
                description = "موقع متميز أمام الحرم الجامعي مباشرة وقريب من كافة المواصلات والمطاعم، تحتوي على مطبخ مجهز بالكامل وغسالة أوتوماتيك.",
                phone = "01234567890",
                images = "drawable://apt_kafr|drawable://apt_interior_living|drawable://apt_interior_room"
            ),
            SeedApartment(
                title = "استوديو مكيف أمام البوابة الرئيسية",
                university = "جامعة أسيوط",
                price = 1900.0,
                isAvailable = false,
                hasWifi = true,
                hasAc = true,
                hasWasher = false,
                beds = 1,
                description = "استوديو فردي مميز بتجهيز فندقي أمام البوابة الرئيسية لجامعة أسيوط، هادئ ومكيف بالكامل ومثالي لطلاب الدراسات العليا.",
                phone = "01551234567",
                images = "drawable://apt_assiut|drawable://apt_interior_room|drawable://apt_interior_living"
            ),
            SeedApartment(
                title = "شقة حديثة بحي الجامعة قريبة من الخدمات",
                university = "جامعة المنصورة",
                price = 2600.0,
                isAvailable = true,
                hasWifi = true,
                hasAc = true,
                hasWasher = true,
                beds = 4,
                description = "شقة واسعة في قلب حي الجامعة بالمنصورة على مقربة من كلية الطب والمكتبة المركزية، شاملة الغاز الطبيعي وإنترنت سريع.",
                phone = "01066554433",
                images = "drawable://apt_mansoura|drawable://apt_interior_living|drawable://apt_interior_room"
            ),
            SeedApartment(
                title = "سكن مريح بمنطقة القومية للطلاب المغتربين",
                university = "جامعة الزقازيق",
                price = 2200.0,
                isAvailable = true,
                hasWifi = false,
                hasAc = true,
                hasWasher = true,
                beds = 2,
                description = "سكن راقٍ وآمن بمنطقة القومية على بُعد دقائق من كليات جامعة الزقازيق، عمارة هادئة ببواب وإشراف مستمر.",
                phone = "01144332211",
                images = "drawable://apt_zagazig|drawable://apt_interior_room|drawable://apt_interior_living"
            )
        )

        val insertedIds = mutableListOf<Long>()
        seedApartments.forEachIndexed { index, apt ->
            val values = ContentValues().apply {
                put(COL_OWNER_ID, demoUserId)
                put(COL_TITLE, apt.title)
                put(COL_UNIVERSITY, apt.university)
                put(COL_PRICE, apt.price)
                put(COL_IS_AVAILABLE, if (apt.isAvailable) 1 else 0)
                put(COL_HAS_WIFI, if (apt.hasWifi) 1 else 0)
                put(COL_HAS_AC, if (apt.hasAc) 1 else 0)
                put(COL_HAS_WASHER, if (apt.hasWasher) 1 else 0)
                put(COL_BEDS, apt.beds)
                put(COL_DESCRIPTION, apt.description)
                put(COL_LANDLORD_PHONE, apt.phone)
                put(COL_IMAGE_PATHS, apt.images)
                put(COL_AVG_RATING, 0.0)
                put(COL_CREATED_AT, now - (index * 3600_000L))
            }
            insertedIds.add(db.insert(TABLE_APARTMENTS, null, values))
        }

        val seedReviews = listOf(
            Triple(0, 5, "شقة ممتازة وقريبة جداً من الكلية والإنترنت سريع ومستقر."),
            Triple(0, 4, "المكان نظيف والمنطقة آمنة والخدمات متوفرة طوال اليوم."),
            Triple(1, 5, "أفضل سكن قريب من مترو العباسية والهدوء يساعد على المذاكرة."),
            Triple(2, 4, "سعر مناسب مقارنة بالموقع والفرش نظيف ومرتب."),
            Triple(3, 5, "استوديو رائع ومريح للغاية خصوصاً في فترة الامتحانات."),
            Triple(4, 4, "مساحة ممتازة وتقسيم الغرف مريح لعدد 4 طلاب."),
            Triple(5, 5, "تعامل راقٍ من المالك والمكان آمن وقريب من الجامعة.")
        )

        seedReviews.forEachIndexed { idx, (aptIdx, rating, comment) ->
            val aptId = insertedIds.getOrNull(aptIdx) ?: return@forEachIndexed
            val reviewValues = ContentValues().apply {
                put(COL_APARTMENT_ID, aptId)
                put(COL_USER_ID, demoUserId)
                put(COL_USER_NAME, if (idx % 2 == 0) "أحمد محمد علي" else "سارة محمود")
                put(COL_RATING, rating)
                put(COL_COMMENT, comment)
                put(COL_CREATED_AT, now - ((idx + 1) * 1800_000L))
            }
            db.insert(TABLE_REVIEWS, null, reviewValues)
        }

        insertedIds.forEach { aptId ->
            recalculateApartmentRating(db, aptId)
        }
    }

    fun authenticate(username: String, password: String): User? {
        val trimmedUsername = username.trim()
        val db = readableDatabase
        db.rawQuery(
            """
            SELECT $COL_ID, $COL_FULL_NAME, $COL_USERNAME, $COL_PASSWORD_HASH, $COL_SALT,
                   $COL_PHONE, $COL_UNIVERSITY, $COL_AVATAR_PATH
            FROM $TABLE_USERS
            WHERE LOWER($COL_USERNAME) = LOWER(?)
            LIMIT 1
            """.trimIndent(),
            arrayOf(trimmedUsername)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                val hash = cursor.getString(cursor.getColumnIndexOrThrow(COL_PASSWORD_HASH))
                val salt = cursor.getString(cursor.getColumnIndexOrThrow(COL_SALT))
                if (SecurityUtils.verifyPassword(password, salt, hash)) {
                    return User(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                        fullName = cursor.getString(cursor.getColumnIndexOrThrow(COL_FULL_NAME)),
                        username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                        phone = cursor.getString(cursor.getColumnIndexOrThrow(COL_PHONE)),
                        university = cursor.getString(cursor.getColumnIndexOrThrow(COL_UNIVERSITY)),
                        avatarPath = cursor.getString(cursor.getColumnIndexOrThrow(COL_AVATAR_PATH))
                    )
                }
            }
        }
        return null
    }

    fun registerUser(
        fullName: String,
        username: String,
        password: String,
        phone: String,
        university: String
    ): RegisterResult {
        val normalizedUsername = username.trim()
        val db = writableDatabase
        db.rawQuery(
            "SELECT $COL_ID FROM $TABLE_USERS WHERE LOWER($COL_USERNAME) = LOWER(?) LIMIT 1",
            arrayOf(normalizedUsername)
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return RegisterResult.DuplicateUsername
            }
        }

        val salt = SecurityUtils.generateSalt()
        val hash = SecurityUtils.hashPassword(password, salt)
        val values = ContentValues().apply {
            put(COL_FULL_NAME, fullName.trim())
            put(COL_USERNAME, normalizedUsername)
            put(COL_PASSWORD_HASH, hash)
            put(COL_SALT, salt)
            put(COL_PHONE, phone.trim())
            put(COL_UNIVERSITY, university.trim())
            putNull(COL_AVATAR_PATH)
        }
        val newId = db.insert(TABLE_USERS, null, values)
        if (newId == -1L) return RegisterResult.Error

        return RegisterResult.Success(
            User(
                id = newId,
                fullName = fullName.trim(),
                username = normalizedUsername,
                phone = phone.trim(),
                university = university.trim(),
                avatarPath = null
            )
        )
    }

    fun getUserById(userId: Long): User? {
        if (userId <= 0) return null
        val db = readableDatabase
        db.rawQuery(
            """
            SELECT $COL_ID, $COL_FULL_NAME, $COL_USERNAME, $COL_PHONE, $COL_UNIVERSITY, $COL_AVATAR_PATH
            FROM $TABLE_USERS
            WHERE $COL_ID = ?
            LIMIT 1
            """.trimIndent(),
            arrayOf(userId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return User(
                    id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                    fullName = cursor.getString(cursor.getColumnIndexOrThrow(COL_FULL_NAME)),
                    username = cursor.getString(cursor.getColumnIndexOrThrow(COL_USERNAME)),
                    phone = cursor.getString(cursor.getColumnIndexOrThrow(COL_PHONE)),
                    university = cursor.getString(cursor.getColumnIndexOrThrow(COL_UNIVERSITY)),
                    avatarPath = cursor.getString(cursor.getColumnIndexOrThrow(COL_AVATAR_PATH))
                )
            }
        }
        return null
    }

    fun updateUserProfile(
        userId: Long,
        fullName: String,
        phone: String,
        university: String,
        newPassword: String?,
        avatarPath: String?
    ): Boolean {
        val values = ContentValues().apply {
            put(COL_FULL_NAME, fullName.trim())
            put(COL_PHONE, phone.trim())
            put(COL_UNIVERSITY, university.trim())
            if (!newPassword.isNullOrBlank()) {
                val salt = SecurityUtils.generateSalt()
                put(COL_SALT, salt)
                put(COL_PASSWORD_HASH, SecurityUtils.hashPassword(newPassword, salt))
            }
            if (avatarPath != null) {
                put(COL_AVATAR_PATH, avatarPath)
            }
        }
        val rows = writableDatabase.update(
            TABLE_USERS,
            values,
            "$COL_ID = ?",
            arrayOf(userId.toString())
        )
        return rows > 0
    }

    fun getApartments(
        currentUserId: Long,
        availabilityFilter: AvailabilityFilter,
        universityFilter: String?
    ): List<Apartment> {
        val db = readableDatabase
        val whereClauses = mutableListOf<String>()
        val args = mutableListOf<String>()

        args.add(currentUserId.toString())

        when (availabilityFilter) {
            AvailabilityFilter.AVAILABLE -> whereClauses.add("a.$COL_IS_AVAILABLE = 1")
            AvailabilityFilter.UNAVAILABLE -> whereClauses.add("a.$COL_IS_AVAILABLE = 0")
            AvailabilityFilter.ALL -> Unit
        }

        if (!universityFilter.isNullOrBlank()) {
            whereClauses.add("a.$COL_UNIVERSITY = ?")
            args.add(universityFilter)
        }

        val whereSql = if (whereClauses.isNotEmpty()) {
            "WHERE " + whereClauses.joinToString(" AND ")
        } else {
            ""
        }

        val query = """
            SELECT a.*, CASE WHEN f.$COL_USER_ID IS NOT NULL THEN 1 ELSE 0 END AS is_fav
            FROM $TABLE_APARTMENTS a
            LEFT JOIN $TABLE_FAVORITES f
              ON a.$COL_ID = f.$COL_APARTMENT_ID AND f.$COL_USER_ID = ?
            $whereSql
            ORDER BY a.$COL_CREATED_AT DESC, a.$COL_ID DESC
        """.trimIndent()

        val result = mutableListOf<Apartment>()
        db.rawQuery(query, args.toTypedArray()).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(cursorToApartment(cursor))
            }
        }
        return result
    }

    fun getApartmentById(apartmentId: Long, currentUserId: Long): Apartment? {
        val query = """
            SELECT a.*, CASE WHEN f.$COL_USER_ID IS NOT NULL THEN 1 ELSE 0 END AS is_fav
            FROM $TABLE_APARTMENTS a
            LEFT JOIN $TABLE_FAVORITES f
              ON a.$COL_ID = f.$COL_APARTMENT_ID AND f.$COL_USER_ID = ?
            WHERE a.$COL_ID = ?
            LIMIT 1
        """.trimIndent()

        readableDatabase.rawQuery(
            query,
            arrayOf(currentUserId.toString(), apartmentId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                return cursorToApartment(cursor)
            }
        }
        return null
    }

    fun insertApartment(
        ownerId: Long,
        title: String,
        university: String,
        price: Double,
        isAvailable: Boolean,
        hasWifi: Boolean,
        hasAc: Boolean,
        hasWasher: Boolean,
        beds: Int,
        description: String,
        landlordPhone: String,
        imagePaths: List<String>
    ): Long {
        val resolvedImages = if (imagePaths.isEmpty()) {
            listOf("drawable://apt_interior_living")
        } else {
            imagePaths
        }
        val values = ContentValues().apply {
            put(COL_OWNER_ID, ownerId)
            put(COL_TITLE, title.trim())
            put(COL_UNIVERSITY, university.trim())
            put(COL_PRICE, price)
            put(COL_IS_AVAILABLE, if (isAvailable) 1 else 0)
            put(COL_HAS_WIFI, if (hasWifi) 1 else 0)
            put(COL_HAS_AC, if (hasAc) 1 else 0)
            put(COL_HAS_WASHER, if (hasWasher) 1 else 0)
            put(COL_BEDS, beds)
            put(COL_DESCRIPTION, description.trim())
            put(COL_LANDLORD_PHONE, landlordPhone.trim())
            put(COL_IMAGE_PATHS, resolvedImages.joinToString("|"))
            put(COL_AVG_RATING, 0.0)
            put(COL_CREATED_AT, System.currentTimeMillis())
        }
        return writableDatabase.insert(TABLE_APARTMENTS, null, values)
    }

    fun toggleFavorite(userId: Long, apartmentId: Long): Boolean {
        val db = writableDatabase
        val exists = db.rawQuery(
            "SELECT 1 FROM $TABLE_FAVORITES WHERE $COL_USER_ID = ? AND $COL_APARTMENT_ID = ? LIMIT 1",
            arrayOf(userId.toString(), apartmentId.toString())
        ).use { it.moveToFirst() }

        return if (exists) {
            db.delete(
                TABLE_FAVORITES,
                "$COL_USER_ID = ? AND $COL_APARTMENT_ID = ?",
                arrayOf(userId.toString(), apartmentId.toString())
            )
            false
        } else {
            val values = ContentValues().apply {
                put(COL_USER_ID, userId)
                put(COL_APARTMENT_ID, apartmentId)
            }
            db.insert(TABLE_FAVORITES, null, values)
            true
        }
    }

    fun getFavoriteApartments(userId: Long): List<Apartment> {
        val query = """
            SELECT a.*, 1 AS is_fav
            FROM $TABLE_APARTMENTS a
            INNER JOIN $TABLE_FAVORITES f
              ON a.$COL_ID = f.$COL_APARTMENT_ID
            WHERE f.$COL_USER_ID = ?
            ORDER BY a.$COL_CREATED_AT DESC, a.$COL_ID DESC
        """.trimIndent()

        val list = mutableListOf<Apartment>()
        readableDatabase.rawQuery(query, arrayOf(userId.toString())).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(cursorToApartment(cursor))
            }
        }
        return list
    }

    fun getReviewsForApartment(apartmentId: Long): List<Review> {
        val list = mutableListOf<Review>()
        readableDatabase.rawQuery(
            """
            SELECT * FROM $TABLE_REVIEWS
            WHERE $COL_APARTMENT_ID = ?
            ORDER BY $COL_CREATED_AT DESC, $COL_ID DESC
            """.trimIndent(),
            arrayOf(apartmentId.toString())
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(
                    Review(
                        id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
                        apartmentId = cursor.getLong(cursor.getColumnIndexOrThrow(COL_APARTMENT_ID)),
                        userId = cursor.getLong(cursor.getColumnIndexOrThrow(COL_USER_ID)),
                        userName = cursor.getString(cursor.getColumnIndexOrThrow(COL_USER_NAME)),
                        rating = cursor.getInt(cursor.getColumnIndexOrThrow(COL_RATING)),
                        comment = cursor.getString(cursor.getColumnIndexOrThrow(COL_COMMENT)),
                        createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT))
                    )
                )
            }
        }
        return list
    }

    fun addReview(
        apartmentId: Long,
        userId: Long,
        userName: String,
        rating: Int,
        comment: String
    ): Double {
        val db = writableDatabase
        val clampedRating = rating.coerceIn(1, 5)
        db.beginTransaction()
        return try {
            val values = ContentValues().apply {
                put(COL_APARTMENT_ID, apartmentId)
                put(COL_USER_ID, userId)
                put(COL_USER_NAME, userName.trim())
                put(COL_RATING, clampedRating)
                put(COL_COMMENT, comment.trim())
                put(COL_CREATED_AT, System.currentTimeMillis())
            }
            db.insert(TABLE_REVIEWS, null, values)
            val newAvg = recalculateApartmentRating(db, apartmentId)
            db.setTransactionSuccessful()
            newAvg
        } finally {
            db.endTransaction()
        }
    }

    private fun recalculateApartmentRating(db: SQLiteDatabase, apartmentId: Long): Double {
        var avg = 0.0
        db.rawQuery(
            "SELECT COALESCE(AVG($COL_RATING), 0.0) FROM $TABLE_REVIEWS WHERE $COL_APARTMENT_ID = ?",
            arrayOf(apartmentId.toString())
        ).use { cursor ->
            if (cursor.moveToFirst()) {
                avg = String.format(Locale.US, "%.1f", cursor.getDouble(0)).toDouble()
            }
        }
        val updateValues = ContentValues().apply {
            put(COL_AVG_RATING, avg)
        }
        db.update(
            TABLE_APARTMENTS,
            updateValues,
            "$COL_ID = ?",
            arrayOf(apartmentId.toString())
        )
        return avg
    }

    private fun cursorToApartment(cursor: android.database.Cursor): Apartment {
        val rawImages = cursor.getString(cursor.getColumnIndexOrThrow(COL_IMAGE_PATHS)) ?: ""
        val images = rawImages.split("|").map { it.trim() }.filter { it.isNotEmpty() }
        return Apartment(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
            ownerId = cursor.getLong(cursor.getColumnIndexOrThrow(COL_OWNER_ID)),
            title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
            university = cursor.getString(cursor.getColumnIndexOrThrow(COL_UNIVERSITY)),
            price = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_PRICE)),
            isAvailable = cursor.getInt(cursor.getColumnIndexOrThrow(COL_IS_AVAILABLE)) == 1,
            hasWifi = cursor.getInt(cursor.getColumnIndexOrThrow(COL_HAS_WIFI)) == 1,
            hasAc = cursor.getInt(cursor.getColumnIndexOrThrow(COL_HAS_AC)) == 1,
            hasWasher = cursor.getInt(cursor.getColumnIndexOrThrow(COL_HAS_WASHER)) == 1,
            beds = cursor.getInt(cursor.getColumnIndexOrThrow(COL_BEDS)),
            description = cursor.getString(cursor.getColumnIndexOrThrow(COL_DESCRIPTION)),
            landlordPhone = cursor.getString(cursor.getColumnIndexOrThrow(COL_LANDLORD_PHONE)),
            imagePaths = images,
            avgRating = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AVG_RATING)),
            createdAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CREATED_AT)),
            isFavorite = cursor.getInt(cursor.getColumnIndexOrThrow("is_fav")) == 1
        )
    }

    companion object {
        const val DATABASE_NAME = "expat_housing.db"
        const val DATABASE_VERSION = 1

        private const val TABLE_USERS = "users"
        private const val TABLE_APARTMENTS = "apartments"
        private const val TABLE_FAVORITES = "favorites"
        private const val TABLE_REVIEWS = "reviews"

        private const val COL_ID = "id"
        private const val COL_FULL_NAME = "full_name"
        private const val COL_USERNAME = "username"
        private const val COL_PASSWORD_HASH = "password_hash"
        private const val COL_SALT = "salt"
        private const val COL_PHONE = "phone"
        private const val COL_UNIVERSITY = "university"
        private const val COL_AVATAR_PATH = "avatar_path"

        private const val COL_OWNER_ID = "owner_id"
        private const val COL_TITLE = "title"
        private const val COL_PRICE = "price"
        private const val COL_IS_AVAILABLE = "is_available"
        private const val COL_HAS_WIFI = "has_wifi"
        private const val COL_HAS_AC = "has_ac"
        private const val COL_HAS_WASHER = "has_washer"
        private const val COL_BEDS = "beds"
        private const val COL_DESCRIPTION = "description"
        private const val COL_LANDLORD_PHONE = "landlord_phone"
        private const val COL_IMAGE_PATHS = "image_paths"
        private const val COL_AVG_RATING = "avg_rating"
        private const val COL_CREATED_AT = "created_at"

        private const val COL_USER_ID = "user_id"
        private const val COL_APARTMENT_ID = "apartment_id"
        private const val COL_USER_NAME = "user_name"
        private const val COL_RATING = "rating"
        private const val COL_COMMENT = "comment"

        @Volatile
        private var instance: HousingDatabaseHelper? = null

        fun getInstance(context: Context): HousingDatabaseHelper {
            return instance ?: synchronized(this) {
                instance ?: HousingDatabaseHelper(context).also { instance = it }
            }
        }
    }
}
