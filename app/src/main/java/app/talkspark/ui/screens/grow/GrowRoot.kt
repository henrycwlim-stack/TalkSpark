package app.talkspark.ui.screens.grow

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.talkspark.ui.GrowReward
import app.talkspark.ui.GrowScreen
import app.talkspark.ui.SocialViewModel

@Composable
fun GrowRoot(vm: SocialViewModel) {
    val ui by vm.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    LaunchedEffect(ui.message) {
        ui.message?.let { Toast.makeText(context, it, Toast.LENGTH_LONG).show(); vm.consumeMessage() }
    }
    if (ui.screen != GrowScreen.Home) BackHandler { vm.back() }

    Box(Modifier.fillMaxSize()) {
        when (val s = ui.screen) {
            GrowScreen.Home -> GrowHomeScreen(vm)
            GrowScreen.Goals -> GoalsScreen(vm)
            is GrowScreen.TrackList -> TrackScreen(vm, s.track)
            is GrowScreen.Story -> vm.lesson(s.lessonId)?.let { StoryPlayerScreen(vm, it) } ?: GrowHomeScreen(vm)
            GrowScreen.Scenarios -> ScenarioListScreen(vm)
            is GrowScreen.Scenario -> vm.scenario(s.id)?.let { ScenarioPlayScreen(vm, it) } ?: ScenarioListScreen(vm)
            GrowScreen.Drills -> DrillListScreen(vm)
            is GrowScreen.Drill -> app.talkspark.social.Curriculum.drill(s.id)?.let { DrillScreen(vm, it) } ?: DrillListScreen(vm)
            GrowScreen.Coach -> CoachListScreen(vm)
            is GrowScreen.CoachThread -> CoachChatScreen(vm, s.id)
            GrowScreen.Exec -> ExecHomeScreen(vm)
            GrowScreen.ExecLanguage -> ExecLanguageScreen(vm)
            GrowScreen.ExecStudio -> ScriptStudioScreen(vm)
            GrowScreen.ExecImpromptu -> ImpromptuScreen(vm)
            GrowScreen.StoryHub -> StoryHubScreen(vm)
            GrowScreen.StoryBuilder -> StoryBuilderScreen(vm)
            GrowScreen.StoryDechrono -> DechronoScreen(vm)
            GrowScreen.StoryOneSlide -> OneSlideScreen(vm)
            GrowScreen.StorySoWhat -> SoWhatScreen(vm)
            GrowScreen.StoryPacing -> PacingLabScreen(vm)
            GrowScreen.StoryRoutine -> RoutineScreen(vm)
        }
        if (ui.busy) {
            Box(
                Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
                contentAlignment = Alignment.Center
            ) {
                Card(Modifier.padding(32.dp)) {
                    Column(Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text(ui.busyText, textAlign = TextAlign.Center)
                    }
                }
            }
        }
    }
    ui.reward?.let { RewardPopup(it) { vm.dismissReward() } }
}

@Composable
private fun RewardPopup(r: GrowReward, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(r.title, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("+${r.xp} XP", fontSize = 40.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                Text(r.detail, textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Text("🔥 ${r.streak}-day streak", style = MaterialTheme.typography.titleMedium)
                if (r.streak > 0 && r.streak % 7 == 0) Text("🧊 Streak freeze unlocked!", style = MaterialTheme.typography.titleSmall)
                r.levelUp?.let { Text("⬆️ Level $it!", style = MaterialTheme.typography.titleMedium) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Continue") } }
    )
}
