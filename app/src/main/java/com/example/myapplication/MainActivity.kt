package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.myapplication.ui.GetToItApp
import com.example.myapplication.ui.MainViewModel
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity() {
    private val requestedCompletionId = MutableStateFlow<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeCompletionIntent(intent)
        setContent {
            val viewModel: MainViewModel = viewModel()
            val id by requestedCompletionId.collectAsStateWithLifecycle()
            GetToItApp(
                viewModel = viewModel,
                requestedCompletionId = id,
                onCompletionRequestConsumed = { requestedCompletionId.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeCompletionIntent(intent)
    }

    private fun consumeCompletionIntent(intent: Intent?) {
        if (intent?.action != ACTION_COMPLETE) return
        val occurrenceId = intent.getLongExtra(EXTRA_OCCURRENCE_ID, -1L)
        if (occurrenceId > 0) {
            requestedCompletionId.value = occurrenceId
        }
        intent.action = null
        intent.removeExtra(EXTRA_OCCURRENCE_ID)
    }

    companion object {
        const val ACTION_COMPLETE = "com.example.myapplication.COMPLETE_ACTION"
        const val EXTRA_OCCURRENCE_ID = "occurrence_id"
    }
}
