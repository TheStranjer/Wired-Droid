package zone.thewired.droid.core.datastore

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes

class AppSettingsTest {
    @Test
    fun `the listen age is two days by default`() {
        assertEquals(2.days, AppSettings().listenMaxAge())
    }

    @Test
    fun `the listen age follows its unit`() {
        val thirtyMinutes = AppSettings(listenMaxAgeAmount = 30, listenMaxAgeUnit = ListenAgeUnit.Minutes)
        assertEquals(30.minutes, thirtyMinutes.listenMaxAge())
        val fiveHours = AppSettings(listenMaxAgeAmount = 5, listenMaxAgeUnit = ListenAgeUnit.Hours)
        assertEquals(5.hours, fiveHours.listenMaxAge())
        val threeDays = AppSettings(listenMaxAgeAmount = 3, listenMaxAgeUnit = ListenAgeUnit.Days)
        assertEquals(3.days, threeDays.listenMaxAge())
    }

    @Test
    fun `the text scale follows the percent`() {
        assertEquals(1f, AppSettings().textScale)
        assertEquals(1.5f, AppSettings(textScalePercent = 150).textScale)
    }
}
