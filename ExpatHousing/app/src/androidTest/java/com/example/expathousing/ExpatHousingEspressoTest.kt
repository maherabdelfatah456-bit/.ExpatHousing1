package com.example.expathousing

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.closeSoftKeyboard
import androidx.test.espresso.action.ViewActions.replaceText
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.hasErrorText
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.expathousing.ui.HomeActivity
import com.example.expathousing.ui.MainDetailsActivity
import com.example.expathousing.util.SessionManager
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExpatHousingEspressoTest {

    @Before
    fun clearSession() {
        val context = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext
        SessionManager(context).clearSession()
    }

    @Test
    fun loginEmptyFieldsShowsValidationErrors() {
        ActivityScenario.launch(MainDetailsActivity::class.java).use {
            onView(withId(R.id.btnLogin)).perform(click())
            onView(withId(R.id.etUsername))
                .check(matches(hasErrorText("يرجى إدخال اسم المستخدم")))
        }
    }

    @Test
    fun demoLoginOpensHomeAndFiltersWork() {
        ActivityScenario.launch(MainDetailsActivity::class.java).use {
            onView(withId(R.id.etUsername)).perform(replaceText("student"), closeSoftKeyboard())
            onView(withId(R.id.etPassword)).perform(replaceText("123456"), closeSoftKeyboard())
            onView(withId(R.id.btnLogin)).perform(click())

            Thread.sleep(500)
            onView(withId(R.id.tvUserName)).check(matches(isDisplayed()))
            onView(withId(R.id.chipAvailable)).perform(click())
            onView(withId(R.id.rvApartments)).check(matches(isDisplayed()))
        }
    }
}
