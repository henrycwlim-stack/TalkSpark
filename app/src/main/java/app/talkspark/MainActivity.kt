package app.talkspark

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import app.talkspark.learn.LearnRepository
import app.talkspark.ui.AppRoot
import app.talkspark.widget.StreakWidget
import app.talkspark.ui.LearnViewModel
import app.talkspark.ui.MainViewModel
import app.talkspark.ui.SocialViewModel
import app.talkspark.ui.theme.TalkSparkTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Keep the home-screen streak widget in sync whenever XP / streak / challenges change.
        LearnRepository.onStateChanged = { ctx -> StreakWidget.updateAll(ctx) }
        setContent {
            TalkSparkTheme {
                val vm: MainViewModel = viewModel()
                val learnVm: LearnViewModel = viewModel()
                val socialVm: SocialViewModel = viewModel()
                AppRoot(vm, learnVm, socialVm)
            }
        }
    }
}
