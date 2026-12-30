package com.pulse.player.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.pulse.player.ui.components.AudioControlsSheet
import com.pulse.player.ui.components.BatchTagEditorSheet
import com.pulse.player.ui.components.DiagnosticsDialog
import com.pulse.player.ui.components.OutputRouteSheet
import com.pulse.player.ui.components.PlayerLayoutBottomSheet
import com.pulse.player.ui.components.SimilarTracksDialog
import com.pulse.player.ui.components.SortFilterBottomSheet
import com.pulse.player.ui.components.TagEditorSheet
import com.pulse.player.ui.components.TrackNoteDialog
import com.pulse.player.ui.components.WhyThisTrackDialog
import com.pulse.player.ui.viewmodel.MainViewModel

/**
 * Isolated host for all modal sheets and dialogs so sheet visibility changes
 * do not trigger recomposition of the primary navigation shell or list content.
 */
@Composable
internal fun AppShellOverlays(vm: MainViewModel) {
    val clipboard = LocalClipboardManager.current
    val queueOpen by vm.queueOpen.collectAsStateWithLifecycle()
    val sleepOpen by vm.sleepOpen.collectAsStateWithLifecycle()
    val audioControlsOpen by vm.audioControlsOpen.collectAsStateWithLifecycle()
    val sortFilterSheetOpen by vm.sortFilterSheetOpen.collectAsStateWithLifecycle()
    val addToPlaylistTrack by vm.addToPlaylistOpen.collectAsStateWithLifecycle()
    val batchAddToPlaylistIds by vm.batchAddToPlaylistOpen.collectAsStateWithLifecycle()
    val trackMenuTrack by vm.trackMenuTrack.collectAsStateWithLifecycle()
    val createPlaylistOpen by vm.createPlaylistOpen.collectAsStateWithLifecycle()
    val importPreview by vm.importPreview.collectAsStateWithLifecycle()
    val songDetailsTrack by vm.songDetailsTrack.collectAsStateWithLifecycle()
    val trackNoteDialogTrack by vm.trackNoteDialogTrack.collectAsStateWithLifecycle()
    val trackNotes by vm.trackNotes.collectAsStateWithLifecycle()
    val tagEditorTrack by vm.tagEditorTrack.collectAsStateWithLifecycle()
    val batchTagTracks by vm.batchTagTracksOpen.collectAsStateWithLifecycle()
    val playerLayoutPickerOpen by vm.playerLayoutPickerOpen.collectAsStateWithLifecycle()
    val smartPlaylistBuilderTarget by vm.smartPlaylistBuilderTarget.collectAsStateWithLifecycle()
    val outputRouteSheetOpen by vm.outputRouteSheetOpen.collectAsStateWithLifecycle()
    val diagnosticsOpen by vm.diagnosticsOpen.collectAsStateWithLifecycle()
    val onboardingCompleted by vm.onboardingCompleted.collectAsStateWithLifecycle()
    val pendingRecoveryCrash by vm.pendingRecoveryCrash.collectAsStateWithLifecycle()
    val explainedRecommendation by vm.explainedRecommendation.collectAsStateWithLifecycle()
    val similarTracksSheet by vm.similarTracksSheet.collectAsStateWithLifecycle()
    val ambientMixerOpen by vm.ambientMixerOpen.collectAsStateWithLifecycle()
    val quickThemeSheetOpen by vm.quickThemeSheetOpen.collectAsStateWithLifecycle()
    val mixSharePayload by vm.mixSharePayload.collectAsStateWithLifecycle()
    val focusTimerOpen by vm.focusTimerOpen.collectAsStateWithLifecycle()
    val commandPaletteOpen by vm.commandPaletteOpen.collectAsStateWithLifecycle()
    val clipMakerTrack by vm.clipMakerTrack.collectAsStateWithLifecycle()
    val journalOpen by vm.journalOpen.collectAsStateWithLifecycle()
    val commuteMixOpen by vm.commuteMixOpen.collectAsStateWithLifecycle()
    val routinesOpen by vm.routinesOpen.collectAsStateWithLifecycle()

    if (queueOpen) {
        QueueSheet(vm)
    }
    if (sleepOpen) {
        SleepSheet(vm)
    }
    if (audioControlsOpen) {
        AudioControlsSheet(vm)
    }
    if (sortFilterSheetOpen) {
        SortFilterBottomSheet(vm)
    }
    addToPlaylistTrack?.let { track ->
        AddToPlaylistSheet(vm, track)
    }
    batchAddToPlaylistIds?.let { ids ->
        BatchAddToPlaylistSheet(vm, ids)
    }
    trackMenuTrack?.let { track ->
        TrackMenuSheet(vm, track)
    }
    if (createPlaylistOpen) {
        CreatePlaylistDialog(vm)
    }
    importPreview?.let { preview ->
        ImportPreviewDialog(vm, preview)
    }
    songDetailsTrack?.let { track ->
        TrackInsightsSheet(
            track = track,
            vm = vm,
            onDismiss = { vm.songDetailsTrack.value = null }
        )
    }
    trackNoteDialogTrack?.let { track ->
        TrackNoteDialog(
            trackTitle = track.title,
            initialNote = trackNotes[track.id].orEmpty(),
            onSave = { note -> vm.setTrackNote(track.id, note) },
            onDismiss = { vm.trackNoteDialogTrack.value = null }
        )
    }
    tagEditorTrack?.let { track ->
        TagEditorSheet(
            track = track,
            vm = vm,
            onDismiss = vm::closeTagEditor
        )
    }
    batchTagTracks?.let { targets ->
        BatchTagEditorSheet(
            tracks = targets,
            vm = vm,
            onDismiss = vm::closeBatchTagEditor
        )
    }
    if (playerLayoutPickerOpen) {
        PlayerLayoutBottomSheet(vm)
    }
    smartPlaylistBuilderTarget?.let { target ->
        SmartPlaylistBuilderSheet(vm = vm, target = target)
    }
    if (outputRouteSheetOpen) {
        OutputRouteSheet(vm)
    }
    if (diagnosticsOpen) {
        DiagnosticsDialog(vm = vm, onDismiss = vm::closeDiagnostics)
    }
    if (onboardingCompleted == true) {
        pendingRecoveryCrash?.let { crash ->
            CrashRecoveryAlertDialog(
                crash = crash,
                onOpenCrashLogs = vm::openCrashLogs,
                onCopyReport = {
                    clipboard.setText(AnnotatedString(vm.formatCrashReport(crash)))
                    vm.snackbarMessage.value = "Crash report copied"
                    vm.dismissCrashRecovery()
                },
                onDismiss = vm::dismissCrashRecovery
            )
        }
    }
    if (onboardingCompleted == false) {
        OnboardingOverlay(vm)
    }
    explainedRecommendation?.let { item ->
        WhyThisTrackDialog(
            item = item,
            onPlay = {
                vm.playRecommendationQueue(listOf(item), 0, item.category.label)
                vm.dismissRecommendationExplanation()
            },
            onSimilar = {
                vm.dismissRecommendationExplanation()
                vm.inspectSimilarTracks(item.track)
            },
            onDismiss = vm::dismissRecommendationExplanation
        )
    }
    similarTracksSheet?.let { (seed, similarList) ->
        SimilarTracksDialog(
            seed = seed,
            items = similarList,
            onPlayAll = {
                vm.playRecommendationQueue(similarList, 0, "Similar to ${seed.title}")
                vm.dismissSimilarTracksSheet()
            },
            onPlayItem = { idx ->
                vm.playRecommendationQueue(similarList, idx, "Similar to ${seed.title}")
                vm.dismissSimilarTracksSheet()
            },
            onExplain = { rec -> vm.explainRecommendation(rec) },
            onDismiss = vm::dismissSimilarTracksSheet
        )
    }
    if (ambientMixerOpen) {
        AmbientMixerSheet(vm)
    }
    if (quickThemeSheetOpen) {
        QuickThemeSheet(vm)
    }
    mixSharePayload?.let { payload ->
        MixShareCardSheet(
            payload = payload,
            vm = vm,
            onDismiss = vm::closeMixShareCard
        )
    }
    if (focusTimerOpen) {
        FocusTimerSheet(vm)
    }
    if (commandPaletteOpen) {
        QuickCommandPaletteSheet(vm)
    }
    clipMakerTrack?.let { track ->
        ClipMakerSheet(
            track = track,
            vm = vm,
            onDismiss = vm::closeClipMaker
        )
    }
    if (journalOpen) {
        SongMomentsJournalSheet(vm = vm, onDismiss = vm::closeJournal)
    }
    if (commuteMixOpen) {
        CommuteMixSheet(vm = vm, onDismiss = vm::closeCommuteMix)
    }
    if (routinesOpen) {
        RoutineBuilderSheet(vm = vm, onDismiss = vm::closeRoutines)
    }
}
