package com.catalyst.ai.util

import com.catalyst.ai.ui.AccountCatalog
import com.catalyst.ai.ui.AccountGroup
import com.catalyst.ai.ui.buildActiveAccountList
import com.catalyst.ai.ui.canonicalAccountName
import com.catalyst.ai.ui.matchWalletFromText
import com.catalyst.ai.ui.styleForAccount
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountCatalogTest {

    @Test
    fun catalog_containsCompleteEwalletsDigitalBanksAndBanksWithoutDuplicates() {
        val names = AccountCatalog.map { it.name.lowercase() }
        assertEquals(names.distinct().size, names.size)

        val expected = listOf(
            "DANA", "GoPay", "OVO", "ShopeePay", "LinkAja",
            "Krom Bank", "Bank Jago", "SeaBank", "Blu by BCA", "Jenius",
            "Bank Neo (BNC)", "Allo Bank", "Superbank", "Bank Saqu",
            "BCA", "Mandiri", "BRI", "BNI", "BSI", "CIMB Niaga"
        )
        expected.forEach { target ->
            assertTrue("Missing $target in AccountCatalog", AccountCatalog.any { it.name == target })
        }
    }

    @Test
    fun styleForAccount_assignsLogosAndCorrectGroups() {
        val krom = styleForAccount("Krom Bank")
        assertEquals(AccountGroup.DIGITAL_BANK, krom.group)
        assertTrue(krom.logoKey.isNotBlank())

        val jago = styleForAccount("Jago")
        assertEquals("Bank Jago", jago.name)
        assertEquals(AccountGroup.DIGITAL_BANK, jago.group)

        val gopay = styleForAccount("GoPay")
        assertEquals(AccountGroup.EWALLET, gopay.group)
        assertTrue(gopay.logoKey.isNotBlank())

        val bca = styleForAccount("BCA")
        assertEquals(AccountGroup.BANK, bca.group)
        assertTrue(bca.logoKey.isNotBlank())
    }

    @Test
    fun activeAccountList_onlyIncludesAddedOrTxAccounts() {
        val activeBeforeAdd = buildActiveAccountList(
            addedAccounts = emptyList(),
            txAccounts = listOf("Tunai", "BCA"),
            accountOrder = listOf("BCA", "Tunai", "Krom Bank"),
            fallbackToStarterIfEmpty = false
        )
        assertEquals(listOf("BCA", "Tunai"), activeBeforeAdd)
        assertFalse(activeBeforeAdd.contains("Krom Bank"))

        val activeAfterAdd = buildActiveAccountList(
            addedAccounts = listOf("krom", "SeaBank"),
            txAccounts = listOf("Tunai", "BCA"),
            accountOrder = listOf("Krom Bank", "BCA", "Tunai"),
            fallbackToStarterIfEmpty = false
        )
        assertEquals(listOf("Krom Bank", "BCA", "Tunai", "SeaBank"), activeAfterAdd)
    }

    @Test
    fun matchWalletFromText_detectsDigitalBanksAndEwalletsCleanly() {
        assertEquals("Krom Bank", matchWalletFromText("Transfer masuk dari Krom Bank"))
        assertEquals("Bank Jago", matchWalletFromText("Bank Jago Kantong Utama"))
        assertEquals("SeaBank", matchWalletFromText("Top up SeaBank Indonesia"))
        assertEquals("Blu by BCA", matchWalletFromText("Blu by BCA Digital"))
        assertEquals("BCA", matchWalletFromText("Transfer myBCA ke Mandiri"))
        assertEquals("GoPay", matchWalletFromText("Pembayaran GoPay QRIS"))
        assertEquals("DANA", canonicalAccountName("dana"))
    }
}
