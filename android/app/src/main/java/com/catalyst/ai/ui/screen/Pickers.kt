package com.catalyst.ai.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.util.Calendar
import java.util.TimeZone

private val ID_TZ = TimeZone.getTimeZone("Asia/Jakarta")

@Composable
private fun PickerPillField(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = value.ifBlank { "Pilih" },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Field tanggal yang membuka DatePickerDialog saat di-tap.
 * @param value tanggal ISO yyyy-MM-dd; kosong diperbolehkan.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    value: String,
    onChange: (String) -> Unit,
    label: String = "Tanggal",
    modifier: Modifier = Modifier,
    minDate: String? = null,
    maxDate: String? = null
) {
    var showDialog by remember { mutableStateOf(false) }

    PickerPillField(
        label = label,
        value = value,
        icon = Icons.Filled.CalendarMonth,
        modifier = modifier,
        onClick = { showDialog = true }
    )

    if (showDialog) {
        val initialMillis = (parseIsoToMillis(value) ?: todayUtcMillis())
            .coerceIn(yearStartUtc(2020), yearEndUtc(2035))
        val state = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            initialDisplayedMonthMillis = initialMillis,
            yearRange = IntRange(2020, 2035)
        )
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { millis ->
                        val iso = millisToIso(millis)
                        if (passesBounds(iso, minDate, maxDate)) {
                            onChange(iso)
                        }
                    }
                    showDialog = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Batal") }
            }
        ) {
            DatePicker(
                state = state,
                title = {
                    Text(
                        label,
                        modifier = Modifier.padding(start = 24.dp, top = 16.dp),
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                showModeToggle = true
            )
        }
    }
}

/**
 * Field jam yang membuka dialog pilihan JAM : MENIT saat di-tap.
 * @param value jam HH:mm atau HH:mm:ss; kosong diperbolehkan.
 */
@Composable
fun TimeField(
    value: String,
    onChange: (String) -> Unit,
    label: String = "Jam",
    withSeconds: Boolean = true,
    modifier: Modifier = Modifier
) {
    var showDialog by remember { mutableStateOf(false) }

    PickerPillField(
        label = label,
        value = value,
        icon = Icons.Filled.Schedule,
        modifier = modifier,
        onClick = { showDialog = true }
    )

    if (showDialog) {
        val parts = value.split(":")
        val initH = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val initM = parts.getOrNull(1)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.MINUTE)
        val initS = parts.getOrNull(2)?.toIntOrNull() ?: 0
        var hourText by remember(showDialog) { mutableStateOf("%02d".format(initH.coerceIn(0, 23))) }
        var minuteText by remember(showDialog) { mutableStateOf("%02d".format(initM.coerceIn(0, 59))) }
        androidx.compose.ui.window.Dialog(onDismissRequest = { showDialog = false }) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "Atur Jam",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Gunakan format 24 jam",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                val now = Calendar.getInstance(ID_TZ)
                                hourText = "%02d".format(now.get(Calendar.HOUR_OF_DAY))
                                minuteText = "%02d".format(now.get(Calendar.MINUTE))
                            }
                        ) {
                            Text("Pakai jam sekarang")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeNumberInput(
                            label = "Jam",
                            value = hourText,
                            max = 23,
                            onChange = { hourText = it },
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            ":",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TimeNumberInput(
                            label = "Menit",
                            value = minuteText,
                            max = 59,
                            onChange = { minuteText = it },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        TimeWheelColumn(
                            label = "JAM",
                            range = 0..23,
                            selected = hourText.toIntOrNull()?.coerceIn(0, 23) ?: 0,
                            onSelect = { hourText = "%02d".format(it) },
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            ":",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TimeWheelColumn(
                            label = "MENIT",
                            range = 0..59,
                            selected = minuteText.toIntOrNull()?.coerceIn(0, 59) ?: 0,
                            onSelect = { minuteText = "%02d".format(it) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showDialog = false }) { Text("Batal") }
                        Spacer(Modifier.width(8.dp))
                        TextButton(onClick = {
                            val h = (hourText.toIntOrNull() ?: initH).coerceIn(0, 23)
                            val m = (minuteText.toIntOrNull() ?: initM).coerceIn(0, 59)
                            val v = if (withSeconds) "%02d:%02d:%02d".format(h, m, initS)
                            else "%02d:%02d".format(h, m)
                            onChange(v)
                            showDialog = false
                        }) { Text("OK") }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeNumberInput(
    label: String,
    value: String,
    max: Int,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }.take(2)
            onChange(digits)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        textStyle = MaterialTheme.typography.headlineSmall.copy(
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold
        ),
        modifier = modifier,
        shape = RoundedCornerShape(14.dp)
    )
}

@Composable
private fun TimeWheelColumn(
    label: String,
    range: IntRange,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Text(
            label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                .padding(vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(range.toList()) { item ->
                val active = item == selected
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (active) MaterialTheme.colorScheme.primary
                            else Color.Transparent
                        )
                        .clickable { onSelect(item) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "%02d".format(item),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (active) MaterialTheme.colorScheme.onPrimary
                        else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

private fun parseIsoToMillis(iso: String): Long? {
    if (iso.isBlank()) return null
    return runCatching {
        // Material3 DatePicker bekerja di UTC. Parse tanggal lalu set ke tengah hari UTC
        // supaya tidak bergeser ke hari sebelumnya/berikutnya.
        val parts = iso.split("-")
        if (parts.size < 3) return null
        val y = parts[0].toInt()
        val m = parts[1].toInt()
        val d = parts[2].toInt()
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(y, m - 1, d, 12, 0, 0)
        cal.timeInMillis
    }.getOrNull()
}

private fun todayUtcMillis(): Long {
    val now = Calendar.getInstance(ID_TZ)
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.clear()
    cal.set(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH), 12, 0, 0)
    return cal.timeInMillis
}

private fun yearStartUtc(year: Int): Long {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.clear(); cal.set(year, 0, 1, 12, 0, 0)
    return cal.timeInMillis
}

private fun yearEndUtc(year: Int): Long {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.clear(); cal.set(year, 11, 31, 12, 0, 0)
    return cal.timeInMillis
}

private fun millisToIso(millis: Long): String {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
    cal.timeInMillis = millis
    return "%04d-%02d-%02d".format(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}

private fun passesBounds(iso: String, min: String?, max: String?): Boolean {
    if (min != null && iso < min) return false
    if (max != null && iso > max) return false
    return true
}
