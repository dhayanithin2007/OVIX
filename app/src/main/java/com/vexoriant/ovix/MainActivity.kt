package com.vexoriant.ovix

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.RecognitionListener
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Night = Color(0xFF07111F)
private val Panel = Color(0xFF0D2032)
private val Cyan = Color(0xFF39D9F2)
private val Muted = Color(0xFF91A9B9)

data class ChatLine(val fromUser: Boolean, val text: String)

class MainActivity : ComponentActivity(), TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = null
    private var speechRecognizer: SpeechRecognizer? = null
    private var torchEnabled = false

    private fun setFlashlight(enabled: Boolean): String {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.CAMERA), 4102)
            return "Camera permission is required. Grant it, then ask me to turn the flashlight on or off again."
        }
        return try {
            val cameraManager = getSystemService(android.hardware.camera2.CameraManager::class.java)
            val cameraId = cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(android.hardware.camera2.CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            } ?: return "This device does not expose a flashlight."
            cameraManager.setTorchMode(cameraId, enabled)
            torchEnabled = enabled
            if (enabled) "Flashlight turned on." else "Flashlight turned off."
        } catch (e: Exception) {
            "I couldn't control the flashlight: ${e.message ?: "device error"}"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this, this)
        val settings = OvixSettings(this)
        val db = OvixDatabase.get(this)
        val gateway = AiGateway(settings)
        setContent {
            OvixScreen(
                onSpeak = { speak(it) },
                onListen = { callback -> startListening(callback) },
                command = { handleCommand(it) },
                askAi = { gateway.ask(it) },
                saveMemory = { role, text ->
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        db.memoryDao().add(MemoryEntry(role = role, content = text))
                    }
                },
                settings = settings
            )
        }
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) tts?.language = Locale.getDefault()
    }

    private fun speak(message: String) {
        tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "ovix-${System.currentTimeMillis()}")
    }

    private fun startListening(callback: (String) -> Unit) {
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            callback("Speech recognition is not available on this device.")
            return
        }
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            callback("Microphone permission is required. Please grant it in Android settings.")
            return
        }
        speechRecognizer?.destroy()
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(this).also { recognizer ->
            recognizer.setRecognitionListener(object : RecognitionListener {
                override fun onResults(results: Bundle?) {
                    val text = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    callback(text ?: "I couldn't understand that.")
                }
                override fun onError(error: Int) { callback("I couldn't hear that clearly. Please try again.") }
                override fun onReadyForSpeech(params: Bundle?) {}
                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onPartialResults(partialResults: Bundle?) {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Talk to OVIX")
            }
            recognizer.startListening(intent)
        }
    }

    private fun scheduleReminder(text: String, minutes: Int) {
        val intent = Intent(this, ReminderReceiver::class.java).putExtra("text", text)
        val pending = android.app.PendingIntent.getBroadcast(this, text.hashCode(), intent,
            android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE)
        val alarm = getSystemService(ALARM_SERVICE) as android.app.AlarmManager
        val at = System.currentTimeMillis() + minutes.coerceAtLeast(1) * 60_000L
        if (android.os.Build.VERSION.SDK_INT >= 31 && !alarm.canScheduleExactAlarms()) {
            alarm.set(android.app.AlarmManager.RTC_WAKEUP, at, pending)
        } else alarm.setExact(android.app.AlarmManager.RTC_WAKEUP, at, pending)
    }

    private fun handleCommand(input: String): String {
        val q = input.lowercase(Locale.getDefault()).trim()
        val reminder = Regex("remind me in (\\d+) (minute|minutes|hour|hours) to (.+)").find(q)
        if (reminder != null) {
            val amount = reminder.groupValues[1].toIntOrNull() ?: 1
            val minutes = if (reminder.groupValues[2].startsWith("hour")) amount * 60 else amount
            val message = reminder.groupValues[3]
            scheduleReminder(message, minutes)
            return "Reminder scheduled in $minutes minute(s): $message"
        }
        return when {
            q.contains("help") || q == "what can you do" ->
                "I can tell you the time and date, report battery level, open Android settings, and schedule reminders. Cloud AI is available after you configure an API key in Setup."
            q.contains("time") ->
                "The time is ${SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())}."
            q.contains("date") || q.contains("today") ->
                "Today is ${SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())}."
            q.contains("battery") -> {
                val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
                "Your battery level is ${bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)} percent."
            }
            q.contains("settings") -> {
                startActivity(Intent(android.provider.Settings.ACTION_SETTINGS))
                "Opening Android settings."
            }
            q.contains("turn on flashlight") || q.contains("switch on flashlight") || q == "flashlight on" || q == "torch on" -> setFlashlight(true)
            q.contains("turn off flashlight") || q.contains("switch off flashlight") || q == "flashlight off" || q == "torch off" -> setFlashlight(false)
            q.contains("flashlight") || q.contains("torch") ->
                "Say 'turn on flashlight' or 'turn off flashlight' to control the device torch."
            q.contains("hello") || q == "hi" || q.contains("hey ovix") ->
                "Hello. OVIX is online. How can I help?"
            else -> "I heard: $input. My offline command set is limited right now. Say help to hear the available commands."
        }
    }

    override fun onDestroy() {
        speechRecognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

@Composable
private fun OvixScreen(
    onSpeak: (String) -> Unit,
    onListen: ((String) -> Unit) -> Unit,
    command: (String) -> String,
    askAi: suspend (String) -> String,
    saveMemory: (String, String) -> Unit,
    settings: OvixSettings
) {
    val lines = remember { mutableStateListOf(ChatLine(false, "OVIX systems initialized. Tap the microphone and speak a command.")) }
    var input by remember { mutableStateOf("") }
    var listening by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            listening = true
            onListen { result ->
                lines.add(ChatLine(true, result))
                saveMemory("user", result)
                val local = command(result)
                if (local.startsWith("I heard:")) {
                    busy = true
                    scope.launch {
                        val answer = try { askAi(result) } catch (e: Exception) { "${e.message ?: "Cloud AI unavailable."}\\n\\nOffline fallback: $local" }
                        lines.add(ChatLine(false, answer)); saveMemory("assistant", answer); onSpeak(answer); busy = false
                    }
                } else { lines.add(ChatLine(false, local)); saveMemory("assistant", local); onSpeak(local) }
                listening = false
            }
        } else {
            lines.add(ChatLine(false, "Microphone permission was denied. You can still type commands."))
            listening = false
        }
    }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Panel, primary = Cyan, onPrimary = Night,
        onBackground = Color.White, onSurface = Color.White
    )) {
        Column(Modifier.fillMaxSize().background(Night).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(12.dp).background(Cyan, CircleShape))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("OVIX", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 4.sp)
                    Text("OMNI VIRTUAL INTELLIGENCE X", color = Muted, fontSize = 9.sp, letterSpacing = 1.5.sp)
                }
                TextButton(onClick = { showSettings = true }) { Text("SETUP", color = Cyan, fontSize = 11.sp) }
                Text("● ONLINE", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(22.dp))
            Box(Modifier.fillMaxWidth().height(150.dp).background(Panel, RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (listening) "LISTENING" else "SYSTEM READY", color = Cyan, fontSize = 12.sp, letterSpacing = 3.sp)
                    Spacer(Modifier.height(10.dp))
                    Text("◉", color = Cyan, fontSize = 66.sp)
                    Text("VOICE INTERFACE", color = Muted, fontSize = 10.sp, letterSpacing = 2.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("CONVERSATION", color = Muted, fontSize = 11.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(8.dp))
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                items(lines) { line ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (line.fromUser) Arrangement.End else Arrangement.Start) {
                        Column(Modifier.widthIn(max = 300.dp)
                            .background(if (line.fromUser) Color(0xFF12384A) else Panel, RoundedCornerShape(16.dp)).padding(12.dp)) {
                            Text(if (line.fromUser) "YOU" else "OVIX", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(4.dp))
                            Text(line.text, color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }
            OutlinedTextField(
                value = input, onValueChange = { input = it }, modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Type a command…", color = Muted) }, shape = RoundedCornerShape(16.dp),
                trailingIcon = {
                    IconButton(onClick = {
                        val text = input.trim()
                        if (text.isNotEmpty()) {
                            lines.add(ChatLine(true, text)); saveMemory("user", text)
                            val local = command(text)
                            if (local.startsWith("I heard:")) {
                                busy = true
                                scope.launch {
                                    val answer = try { askAi(text) } catch (e: Exception) { "${e.message ?: "Cloud AI unavailable."}\\n\\nOffline fallback: $local" }
                                    lines.add(ChatLine(false, answer)); saveMemory("assistant", answer); onSpeak(answer); busy = false
                                }
                            } else { lines.add(ChatLine(false, local)); saveMemory("assistant", local); onSpeak(local) }
                            input = ""
                        }
                    }) { Icon(Icons.Default.Send, contentDescription = "Send", tint = Cyan) }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Cyan, unfocusedBorderColor = Color(0xFF244257),
                    cursorColor = Cyan, focusedTextColor = Color.White, unfocusedTextColor = Color.White
                )
            )
            Spacer(Modifier.height(10.dp))
            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                    if (granted) {
                        listening = true
                        onListen { result ->
                            lines.add(ChatLine(true, result)); saveMemory("user", result)
                            val local = command(result)
                            if (local.startsWith("I heard:")) {
                                busy = true
                                scope.launch {
                                    val answer = try { askAi(result) } catch (e: Exception) { "${e.message ?: "Cloud AI unavailable."}\\n\\nOffline fallback: $local" }
                                    lines.add(ChatLine(false, answer)); saveMemory("assistant", answer); onSpeak(answer); busy = false
                                }
                            } else { lines.add(ChatLine(false, local)); saveMemory("assistant", local); onSpeak(local) }
                            listening = false
                        }
                    } else permission.launch(Manifest.permission.RECORD_AUDIO)
                },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Night),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Mic, contentDescription = null)
                Spacer(Modifier.width(9.dp))
                Text(when { listening -> "LISTENING…"; busy -> "THINKING…"; else -> "TALK TO OVIX" }, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            }
            Spacer(Modifier.height(8.dp))
            Text("LOCAL COMMANDS + OPTIONAL CLOUD AI  •  PRIVACY FIRST", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
        if (showSettings) {
            var url by remember { mutableStateOf(settings.baseUrl) }
            var model by remember { mutableStateOf(settings.model) }
            var key by remember { mutableStateOf(settings.apiKey) }
            AlertDialog(
                onDismissRequest = { showSettings = false },
                title = { Text("OVIX AI CONFIGURATION") },
                text = { Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("OpenAI-compatible API. Your key is stored using Android encrypted preferences.", fontSize = 12.sp)
                    OutlinedTextField(url, { url = it }, label = { Text("API base URL") })
                    OutlinedTextField(model, { model = it }, label = { Text("Model") })
                    OutlinedTextField(key, { key = it }, label = { Text("API key") })
                    Text("Cloud requests send your prompt to the provider you configure.", fontSize = 11.sp, color = Muted)
                } },
                confirmButton = { TextButton(onClick = { settings.baseUrl = url; settings.model = model; settings.apiKey = key; showSettings = false }) { Text("SAVE") } },
                dismissButton = { TextButton(onClick = { showSettings = false }) { Text("CANCEL") } }
            )
        }
    }
}
