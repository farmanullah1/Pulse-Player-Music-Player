package com.pulse.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.playback.QuizAnswerState
import com.pulse.player.playback.QuizGenerator
import com.pulse.player.playback.QuizMode
import com.pulse.player.playback.QuizPlaybackRestorePoint
import com.pulse.player.playback.QuizSessionController
import com.pulse.player.playback.SpectrumBus
import com.pulse.player.ui.components.Artwork
import com.pulse.player.ui.theme.LocalReducedMotion
import com.pulse.player.ui.theme.TabularMono
import com.pulse.player.ui.util.rememberPulseHaptics
import com.pulse.player.ui.viewmodel.MainViewModel
import kotlinx.coroutines.delay

@Composable
fun GuessTheSongOverlay(
    vm: MainViewModel,
    onDismiss: () -> Unit
) {
    val tracks by vm.tracks.collectAsStateWithLifecycle()
    val quiz by QuizSessionController.state.collectAsStateWithLifecycle()
    val haptics = rememberPulseHaptics()
    val reducedMotion = LocalReducedMotion.current

    var clipPlaying by remember { mutableStateOf(false) }
    var clipReplayToken by remember { mutableStateOf(0) }
    var orbEnergy by remember { mutableFloatStateOf(0.25f) }

    val closeAndRestore = {
        val restore = QuizSessionController.clearSession()
        if (restore != null && restore.queue.isNotEmpty()) {
            val safeIdx = restore.index.coerceIn(0, restore.queue.lastIndex)
            vm.player.playQueue(restore.queue, safeIdx, shuffle = false)
            vm.player.seekTo(restore.positionMs)
            if (!restore.wasPlaying && vm.player.state.value.isPlaying) vm.player.togglePlay()
        } else {
            if (vm.player.state.value.isPlaying) vm.player.togglePlay()
        }
        onDismiss()
    }

    BackHandler(onBack = closeAndRestore)

    // Snapshot user's current playback once and start first round automatically
    LaunchedEffect(Unit) {
        if (quiz.currentRound == null && !quiz.isFinished) {
            val ps = vm.player.state.value
            val q = vm.player.queue.value
            val snapshot = if (q.isNotEmpty()) {
                QuizPlaybackRestorePoint(
                    queue = q,
                    index = ps.index,
                    positionMs = vm.player.position.value,
                    wasPlaying = ps.isPlaying
                )
            } else null
            QuizSessionController.startSession(tracks, QuizMode.TITLE, restorePoint = snapshot)
        }
    }

    // Play 7-second audio snippet whenever round or replay token changes
    val round = quiz.currentRound
    LaunchedEffect(round?.roundNumber, round?.target?.id, clipReplayToken, quiz.isFinished) {
        if (round == null || quiz.isFinished || quiz.answerState != QuizAnswerState.WAITING) return@LaunchedEffect
        clipPlaying = true
        vm.player.playQueue(listOf(round.target), 0, shuffle = false)
        delay(180L)
        vm.player.seekTo(round.snippetStartMs)
        delay(QuizGenerator.SNIPPET_DURATION_MS)
        if (QuizSessionController.state.value.answerState == QuizAnswerState.WAITING && vm.player.state.value.isPlaying) {
            vm.player.togglePlay()
        }
        clipPlaying = false
    }

    LaunchedEffect(clipPlaying) {
        while (clipPlaying) {
            val bands = SpectrumBus.bands.value
            val avg = if (bands.isNotEmpty()) bands.average().toFloat() else 0.35f
            orbEnergy = avg.coerceIn(0.18f, 1f)
            delay(80L)
        }
        orbEnergy = 0.2f
    }

    DisposableEffect(Unit) {
        SpectrumBus.registerObserver()
        onDispose {
            SpectrumBus.unregisterObserver()
            clipPlaying = false
        }
    }

    val orbScale by animateFloatAsState(
        targetValue = if (reducedMotion || !clipPlaying) 1f else 0.94f + orbEnergy * 0.16f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "quiz_orb_scale"
    )

    val primary = MaterialTheme.colorScheme.primary
    val bg = Brush.verticalGradient(
        listOf(
            MaterialTheme.colorScheme.surfaceContainerLowest,
            primary.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.surfaceContainerLowest
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .statusBarsPadding()
            .navigationBarsPadding()
            .testTag("guess_song_overlay")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = primary)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "Guess the Song",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (round != null) "Round ${quiz.roundIndex} of ${quiz.totalRounds} · Score ${quiz.score}" else "Offline library quiz",
                        style = MaterialTheme.typography.bodySmall.merge(TabularMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(
                    onClick = closeAndRestore,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("guess_song_close_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Exit quiz and restore playback")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                QuizMode.entries.forEach { mode ->
                    FilterChip(
                        selected = quiz.mode == mode,
                        onClick = {
                            haptics.tick()
                            val keepRestore = quiz.restorePoint
                            QuizSessionController.startSession(tracks, mode, restorePoint = keepRestore)
                            clipReplayToken++
                        },
                        label = { Text(mode.label, fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("quiz_mode_${mode.name.lowercase()}")
                    )
                }
            }

            when {
                round == null && !quiz.isFinished -> {
                    Spacer(Modifier.height(48.dp))
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(64.dp)
                    )
                    Text(
                        text = "Need at least 4 songs",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Add audio tracks or seed Pulse's sample songs to play offline.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = closeAndRestore,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) { Text("Back to Library") }
                }

                quiz.isFinished -> {
                    Spacer(Modifier.height(24.dp))
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, primary.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = primary,
                                modifier = Modifier.size(56.dp)
                            )
                            Text(
                                text = "${quiz.score} pts",
                                style = MaterialTheme.typography.displayMedium.merge(TabularMono),
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "${quiz.correctCount} / ${quiz.totalRounds} right · Best streak ${quiz.bestStreak}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        haptics.confirm()
                                        val keepRestore = quiz.restorePoint
                                        QuizSessionController.startSession(tracks, quiz.mode, restorePoint = keepRestore)
                                        clipReplayToken++
                                    },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("quiz_play_again_button")
                                ) {
                                    Text("Play Again")
                                }
                                Surface(
                                    onClick = closeAndRestore,
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    modifier = Modifier.heightIn(min = 48.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(horizontal = 20.dp)
                                    ) {
                                        Text("Done", fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                round != null -> {
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .scale(orbScale),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                brush = Brush.radialGradient(
                                    listOf(
                                        primary.copy(alpha = 0.55f),
                                        primary.copy(alpha = 0.16f),
                                        Color.Transparent
                                    )
                                )
                            )
                        }
                        if (quiz.answerState != QuizAnswerState.WAITING) {
                            Artwork(
                                uri = round.target.uri,
                                size = 126.dp,
                                radius = 24.dp,
                                px = 384
                            )
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = primary.copy(alpha = 0.22f),
                                border = BorderStroke(1.5.dp, primary.copy(alpha = 0.55f)),
                                modifier = Modifier.size(116.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Listening clip playing",
                                        tint = primary,
                                        modifier = Modifier.size(48.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Text(
                                text = "Streak ${quiz.streak}x",
                                style = MaterialTheme.typography.labelLarge.merge(TabularMono),
                                fontWeight = FontWeight.Bold,
                                color = primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                        Surface(
                            onClick = {
                                haptics.tick()
                                clipReplayToken++
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("quiz_replay_clip_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Replay,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (clipPlaying) "Playing clip…" else "Replay 7s clip",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        round.options.forEachIndexed { idx, option ->
                            val isSelected = quiz.selectedOptionId == option.id
                            val isCorrect = option.id == round.correctOptionId
                            val revealed = quiz.answerState != QuizAnswerState.WAITING
                            val targetColor = when {
                                revealed && isCorrect -> Color(0xFF1F6F4A)
                                revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                                else -> MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                            val cardColor by animateColorAsState(
                                targetValue = targetColor,
                                animationSpec = tween(200),
                                label = "quiz_option_color_$idx"
                            )
                            val fgColor = when {
                                revealed && isCorrect -> Color.White
                                revealed && isSelected && !isCorrect -> MaterialTheme.colorScheme.onErrorContainer
                                else -> MaterialTheme.colorScheme.onSurface
                            }

                            Surface(
                                onClick = {
                                    if (!revealed) {
                                        val res = QuizSessionController.submitAnswer(option.id)
                                        if (res == QuizAnswerState.CORRECT) haptics.confirm() else haptics.tick()
                                    }
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = cardColor,
                                border = BorderStroke(
                                    1.dp,
                                    if (revealed && isCorrect) Color(0xFF4CD995)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 60.dp)
                                    .testTag("quiz_option_$idx")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = option.primaryText,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = fgColor,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = option.secondaryText,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = fgColor.copy(alpha = 0.78f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (revealed && isCorrect) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Correct answer", tint = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    if (quiz.answerState != QuizAnswerState.WAITING) {
                        Button(
                            onClick = {
                                haptics.confirm()
                                val hasMore = QuizSessionController.advanceRound(tracks)
                                if (hasMore) clipReplayToken++
                            },
                            shape = CircleShape,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .testTag("quiz_next_round_button")
                        ) {
                            Text(
                                text = if (quiz.roundIndex >= quiz.totalRounds) "See Final Score" else "Next Song",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
