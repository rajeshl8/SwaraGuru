package com.swaraguru.ui
import android.Manifest
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.google.accompanist.permissions.*
import com.swaraguru.audio.AudioEngine
import com.swaraguru.audio.PitchAnalyzer
import com.swaraguru.logic.*
import kotlinx.coroutines.launch
@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun AppRoot() {
    val nav = rememberNavController()
    val micPerm = rememberPermissionState(Manifest.permission.RECORD_AUDIO)
    LaunchedEffect(Unit) { if (!micPerm.status.isGranted) micPerm.launchPermissionRequest() }
    MaterialTheme {
        Surface {
            NavHost(navController = nav, startDestination = "home") {
                composable("home") { HomeScreen(onCalibrate = { nav.navigate("calibrate") }, onPractice = { nav.navigate("practice") }) }
                composable("calibrate") { CalibrateScreen(onBack = { nav.popBackStack() }) }
                composable("practice") { PracticeScreen(onBack = { nav.popBackStack() }) }
            }
        }
    }
}
@Composable
fun HomeScreen(onCalibrate: () -> Unit, onPractice: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("SwaraGuru", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(16.dp))
        Text("Your kid-friendly Indian classical practice companion.")
        Spacer(Modifier.height(32.dp))
        Button(onClick = onCalibrate, modifier = Modifier.fillMaxWidth()) { Text("1) Calibrate Sa") }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onPractice, modifier = Modifier.fillMaxWidth()) { Text("2) Practice Phrase 1 (Mohanam)") }
    }
}
@Composable
fun CalibrateScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val engine = remember { AudioEngine(sampleRate = 16000) }
    val analyzer = remember { PitchAnalyzer(16000) }
    var running by remember { mutableStateOf(false) }
    var saHz by remember { mutableStateOf(0.0) }
    var status by remember { mutableStateOf("Tap Start and hum Sa–Pa–Sa for ~10s") }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Calibrate Shruti (Sa)", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(12.dp))
        Text("Sa (Hz): " + if (saHz > 0) String.format("%.1f", saHz) else "--")
        Spacer(Modifier.height(12.dp))
        Row {
            Button(onClick = {
                if (!running) {
                    running = true; status = "Listening..."
                    scope.launch {
                        analyzer.resetCalibration()
                        engine.start { frame -> analyzer.feedCalibration(frame) }
                    }
                }
            }, enabled = !running) { Text("Start") }
            Spacer(Modifier.width(12.dp))
            Button(onClick = {
                if (running) {
                    engine.stop(); running = false
                    saHz = analyzer.finishCalibration()
                    GlobalState.saHz = saHz
                    status = if (saHz > 0) "Saved Sa = %.1f Hz".format(saHz) else "Could not detect stable Sa. Try again."
                }
            }) { Text("Stop & Save") }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
        Spacer(Modifier.height(12.dp))
        Text(status)
    }
}
@Composable
fun PracticeScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    val engine = remember { AudioEngine(sampleRate = 16000) }
    val analyzer = remember { PitchAnalyzer(16000) }
    val moh = RagaConfigs.MOHANAM
    val phrase = LessonData.mohanamPhrase1
    var running by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Tap Record and sing the phrase: ${phrase.swaras.joinToString(" ")}") }
    var result by remember { mutableStateOf<PracticeResult?>(null) }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("Practice Phrase 1 (Mohanam)", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text("Target: " + phrase.swaras.joinToString(" "))
        Spacer(Modifier.height(12.dp))
        Row {
            Button(onClick = {
                if (!running) {
                    result = null; status = "Recording... Sing now."; running = true
                    analyzer.beginPractice()
                    scope.launch { engine.start { frame -> analyzer.feedPractice(frame, GlobalState.saHz, moh) } }
                }
            }, enabled = !running) { Text("Record") }
            Spacer(Modifier.width(12.dp))
            Button(onClick = {
                if (running) {
                    engine.stop(); running = false
                    val res = analyzer.finishPractice(phrase); result = res
                    status = "Done. See results below."
                }
            }) { Text("Stop") }
            Spacer(Modifier.width(12.dp))
            OutlinedButton(onClick = onBack) { Text("Back") }
        }
        Spacer(Modifier.height(12.dp))
        Text(status)
        Spacer(Modifier.height(16.dp))
        result?.let { r ->
            Text("Score: ${String.format("%.0f", r.score * 100)} %")
            Spacer(Modifier.height(8.dp))
            Text("Detected Swaras: " + r.detected.joinToString(" "))
            Spacer(Modifier.height(8.dp))
            Text("Hints: " + if (r.hint.isNotEmpty()) r.hint else "Great job!")
        }
    }
}
