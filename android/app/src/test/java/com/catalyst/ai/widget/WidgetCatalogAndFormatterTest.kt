package com.catalyst.ai.widget

import com.catalyst.ai.network.AppVersionComparator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetCatalogAndFormatterTest {

    @Test
    fun `catalog exposes all 13 feature widgets with unique ids providers and icons`() {
        val all = WidgetCatalog.all
        assertEquals(13, all.size)

        val expectedIds = setOf(
            "dashboard", "quick", "wallet", "streak", "stats",
            "vault", "crypto", "money", "debt", "recurring",
            "business", "reception", "autocapture"
        )
        assertEquals(expectedIds, all.map { it.id }.toSet())
        assertEquals(all.size, all.map { it.providerClass }.toSet().size)
        assertEquals(all.size, all.map { it.iconRes }.toSet().size)

        all.forEach { spec ->
            assertTrue("Title must not be blank for ${spec.id}", spec.title.isNotBlank())
            assertTrue("Description must not be blank for ${spec.id}", spec.description.isNotBlank())
            assertTrue("Cell size must not be blank for ${spec.id}", spec.cellSize.isNotBlank())
            assertTrue("Target route must not be blank for ${spec.id}", spec.targetRoute.isNotBlank())
            assertTrue("Icon resource must be non-zero for ${spec.id}", spec.iconRes != 0)
        }
    }

    @Test
    fun `widget groups cover every catalog entry`() {
        val grouped = WidgetGroup.entries.flatMap { g -> WidgetCatalog.all.filter { it.group == g } }
        assertEquals(WidgetCatalog.all.size, grouped.size)
        WidgetGroup.entries.forEach { g ->
            assertTrue("Group ${g.name} should have at least 1 widget", WidgetCatalog.all.any { it.group == g })
        }
    }

    @Test
    fun `formatSignedPctCompact handles positive negative zero and non-finite`() {
        assertEquals("+2,5%", WidgetUpdater.formatSignedPctCompact(2.5))
        assertEquals("-1,4%", WidgetUpdater.formatSignedPctCompact(-1.4))
        assertEquals("+0,0%", WidgetUpdater.formatSignedPctCompact(0.0))
        assertEquals("0,0%", WidgetUpdater.formatSignedPctCompact(Double.NaN))
    }

    @Test
    fun `frequencyLabelId maps all recurring frequencies cleanly`() {
        assertEquals("Harian", WidgetUpdater.frequencyLabelId("DAILY"))
        assertEquals("Mingguan", WidgetUpdater.frequencyLabelId("weekly"))
        assertEquals("Bulanan", WidgetUpdater.frequencyLabelId("MONTHLY"))
        assertEquals("Tahunan", WidgetUpdater.frequencyLabelId("YEARLY"))
    }

    @Test
    fun `computeSavingRatePct computes bounded saving rate safely`() {
        assertEquals(40, WidgetUpdater.computeSavingRatePct(income = 10_000_000.0, expense = 6_000_000.0))
        assertEquals(0, WidgetUpdater.computeSavingRatePct(income = 0.0, expense = 500_000.0))
        assertEquals(-50, WidgetUpdater.computeSavingRatePct(income = 2_000_000.0, expense = 3_000_000.0))
        assertEquals(100, WidgetUpdater.computeSavingRatePct(income = 5_000_000.0, expense = 0.0))
    }

    @Test
    fun `release v3_8_4 versionCode 23 upgrades cleanly over v3_8_3-test versionCode 22`() {
        assertTrue(
            AppVersionComparator.isUpdateAvailable(
                currentCode = 22,
                currentName = "3.8.3-test",
                remoteCode = 23,
                remoteName = "3.8.4"
            )
        )
        assertTrue(
            AppVersionComparator.isUpdateAvailable(
                currentCode = 21,
                currentName = "3.8.3",
                remoteCode = 23,
                remoteName = "3.8.4"
            )
        )
        assertFalse(
            AppVersionComparator.isUpdateAvailable(
                currentCode = 23,
                currentName = "3.8.4",
                remoteCode = 23,
                remoteName = "3.8.4"
            )
        )
    }
}
