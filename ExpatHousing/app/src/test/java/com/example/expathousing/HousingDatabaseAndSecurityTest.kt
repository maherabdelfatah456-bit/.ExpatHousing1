package com.example.expathousing

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.expathousing.data.HousingDatabaseHelper
import com.example.expathousing.data.HousingDatabaseHelper.AvailabilityFilter
import com.example.expathousing.util.SecurityUtils
import com.example.expathousing.util.ValidationUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class HousingDatabaseAndSecurityTest {

    private lateinit var context: Context
    private lateinit var db: HousingDatabaseHelper

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(HousingDatabaseHelper.DATABASE_NAME)
        val field = HousingDatabaseHelper::class.java.getDeclaredField("instance")
        field.isAccessible = true
        field.set(null, null)
        db = HousingDatabaseHelper.getInstance(context)
    }

    @Test
    fun passwordHashingUsesSaltedSha256() {
        val salt1 = SecurityUtils.generateSalt()
        val salt2 = SecurityUtils.generateSalt()
        assertNotEquals(salt1, salt2)

        val hash1 = SecurityUtils.hashPassword("123456", salt1)
        val hash2 = SecurityUtils.hashPassword("123456", salt2)
        assertEquals(64, hash1.length)
        assertNotEquals(hash1, hash2)
        assertTrue(SecurityUtils.verifyPassword("123456", salt1, hash1))
        assertFalse(SecurityUtils.verifyPassword("wrong", salt1, hash1))
    }

    @Test
    fun egyptianPhoneValidationAndWhatsAppFormatting() {
        assertTrue(ValidationUtils.isValidEgyptianPhone("01012345678"))
        assertTrue(ValidationUtils.isValidEgyptianPhone("01123456789"))
        assertTrue(ValidationUtils.isValidEgyptianPhone("01234567890"))
        assertTrue(ValidationUtils.isValidEgyptianPhone("01551234567"))
        assertFalse(ValidationUtils.isValidEgyptianPhone("01312345678"))
        assertFalse(ValidationUtils.isValidEgyptianPhone("0101234"))
        assertEquals("+201012345678", ValidationUtils.formatWhatsAppInternational("01012345678"))
    }

    @Test
    fun seedDataHasDemoUserAndSixApartmentsAndSupportsFiltersFavoritesReviews() {
        val demoUser = db.authenticate("student", "123456")
        assertNotNull(demoUser)
        assertEquals("جامعة الإسكندرية", demoUser!!.university)
        assertNull(db.authenticate("student", "wrongpass"))

        val allApts = db.getApartments(demoUser.id, AvailabilityFilter.ALL, null)
        assertEquals(6, allApts.size)

        val availableOnly = db.getApartments(demoUser.id, AvailabilityFilter.AVAILABLE, null)
        assertEquals(5, availableOnly.size)

        val unavailableAssiut = db.getApartments(
            demoUser.id,
            AvailabilityFilter.UNAVAILABLE,
            "جامعة أسيوط"
        )
        assertEquals(1, unavailableAssiut.size)
        assertEquals("جامعة أسيوط", unavailableAssiut.first().university)

        val alexAvailable = db.getApartments(
            demoUser.id,
            AvailabilityFilter.AVAILABLE,
            "جامعة الإسكندرية"
        )
        assertEquals(1, alexAvailable.size)

        val targetId = allApts.first().id
        assertTrue(db.toggleFavorite(demoUser.id, targetId))
        assertEquals(1, db.getFavoriteApartments(demoUser.id).size)
        assertFalse(db.toggleFavorite(demoUser.id, targetId))
        assertEquals(0, db.getFavoriteApartments(demoUser.id).size)

        val newAvg = db.addReview(targetId, demoUser.id, demoUser.fullName, 5, "رائعة جداً")
        assertTrue(newAvg in 1.0..5.0)
        val refreshed = db.getApartmentById(targetId, demoUser.id)
        assertNotNull(refreshed)
        assertEquals(newAvg, refreshed!!.avgRating, 0.01)

        val dupReg = db.registerUser("مستخدم مكرر", "student", "123456", "01011112222", "جامعة القاهرة")
        assertTrue(dupReg is HousingDatabaseHelper.RegisterResult.DuplicateUsername)

        val newReg = db.registerUser("محمد حسن", "mohamed2026", "pass123", "01099887766", "جامعة المنصورة")
        assertTrue(newReg is HousingDatabaseHelper.RegisterResult.Success)
    }
}
