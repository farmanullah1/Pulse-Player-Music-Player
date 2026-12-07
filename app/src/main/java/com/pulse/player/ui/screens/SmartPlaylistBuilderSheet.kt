package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.pulse.player.library.SmartPlaylistEngine
import com.pulse.player.library.SmartPlaylistEngine.Condition
import com.pulse.player.library.SmartPlaylistEngine.Match
import com.pulse.player.library.SmartPlaylistEngine.Operator
import com.pulse.player.library.SmartPlaylistEngine.SmartField
import com.pulse.player.library.SmartPlaylistEngine.SmartRules
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.viewmodel.MainViewModel
import com.pulse.player.ui.viewmodel.SmartPlaylistBuilderTarget

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SmartPlaylistBuilderSheet(
    vm: MainViewModel,
    target: SmartPlaylistBuilderTarget
) {
    BackHandler { vm.closeSmartPlaylistBuilder() }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val existing = target.existing
    val engine = remember(vm.db) { SmartPlaylistEngine(vm.db) }
    val parsedExisting = remember(existing) {
        existing?.let { engine.rulesFromJson(it.rulesJson) }
    }

    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var matchMode by remember(existing) { mutableStateOf(parsedExisting?.match ?: Match.ALL) }
    var conditions by remember(existing) {
        mutableStateOf(
            parsedExisting?.conditions?.map { it.toEditableUi() }?.ifEmpty { null }
                ?: listOf(Condition(SmartField.GENRE, Operator.CONTAINS, ""))
        )
    }
    var sortKey by remember(existing) { mutableStateOf(existing?.sortKey ?: "dateAdded") }
    var sortDesc by remember(existing) { mutableStateOf((existing?.sortOrder ?: -1) <= 0) }
    var limitText by remember(existing) { mutableStateOf(existing?.limitCount?.toString().orEmpty()) }
    var previewCount by remember { mutableIntStateOf(0) }

    val engineRules = remember(matchMode, conditions) {
        SmartRules(
            match = matchMode,
            conditions = conditions.map { it.toEngineCondition() }
        )
    }
    val parsedLimit = limitText.trim().toIntOrNull()?.takeIf { it > 0 }

    LaunchedEffect(engineRules, parsedLimit) {
        previewCount = runCatching {
            vm.previewSmartRuleMatchCount(engineRules, parsedLimit)
        }.getOrDefault(0)
    }

    val canSave = name.isNotBlank() && conditions.isNotEmpty()

    ModalBottomSheet(
        onDismissRequest = { vm.closeSmartPlaylistBuilder() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (existing == null) "New Smart Playlist" else "Edit Smart Playlist",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "$previewCount matches",
                        style = MaterialTheme.typography.labelMedium.merge(TabularMono),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                            .testTag("smart_playlist_match_badge")
                    )
                }
            }

            // Name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Playlist Name") },
                placeholder = { Text("e.g. Late Night Lossless") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("smart_playlist_name_input")
            )

            // Match Mode
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Match:",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                FilterChip(
                    selected = matchMode == Match.ALL,
                    onClick = { matchMode = Match.ALL },
                    label = { Text("ALL rules (AND)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
                FilterChip(
                    selected = matchMode == Match.ANY,
                    onClick = { matchMode = Match.ANY },
                    label = { Text("ANY rule (OR)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }

            // Rule Rows
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                conditions.forEachIndexed { index, condition ->
                    SmartConditionCard(
                        condition = condition,
                        canRemove = conditions.size > 1,
                        onUpdate = { updated ->
                            conditions = conditions.toMutableList().apply { set(index, updated) }
                        },
                        onRemove = {
                            if (conditions.size > 1) {
                                conditions = conditions.toMutableList().apply { removeAt(index) }
                            }
                        }
                    )
                }

                OutlinedButton(
                    onClick = {
                        conditions = conditions + Condition(SmartField.ARTIST, Operator.CONTAINS, "")
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("smart_playlist_add_rule_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Condition Rule", fontWeight = FontWeight.SemiBold)
                }
            }

            // Sort & Limit
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Sort & Limit",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "dateAdded" to "Date Added",
                        "title" to "Title",
                        "artist" to "Artist",
                        "playCount" to "Plays",
                        "duration" to "Duration",
                        "year" to "Year"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = sortKey == key,
                            onClick = { sortKey = key },
                            label = { Text(label) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = sortDesc,
                        onClick = { sortDesc = !sortDesc },
                        label = { Text(if (sortDesc) "Descending" else "Ascending") }
                    )
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { raw ->
                            limitText = raw.filter { it.isDigit() }.take(4)
                        },
                        label = { Text("Max tracks (optional)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Footer Buttons
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (existing != null) {
                    TextButton(
                        onClick = {
                            vm.deleteSmartPlaylist(existing.id)
                            vm.closeSmartPlaylistBuilder()
                        },
                        modifier = Modifier.heightIn(min = 48.dp),
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete")
                    }
                }
                TextButton(
                    onClick = { vm.closeSmartPlaylistBuilder() },
                    modifier = Modifier.heightIn(min = 48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        vm.saveSmartPlaylist(
                            id = existing?.id,
                            name = name,
                            rules = engineRules,
                            sortKey = sortKey,
                            sortOrder = if (sortDesc) -1 else 1,
                            limitCount = parsedLimit
                        ) {
                            vm.closeSmartPlaylistBuilder()
                        }
                    },
                    enabled = canSave,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("smart_playlist_save_button")
                ) {
                    Text(
                        "Save Smart Playlist",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
