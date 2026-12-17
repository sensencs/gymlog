package com.example.gymlog.ui.calendar

import android.graphics.Color as AndroidColor
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.gymlog.R
import com.example.gymlog.data.GymLogSettings
import com.example.gymlog.data.TrainingPlanRepository
import com.example.gymlog.data.plan.PlanTextParsing
import java.time.LocalDate

val PRESET_REST_REASONS = listOf(
    "休息日", "有事", "月经", "姨妈了", "生病", "受伤",
    "没心情", "没动力", "压力大", "天气不好", "加班", "出差",
)

private val REST_PRIMARY_COLORS = listOf(
    "#2F80ED", "#4AA3DF", "#4CAF80", "#51782B", "#7CB342",
    "#E0A030", "#E67E22", "#E57373", "#D85C9A", "#8B64E8",
)

private val REST_EXTRA_COLORS = listOf(
    "#607D8B", "#35B8C8", "#4A8AF4", "#A89B2D", "#F5A623", "#7B2D8E",
    "#E53935", "#6BA7C9", "#795548", "#00897B", "#C2185B", "#5E35B1",
)

fun restColorFromHex(hex: String): Color = try {
    Color(AndroidColor.parseColor(if (hex.startsWith("#")) hex else "#$hex"))
} catch (_: Exception) {
    Color(0xFF51782B)
}

private fun normalizeHexColor(text: String): String? {
    val cleaned = text.trim().removePrefix("#").trim()
    return if (Regex("[0-9a-fA-F]{6}").matches(cleaned)) "#${cleaned.uppercase()}" else null
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RestDayEditorDialog(
    initialDate: LocalDate,
    initialReason: String? = null,
    initialColorHex: String? = null,
    onDismiss: () -> Unit,
    onSave: (LocalDate, String, String) -> Unit,
) {
    val context = LocalContext.current
    var dateText by rememberSaveable { mutableStateOf(initialDate.toString()) }
    var selectedReason by rememberSaveable { mutableStateOf(initialReason ?: PRESET_REST_REASONS.first()) }
    var customReasons by remember { mutableStateOf(GymLogSettings.customRestReasons(context)) }
    var selectedColorHex by rememberSaveable {
        mutableStateOf(
            normalizeHexColor(initialColorHex ?: TrainingPlanRepository.DEFAULT_REST_COLOR)
                ?: TrainingPlanRepository.DEFAULT_REST_COLOR,
        )
    }
    var showMoreColors by rememberSaveable { mutableStateOf(false) }
    var showAddCustom by remember { mutableStateOf(false) }
    var showManageCustom by remember { mutableStateOf(false) }
    var showHexDialog by remember { mutableStateOf(false) }
    var dateError by remember { mutableStateOf<String?>(null) }
    var reasonError by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.width(76.dp),
                    ) {
                        Text(stringResource(R.string.cancel))
                    }
                    Text(
                        text = stringResource(
                            if (initialReason == null) R.string.rest_day_title_add else R.string.rest_day_title_edit,
                        ),
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    TextButton(
                        onClick = {
                            val parsedDate = PlanTextParsing.parseDate(dateText)
                            dateError = if (parsedDate == null) {
                                context.getString(R.string.rest_date_error)
                            } else {
                                null
                            }
                            reasonError = selectedReason.isBlank()
                            if (parsedDate != null && selectedReason.isNotBlank()) {
                                onSave(parsedDate, selectedReason, selectedColorHex)
                            }
                        },
                        modifier = Modifier.width(76.dp),
                    ) {
                        Text(stringResource(R.string.save))
                    }
                }
                HorizontalDivider()

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        text = stringResource(R.string.rest_reason_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = stringResource(R.string.rest_reason_custom_count, customReasons.size),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        PRESET_REST_REASONS.forEach { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = {
                                    selectedReason = reason
                                    reasonError = false
                                },
                                label = { Text(reason) },
                            )
                        }
                        customReasons.forEach { reason ->
                            FilterChip(
                                selected = selectedReason == reason,
                                onClick = {
                                    selectedReason = reason
                                    reasonError = false
                                },
                                label = {
                                    Text(stringResource(R.string.rest_reason_custom_label, reason))
                                },
                            )
                        }
                        OutlinedButton(
                            onClick = { showAddCustom = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Text(stringResource(R.string.rest_reason_custom_add))
                        }
                    }
                    if (reasonError) {
                        Text(
                            text = stringResource(R.string.rest_reason_error),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (customReasons.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.rest_reason_existing_custom, customReasons.size),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutlinedButton(onClick = { showManageCustom = true }) {
                                Text(stringResource(R.string.rest_reason_manage))
                            }
                        }
                    }

                    Text(
                        text = stringResource(R.string.rest_date_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    OutlinedTextField(
                        value = dateText,
                        onValueChange = {
                            dateText = it.take(10)
                            dateError = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        label = { Text(stringResource(R.string.rest_date_label)) },
                        placeholder = { Text(LocalDate.now().toString()) },
                        singleLine = true,
                        isError = dateError != null,
                        supportingText = dateError?.let { message -> { Text(message) } },
                    )

                    Text(
                        text = stringResource(R.string.rest_color_section),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        tonalElevation = 1.dp,
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(restColorFromHex(selectedColorHex)),
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.rest_color_current),
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    Text(
                                        text = selectedColorHex,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                OutlinedButton(
                                    onClick = { showMoreColors = !showMoreColors },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = stringResource(
                                            if (showMoreColors) R.string.rest_color_less else R.string.rest_color_more,
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                                Spacer(Modifier.width(6.dp))
                                OutlinedButton(
                                    onClick = { showHexDialog = true },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.rest_color_input),
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                            val colors = if (showMoreColors) REST_PRIMARY_COLORS + REST_EXTRA_COLORS else REST_PRIMARY_COLORS
                            FlowRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                colors.forEach { hex ->
                                    RestColorSwatch(
                                        hex = hex,
                                        selected = selectedColorHex == hex,
                                        onClick = {
                                            selectedColorHex = hex
                                        },
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.rest_color_hint),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAddCustom) {
        AddCustomReasonDialog(
            existingCustom = customReasons,
            onDismiss = { showAddCustom = false },
            onAdd = { reason ->
                val updated = (customReasons + reason).distinct().take(10)
                customReasons = updated
                GymLogSettings.setCustomRestReasons(context, updated)
                selectedReason = reason
                reasonError = false
                showAddCustom = false
            },
        )
    }
    if (showManageCustom) {
        ManageCustomReasonsDialog(
            customReasons = customReasons,
            onDismiss = { showManageCustom = false },
            onDelete = { reason ->
                val updated = customReasons - reason
                customReasons = updated
                GymLogSettings.setCustomRestReasons(context, updated)
                if (selectedReason == reason) selectedReason = PRESET_REST_REASONS.first()
            },
        )
    }
    if (showHexDialog) {
        HexColorDialog(
            initialHex = selectedColorHex,
            onDismiss = { showHexDialog = false },
            onConfirm = { hex ->
                selectedColorHex = hex
                showHexDialog = false
            },
        )
    }
}

@Composable
private fun RestColorSwatch(
    hex: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val ringColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .then(
                if (selected) Modifier.border(3.dp, ringColor, CircleShape) else Modifier,
            )
            .padding(4.dp)
            .clip(CircleShape)
            .background(restColorFromHex(hex))
            .clickable(onClick = onClick),
    )
}

@Composable
private fun AddCustomReasonDialog(
    existingCustom: List<String>,
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rest_reason_add_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.replace("\n", "").take(20)
                        error = null
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.rest_reason_add_label)) },
                    placeholder = { Text(stringResource(R.string.rest_reason_add_placeholder)) },
                    singleLine = true,
                    isError = error != null,
                )
                error?.let {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                Text(
                    text = stringResource(R.string.rest_reason_custom_count, existingCustom.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val reason = text.trim()
                    when {
                        reason.isEmpty() -> error = "请输入理由名称"
                        reason in PRESET_REST_REASONS || reason in existingCustom ->
                            error = "该理由已存在，请换一个名称"
                        existingCustom.size >= 10 -> error = "自定义理由最多 10 条"
                        else -> onAdd(reason)
                    }
                },
            ) {
                Text(stringResource(R.string.rest_reason_add_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun ManageCustomReasonsDialog(
    customReasons: List<String>,
    onDismiss: () -> Unit,
    onDelete: (String) -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rest_reason_manage_title)) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 320.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                if (customReasons.isEmpty()) {
                    Text(
                        text = stringResource(R.string.rest_reason_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    customReasons.forEach { reason ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = reason,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                            )
                            IconButton(onClick = { onDelete(reason) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = stringResource(
                                        R.string.rest_reason_delete_description,
                                        reason,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.close))
            }
        },
    )
}

@Composable
private fun HexColorDialog(
    initialHex: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf(initialHex) }
    var error by remember { mutableStateOf(false) }
    val preview = normalizeHexColor(text)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rest_color_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.replace("\n", "").take(7)
                        error = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.rest_color_dialog_label)) },
                    placeholder = { Text("#51782B") },
                    singleLine = true,
                    isError = error,
                )
                if (error) {
                    Text(
                        text = stringResource(R.string.rest_color_dialog_error),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                if (preview != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(restColorFromHex(preview)),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(preview, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val normalized = normalizeHexColor(text)
                    if (normalized != null) onConfirm(normalized) else error = true
                },
            ) {
                Text(stringResource(R.string.rest_color_confirm))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        },
    )
}
