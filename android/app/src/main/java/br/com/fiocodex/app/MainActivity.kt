package br.com.fiocodex.app

import br.com.fiocodex.app.alerts.ApprovalService
import android.os.Bundle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import br.com.fiocodex.app.ui.state.FioCodexViewModel

class MainActivity : FragmentActivity() {
    private val viewModel: FioCodexViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { br.com.fiocodex.app.ui.components.PersonalIcon.importLocal(applicationContext) }
        }
        enableEdgeToEdge()
        setContent {
            FioCodexApp(
                activity = this,
                viewModel = viewModel
            )
        }
    }

    override fun onStart() {
        br.com.fiocodex.app.update.AppUpdates.installGate.started()
        super.onStart()
        br.com.fiocodex.app.update.AppUpdates.schedule(applicationContext)
        ApprovalService.startIfEligible(this)
        viewModel.startRealtimeSync()
    }

    override fun onStop() {
        super.onStop()
        viewModel.stopRealtimeSync()
        br.com.fiocodex.app.update.AppUpdates.installGate.stopped()
    }
}
