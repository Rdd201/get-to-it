package com.example.myapplication.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.myapplication.ui.theme.MyApplicationTheme

private enum class AppRoute {
    HOME,
    HISTORY,
    SETTINGS,
    REPEATING,
}

@Composable
fun GetToItApp(
    viewModel: MainViewModel,
    requestedCompletionId: Long?,
    onCompletionRequestConsumed: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val queue by viewModel.queue.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val repeatingRules by viewModel.repeatingRules.collectAsStateWithLifecycle()
    val completionTarget by viewModel.completionTarget.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    var routeName by rememberSaveable { mutableStateOf(AppRoute.HOME.name) }
    var notificationsGranted by remember { mutableStateOf(hasNotificationPermission(context)) }
    val snackbarHostState = remember { SnackbarHostState() }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        notificationsGranted = hasNotificationPermission(context)
        viewModel.reconcileSchedule()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                notificationsGranted = hasNotificationPermission(context)
                viewModel.reconcileSchedule()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(requestedCompletionId) {
        val id = requestedCompletionId ?: return@LaunchedEffect
        routeName = AppRoute.HOME.name
        viewModel.openCompletion(id)
        onCompletionRequestConsumed()
    }

    LaunchedEffect(message) {
        val text = message ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(text)
        viewModel.clearMessage()
    }

    MyApplicationTheme {
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(Modifier.fillMaxSize()) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.safeDrawing),
                ) {
                    when {
                        settings == null -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        !settings!!.onboardingComplete -> {
                            OnboardingScreen(onFinish = viewModel::finishOnboarding)
                        }
                        else -> {
                            val route = AppRoute.valueOf(routeName)
                            val requestPermission = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    openNotificationSettings(context)
                                }
                            }
                            BackHandler(enabled = route != AppRoute.HOME) {
                                routeName = AppRoute.HOME.name
                            }
                            when (route) {
                                AppRoute.HOME -> MainScreen(
                                    settings = settings!!,
                                    queue = queue,
                                    stats = stats,
                                    notificationsGranted = notificationsGranted,
                                    onOpenHistory = { routeName = AppRoute.HISTORY.name },
                                    onOpenSettings = { routeName = AppRoute.SETTINGS.name },
                                    onOpenNotificationSettings = {
                                        if (!notificationsGranted) openNotificationSettings(context)
                                    },
                                    viewModel = viewModel,
                                )
                                AppRoute.HISTORY -> HistoryScreen(
                                    history = history,
                                    onBack = { routeName = AppRoute.HOME.name },
                                    viewModel = viewModel,
                                )
                                AppRoute.SETTINGS -> SettingsScreen(
                                    settings = settings!!,
                                    notificationsGranted = notificationsGranted,
                                    onBack = { routeName = AppRoute.HOME.name },
                                    onRequestPermission = requestPermission,
                                    onOpenRepeating = { routeName = AppRoute.REPEATING.name },
                                    viewModel = viewModel,
                                )
                                AppRoute.REPEATING -> RepeatingScreen(
                                    rules = repeatingRules,
                                    onBack = { routeName = AppRoute.SETTINGS.name },
                                    viewModel = viewModel,
                                )
                            }
                        }
                    }
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(18.dp),
                )

                completionTarget?.let { target ->
                    ReviewDialog(
                        actionTitle = target.title,
                        onDismiss = viewModel::dismissCompletion,
                        onComplete = viewModel::complete,
                    )
                }
            }
        }
    }
}
