package com.catalyst.ai.util

import com.catalyst.ai.data.BankDepositEntity
import com.catalyst.ai.data.BudgetEntity
import com.catalyst.ai.data.CreditCardEntity
import com.catalyst.ai.data.CreditInstallmentEntity
import com.catalyst.ai.data.CryptoAssetEntity
import com.catalyst.ai.data.CustomBlockRuleDto
import com.catalyst.ai.data.CustomCategoryDto
import com.catalyst.ai.data.DashboardDataResponse
import com.catalyst.ai.data.DebtEntity
import com.catalyst.ai.data.DebtType
import com.catalyst.ai.data.TransactionEntity
import com.catalyst.ai.data.UploadReceiptPhotoResponse
import com.catalyst.ai.data.normalizeCustomBlockRules
import com.catalyst.ai.network.AppVersionComparator
import com.catalyst.ai.network.GeminiApiKeyValidator
import com.catalyst.ai.network.GeminiKeyValidationResult
import com.catalyst.ai.service.MacroDroidNotificationPayload
import com.catalyst.ai.service.MacroDroidParser
import com.catalyst.ai.ui.components.AnimatedCurrencyHelper
import com.catalyst.ai.ui.screen.FloatingBubblePhysics
import com.catalyst.ai.ui.screen.normalizeCustomCategoryNameInput
import com.catalyst.ai.ui.screen.resolveCustomCategoryToSave
import com.catalyst.ai.ui.theme.AppColorTheme
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BigUpdateV390Test {

    // ── 1. Filter Blokir Mandiri ───────────────────────────────────────────

    @Test
    fun `normalizeCustomBlockRules deduplicates, drops too-short patterns, and preserves app scope`() {
        val raw = listOf(
            CustomBlockRuleDto(id = "r1", pattern = "  Cashback   Voucher ", appFilter = "GoPay", createdAt = 100L),
            CustomBlockRuleDto(id = "r2", pattern = "cashback voucher", appFilter = "gopay", createdAt = 200L),
            CustomBlockRuleDto(id = "r3", pattern = "x", appFilter = "", createdAt = 300L),
            CustomBlockRuleDto(id = "r4", pattern = "Promo Flash Sale", appFilter = "", createdAt = 400L)
        )
        val norm = normalizeCustomBlockRules(raw)
        assertEquals(2, norm.size)
        assertEquals("Cashback Voucher", norm[0].pattern)
        assertEquals("GoPay", norm[0].appFilter)
        assertEquals("Promo Flash Sale", norm[1].pattern)
        assertEquals("", norm[1].appFilter)
    }

    @Test
    fun `MacroDroidParser matchesCustomBlockRule honors global vs app-scoped rules and suggests clean pattern`() {
        val rules = listOf(
            CustomBlockRuleDto(id = "r1", pattern = "limit buat kamu", appFilter = "GoPay"),
            CustomBlockRuleDto(id = "r2", pattern = "dana kaget spesial", appFilter = "")
        )

        val gopayPromo = MacroDroidNotificationPayload(
            appPackage = "com.gojek.app",
            appName = "GoPay",
            title = "GoPay Later",
            text = "Limit buat kamu bayar QRIS nambah Rp500.000. Klik di sini!"
        )
        val matchedGoPay = MacroDroidParser.matchesCustomBlockRule(gopayPromo, rules)
        assertNotNull(matchedGoPay)
        assertEquals("r1", matchedGoPay?.id)

        // App-scoped rule for GoPay should NOT block an unrelated bank app
        val bcaNotif = MacroDroidNotificationPayload(
            appPackage = "com.bca",
            appName = "BCA",
            title = "Info",
            text = "Limit buat kamu sudah aktif"
        )
        assertNull(MacroDroidParser.matchesCustomBlockRule(bcaNotif, rules))

        // Global rule (appFilter = "") blocks across any app
        val danaPromo = MacroDroidNotificationPayload(
            appPackage = "id.dana",
            appName = "DANA",
            title = "DANA Kaget Spesial Hari Ini",
            text = "Klaim Rp 50.000 sekarang"
        )
        val matchedGlobal = MacroDroidParser.matchesCustomBlockRule(danaPromo, rules)
        assertNotNull(matchedGlobal)
        assertEquals("r2", matchedGlobal?.id)

        // Suggested pattern strips dynamic Rp nominal so it matches future promos too
        val suggestion = MacroDroidParser.suggestBlockPattern(
            rawText = "Limit buat kamu bayar QRIS nambah Rp500.000. Klik di sini"
        )
        assertFalse(suggestion.contains("500.000"))
        assertTrue(suggestion.lowercase().contains("limit buat kamu"))
    }

    // ── 2. Kartu Kredit & PayLater Khusus ──────────────────────────────────

    @Test
    fun `CreditCardCalculator computes revolving, installments, utilization, and due countdown accurately`() {
        val card = CreditCardEntity(
            id = "cc_bca",
            name = "BCA Everyday Card",
            issuer = "BCA",
            cardType = CreditCardEntity.TYPE_CREDIT_CARD,
            linkedAccount = "BCA Everyday Card",
            creditLimit = 10_000_000.0,
            billingDay = 15,
            dueDay = 28,
            lastFour = "4821",
            active = true
        )
        val txs = listOf(
            // Belanja pakai kartu kredit → saldo minus Rp 1.500.000
            TransactionEntity(
                id = "tx1", tanggal = "2026-12-10", jam = "12:00",
                tipe = "Pengeluaran", kategori = "Belanja",
                merchant = "Uniqlo", deskripsi = "", jumlah = 1_500_000.0,
                sumber = "manual", akun = "BCA Everyday Card"
            ),
            // Pembayaran sebagian tagihan → saldo +Rp 500.000 (sisa revolving = Rp 1.000.000)
            TransactionEntity(
                id = "tx2", tanggal = "2026-12-12", jam = "14:00",
                tipe = "Pemasukan", kategori = "Transfer",
                merchant = "Bayar Tagihan", deskripsi = "", jumlah = 500_000.0,
                sumber = "manual", akun = "BCA Everyday Card"
            )
        )
        val inst = listOf(
            // Cicilan 6x @ Rp 500.000, sudah bayar 2x → sisa 4x = Rp 2.000.000
            CreditInstallmentEntity(
                id = "inst1", cardId = "cc_bca", title = "iBox MacBook",
                totalAmount = 3_000_000.0, tenorMonths = 6, paidMonths = 2,
                monthlyAmount = 500_000.0, startDate = "2026-10-01", active = true
            )
        )

        val summary = CreditCardCalculator.summarizeCard(card, txs, inst, todayIso = "2026-12-20")
        assertEquals(1_000_000.0, summary.revolvingUsed, 0.01)
        assertEquals(2_000_000.0, summary.installmentRemaining, 0.01)
        assertEquals(500_000.0, summary.monthlyInstallmentDue, 0.01)
        assertEquals(3_000_000.0, summary.totalUsed, 0.01)
        assertEquals(7_000_000.0, summary.availableLimit, 0.01)
        assertEquals(30.0, summary.utilizationPct, 0.01)
        assertEquals(1_500_000.0, summary.estimatedCurrentBill, 0.01)
        assertEquals("2026-12-28", summary.nextDueDate)
        assertEquals(8, summary.daysUntilDue)
        assertEquals("2027-01-15", summary.nextBillingDate)

        // Monthly installment helper with 0% vs flat interest
        assertEquals(500_000.0, CreditCardCalculator.calculateMonthlyInstallment(3_000_000.0, 6, 0.0), 0.01)
        assertEquals(530_000.0, CreditCardCalculator.calculateMonthlyInstallment(3_000_000.0, 6, 1.0), 0.01)
    }

    // ── 3. AI Finance Coach ────────────────────────────────────────────────

    @Test
    fun `AiFinanceContextBuilder builds grounded financial health snapshot and local fallback replies`() {
        val txs = listOf(
            TransactionEntity(
                id = "t1", tanggal = "2026-12-01", jam = "09:00",
                tipe = "Pemasukan", kategori = "Gaji", merchant = "PT Maju",
                deskripsi = "", jumlah = 10_000_000.0, sumber = "manual", akun = "Krom Bank"
            ),
            TransactionEntity(
                id = "t2", tanggal = "2026-12-05", jam = "13:00",
                tipe = "Pengeluaran", kategori = "Makanan", merchant = "Resto",
                deskripsi = "", jumlah = 2_500_000.0, sumber = "manual", akun = "Krom Bank"
            ),
            TransactionEntity(
                id = "t3", tanggal = "2026-11-15", jam = "13:00",
                tipe = "Pengeluaran", kategori = "Makanan", merchant = "Cafe",
                deskripsi = "", jumlah = 3_000_000.0, sumber = "manual", akun = "Krom Bank"
            )
        )
        val budgets = listOf(
            BudgetEntity(id = "b1", kategori = "Makanan", limitAmount = 2_500_000.0, bulan = "2026-12", enabled = true)
        )
        val deposits = listOf(
            BankDepositEntity(
                id = "d1", bankName = "Krom Bank", title = "Deposito 3B",
                sourceAccount = "Krom Bank",
                principal = 5_000_000.0, startDate = "2026-10-01", maturityDate = "2027-01-01",
                status = BankDepositEntity.STATUS_ACTIVE
            )
        )
        val crypto = listOf(
            CryptoAssetEntity(
                id = "c1", coinId = "bitcoin", symbol = "BTC", name = "Bitcoin",
                quantity = 0.01, avgBuyPriceIdr = 100_000_000.0, lastPriceIdr = 150_000_000.0
            )
        )
        val debts = listOf(
            DebtEntity(
                id = "h1", tipe = DebtType.HUTANG.code, personName = "Andi",
                amount = 500_000.0, paidAmount = 200_000.0, settled = false
            )
        )

        val snap = AiFinanceContextBuilder.build(
            transactions = txs,
            budgets = budgets,
            goals = emptyList(),
            debts = debts,
            crypto = crypto,
            pockets = emptyList(),
            deposits = deposits,
            creditCards = emptyList(),
            creditInstallments = emptyList(),
            currentYm = "2026-12",
            todayIso = "2026-12-25"
        )

        // Cash = 10M - 2.5M - 3M = 4.5M; Deposit = 5M; Crypto = 1.5M → Net Worth = 11M
        assertEquals(4_500_000.0, snap.totalCashAsset, 0.01)
        assertEquals(5_000_000.0, snap.totalDepositLocked, 0.01)
        assertEquals(1_500_000.0, snap.totalCryptoValue, 0.01)
        assertEquals(11_000_000.0, snap.totalNetWorth, 0.01)
        assertEquals(75.0, snap.savingsRatePct, 0.01)
        assertEquals(1, snap.budgetWarnings.size)
        assertEquals(300_000.0, snap.totalDebtOwed, 0.01)
        assertTrue(snap.healthScore in 10..100)
        assertTrue(snap.promptContext.contains("Makanan"))

        val replyBoros = AiFinanceContextBuilder.buildLocalFallbackReply(snap, "Kenapa aku boros bulan ini?")
        assertTrue(replyBoros.contains("Makanan"))
        val replyBudget = AiFinanceContextBuilder.buildLocalFallbackReply(snap, "Cek budget yang hampir jebol")
        assertTrue(replyBudget.contains("100%"))
    }

    // ── 4. Code.gs v14 Serialization & Foto Struk Hybrid ───────────────────

    @Test
    fun `Code gs v14 DTOs deserialize receiptCloudId, customBlockRules, creditCards and Drive response cleanly`() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

        val v14Payload = """
            {
              "ok": true,
              "apiVersion": 14,
              "transactions": [
                {
                  "id": "tx_99",
                  "tanggal": "2026-12-25",
                  "jam": "10:30",
                  "tipe": "Pengeluaran",
                  "kategori": "Makanan",
                  "merchant": "Kopi Kenangan",
                  "deskripsi": "Es Kopi",
                  "jumlah": 28000,
                  "sumber": "scan",
                  "akun": "BCA",
                  "receiptCloudId": "1AbCdEfGhIjKlMnOpQrStUvWxYz"
                }
              ],
              "creditCards": [
                {
                  "id": "cc_1",
                  "name": "Kredivo",
                  "issuer": "Kredivo",
                  "cardType": "PAYLATER",
                  "linkedAccount": "Kredivo",
                  "creditLimit": 5000000,
                  "billingDay": 1,
                  "dueDay": 25,
                  "active": true
                }
              ],
              "creditInstallments": [
                {
                  "id": "ci_1",
                  "cardId": "cc_1",
                  "title": "Tokopedia",
                  "totalAmount": 1200000,
                  "tenorMonths": 3,
                  "paidMonths": 1,
                  "monthlyAmount": 400000,
                  "active": true
                }
              ],
              "accountPrefs": {
                "accountOrder": ["Krom Bank", "BCA"],
                "addedAccounts": ["Krom Bank"],
                "customAccountGroups": {},
                "moneyOrder": ["debt", "credit", "vault"],
                "customBlockRules": [
                  {"id": "br_1", "pattern": "limit buat kamu", "appFilter": "GoPay", "createdAt": 1798100000000}
                ],
                "updatedAt": 1798100000000
              }
            }
        """.trimIndent()

        val resp = json.decodeFromString(DashboardDataResponse.serializer(), v14Payload)
        assertEquals(14, resp.apiVersion)
        assertEquals("1AbCdEfGhIjKlMnOpQrStUvWxYz", resp.transactions?.first()?.receiptCloudId)
        assertEquals(1, resp.creditCards?.size)
        assertEquals("PAYLATER", resp.creditCards?.first()?.cardType)
        assertEquals(1, resp.creditInstallments?.size)
        assertEquals(1, resp.accountPrefs?.customBlockRules?.size)
        assertEquals("limit buat kamu", resp.accountPrefs?.customBlockRules?.first()?.pattern)

        val driveResp = json.decodeFromString(
            UploadReceiptPhotoResponse.serializer(),
            """{"ok":true,"fileId":"drive_abc123","name":"struk_tx_99.jpg","folderName":"Catalyst Struk"}"""
        )
        assertTrue(driveResp.ok)
        assertEquals("drive_abc123", driveResp.fileId)

        // Update comparator confirms 31 / 3.9.5 -> 32 / 3.9.6 triggers update
        assertTrue(AppVersionComparator.isUpdateAvailable(31, "3.9.5", 32, "3.9.6"))
    }

    @Test
    fun `AnimatedCurrencyHelper computes easeOutCubic, interpolation, delta suppression on boot, and pill text`() {
        assertEquals(0f, AnimatedCurrencyHelper.easeOutCubic(0f), 0.0001f)
        assertEquals(1f, AnimatedCurrencyHelper.easeOutCubic(1f), 0.0001f)
        assertTrue(AnimatedCurrencyHelper.easeOutCubic(0.5f) > 0.8f)

        assertEquals(1_500_000.0, AnimatedCurrencyHelper.interpolateAmount(1_000_000.0, 2_000_000.0, 0.5f), 0.01)

        // Initial reveal (previous == null) suppresses delta pill
        assertNull(AnimatedCurrencyHelper.computeDeltaOrNull(null, 30_532_527.0))
        // Tiny float jitter suppressed
        assertNull(AnimatedCurrencyHelper.computeDeltaOrNull(100_000.0, 100_000.2))
        // Real expense / income change emits exact delta
        assertEquals(-85_000.0, AnimatedCurrencyHelper.computeDeltaOrNull(30_532_527.0, 30_447_527.0)!!, 0.01)
        assertEquals(1_500_000.0, AnimatedCurrencyHelper.computeDeltaOrNull(30_447_527.0, 31_947_527.0)!!, 0.01)

        assertEquals("+Rp 1.500.000", AnimatedCurrencyHelper.formatDeltaPill(1_500_000.0))
        assertEquals("−Rp 85.000", AnimatedCurrencyHelper.formatDeltaPill(-85_000.0))
    }

    @Test
    fun `GeminiApiKeyValidator accepts both AIza and AQ keys, rejects malformed keys, and classifies HTTP errors`() {
        // Valid 39-char legacy format & new AQ. Auth/Vertex Express format (synthetic, not real keys)
        val okLegacy = "AIza" + "AbCdEf0123456789_-AbCdEf01234567890"
        val okAq = "AQ." + "Ab8RN6AbCdEf0123456789_-XyZ.0123456789abcdef"
        assertTrue(GeminiApiKeyValidator.validateFormat(okLegacy) is GeminiKeyValidationResult.Valid)
        assertTrue(GeminiApiKeyValidator.validateFormat(okAq) is GeminiKeyValidationResult.Valid)

        // Rejected formats: empty, wrong prefix, placeholder, whitespace inside, too short
        assertTrue(GeminiApiKeyValidator.validateFormat("") is GeminiKeyValidationResult.Invalid)
        assertTrue(GeminiApiKeyValidator.validateFormat("sk-123456789012345678901234567890123456") is GeminiKeyValidationResult.Invalid)
        assertTrue(GeminiApiKeyValidator.validateFormat("AIzaSy...") is GeminiKeyValidationResult.Invalid)
        assertTrue(GeminiApiKeyValidator.validateFormat("AQ.Ab8RN...") is GeminiKeyValidationResult.Invalid)
        assertTrue(GeminiApiKeyValidator.validateFormat("AQ.12345") is GeminiKeyValidationResult.Invalid)
        assertTrue(GeminiApiKeyValidator.validateFormat("AIza1234567890 1234567890123456789012345") is GeminiKeyValidationResult.Invalid)
        assertTrue(GeminiApiKeyValidator.validateFormat("AIzaShort123") is GeminiKeyValidationResult.Invalid)

        // HTTP error classifications
        val leaked = GeminiApiKeyValidator.classifyHttpError(403, """{"error":{"message":"Your API key was reported as leaked."}}""")
        assertTrue(leaked.message.lowercase().contains("bocor"))

        val invalid = GeminiApiKeyValidator.classifyHttpError(400, """{"error":{"status":"INVALID_ARGUMENT","message":"API key not valid."}}""")
        assertTrue(invalid.message.lowercase().contains("tidak valid"))

        val unauth = GeminiApiKeyValidator.classifyHttpError(401, """{"error":{"status":"UNAUTHENTICATED"}}""")
        assertTrue(unauth.message.contains("401"))

        val quota = GeminiApiKeyValidator.classifyHttpError(429, """{"error":{"status":"RESOURCE_EXHAUSTED"}}""")
        assertTrue(quota.message.lowercase().contains("kuota"))
    }

    @Test
    fun `AppColorTheme exposes 11 distinct curated palettes (5 animated + 6 classic) with valid gradients and safe fallback`() {
        assertEquals(11, AppColorTheme.entries.size)
        assertEquals(5, AppColorTheme.animatedThemes.size)
        assertEquals(6, AppColorTheme.classicThemes.size)
        val ids = AppColorTheme.entries.map { it.id }.toSet()
        assertEquals(
            setOf("berry", "ocean", "emerald", "sunset", "royal", "obsidian", "neko", "shiba", "sakura", "astronaut", "aquarium"),
            ids
        )
        AppColorTheme.entries.forEach { pal ->
            assertEquals(3, pal.lightGradient.size)
            assertEquals(3, pal.darkGradient.size)
            assertTrue(pal.label.isNotBlank())
            assertEquals(pal, AppColorTheme.fromId(pal.id.uppercase()))
        }
        assertEquals(AppColorTheme.BERRY, AppColorTheme.fromId("unknown_theme"))
        assertEquals(AppColorTheme.BERRY, AppColorTheme.fromId(null))
    }

    @Test
    fun `CameraFrameCropper maps FILL_CENTER viewfinder frame precisely to bitmap coordinates`() {
        // Same aspect ratio (9:16 portrait): 1080x1920 preview, 1080x1920 bitmap
        val exact = CameraFrameCropper.computeCropRect(
            bitmapWidth = 1080,
            bitmapHeight = 1920,
            previewWidth = 1080,
            previewHeight = 1920
        )
        assertEquals(92, exact.left)
        assertEquals(307, exact.top)
        assertEquals(896, exact.width)
        assertEquals(1075, exact.height)

        // Wider camera sensor (3:4 portrait 1200x1600) displayed in tall screen (1080x2400) via FILL_CENTER
        // scale = 2400/1600 = 1.5 -> displayedW = 1800 -> offsetX = 360px on preview (240px on bitmap)
        val wide = CameraFrameCropper.computeCropRect(
            bitmapWidth = 1200,
            bitmapHeight = 1600,
            previewWidth = 1080,
            previewHeight = 2400,
            frameLeftRatio = 0.10f,
            frameTopRatio = 0.20f,
            frameWidthRatio = 0.80f,
            frameHeightRatio = 0.50f
        )
        assertEquals(312, wide.left)
        assertEquals(320, wide.top)
        assertEquals(576, wide.width)
        assertEquals(800, wide.height)
    }

    @Test
    fun `FloatingBubblePhysics always snaps strictly to Left or Right edge and clamps vertically`() {
        val snapRight = FloatingBubblePhysics.snapToEdge(
            centerX = 620f,
            centerY = 1200f,
            containerWidth = 1080f,
            containerHeight = 2400f,
            bubbleSizePx = 156f,
            minTopPx = 200f,
            maxBottomPx = 2000f
        )
        assertTrue(snapRight.onRightEdge)
        val (rx, ry) = FloatingBubblePhysics.computePixelPosition(
            dock = snapRight,
            containerWidth = 1080f,
            bubbleSizePx = 156f,
            edgeMarginPx = 30f,
            minTopPx = 200f,
            maxBottomPx = 2000f
        )
        assertEquals(1080f - 156f - 30f, rx, 0.5f)
        assertTrue(ry in 200f..(2000f - 156f))

        // Dragged left of midpoint + past top safe bound -> snaps strictly to LEFT edge and clamps to minTopPx
        val snapLeft = FloatingBubblePhysics.snapToEdge(
            centerX = 400f,
            centerY = 10f,
            containerWidth = 1080f,
            containerHeight = 2400f,
            bubbleSizePx = 156f,
            minTopPx = 200f,
            maxBottomPx = 2000f
        )
        assertFalse(snapLeft.onRightEdge)
        assertEquals(0f, snapLeft.verticalFraction, 0.001f)
        val (lx, ly) = FloatingBubblePhysics.computePixelPosition(
            dock = snapLeft,
            containerWidth = 1080f,
            bubbleSizePx = 156f,
            edgeMarginPx = 30f,
            minTopPx = 200f,
            maxBottomPx = 2000f
        )
        assertEquals(30f, lx, 0.5f)
        assertEquals(200f, ly, 0.5f)
    }

    @Test
    fun `resolveCustomCategoryToSave preserves exact first AI-generated logo without regenerating`() {
        val aiDraft = CustomCategoryDto(
            name = "Kopi",
            svgPath = "M4 6h12v7a5 5 0 0 1-5 5H9a5 5 0 0 1-5-5V6z",
            iconKey = "coffee",
            emoji = "☕",
            tintHex = "#9A3412",
            bgHex = "#FFEDD5"
        )
        val localPreview = CustomCategoryDto(
            name = "Kopi Susu",
            svgPath = "",
            iconKey = "category",
            emoji = "🏷️",
            tintHex = "#7C3AED",
            bgHex = "#EDE9FE"
        )
        val clean = normalizeCustomCategoryNameInput("  Kopi   Susu  ")
        assertEquals("Kopi Susu", clean)

        val saved = resolveCustomCategoryToSave(
            cleanName = clean,
            draft = aiDraft,
            existingCloud = null,
            previewDto = localPreview
        )
        assertEquals("Kopi Susu", saved.name)
        assertEquals(aiDraft.svgPath, saved.svgPath)
        assertEquals(aiDraft.iconKey, saved.iconKey)
        assertEquals(aiDraft.tintHex, saved.tintHex)
        assertEquals(aiDraft.bgHex, saved.bgHex)
        assertEquals(aiDraft.emoji, saved.emoji)
    }

    @Test
    fun `XlsxWriter generates valid multi-sheet OOXML zip with formulas and XML escaping`() {
        val bytes = XlsxWriter.toByteArray(
            listOf(
                XlsxWriter.Sheet(
                    name = "Ringkasan",
                    rows = listOf(
                        listOf(
                            XlsxWriter.Cell.Text("CATALYST & Laporan <2026>", XlsxWriter.CellStyle.HEADER),
                            XlsxWriter.Cell.Num(30532527.0, XlsxWriter.CellStyle.NUMBER_BOLD),
                            XlsxWriter.Cell.Formula("SUM(B1:B1)", XlsxWriter.CellStyle.TOTAL_NUMBER)
                        )
                    )
                ),
                XlsxWriter.Sheet(
                    name = "Transaksi:2026/12",
                    rows = listOf(
                        listOf(XlsxWriter.Cell.Text("Kopi & Susu", XlsxWriter.CellStyle.NORMAL))
                    ),
                    freezeTopRow = true
                )
            )
        )
        assertTrue(bytes.size > 300)
        val entries = mutableMapOf<String, String>()
        java.util.zip.ZipInputStream(java.io.ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }
        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet2.xml"))
        assertTrue(entries["xl/worksheets/sheet1.xml"]!!.contains("CATALYST &amp; Laporan &lt;2026&gt;"))
        assertTrue(entries["xl/worksheets/sheet1.xml"]!!.contains("<f>SUM(B1:B1)</f>"))
        assertTrue(entries["xl/worksheets/sheet2.xml"]!!.contains("state=\"frozen\""))
        assertEquals("Transaksi 2026 12", XlsxWriter.sanitizeSheetName("Transaksi:2026/12"))
    }

    @Test
    fun `ExportPdfTheme formats document number cleanly`() {
        assertEquals("CAT-FIN-202612", com.catalyst.ai.data.ExportPdfTheme.formatDocNumber("FIN", "2026-12"))
        assertEquals("CAT-BIZ-202611", com.catalyst.ai.data.ExportPdfTheme.formatDocNumber("BIZ", "2026-11"))
    }

    @Test
    fun `VoiceCategoryMatcher prioritizes custom categories via direct, semantic, fuzzy, and explicit cue matching`() {
        val customs = listOf(
            CustomCategoryDto(name = "Kopi"),
            CustomCategoryDto(name = "Pakan Kucing"),
            CustomCategoryDto(name = "Skincare"),
            CustomCategoryDto(name = "Sedekah")
        )
        // Direct match beats built-in Makanan
        assertEquals("Kopi", VoiceCategoryMatcher.matchCategoryFromSpeech("Beli kopi kenangan 28rb pakai DANA", customs))
        // Semantic cluster match ("latte" -> "Kopi", "whiskas" -> "Pakan Kucing", "sunscreen" -> "Skincare", "infak" -> "Sedekah")
        assertEquals("Kopi", VoiceCategoryMatcher.matchCategoryFromSpeech("Beli latte starbucks 55rb lewat BCA", customs))
        assertEquals("Pakan Kucing", VoiceCategoryMatcher.matchCategoryFromSpeech("Beli whiskas 45 ribu tunai", customs))
        assertEquals("Skincare", VoiceCategoryMatcher.matchCategoryFromSpeech("Beli sunscreen 70rb pakai OVO", customs))
        assertEquals("Sedekah", VoiceCategoryMatcher.matchCategoryFromSpeech("Infak jumat berkah 20rb", customs))
        // Explicit cue always wins
        assertEquals("Skincare", VoiceCategoryMatcher.matchCategoryFromSpeech("Belanja minimarket 80rb kategori skincare", customs))
        // Reconcile AI generic category back to custom category when speech strongly matches
        assertEquals("Kopi", VoiceCategoryMatcher.reconcileAiCategory("Makanan", "Ngopi di fore latte 32rb", customs))
        // Prompt includes custom category names
        val promptRule = VoiceCategoryMatcher.buildGeminiCategoryPromptRule(customs)
        assertTrue(promptRule.contains("Pakan Kucing"))
        assertTrue(promptRule.contains("PRIORITAS KATEGORI KUSTOM"))
        // Sample prompts adapt to user custom categories
        val samples = VoiceCategoryMatcher.buildVoiceSamplePrompts(customs)
        assertTrue(samples.any { it.contains("Kopi") })
    }

    @Test
    fun `VoiceCategoryMatcher detects spoken cash withdrawal and maps to Transfer to Tunai`() {
        assertTrue(VoiceCategoryMatcher.isCashWithdrawalSpeech("Tarik tunai 200rb dari Krom Bank"))
        assertTrue(VoiceCategoryMatcher.isCashWithdrawalSpeech("Ambil uang di ATM BCA 500 ribu"))
        assertTrue(VoiceCategoryMatcher.isCashWithdrawalSpeech("Penarikan tunai Mandiri 300rb"))
        assertFalse(VoiceCategoryMatcher.isCashWithdrawalSpeech("Beli kopi kenangan 28rb tunai"))
        assertFalse(VoiceCategoryMatcher.isCashWithdrawalSpeech("Makan siang 35 ribu pakai DANA"))

        assertEquals("Transfer", VoiceCategoryMatcher.matchCategoryFromSpeech("Tarik tunai 200rb dari Krom Bank", emptyList()))

        val withdrawalRes = com.catalyst.ai.data.ReceiptParseResult(
            merchant = "Transfer ke Tunai",
            tanggal = "2026-12-30",
            total = 200_000.0,
            kategori = "Transfer",
            deskripsi = "Tarik tunai 200rb dari Krom Bank",
            tipe = "Pengeluaran",
            akun = "Krom Bank"
        )
        assertTrue(VoiceCategoryMatcher.isCashWithdrawalResult(withdrawalRes))
        assertFalse(VoiceCategoryMatcher.isCashWithdrawalResult(withdrawalRes.copy(akun = "Tunai")))
        assertFalse(
            VoiceCategoryMatcher.isCashWithdrawalResult(
                withdrawalRes.copy(merchant = "Kopi Kenangan", kategori = "Makanan", deskripsi = "Beli kopi 25rb")
            )
        )
    }

    @Test
    fun `PopularNonCryptoCatalog classifies IDs, computes gold gram price, parses Yahoo IDX and US quotes, and builds custom assets`() {
        val cat = com.catalyst.ai.network.PopularNonCryptoCatalog
        assertTrue(cat.isNonCryptoId("gold:xau_gram"))
        assertTrue(cat.isNonCryptoId("idx:bbca"))
        assertTrue(cat.isNonCryptoId("us:aapl"))
        assertTrue(cat.isNonCryptoId("mf:rdpu"))
        assertTrue(cat.isNonCryptoId("bond:sbn"))
        assertTrue(cat.isNonCryptoId("nc:sucor"))
        assertFalse(cat.isNonCryptoId("bitcoin"))
        assertFalse(cat.isNonCryptoId("ethereum"))

        assertEquals(com.catalyst.ai.network.InvestmentMarketMode.NON_CRYPTO, com.catalyst.ai.network.InvestmentMarketMode.fromId("non_crypto"))
        assertEquals(com.catalyst.ai.network.InvestmentMarketMode.CRYPTO, com.catalyst.ai.network.InvestmentMarketMode.fromId("crypto"))
        assertEquals(com.catalyst.ai.network.InvestmentMarketMode.CRYPTO, com.catalyst.ai.network.InvestmentMarketMode.fromId(null))

        // Gold per troy oz -> gram IDR
        val spotGram = cat.computeMetalGramPriceIdr(65_406_610.0, 1.0)
        assertEquals(2_102_871.0, spotGram, 20.0)
        val antamGram = cat.computeMetalGramPriceIdr(65_406_610.0, 1.035)
        assertTrue(antamGram > spotGram)

        // Yahoo Finance IDX (IDR) & US (USD -> IDR) parsing
        val json = Json { ignoreUnknownKeys = true }
        val bbcaMeta = cat.findMeta("idx:bbca")!!
        val yahooIdxSample = """
            {"chart":{"result":[{"meta":{"currency":"IDR","regularMarketPrice":6050.0,"previousClose":5975.0,"regularMarketDayHigh":6100.0,"regularMarketDayLow":5950.0},"timestamp":[1735500000,1735586400],"indicators":{"quote":[{"close":[5975.0,6050.0]}]}}]}}
        """.trimIndent()
        val bbcaQuote = cat.parseYahooChartQuote(json, yahooIdxSample, bbcaMeta, 16_000.0)
        assertNotNull(bbcaQuote)
        assertEquals(6050.0, bbcaQuote!!.priceIdr, 0.01)
        assertTrue(bbcaQuote.change24hPct > 1.0)
        assertEquals(2, cat.parseYahooChartPoints(json, yahooIdxSample, bbcaMeta, 16_000.0).size)

        val aaplMeta = cat.findMeta("us:aapl")!!
        val yahooUsSample = """
            {"chart":{"result":[{"meta":{"currency":"USD","regularMarketPrice":250.0,"previousClose":240.0},"timestamp":[1735500000,1735586400],"indicators":{"quote":[{"close":[240.0,250.0]}]}}]}}
        """.trimIndent()
        val aaplQuote = cat.parseYahooChartQuote(json, yahooUsSample, aaplMeta, 16_000.0)
        assertNotNull(aaplQuote)
        assertEquals(4_000_000.0, aaplQuote!!.priceIdr, 0.01)
        assertEquals(250.0, aaplQuote.priceUsd, 0.01)

        // Custom asset builder auto-maps IDX ticker to .JK
        val customIdx = cat.buildCustomAssetMeta("Bank BTN", "BBTN", com.catalyst.ai.network.NonCryptoCategory.IDX)
        assertEquals("idx:bbtn", customIdx.assetId)
        assertEquals("BBTN.JK", customIdx.yahooTicker)
        assertEquals("lbr", customIdx.unit)
    }
}
