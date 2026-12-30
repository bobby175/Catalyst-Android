package com.catalyst.ai.service

import com.catalyst.ai.data.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroDroidProcessorTest {

    @Test
    fun `resolveWallet maps known Indonesian bank and e-wallet package IDs`() {
        assertEquals("DANA", MacroDroidParser.resolveWallet("id.dana", "DANA", ""))
        assertEquals("Krom Bank", MacroDroidParser.resolveWallet("id.krom.mobile", "Krom", ""))
        assertEquals("Bank Jago", MacroDroidParser.resolveWallet("com.jago.digitalBanking", "Jago", ""))
        assertEquals("SeaBank", MacroDroidParser.resolveWallet("id.co.bankbkemobile.digitalbank", "SeaBank", ""))
        assertEquals("Mandiri", MacroDroidParser.resolveWallet("id.bmri.livin", "Livin'", ""))
        assertEquals("BCA", MacroDroidParser.resolveWallet("com.bca.mybca.omni.android", "myBCA", ""))
        assertEquals("Krom Bank", MacroDroidParser.resolveWallet("com.krom.android", "Krom", ""))
        assertEquals("GoPay", MacroDroidParser.resolveWallet("com.gojek.gopay", "GoPay", ""))
        assertEquals("Bank Jago", MacroDroidParser.resolveWallet("com.jago.digitalBanking", "", ""))
        assertEquals("Permata", MacroDroidParser.resolveWallet("net.myinfosys.PermataMobileX", "", ""))
        assertEquals("Kredivo", MacroDroidParser.resolveWallet("com.finaccel.android", "", ""))
        assertEquals("Pluang", MacroDroidParser.resolveWallet("com.EmasDigi", "", ""))
    }

    @Test
    fun `parseLocally handles real Krom Bank and GoPay topup notifications`() {
        val kromOut = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "Krom",
                appPackage = "com.krom.android",
                title = "Transaksi Berhasil",
                text = "Transaksi E-Wallet pada 04-12-2026 22:55 (WIB) sebesar Rp50.000 telah berhasil. Jika tidak melakukan transaksi ini silakan hubungi 021-5099-6920."
            )
        )
        assertNotNull(kromOut)
        assertEquals(50000.0, kromOut!!.amount, 0.01)
        assertEquals(TransactionType.PENGELUARAN, kromOut.type)
        assertEquals("Krom Bank", kromOut.wallet)
        assertEquals("Transfer", kromOut.category)

        val gopayIn1 = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "GoPay",
                appPackage = "com.gojek.gopay",
                title = "Top up berhasil",
                text = "Top up Rp50.000 via KROM udah masuk."
            )
        )
        assertNotNull(gopayIn1)
        assertEquals(50000.0, gopayIn1!!.amount, 0.01)
        assertEquals(TransactionType.PEMASUKAN, gopayIn1.type)
        assertEquals("GoPay", gopayIn1.wallet)
        assertEquals("Transfer", gopayIn1.category)

        val gopayIn2 = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "GoPay",
                appPackage = "com.gojek.gopay",
                title = "GoPay",
                text = "Anda telah menerima Tabungan by Jago sebanyak Rp50.000."
            )
        )
        assertNotNull(gopayIn2)
        assertEquals(50000.0, gopayIn2!!.amount, 0.01)
        assertEquals(TransactionType.PEMASUKAN, gopayIn2.type)
        assertEquals("GoPay", gopayIn2.wallet)
        assertEquals("Lainnya", gopayIn2.category)

        val kromToDanaOut = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "Krom",
                appPackage = "com.krom.android",
                title = "Transaksi Berhasil",
                text = "Transaksi E-Wallet pada 05-12-2026 21:24 (WIB) sebesar Rp10.000 telah berhasil. Jika tidak melakukan transaksi ini silakan hubungi 021-5099-6920."
            )
        )
        assertNotNull(kromToDanaOut)
        assertEquals(10000.0, kromToDanaOut!!.amount, 0.01)
        assertEquals(TransactionType.PENGELUARAN, kromToDanaOut.type)
        assertEquals("Krom Bank", kromToDanaOut.wallet)
        assertEquals("Transfer", kromToDanaOut.category)

        val danaFromKromIn = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "DANA",
                appPackage = "id.dana",
                title = "DANA",
                text = "Berhasil top up saldo Rp10.000 dari KROM. Lihat detailnya di sini!"
            )
        )
        assertNotNull(danaFromKromIn)
        assertEquals(10000.0, danaFromKromIn!!.amount, 0.01)
        assertEquals(TransactionType.PEMASUKAN, danaFromKromIn.type)
        assertEquals("DANA", danaFromKromIn.wallet)
        assertEquals("Transfer", danaFromKromIn.category)
    }

    @Test
    fun `unexpanded MacroDroid placeholders are detected and ignored`() {
        assertTrue(MacroDroidParser.hasUnexpandedPlaceholder("{not_title}", "{not_text}"))
        assertTrue(MacroDroidParser.hasUnexpandedPlaceholder("Transaksi Berhasil", "{not_text}"))
        assertFalse(MacroDroidParser.hasUnexpandedPlaceholder("Top up berhasil", "Top up Rp50.000 via KROM udah masuk."))
        assertNull(
            MacroDroidParser.parseLocally(
                MacroDroidNotificationPayload(
                    appName = "Krom",
                    appPackage = "com.krom.android",
                    title = "Transaksi Berhasil",
                    text = "{not_text}"
                )
            )
        )
    }

    @Test
    fun `isIgnoredNotification filters OTP and promotional messages`() {
        assertTrue(MacroDroidParser.isIgnoredNotification("Kode Verifikasi", "Kode OTP kamu 482910. Jangan bagikan kepada siapapun."))
        assertTrue(MacroDroidParser.isIgnoredNotification("Promo Spesial", "Diskon s/d 50% voucher cashback hari ini!"))
        assertTrue(MacroDroidParser.isIgnoredNotification("", ""))
        assertFalse(MacroDroidParser.isIgnoredNotification("Pembayaran QRIS Berhasil", "Kamu berhasil membayar Rp 28.000 di Kopi Kenangan"))
    }

    @Test
    fun `real-world DANA Jago GoPay Shopee ads reminders and announcements are strictly rejected`() {
        val leakedSamples = listOf(
            // Kebocoran #1 (DANA game promo s/d Rp250Rb)
            MacroDroidNotificationPayload(
                appName = "DANA",
                appPackage = "id.dana",
                title = "DANA",
                text = "Saldo DANA s/d Rp250Rb siap dikirim! Main game Clover & menangin yuk🍀"
            ),
            // Kebocoran #2 (Bank Jago dormant pocket reminder yang sempat ambil tahun 2026 jadi Rp 2.026)
            MacroDroidNotificationPayload(
                appName = "Jago",
                appPackage = "com.jago.digitalBanking",
                title = "Kantong JAJAN akan tidak aktif dalam 3 hari",
                text = "Tidak ada transaksi selama 6 bulan hingga 12 Des 2026 di Kantong JAJAN. Yuk transaksi sekarang!"
            ),
            // Kebocoran #3 (DANA diskon klaim fitur Komunitas Rp500)
            MacroDroidNotificationPayload(
                appName = "DANA",
                appPackage = "id.dana",
                title = "DANA",
                text = "Diskon Rp500 siap kamu klaim di fitur Komunitas! Cek infonya di sini👀"
            ),
            // Kebocoran #4 (Bank Jago pengumuman limit kartu Rp 250 Juta)
            MacroDroidNotificationPayload(
                appName = "Jago",
                appPackage = "com.jago.digitalBanking",
                title = "✨ Limit Baru Kartu Jago!",
                text = "Mulai hari ini, transaksi kartu bisa lebih leluasa hingga Rp250 Juta per hari."
            ),
            // Kebocoran #5 (GoPay promo channel kompensasi 50RB)
            MacroDroidNotificationPayload(
                appName = "GoPay",
                appPackage = "com.gojek.gopay",
                title = "Dijamin langsung masuk! 🚀",
                text = "Transferanmu pasti masuk kurang dari 1 menit atau dapatkan kompensasi sebesar 50RB. Yuk, gunakan sekarang!",
                channel = "promotional_notifications"
            ),
            // Kebocoran #6 (GoPay promo Bluebird CASHBACK 25RB)
            MacroDroidNotificationPayload(
                appName = "GoPay",
                appPackage = "com.gojek.gopay",
                title = "Bluebird CASHBACK 25RB!🚕",
                text = "BOBBY, naik Bluebird dapat cashback 25RB! Yuk, bayar pakai QRIS GoPay dan kartu Visa/Mastercard."
            ),
            // Kebocoran #7 (DANA Lumi Drama & Shopee SPayLater Voucher)
            MacroDroidNotificationPayload(
                appName = "DANA",
                appPackage = "id.dana",
                title = "DANA",
                text = "😱Dikhianati sahabat sendiri? Ikutin pembalasannya di Lumi Drama yuk!"
            ),
            MacroDroidNotificationPayload(
                appName = "Shopee",
                appPackage = "com.shopee.id",
                title = "Aktivasi SPayLater dapat Voucher 50% 🎁",
                text = "Aktifkan SPayLater-mu sekarang dan nikmati Voucher Diskon 50% untuk transaksi SPayLater pertamamu 👉"
            ),
            // Transaksi gagal & info saldo / pengingat tagihan tanpa transaksi selesai
            MacroDroidNotificationPayload(
                appName = "DANA",
                appPackage = "id.dana",
                title = "DANA",
                text = "Pembayaran Rp 50.000 di Indomaret gagal karena saldo tidak cukup."
            ),
            MacroDroidNotificationPayload(
                appName = "BCA",
                appPackage = "com.bca",
                title = "Info Tagihan",
                text = "Tagihan kartu kredit bulan ini sebesar Rp 1.250.000 akan jatuh tempo 20 Des 2026."
            ),
            MacroDroidNotificationPayload(
                appName = "DANA",
                appPackage = "id.dana",
                title = "Info Saldo",
                text = "Saldo DANA kamu saat ini Rp 150.000."
            ),
            // Channel promo tetap ditolak meski teksnya samar
            MacroDroidNotificationPayload(
                appName = "GoPay",
                appPackage = "com.gojek.gopay",
                title = "Kabar Gembira",
                text = "Transaksi Rp 25.000 berhasil membuka hadiah menarik!",
                channel = "promotional_notifications"
            )
        )

        for (sample in leakedSamples) {
            assertNull(
                "Harusnya diabaikan tapi malah lolos: ${sample.title} | ${sample.text}",
                MacroDroidParser.parseLocally(sample)
            )
        }
    }

    @Test
    fun `real Krom QRIS payment and Cashback QRIS notifications parse accurately with clean merchant`() {
        val cashback = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "Krom",
                appPackage = "com.krom.android",
                title = "Bonus Cashback QRIS Diterima",
                text = "Bonus Cashback QRIS sebesar Rp14 sudah masuk ke Kantong Extra."
            )
        )
        assertNotNull(cashback)
        assertEquals(14.0, cashback!!.amount, 0.01)
        assertEquals(TransactionType.PEMASUKAN, cashback.type)
        assertEquals("Krom Bank", cashback.wallet)
        assertEquals("Bonus", cashback.category)
        assertEquals("Cashback QRIS Krom Bank", cashback.merchant)

        val qris = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "Krom",
                appPackage = "com.krom.android",
                title = "Transaksi QRIS Berhasil",
                text = "Transaksi QRIS di SOSIAL LAB - QRIS pada 09-12-2026 14:51 sebesar Rp14.000 berhasil."
            )
        )
        assertNotNull(qris)
        assertEquals(14000.0, qris!!.amount, 0.01)
        assertEquals(TransactionType.PENGELUARAN, qris.type)
        assertEquals("Krom Bank", qris.wallet)
        assertEquals("SOSIAL LAB - QRIS", qris.merchant)
    }

    @Test
    fun `parseAmountPure ignores bare years and marketing shorthand like Rp250Rb`() {
        assertNull(MacroDroidParser.parseAmountPure("Tidak ada transaksi hingga 2026"))
        assertNull(MacroDroidParser.parseAmountPure("Saldo DANA s/d Rp250Rb siap dikirim!"))
        assertNull(MacroDroidParser.parseAmountPure("Limit kartu hingga Rp 250 Juta"))
        assertNull(MacroDroidParser.parseAmountPure("Kompensasi sebesar 50RB"))
        assertEquals(14.0, MacroDroidParser.parseAmountPure("sebesar Rp14 sudah masuk")!!, 0.01)
        assertEquals(50000.0, MacroDroidParser.parseAmountPure("sebanyak Rp50.000.")!!, 0.01)
        assertEquals(1500000.0, MacroDroidParser.parseAmountPure("sebesar Rp 1.500.000,00 dari Budi")!!, 0.01)
    }

    @Test
    fun `parseLocally extracts Indonesian expense notification`() {
        val parsed = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "DANA",
                appPackage = "id.dana",
                title = "Pembayaran QRIS Berhasil",
                text = "Kamu berhasil membayar Rp 25.000 di Kopi Kenangan menggunakan saldo DANA."
            )
        )
        assertNotNull(parsed)
        assertEquals(25000.0, parsed!!.amount, 0.01)
        assertEquals(TransactionType.PENGELUARAN, parsed.type)
        assertEquals("DANA", parsed.wallet)
        assertEquals("Makanan", parsed.category)
        assertEquals("Kopi Kenangan", parsed.merchant)
    }

    @Test
    fun `parseLocally extracts incoming transfer notification`() {
        val parsed = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "SeaBank",
                appPackage = "id.co.bankbkemobile.digitalbank",
                title = "Transfer Masuk",
                text = "Dana masuk sebesar Rp 1.500.000,00 dari Budi Santoso ke rekening kamu."
            )
        )
        assertNotNull(parsed)
        assertEquals(1500000.0, parsed!!.amount, 0.01)
        assertEquals(TransactionType.PEMASUKAN, parsed.type)
        assertEquals("SeaBank", parsed.wallet)
        assertNull(MacroDroidParser.parseLocally(MacroDroidNotificationPayload("BCA", "com.bca", "OTP", "Kode OTP 123456 Rp 0")))
    }

    @Test
    fun `source metadata roundtrips wallet cleanly`() {
        val encoded = MacroDroidParser.encodeSourceMeta(MacroDroidParser.SOURCE_TAG, "Krom Bank")
        assertEquals("macrodroid|Krom Bank", encoded)
        assertEquals("Krom Bank", MacroDroidParser.extractWalletFromSourceMeta(encoded))
        assertEquals("MacroDroid", MacroDroidParser.extractSourceLabel(encoded))
        assertEquals("Screenshot", MacroDroidParser.extractSourceLabel("screenshot"))
    }

    @Test
    fun `auto categorization maps Indonesian QRIS merchants accurately`() {
        val spbuViaShopeePay = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "ShopeePay",
                appPackage = "com.shopeepay.id",
                title = "Pembayaran QRIS Berhasil",
                text = "Transaksi QRIS ke SPBU 34.12345 sebesar Rp50.000 telah berhasil."
            )
        )
        assertNotNull(spbuViaShopeePay)
        assertEquals("Transportasi", spbuViaShopeePay!!.category)
        assertEquals("ShopeePay", spbuViaShopeePay.wallet)

        assertEquals("Transportasi", CategoryClassifier.classify("Pembayaran QRIS ke PERTAMINA DEXLITE Rp100.000"))
        assertEquals("Transportasi", CategoryClassifier.classify("Top up e-toll Jasa Marga tol Cipali Rp75.000"))
        assertEquals("Transportasi", CategoryClassifier.classify("Bayar Parkir Secure Parking Mall Rp10.000"))
        assertEquals("Transportasi", CategoryClassifier.classify("Pembelian Shell Super Rp60.000"))

        assertEquals("Makanan", CategoryClassifier.classify("Pembayaran GoFood Warung Sederhana Rp45.000"))
        assertEquals("Makanan", CategoryClassifier.classify("QRIS ke MIE GACOAN cabang Depok Rp32.000"))
        assertEquals("Makanan", CategoryClassifier.classify("Pembayaran Mixue Ice Cream Rp16.000"))

        assertEquals("Belanja", CategoryClassifier.classify("Pembayaran QRIS ALFAMART Sudirman Rp29.500"))
        assertEquals("Belanja", CategoryClassifier.classify("Checkout Tokopedia sebesar Rp120.000"))

        assertEquals("Tagihan", CategoryClassifier.classify("Pembelian Token Listrik PLN Rp102.500"))
        assertEquals("Tagihan", CategoryClassifier.classify("Pembayaran Indihome WiFi Rp350.000"))
        assertEquals("Tagihan", CategoryClassifier.classify("Pembayaran iuran BPJS Kesehatan Rp150.000"))

        assertEquals("Kesehatan", CategoryClassifier.classify("Pembayaran QRIS Apotek Kimia Farma Rp85.000"))
        assertEquals("Kesehatan", CategoryClassifier.classify("Konsultasi Halodoc RS Hermina Rp125.000"))

        assertEquals("Hiburan", CategoryClassifier.classify("Pembelian tiket Bioskop XXI Rp55.000"))
        assertEquals("Hiburan", CategoryClassifier.classify("Tagihan langganan Netflix Rp54.000"))

        assertEquals("Investasi", CategoryClassifier.classify("Pembelian Reksa Dana Bibit Rp200.000"))
        assertEquals("Investasi", CategoryClassifier.classify("Beli Emas Antam Pluang Rp150.000"))

        assertEquals("Gaji", CategoryClassifier.classify("Dana masuk Payroll Gaji bulanan Rp8.000.000", TransactionType.PEMASUKAN))
        assertEquals("Bonus", CategoryClassifier.classify("Cashback transaksi QRIS Rp5.000", TransactionType.PEMASUKAN))

        assertEquals(
            "Transportasi",
            CategoryClassifier.resolveFinalCategory(
                aiCategory = "Lainnya",
                contextText = "Transaksi QRIS ke SPBU Pertamina Rp50.000",
                type = TransactionType.PENGELUARAN
            )
        )
        assertEquals(
            "Transportasi",
            CategoryClassifier.resolveFinalCategory(
                aiCategory = "Transfer",
                contextText = "Transaksi QRIS ke SPBU 34.12345 Rp50.000",
                type = TransactionType.PENGELUARAN
            )
        )
    }

    @Test
    fun `parseLocally handles real Livin by Mandiri debit notification cleanly`() {
        val livinDebit = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "Livin' by Mandiri",
                appPackage = "id.bmri.livin",
                title = "Ini Dia Transaksi Terbaru Anda",
                text = "Dana Rp 500.000,00 didebit dari rek. ****5268. Login ke Livin' by Mandiri untuk cek Mutasi Transaksi."
            )
        )
        assertNotNull(livinDebit)
        assertEquals(500000.0, livinDebit!!.amount, 0.01)
        assertEquals(TransactionType.PENGELUARAN, livinDebit.type)
        assertEquals("Mandiri", livinDebit.wallet)
        assertEquals("Transaksi Mandiri", livinDebit.merchant)
    }

    @Test
    fun `ConfigBundle preserves MacroDroid settings and token on export import`() {
        val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val original = com.catalyst.ai.data.ConfigBundle(
            webhookUrl = "https://script.google.com/macros/s/test/exec",
            webhookSecret = "secret12345",
            macroDroidEnabled = true,
            macroDroidAutoSave = true,
            macroDroidToken = "4cb1696b878059ee"
        )
        val encoded = json.encodeToString(com.catalyst.ai.data.ConfigBundle.serializer(), original)
        val decoded = json.decodeFromString(com.catalyst.ai.data.ConfigBundle.serializer(), encoded)
        assertTrue(decoded.macroDroidEnabled)
        assertTrue(decoded.macroDroidAutoSave)
        assertEquals("4cb1696b878059ee", decoded.macroDroidToken)
    }

    @Test
    fun `GoPay limit increase and installment bill reminder notifications are strictly rejected`() {
        val gopayLimitIncrease = MacroDroidNotificationPayload(
            appName = "GoPay",
            appPackage = "com.gojek.gopay",
            title = "GoPay",
            text = "Limit buat kamu bayar QRIS nambah Rp500.000. Klik di sini buat cek detailnya."
        )
        assertTrue(MacroDroidParser.isIgnoredNotification(gopayLimitIncrease.title, gopayLimitIncrease.text))
        assertNull(MacroDroidParser.parseLocally(gopayLimitIncrease))

        val gopayBillInstallment = MacroDroidNotificationPayload(
            appName = "GoPay",
            appPackage = "com.gojek.gopay",
            title = "Tagihan kamu sudah keluar",
            text = "Total tagihan Rp60.871 bisa dilunasi atau dibagi jadi cicilan. Klik buat cek detailnya."
        )
        assertTrue(MacroDroidParser.isIgnoredNotification(gopayBillInstallment.title, gopayBillInstallment.text))
        assertNull(MacroDroidParser.parseLocally(gopayBillInstallment))

        val gopayBillCanInstall = MacroDroidNotificationPayload(
            appName = "GoPay",
            appPackage = "com.gojek.gopay",
            title = "GoPay Later",
            text = "Tagihan GoPay Later Rp120.000 bisa dicicil mulai bulan depan."
        )
        assertNull(MacroDroidParser.parseLocally(gopayBillCanInstall))

        // Transaksi ditolak karena saldo tidak mencukupi (tanpa biaya) tetap ditolak
        val jagoDeclinedNoFee = MacroDroidNotificationPayload(
            appName = "Jago",
            appPackage = "com.jago.digitalBanking",
            title = "Transaksi Ditolak",
            text = "Saldo tidak mencukupi untuk pembayaran Rp85.000 di Google Play."
        )
        assertNull(MacroDroidParser.parseLocally(jagoDeclinedNoFee))
    }

    @Test
    fun `Bank Jago debit notifications strip hotline 1500 746 and keep real fee charges cleanly`() {
        val jagoDebit = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "Jago",
                appPackage = "com.jago.digitalBanking",
                title = "Pembayaran Kartu Debit",
                text = "Kamu telah melakukan pembayaran sebesar Rp1.916 menggunakan kartu debit Jago. Butuh bantuan? Silakan Tanya Jago di 1500 746"
            )
        )
        assertNotNull(jagoDebit)
        assertEquals(1916.0, jagoDebit!!.amount, 0.01)
        assertEquals(TransactionType.PENGELUARAN, jagoDebit.type)
        assertEquals("Bank Jago", jagoDebit.wallet)
        assertEquals("Kartu Debit Bank Jago", jagoDebit.merchant)
        assertTrue(MacroDroidParser.isInvalidMerchantName("1500 746"))
        assertTrue(MacroDroidParser.isInvalidMerchantName("-"))
        assertTrue(MacroDroidParser.isInvalidMerchantName("cicilan. Klik buat"))

        val jagoFee = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "Jago",
                appPackage = "com.jago.digitalBanking",
                title = "Biaya saldo tidak mencukupi",
                text = "Biaya saldo tidak mencukupi sebesar Rp5.000 untuk transaksi Google One. Butuh bantuan? Silakan Tanya Jago di 1500 746"
            )
        )
        assertNotNull(jagoFee)
        assertEquals(5000.0, jagoFee!!.amount, 0.01)
        assertEquals(TransactionType.PENGELUARAN, jagoFee.type)
        assertEquals("Bank Jago", jagoFee.wallet)
        assertEquals("Google One", jagoFee.merchant)
    }

    @Test
    fun `isCrossAppBillDuplicate prevents double counting Krom Bank QRIS and Kredivo bill confirmation`() {
        assertTrue(
            MacroDroidParser.isCrossAppBillDuplicate(
                existingWallet = "Krom Bank",
                existingMerchant = "KREDIVO",
                existingRawText = "Krom | Transaksi QRIS di KREDIVO sebesar Rp537.840",
                existingAmount = 537840.0,
                existingType = "Pengeluaran",
                incomingWallet = "Kredivo",
                incomingMerchant = "Kredivo",
                incomingRawText = "Kredivo | Pembayaran tagihan Kredivo Rp537.840 berhasil",
                incomingAmount = 537840.0,
                incomingType = "Pengeluaran",
                elapsedMs = 15_000L
            )
        )

        // Transfer / top-up antar dompet (Pengeluaran + Pemasukan) BUKAN duplikat
        assertFalse(
            MacroDroidParser.isCrossAppBillDuplicate(
                existingWallet = "Krom Bank",
                existingMerchant = "GoPay",
                existingRawText = "Krom | Transaksi E-Wallet ke GoPay sebesar Rp50.000",
                existingAmount = 50000.0,
                existingType = "Pengeluaran",
                incomingWallet = "GoPay",
                incomingMerchant = "Krom Bank",
                incomingRawText = "GoPay | Top up Rp50.000 via KROM udah masuk.",
                incomingAmount = 50000.0,
                incomingType = "Pemasukan",
                elapsedMs = 10_000L
            )
        )
    }

    @Test
    fun `real Krom Bank and other ATM cash withdrawal notifications parse as Transfer to Tunai and block cardless codes`() {
        // Notifikasi asli dari screenshot Krom Bank
        val kromAtm = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "Krom",
                appPackage = "id.krom.mobile",
                title = "Transaksi Tarik Tunai ATM Berhasil",
                text = "Penarikan tunai sebesar Rp200.000 dengan kartu (**** **** **** 7854) berhasil. Jika tidak melakukan transaksi ini silakan hubungi 021-5099-6920."
            )
        )
        assertNotNull(kromAtm)
        assertEquals(200_000.0, kromAtm!!.amount, 0.01)
        assertEquals(TransactionType.PENGELUARAN, kromAtm.type)
        assertEquals("Krom Bank", kromAtm.wallet)
        assertTrue(kromAtm.isCashWithdrawal)
        assertEquals("Transfer", kromAtm.category)
        assertEquals("Transfer ke Tunai", kromAtm.merchant)
        assertFalse(kromAtm.deskripsi.contains("021-5099-6920"))
        assertFalse(kromAtm.deskripsi.contains("Jika tidak melakukan"))

        // Varian bank lain tanpa kata "berhasil" namun ada frasa tegas "penarikan tunai sebesar" / "atm withdrawal"
        val bcaAtm = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "myBCA",
                appPackage = "com.bca.mybca.omni.android",
                title = "Tarik Tunai ATM",
                text = "Penarikan tunai sebesar Rp500.000 di ATM BCA Plaza Indonesia."
            )
        )
        assertNotNull(bcaAtm)
        assertEquals(500_000.0, bcaAtm!!.amount, 0.01)
        assertEquals("BCA", bcaAtm.wallet)
        assertTrue(bcaAtm.isCashWithdrawal)
        assertEquals("Transfer", bcaAtm.category)
        assertEquals("Transfer ke Tunai", bcaAtm.merchant)

        val enAtm = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "Livin' by Mandiri",
                appPackage = "id.bmri.livin",
                title = "ATM Withdrawal",
                text = "Cash withdrawal IDR 300,000 from account ****5268."
            )
        )
        assertNotNull(enAtm)
        assertEquals(300_000.0, enAtm!!.amount, 0.01)
        assertEquals("Mandiri", enAtm.wallet)
        assertTrue(enAtm.isCashWithdrawal)
        assertEquals("Transfer", enAtm.category)
        assertEquals("Transfer ke Tunai", enAtm.merchant)

        // Kode tarik tunai tanpa kartu (belum ditarik di ATM) HARUS tetap diblokir
        val cardlessCode = MacroDroidParser.parseLocally(
            MacroDroidNotificationPayload(
                appName = "BCA mobile",
                appPackage = "com.bca",
                title = "Kode Tarik Tunai Tanpa Kartu",
                text = "Kode tarik tunai 882910 untuk Rp200.000 berlaku sampai 18:00. Jangan bagikan kode rahasia ini."
            )
        )
        assertNull(cardlessCode)

        // Penarikan dana deposito BUKAN tarik tunai ATM
        assertFalse(MacroDroidParser.isCashWithdrawalNotification("Pencairan Deposito", "Penarikan dana deposito Rp1.000.000 masuk rekening"))
    }
}
