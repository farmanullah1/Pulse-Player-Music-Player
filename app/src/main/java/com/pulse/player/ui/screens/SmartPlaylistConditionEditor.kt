package com.pulse.player.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.library.SmartPlaylistEngine.Condition
import com.pulse.player.library.SmartPlaylistEngine.Operator
import com.pulse.player.library.SmartPlaylistEngine.SmartField

internal data class BuilderFieldOption(
    val field: SmartField,
    val label: String,
    val isNumeric: Boolean = false,
    val isBoolean: Boolean = false,
    val isDurationSec: Boolean = false
)

internal val builderFieldOptions = listOf(
    BuilderFieldOption(SmartField.GENRE, "Genre"),
    BuilderFieldOption(SmartField.CODEC, "Codec (FLAC/MP3)"),
    BuilderFieldOption(SmartField.ARTIST, "Artist"),
    BuilderFieldOption(SmartField.ALBUM, "Album"),
    BuilderFieldOption(SmartField.TITLE, "Title"),
    BuilderFieldOption(SmartField.FOLDER, "Folder Path"),
    BuilderFieldOption(SmartField.YEAR, "Release Year", isNumeric = true),
    BuilderFieldOption(SmartField.DURATION_MS, "Duration (sec)", isNumeric = true, isDurationSec = true),
    BuilderFieldOption(SmartField.PLAY_COUNT, "Play Count", isNumeric = true),
    BuilderFieldOption(SmartField.RATING, "Rating (0–5)", isNumeric = true),
    BuilderFieldOption(SmartField.IS_FAVORITE, "Favourited", isBoolean = true)
)

internal fun operatorsFor(option: BuilderFieldOption): List<Operator> = when {
    option.isBoolean -> listOf(Operator.EQUALS)
    option.isNumeric -> listOf(
        Operator.EQUALS,
        Operator.NOT_EQUALS,
        Operator.GREATER_THAN,
        Operator.LESS_THAN,
        Operator.BETWEEN
    )
    else -> listOf(
        Operator.CONTAINS,
        Operator.NOT_CONTAINS,
        Operator.EQUALS,
        Operator.NOT_EQUALS,
        Operator.STARTS_WITH,
        Operator.IS_EMPTY,
        Operator.IS_NOT_EMPTY
    )
}

internal fun operatorLabel(op: Operator): String = when (op) {
    Operator.EQUALS -> "Equals"
    Operator.NOT_EQUALS -> "Does Not Equal"
    Operator.CONTAINS -> "Contains"
    Operator.NOT_CONTAINS -> "Does Not Contain"
    Operator.STARTS_WITH -> "Starts With"
    Operator.GREATER_THAN -> "Greater Than"
    Operator.LESS_THAN -> "Less Than"
    Operator.BETWEEN -> "Between"
    Operator.IS_EMPTY -> "Is Empty"
    Operator.IS_NOT_EMPTY -> "Is Not Empty"
}

internal fun Condition.toEditableUi(): Condition {
    if (field != SmartField.DURATION_MS) return this
    val sec1 = value.toLongOrNull()?.div(1000L)?.toString() ?: value
    val sec2 = value2.toLongOrNull()?.div(1000L)?.toString() ?: value2
    return copy(value = sec1, value2 = sec2)
}

internal fun Condition.toEngineCondition(): Condition {
    if (field != SmartField.DURATION_MS) return this
    val ms1 = value.trim().toLongOrNull()?.times(1000L)?.toString() ?: ""
    val ms2 = value2.trim().toLongOrNull()?.times(1000L)?.toString() ?: ""
    return copy(value = ms1, value2 = ms2)
}

@Composable
internal fun SmartConditionCard(
    condition: Condition,
    canRemove: Boolean,
    onUpdate: (Condition) -> Unit,
    onRemove: () -> Unit
) {
    val fieldOption = builderFieldOptions.firstOrNull { it.field == condition.field } ?: builderFieldOptions.first()
    val validOps = remember(fieldOption) { operatorsFor(fieldOption) }
    var fieldMenuOpen by remember { mutableStateOf(false) }
    var opMenuOpen by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { fieldMenuOpen = true },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            fieldOption.label,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = fieldMenuOpen,
                        onDismissRequest = { fieldMenuOpen = false }
                    ) {
                        builderFieldOptions.forEach { opt ->
                            DropdownMenuItem(
                                text = { Text(opt.label) },
                                onClick = {
                                    fieldMenuOpen = false
                                    val nextOps = operatorsFor(opt)
                                    val nextOp = if (condition.op in nextOps) condition.op else nextOps.first()
                                    val nextVal = when {
                                        opt.isBoolean -> if (condition.value.equals("false", true)) "false" else "true"
                                        opt.isNumeric && condition.value.toLongOrNull() == null -> ""
                                        else -> condition.value
                                    }
                                    onUpdate(Condition(opt.field, nextOp, nextVal, ""))
                                }
                            )
                        }
                    }
                }

                Box(Modifier.weight(1f)) {
                    OutlinedButton(
                        onClick = { opMenuOpen = true },
                        contentPadding = PaddingValues(horizontal = 10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                    ) {
                        Text(
                            operatorLabel(condition.op),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Rounded.ExpandMore, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = opMenuOpen,
                        onDismissRequest = { opMenuOpen = false }
                    ) {
                        validOps.forEach { op ->
                            DropdownMenuItem(
                                text = { Text(operatorLabel(op)) },
                                onClick = {
                                    opMenuOpen = false
                                    onUpdate(condition.copy(op = op))
                                }
                            )
                        }
                    }
                }

                if (canRemove) {
                    IconButton(onClick = onRemove, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = "Remove condition",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            when {
                fieldOption.isBoolean -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = condition.value != "false",
                            onClick = { onUpdate(condition.copy(value = "true")) },
                            label = { Text("Yes (True)") }
                        )
                        FilterChip(
                            selected = condition.value == "false",
                            onClick = { onUpdate(condition.copy(value = "false")) },
                            label = { Text("No (False)") }
                        )
                    }
                }
                condition.op == Operator.IS_EMPTY || condition.op == Operator.IS_NOT_EMPTY -> Unit
                condition.op == Operator.BETWEEN -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = condition.value,
                            onValueChange = { onUpdate(condition.copy(value = it)) },
                            label = { Text("Min") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = condition.value2,
                            onValueChange = { onUpdate(condition.copy(value2 = it)) },
                            label = { Text("Max") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                else -> {
                    OutlinedTextField(
                        value = condition.value,
                        onValueChange = { onUpdate(condition.copy(value = it)) },
                        label = {
                            Text(
                                when {
                                    fieldOption.isDurationSec -> "Seconds (e.g. 240)"
                                    fieldOption.field == SmartField.RATING -> "Stars (0–5)"
                                    fieldOption.field == SmartField.YEAR -> "Year (e.g. 2020)"
                                    fieldOption.isNumeric -> "Number"
                                    else -> "Match text"
                                }
                            )
                        },
                        singleLine = true,
                        keyboardOptions = if (fieldOption.isNumeric) {
                            KeyboardOptions(keyboardType = KeyboardType.Number)
                        } else {
                            KeyboardOptions.Default
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
