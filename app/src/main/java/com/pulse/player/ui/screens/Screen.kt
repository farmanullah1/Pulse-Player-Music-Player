package com.pulse.player.ui.screens

sealed interface Screen {
    data object Home : Screen
    data object Settings : Screen
    data object Equalizer : Screen
    data object Recap : Screen
    data object SkinTheme : Screen
    data object PlayerTheme : Screen
    data object Backup : Screen
    data object Search : Screen
    data object Duplicates : Screen
    data object Transcribe : Screen
    data object GenerateMusic : Screen
    data object Customize : Screen
    data object PersonalizationHub : Screen
    data object ExcludedFolders : Screen
    data object RecycleBin : Screen
    data object ErrorLog : Screen
    data object ListeningHistory : Screen
    data object GenresAndMetadata : Screen
    data class Detail(val kind: String, val key: String) : Screen // album / artist / folder / playlist / system
}
