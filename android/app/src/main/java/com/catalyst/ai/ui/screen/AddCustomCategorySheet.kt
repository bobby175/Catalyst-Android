package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.catalyst.ai.CatalystApp
import com.catalyst.ai.data.CustomCategoryDto
import com.catalyst.ai.ui.CategoryIcon
import com.catalyst.ai.ui.CategoryList
import com.catalyst.ai.ui.CategoryStyle
import com.catalyst.ai.ui.CustomCategoryRegistry
import com.catalyst.ai.ui.generateCategoryIconLocally
import com.catalyst.ai.ui.parseHexColorOrNull
import com.catalyst.ai.ui.resolveCategoryIconKey
import com.catalyst.ai.ui.styleForCategory
import com.catalyst.ai.ui.theme.Emerald700
import com.catalyst.ai.ui.theme.Rose600
import kotlinx.coroutines.launch

private data class CategoryColorPalette(val tintHex: String, val bgHex: String)

private val CATEGORY_PALETTES = listOf(
    CategoryColorPalette("#7C3AED", "#EDE9FE"),
    CategoryColorPalette("#DB2777", "#FCE7F3"),
    CategoryColorPalette("#EA580C", "#FFEDD5"),
    CategoryColorPalette("#059669", "#D1FAE5"),
    CategoryColorPalette("#2563EB", "#DBEAFE"),
    CategoryColorPalette("#0891B2", "#CFFAFE"),
    CategoryColorPalette("#CA8A04", "#FEF9C3"),
    CategoryColorPalette("#E11D48", "#FFE4E6"),
    CategoryColorPalette("#334155", "#E2E8F0")
)

/**
 * Sheet tambah kategori custom:
 * - Pengguna ketik nama kategori (mis. Skincare, Kopi, Pakan Kucing, Service Motor).
 * - Jika kategori dengan nama sama sudah tersimpan di Cloud/lokal, langsung memakai ikon cache-nya tanpa generate ulang.
 * - Jika baru, Gemini AI menghasilkan logo vektor 24×24 (SVG path) + warna harmonis, lalu disimpan permanen ke Cloud `accountPrefs`.
 */
internal fun normalizeCustomCategoryNameInput(raw: String): String =
    raw.trim().replace(Regex("""\s+"""), " ").take(32)

/**
 * Menentukan DTO final saat pengguna menekan "Simpan & Pakai".
 * Dijamin WYSIWYG: tidak pernah memanggil AI ulang di belakang layar,
 * sehingga logo yang tersimpan 100% identik dengan yang tampil di preview.
 */
internal fun resolveCustomCategoryToSave(
    cleanName: String,
    draft: CustomCategoryDto?,
    existingCloud: CustomCategoryDto?,
    previewDto: CustomCategoryDto
): CustomCategoryDto {
    val chosen = draft ?: existingCloud ?: previewDto
    return chosen.copy(name = cleanName)
}

/**
 * BottomSheet untuk menambahkan / mengelola kategori transaksi custom.
 * Saat pengguna menekan "Generate Logo AI", Gemini AI membuatkan vector SVG path + palet warna,
 * lalu logo tersebut dikunci di preview dan langsung disimpan persis apa adanya ke Cloud
 * (tanpa generate ulang saat tombol Simpan ditekan).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddCustomCategorySheet(
    onDismiss: () -> Unit,
    onCategorySelected: (String) -> Unit
) {
    val ctx = LocalContext.current
    val container = (ctx.applicationContext as CatalystApp).container
    val settings by container.settingsRepository.settings.collectAsState()
    val customCats by CustomCategoryRegistry.flow.collectAsState()
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var nameInput by remember { mutableStateOf("") }
    var draft by remember { mutableStateOf<CustomCategoryDto?>(null) }
    var generating by remember { mutableStateOf(false) }
    var statusNote by remember { mutableStateOf<String?>(null) }
    var generatedByAi by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val cleanName = normalizeCustomCategoryNameInput(nameInput)
    val existingCloud = remember(cleanName, customCats) {
        if (cleanName.isBlank()) null
        else customCats.firstOrNull { it.name.equals(cleanName, ignoreCase = true) }
    }
    val isBuiltIn = remember(cleanName) {
        cleanName.isNotBlank() && CategoryList.any { it.equals(cleanName, ignoreCase = true) }
    }

    val previewDto = remember(draft, existingCloud, cleanName) {
        when {
            draft != null -> draft!!.copy(name = cleanName.ifBlank { draft!!.name })
            existingCloud != null -> existingCloud
            cleanName.isNotBlank() -> generateCategoryIconLocally(cleanName)
            else -> CustomCategoryDto(
                name = "Contoh",
                iconKey = "category",
                tintHex = "#7C3AED",
                bgHex = "#EDE9FE"
            )
        }
    }
    val previewStyle = remember(previewDto) {
        CategoryStyle(
            icon = resolveCategoryIconKey(previewDto.iconKey),
            tint = parseHexColorOrNull(previewDto.tintHex) ?: Color(0xFF7C3AED),
            background = parseHexColorOrNull(previewDto.bgHex) ?: Color(0xFFEDE9FE),
            svgPath = previewDto.svgPath,
            emoji = previewDto.emoji,
            isCustom = true
        )
    }

    fun triggerGenerate(forceRegenerate: Boolean = false) {
        if (cleanName.isBlank()) {
            errorMsg = "Masukkan nama kategori terlebih dahulu."
            return
        }
        if (isBuiltIn) {
            errorMsg = "\"$cleanName\" sudah termasuk kategori bawaan."
            return
        }
        errorMsg = null
        if (!forceRegenerate && existingCloud != null) {
            draft = existingCloud
            generatedByAi = existingCloud.svgPath.isNotBlank()
            statusNote = "Logo sudah tersimpan di Cloud — tidak perlu generate ulang."
            return
        }
        scope.launch {
            generating = true
            statusNote = null
            val res = runCatching { container.geminiClient.generateCategoryIcon(cleanName) }
            generating = false
            res.onSuccess { (dto, usedAi) ->
                draft = dto
                generatedByAi = usedAi
                statusNote = if (usedAi) {
                    if (dto.svgPath.isNotBlank()) "Logo vektor dibuat oleh Gemini AI · siap disimpan ke Cloud."
                    else "Ikon & warna dipilih oleh Gemini AI · siap disimpan ke Cloud."
                } else {
                    if (settings.geminiKey.isBlank()) {
                        "Gemini API key belum diatur — memakai ikon pintar otomatis."
                    } else {
                        "AI sedang sibuk — memakai ikon pintar otomatis (bisa dicoba lagi)."
                    }
                }
            }.onFailure { err ->
                val local = generateCategoryIconLocally(cleanName)
                draft = local
                generatedByAi = false
                statusNote = err.message ?: "Memakai ikon otomatis lokal."
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "Tambah Kategori Custom",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        "Logo dihasilkan AI lalu disimpan ke Cloud agar tidak generate ulang.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            // Preview card + input
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(previewStyle.background)
                            .border(1.dp, previewStyle.tint.copy(alpha = 0.28f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (generating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.2.dp,
                                color = previewStyle.tint
                            )
                        } else {
                            CategoryIcon(
                                style = previewStyle,
                                tint = previewStyle.tint,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = cleanName.ifBlank { "Nama Kategori Baru" },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (existingCloud != null || generatedByAi) {
                                Icon(
                                    if (existingCloud != null) Icons.Default.CloudDone else Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (existingCloud != null) Emerald700 else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                            Text(
                                text = when {
                                    generating -> "Sedang membuat logo dengan AI..."
                                    statusNote != null -> statusNote!!
                                    existingCloud != null -> "Tersimpan di Cloud · langsung siap pakai"
                                    else -> "Ketik nama lalu tekan Generate Logo AI"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (existingCloud != null) Emerald700 else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = nameInput,
                onValueChange = { next ->
                    nameInput = next.take(32)
                    errorMsg = null
                    val nextClean = normalizeCustomCategoryNameInput(next)
                    if (nextClean.isBlank()) {
                        draft = null
                        generatedByAi = false
                        statusNote = null
                    } else if (draft != null) {
                        // Pertahankan logo hasil generate AI / pilihan warna yang sudah dikunci;
                        // hanya perbarui namanya agar tidak ter-reset & tidak generate ulang saat disimpan.
                        draft = draft!!.copy(name = nextClean)
                    }
                },
                label = { Text("Nama Kategori") },
                placeholder = { Text("Misal: Kopi, Skincare, Pakan Kucing, Service Motor") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Palet warna aksen (opsional untuk penyesuaian cepat)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    "Warna Ikon",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CATEGORY_PALETTES.forEach { pal ->
                        val tintColor = parseHexColorOrNull(pal.tintHex) ?: Color(0xFF7C3AED)
                        val selectedPal = previewDto.tintHex.equals(pal.tintHex, ignoreCase = true)
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(tintColor)
                                .border(
                                    width = if (selectedPal) 2.5.dp else 0.dp,
                                    color = if (selectedPal) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable {
                                    val base = draft ?: existingCloud ?: generateCategoryIconLocally(cleanName.ifBlank { "Kategori" })
                                    draft = base.copy(
                                        name = cleanName.ifBlank { base.name },
                                        tintHex = pal.tintHex,
                                        bgHex = pal.bgHex
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selectedPal) {
                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }

            errorMsg?.let { err ->
                Text(err, color = Rose600, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { triggerGenerate(forceRegenerate = draft != null || existingCloud != null) },
                    enabled = !generating && cleanName.isNotBlank() && !isBuiltIn,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Icon(
                        if (draft != null) Icons.Default.Refresh else Icons.Default.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (draft != null) "Generate Ulang" else "Generate Logo AI",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }

                Button(
                    onClick = {
                        if (cleanName.isBlank()) {
                            errorMsg = "Masukkan nama kategori."
                            return@Button
                        }
                        if (isBuiltIn) {
                            onCategorySelected(CategoryList.first { it.equals(cleanName, ignoreCase = true) })
                            onDismiss()
                            return@Button
                        }
                        if (existingCloud != null && draft == null) {
                            onCategorySelected(existingCloud.name)
                            onDismiss()
                            return@Button
                        }
                        // Simpan PERSIS logo yang sedang tampil di preview — JANGAN pernah generate AI ulang saat simpan.
                        val toSave = resolveCustomCategoryToSave(
                            cleanName = cleanName,
                            draft = draft,
                            existingCloud = existingCloud,
                            previewDto = previewDto
                        )
                        val saved = container.settingsRepository.upsertCustomCategory(toSave)
                        onCategorySelected(saved?.name ?: cleanName)
                        onDismiss()
                    },
                    enabled = !generating && cleanName.isNotBlank(),
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 12.dp)
                ) {
                    Text(
                        if (existingCloud != null && draft == null) "Pakai Kategori" else "Simpan & Pakai",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }

            if (customCats.isNotEmpty()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(
                    "Kategori Custom Tersimpan (${customCats.size})",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    customCats.forEach { cat ->
                        val cs = styleForCategory(cat.name)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .clickable {
                                    onCategorySelected(cat.name)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(cs.background),
                                contentAlignment = Alignment.Center
                            ) {
                                CategoryIcon(style = cs, tint = cs.tint, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    cat.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    if (cat.svgPath.isNotBlank()) "Logo Vektor AI · Tersimpan di Cloud"
                                    else "Ikon Custom · Tersimpan di Cloud",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = { container.settingsRepository.removeCustomCategory(cat.name) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = "Hapus kategori",
                                    tint = Rose600,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
