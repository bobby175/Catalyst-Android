package com.catalyst.ai.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.CatalystApp
import java.util.concurrent.ConcurrentHashMap

private data class CachedLogo(
    val bitmap: ImageBitmap?,
    val bgStart: Color? = null,
    val bgEnd: Color? = null
)
private val officialLogoCache = ConcurrentHashMap<String, CachedLogo>()
private val widgetLogoBitmapCache = ConcurrentHashMap<String, Bitmap>()

/**
 * Mengambil Bitmap logo resmi bank/e-wallet yang sudah dipotong sudut melengkung (rounded)
 * khusus untuk ditampilkan pada Android RemoteViews (Widget Layar Utama).
 */
fun loadOfficialAccountLogoBitmap(context: Context, accountName: String, sizePx: Int = 64): Bitmap? {
    val key = styleForAccount(accountName).logoKey.lowercase()
    if (key.isBlank() || key == "custom" ||
        key in setOf("tunai", "kartu_kredit", "paylater", "tabungan", "lainnya")
    ) {
        return null
    }
    val cacheKey = "${key}_$sizePx"
    widgetLogoBitmapCache[cacheKey]?.let { if (!it.isRecycled) return it }
    val bmp = runCatching {
        context.assets.open("account_logos/$key.png").use { stream ->
            val raw = BitmapFactory.decodeStream(stream) ?: return@use null
            val scaled = Bitmap.createScaledBitmap(raw, sizePx, sizePx, true)
            if (scaled !== raw) raw.recycle()
            val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            }
            val r = sizePx * 0.24f
            canvas.drawRoundRect(RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat()), r, r, paint)
            scaled.recycle()
            out
        }
    }.getOrNull() ?: return null
    widgetLogoBitmapCache[cacheKey] = bmp
    return bmp
}

private fun sampleCornerColors(bmp: Bitmap): Pair<Color?, Color?> {
    val w = bmp.width
    val h = bmp.height
    if (w < 6 || h < 6) return null to null
    val ix = (w * 0.08f).toInt().coerceAtLeast(2).coerceAtMost(w / 3)
    val iy = (h * 0.08f).toInt().coerceAtLeast(2).coerceAtMost(h / 3)
    val tl = bmp.getPixel(ix, iy)
    val tr = bmp.getPixel(w - 1 - ix, iy)
    val bl = bmp.getPixel(ix, h - 1 - iy)
    val br = bmp.getPixel(w - 1 - ix, h - 1 - iy)
    if (android.graphics.Color.alpha(tl) < 200) return null to null

    fun channelDist(a: Int, b: Int): Int =
        kotlin.math.abs(android.graphics.Color.red(a) - android.graphics.Color.red(b)) +
            kotlin.math.abs(android.graphics.Color.green(a) - android.graphics.Color.green(b)) +
            kotlin.math.abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b))

    val cStart = Color(tl)
    // Jika sudut kanan-bawah masih selaras dengan sudut kiri-atas (bukan split kontras tajam), pakai sebagai akhir gradien halus.
    val endPixel = when {
        channelDist(tl, br) <= 180 -> br
        channelDist(tl, bl) <= 160 -> bl
        channelDist(tl, tr) <= 160 -> tr
        else -> tl
    }
    return cStart to Color(endPixel)
}

private fun loadCachedAccountLogo(context: Context, logoKey: String): CachedLogo {
    if (logoKey.isBlank() || logoKey == "custom" ||
        logoKey in setOf("tunai", "kartu_kredit", "paylater", "tabungan", "lainnya")) {
        return CachedLogo(null)
    }
    officialLogoCache[logoKey]?.let { return it }
    val cached = runCatching {
        context.assets.open("account_logos/$logoKey.png").use { stream ->
            val raw = BitmapFactory.decodeStream(stream) ?: return@use CachedLogo(null)
            val (bgStart, bgEnd) = sampleCornerColors(raw)
            CachedLogo(raw.asImageBitmap(), bgStart, bgEnd)
        }
    }.getOrDefault(CachedLogo(null))
    officialLogoCache.putIfAbsent(logoKey, cached)
    return cached
}

private fun loadOfficialAccountLogo(context: Context, logoKey: String): ImageBitmap? =
    loadCachedAccountLogo(context, logoKey).bitmap

/**
 * Mengambil pasangan warna latar asli dari ikon PNG bank/e-wallet agar background kartu dompet
 * menyatu mulus dengan logo bank tanpa garis kotak pembatas.
 */
fun sampleAccountLogoBackground(context: Context, accountName: String): Pair<Color, Color>? {
    val key = styleForAccount(accountName).logoKey.lowercase()
    val cached = loadCachedAccountLogo(context, key)
    val start = cached.bgStart ?: return null
    val end = cached.bgEnd ?: start
    return start to end
}

/**
 * Mengamati daftar dompet & akun aktif yang sudah ditambahkan user plus akun yang sudah memiliki transaksi,
 * untuk dipakai otomatis oleh seluruh form (Catat Transaksi, Transfer, Hutang, Goal, Jadwal Rutin, Crypto).
 */
@Composable
fun rememberActiveAccountOptions(): List<String> {
    val app = LocalContext.current.applicationContext as? CatalystApp ?: return AccountList
    val settings by app.container.settingsRepository.settings.collectAsState()
    val balances by remember {
        app.container.repository.observeAccountBalances()
    }.collectAsState(initial = emptyList())

    return remember(settings.addedAccounts, balances, settings.accountOrder) {
        buildActiveAccountList(
            addedAccounts = settings.addedAccounts,
            txAccounts = balances.map { it.akun },
            accountOrder = settings.accountOrder,
            fallbackToStarterIfEmpty = true
        )
    }
}

/**
 * Lencana logo vektor otentik untuk setiap E-Wallet, Bank Digital, Bank Konvensional, maupun Dompet Kustom.
 */
@Composable
fun AccountLogoBadge(
    accountName: String,
    size: Dp = 34.dp,
    cornerRadius: Dp = 10.dp,
    modifier: Modifier = Modifier,
    seamless: Boolean = false
) {
    val style = styleForAccount(accountName)
    val shape = RoundedCornerShape(cornerRadius)
    val key = style.logoKey.lowercase()

    // Kategori umum tanpa brand bank/e-wallet tetap memakai ikon Material pastel yang bersih
    if (key in setOf("tunai", "kartu_kredit", "paylater", "tabungan", "lainnya")) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .background(if (seamless) Color.Transparent else style.background),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = style.icon,
                contentDescription = accountName,
                tint = style.tint,
                modifier = Modifier.size(size * if (seamless) 0.64f else 0.54f)
            )
        }
        return
    }

    val ctx = LocalContext.current
    val officialBitmap = remember(key) { loadOfficialAccountLogo(ctx, key) }
    if (officialBitmap != null) {
        Box(
            modifier = modifier
                .size(size)
                .clip(shape)
                .then(
                    if (seamless) Modifier
                    else Modifier
                        .background(Color.White)
                        .border(
                            BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                            shape
                        )
                ),
            contentAlignment = Alignment.Center
        ) {
            Image(
                bitmap = officialBitmap,
                contentDescription = accountName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        return
    }

    val lightBgLogo = key == "hsbc"
    val darkTextLogo = key in setOf("jago", "neobank", "superbank", "maybank", "hsbc")
    val borderMod = if (lightBgLogo) {
        Modifier.border(BorderStroke(1.dp, Color(0xFFE5E7EB)), shape)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .then(borderMod)
            .background(Brush.linearGradient(listOf(style.gradientStart, style.gradientEnd))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            when (key) {
                "dana" -> {
                    val p1 = Path().apply {
                        moveTo(-w * 0.1f, h * 0.34f)
                        quadraticTo(w * 0.35f, h * 0.12f, w * 0.65f, h * 0.36f)
                        quadraticTo(w * 0.85f, h * 0.50f, w * 1.1f, h * 0.28f)
                    }
                    val p2 = Path().apply {
                        moveTo(-w * 0.1f, h * 0.72f)
                        quadraticTo(w * 0.32f, h * 0.52f, w * 0.68f, h * 0.74f)
                        quadraticTo(w * 0.88f, h * 0.86f, w * 1.1f, h * 0.64f)
                    }
                    drawPath(p1, Color.White.copy(alpha = 0.26f), style = Stroke(w * 0.14f, cap = StrokeCap.Round))
                    drawPath(p2, Color.White.copy(alpha = 0.22f), style = Stroke(w * 0.14f, cap = StrokeCap.Round))
                }
                "gopay" -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.24f),
                        radius = w * 0.42f,
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = Stroke(width = w * 0.08f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.18f),
                        radius = w * 0.16f,
                        center = Offset(w * 0.78f, h * 0.24f)
                    )
                }
                "ovo" -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.22f),
                        radius = w * 0.42f,
                        center = Offset(w * 0.5f, h * 0.5f),
                        style = Stroke(width = w * 0.07f)
                    )
                }
                "shopeepay" -> {
                    drawArc(
                        color = Color.White.copy(alpha = 0.28f),
                        startAngle = 195f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(w * 0.26f, h * 0.08f),
                        size = Size(w * 0.48f, h * 0.36f),
                        style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
                    )
                }
                "linkaja" -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.24f),
                        radius = w * 0.22f,
                        center = Offset(w * 0.36f, h * 0.5f),
                        style = Stroke(width = w * 0.07f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.24f),
                        radius = w * 0.22f,
                        center = Offset(w * 0.64f, h * 0.5f),
                        style = Stroke(width = w * 0.07f)
                    )
                }
                "krom" -> {
                    // Neon-lime prism slash khas Krom Bank
                    val slash = Path().apply {
                        moveTo(w * 0.58f, 0f)
                        lineTo(w * 1.0f, 0f)
                        lineTo(w * 0.52f, h)
                        lineTo(w * 0.28f, h)
                        close()
                    }
                    drawPath(slash, Color(0xFFA3E635).copy(alpha = 0.85f))
                }
                "jago" -> {
                    drawArc(
                        color = Color(0xFF3B0764).copy(alpha = 0.25f),
                        startAngle = 20f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(w * 0.16f, h * 0.32f),
                        size = Size(w * 0.68f, h * 0.52f),
                        style = Stroke(width = w * 0.08f, cap = StrokeCap.Round)
                    )
                }
                "seabank" -> {
                    val w1 = Path().apply {
                        moveTo(0f, h * 0.74f)
                        quadraticTo(w * 0.35f, h * 0.56f, w * 0.68f, h * 0.76f)
                        quadraticTo(w * 0.86f, h * 0.86f, w, h * 0.72f)
                    }
                    drawPath(w1, Color.White.copy(alpha = 0.38f), style = Stroke(w * 0.10f, cap = StrokeCap.Round))
                }
                "blu" -> {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.24f),
                        radius = w * 0.22f,
                        center = Offset(w * 0.78f, h * 0.24f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = w * 0.30f,
                        center = Offset(w * 0.2f, h * 0.84f)
                    )
                }
                "jenius" -> {
                    drawCircle(
                        color = Color(0xFFFACC15),
                        radius = w * 0.09f,
                        center = Offset(w * 0.72f, h * 0.25f)
                    )
                }
                "neobank" -> {
                    drawRect(
                        color = Color(0xFF1E1B4B).copy(alpha = 0.12f),
                        topLeft = Offset(0f, h * 0.78f),
                        size = Size(w, h * 0.22f)
                    )
                }
                "saqu" -> {
                    drawArc(
                        color = Color(0xFF1E293B).copy(alpha = 0.26f),
                        startAngle = 0f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(w * 0.12f, h * 0.48f),
                        size = Size(w * 0.76f, h * 0.70f)
                    )
                }
                "linebank" -> {
                    drawOval(
                        color = Color.White.copy(alpha = 0.22f),
                        topLeft = Offset(w * 0.12f, h * 0.16f),
                        size = Size(w * 0.76f, h * 0.64f)
                    )
                }
                "mandiri" -> {
                    val goldWave = Path().apply {
                        moveTo(-w * 0.05f, h * 0.28f)
                        quadraticTo(w * 0.45f, h * 0.05f, w * 1.05f, h * 0.34f)
                    }
                    drawPath(goldWave, Color(0xFFF59E0B), style = Stroke(w * 0.13f, cap = StrokeCap.Round))
                }
                "bca" -> {
                    drawArc(
                        color = Color.White.copy(alpha = 0.22f),
                        startAngle = 210f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(-w * 0.15f, -h * 0.15f),
                        size = Size(w * 1.3f, h * 1.3f),
                        style = Stroke(width = w * 0.09f, cap = StrokeCap.Round)
                    )
                }
                "bri" -> {
                    drawRect(
                        color = Color(0xFFF97316),
                        topLeft = Offset(0f, 0f),
                        size = Size(w, h * 0.16f)
                    )
                }
                "bni" -> {
                    val corner = Path().apply {
                        moveTo(w * 0.66f, 0f)
                        lineTo(w, 0f)
                        lineTo(w, h * 0.34f)
                        close()
                    }
                    drawPath(corner, Color(0xFFF15A22))
                }
                "bsi" -> {
                    drawCircle(
                        color = Color(0xFFFBBF24),
                        radius = w * 0.09f,
                        center = Offset(w * 0.78f, h * 0.24f)
                    )
                }
                "cimb" -> {
                    val vBar = Path().apply {
                        moveTo(w * 0.72f, h * 0.15f)
                        lineTo(w * 0.9f, h * 0.3f)
                        lineTo(w * 0.72f, h * 0.45f)
                    }
                    drawPath(vBar, Color.White.copy(alpha = 0.45f), style = Stroke(w * 0.07f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                "permata" -> {
                    val gem = Path().apply {
                        moveTo(w * 0.5f, h * 0.12f)
                        lineTo(w * 0.86f, h * 0.5f)
                        lineTo(w * 0.5f, h * 0.88f)
                        lineTo(w * 0.14f, h * 0.5f)
                        close()
                    }
                    drawPath(gem, Color.White.copy(alpha = 0.20f))
                }
                "maybank" -> {
                    drawRect(
                        color = Color(0xFF111827),
                        topLeft = Offset(0f, 0f),
                        size = Size(w, h * 0.17f)
                    )
                }
                "hsbc" -> {
                    val red = Color(0xFFDC2626)
                    val leftTri = Path().apply {
                        moveTo(w * 0.10f, h * 0.5f)
                        lineTo(w * 0.34f, h * 0.24f)
                        lineTo(w * 0.34f, h * 0.76f)
                        close()
                    }
                    val rightTri = Path().apply {
                        moveTo(w * 0.90f, h * 0.5f)
                        lineTo(w * 0.66f, h * 0.24f)
                        lineTo(w * 0.66f, h * 0.76f)
                        close()
                    }
                    drawPath(leftTri, red)
                    drawPath(rightTri, red)
                }
                else -> {
                    drawCircle(
                        color = style.accentColor.copy(alpha = 0.22f),
                        radius = w * 0.26f,
                        center = Offset(w * 0.84f, h * 0.18f)
                    )
                }
            }
        }

        val label = style.logoText.ifBlank { style.name.take(3).uppercase() }
        val textColor = when {
            key == "hsbc" -> Color(0xFF111827)
            darkTextLogo -> Color(0xFF1E1B4B)
            else -> Color.White
        }
        val fontScale = when (label.length) {
            1 -> 0.46f
            2 -> 0.38f
            3 -> 0.30f
            else -> 0.25f
        }
        val fontSizeSp = (size.value * fontScale).coerceIn(8.5f, 18f).sp
        Text(
            text = label,
            color = textColor,
            style = MaterialTheme.typography.labelMedium.copy(
                fontSize = fontSizeSp,
                lineHeight = fontSizeSp,
                letterSpacing = (-0.3).sp
            ),
            fontWeight = FontWeight.ExtraBold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}
