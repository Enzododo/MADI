package com.noteflow.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.noteflow.app.ui.*
import com.noteflow.app.ui.theme.NoteFlowTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val settings = (application as NoteFlowApp).settingsRepository
        val initial = runBlocking { settings.darkTheme.first() }
        setContent {
            val dark by settings.darkTheme.collectAsStateWithLifecycle(initial)
            val scope = rememberCoroutineScope()
            NoteFlowTheme(dark) { NoteFlowNav(dark) { scope.launch { settings.setDarkTheme(it) } } }
        }
    }
}

@Composable
fun NoteFlowNav(dark: Boolean, onSetDark: (Boolean) -> Unit) {
    val nav = rememberNavController()
    val repo = (LocalContext.current.applicationContext as NoteFlowApp).repository
    val homeVm: HomeViewModel = viewModel(factory = viewModelFactory { initializer { HomeViewModel(repo) } })

    NavHost(nav, startDestination = "home") {
        composable("home") {
            HomeScreen(
                vm = homeVm,
                onOpenNote = { noteId, folderId -> nav.navigate("editor/$noteId/$folderId") },
                onManageFolders = { nav.navigate("folders") },
                onOpenTrash = { nav.navigate("trash") },
                onOpenSettings = { nav.navigate("settings") }
            )
        }
        composable(
            "editor/{noteId}/{folderId}",
            arguments = listOf(navArgument("noteId") { type = NavType.LongType }, navArgument("folderId") { type = NavType.LongType })
        ) { entry ->
            val noteId = entry.arguments!!.getLong("noteId")
            val folderId = entry.arguments!!.getLong("folderId").takeIf { it > 0 }
            val vm: EditorViewModel = viewModel(factory = viewModelFactory { initializer { EditorViewModel(repo, noteId, folderId) } })
            EditorScreen(vm, onBack = { nav.popBackStack() })
        }
        composable("folders") {
            val vm: FoldersViewModel = viewModel(factory = viewModelFactory { initializer { FoldersViewModel(repo) } })
            FoldersScreen(vm, onBack = { nav.popBackStack() }, onOpenFolder = { id ->
                homeVm.setFilter(NoteFilter.InFolder(id))
                nav.popBackStack()
            })
        }
        composable("trash") {
            val vm: TrashViewModel = viewModel(factory = viewModelFactory { initializer { TrashViewModel(repo) } })
            TrashScreen(vm, onBack = { nav.popBackStack() })
        }
        composable("settings") { SettingsScreen(dark, onSetDark, onBack = { nav.popBackStack() }) }
    }
}
