package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Switch
import androidx.compose.ui.graphics.Color
import com.example.data.model.CatalogBook
import com.example.data.model.SessionMood
import com.example.data.model.UserBook
import com.example.ui.components.BookCoverImage
import com.example.ui.theme.LoraFontFamily
import com.example.ui.utils.AmbientSoundEngine
import com.example.ui.utils.AmbientSoundType
import kotlinx.coroutines.delay

private enum class TimerMode(
    val labelTr: String,
    val targetSeconds: Int?,
    val breakSeconds: Int?,
) {
    STOPWATCH("Serbest", null, null),
    POMODORO_25("Odak 25/5", 25 * 60, 5 * 60),
    DEEP_45("Derin 45/10", 45 * 60, 10 * 60),
}

@Composable
fun ReadingTimerScreen(
    book: CatalogBook,
    userBook: UserBook?,
    onBack: () -> Unit,
    onSaveSession: (durationSeconds: Int, newCurrentPage: Int?, pagesReadOverride: Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var mode by remember { mutableStateOf(TimerMode.STOPWATCH) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var totalFocusSeconds by remember { mutableIntStateOf(0) }
    var isBreakPhase by remember { mutableStateOf(false) }
    var isRunning by remember { mutableStateOf(false) }
    var showFinishDialog by remember { mutableStateOf(false) }
    var readingLightEnabled by remember { mutableStateOf(false) }
    var readingLightBrightness by remember { mutableFloatStateOf(0.85f) }
    var readingLightWarmth by remember { mutableFloatStateOf(0.65f) }
    var eyeRestEnabled by remember { mutableStateOf(true) }
    var showEyeRestPrompt by remember { mutableStateOf(false) }

    // Offline Ambient Soundscape engine
    val soundEngine = remember { AmbientSoundEngine() }
    var selectedSound by remember { mutableStateOf(AmbientSoundType.OFF) }
    var soundVolume by remember { mutableFloatStateOf(0.55f) }

    DisposableEffect(soundEngine) {
        onDispose {
            soundEngine.release()
        }
    }

    LaunchedEffect(selectedSound) {
        soundEngine.selectSound(selectedSound)
    }

    LaunchedEffect(soundVolume) {
        soundEngine.setVolume(soundVolume)
    }

    LaunchedEffect(isRunning, mode, isBreakPhase) {
        while (isRunning) {
            delay(1000L)
            elapsedSeconds += 1
            if (!isBreakPhase) {
                totalFocusSeconds += 1
                if (eyeRestEnabled && totalFocusSeconds > 0 && totalFocusSeconds % 1200 == 0) {
                    showEyeRestPrompt = true
                }
            }
            val activeTarget = if (isBreakPhase) mode.breakSeconds else mode.targetSeconds
            if (activeTarget != null && elapsedSeconds >= activeTarget) {
                if (!isBreakPhase && mode.breakSeconds != null) {
                    // Transition into break phase
                    isBreakPhase = true
                    elapsedSeconds = 0
                } else {
                    isRunning = false
                    isBreakPhase = false
                    showFinishDialog = true
                }
            }
        }
    }

    val activeTarget = if (isBreakPhase) mode.breakSeconds else mode.targetSeconds
    val displaySeconds = activeTarget?.let { (it - elapsedSeconds).coerceAtLeast(0) } ?: elapsedSeconds
    val minutes = displaySeconds / 60
    val seconds = displaySeconds % 60
    val formattedTime = String.format(java.util.Locale.US, "%02d:%02d", minutes, seconds)

    val ringFraction = activeTarget?.let {
        (elapsedSeconds.toFloat() / it.toFloat()).coerceIn(0f, 1f)
    } ?: ((elapsedSeconds % 60) / 60f)

    val sessionSecondsToSave = totalFocusSeconds.coerceAtLeast(elapsedSeconds)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = {
                    soundEngine.stop()
                    onBack()
                },
                modifier = Modifier.testTag("timer_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Geri")
            }
            Text(
                text = "Odak & Okuma Oturumu",
                fontFamily = LoraFontFamily,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        // Active book pill
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BookCoverImage(
                    coverUrl = book.thumbnailUrl ?: book.coverUrl,
                    title = book.title,
                    modifier = Modifier
                        .width(44.dp)
                        .height(66.dp),
                    cornerRadius = 8.dp,
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = book.title,
                        fontFamily = LoraFontFamily,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = buildString {
                            append(book.author)
                            val cur = userBook?.currentPage ?: 0L
                            val tot = userBook?.pageCount ?: book.pageCount?.toLong()
                            if (cur > 0L || (tot != null && tot > 0L)) {
                                append(" • s. $cur")
                                if (tot != null && tot > 0L) append("/$tot")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Pomodoro & Free Mode Chips
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 20.dp),
        ) {
            TimerMode.entries.forEach { option ->
                val selected = mode == option
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (!isRunning) {
                            mode = option
                            elapsedSeconds = 0
                            isBreakPhase = false
                        }
                    },
                    label = { Text(option.labelTr) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier.testTag("timer_mode_${option.name.lowercase()}"),
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Circular timer ring
        val primaryColor = if (isBreakPhase) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
        val trackColor = if (isBreakPhase) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
        Box(
            modifier = Modifier.size(230.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stroke = Stroke(width = 15.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke,
                )
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * ringFraction,
                    useCenter = false,
                    style = stroke,
                )
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (isBreakPhase) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                    ) {
                        Text(
                            text = "Mola Zamanı",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = formattedTime,
                    fontFamily = LoraFontFamily,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = when {
                        isRunning && isBreakPhase -> "Kısa dinlenme sürüyor..."
                        isRunning -> "Odaklanmış okuma sürüyor..."
                        elapsedSeconds > 0 -> "Duraklatıldı"
                        else -> "Başlamaya hazır"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Controls row
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(bottom = 10.dp),
        ) {
            OutlinedButton(
                onClick = {
                    isRunning = false
                    elapsedSeconds = 0
                    totalFocusSeconds = 0
                    isBreakPhase = false
                },
                enabled = sessionSecondsToSave > 0,
                shape = CircleShape,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("timer_reset_button"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Sıfırla")
            }

            FilledIconButton(
                onClick = { isRunning = !isRunning },
                colors = IconButtonDefaults.filledIconButtonColors(
                    containerColor = primaryColor,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
                modifier = Modifier
                    .size(76.dp)
                    .testTag("timer_play_pause_button"),
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isRunning) "Duraklat" else "Başlat",
                    modifier = Modifier.size(36.dp),
                )
            }

            OutlinedButton(
                onClick = {
                    isRunning = false
                    showFinishDialog = true
                },
                enabled = sessionSecondsToSave >= 10,
                shape = CircleShape,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                modifier = Modifier
                    .size(56.dp)
                    .testTag("timer_finish_button"),
            ) {
                Icon(Icons.Rounded.Check, contentDescription = "Oturumu Bitir")
            }
        }

        Text(
            text = if (sessionSecondsToSave >= 10) "Bitirip kaydetmek için ✓ simgesine dokunun" else "Oturumu kaydetmek için en az 10 sn okuyun",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Offline Ambient Soundscape Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .testTag("ambient_sound_card"),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ortam Sesleri (Çevrimdışı)",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (selectedSound == AmbientSoundType.OFF) "Sessiz mod" else "${selectedSound.labelTr} çalıyor",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AmbientSoundType.entries.forEach { sound ->
                        FilterChip(
                            selected = selectedSound == sound,
                            onClick = { selectedSound = sound },
                            label = { Text(sound.labelTr) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier.testTag("ambient_sound_${sound.name.lowercase()}"),
                        )
                    }
                }

                if (selectedSound != AmbientSoundType.OFF) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = "Ses düzeyi",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                        Slider(
                            value = soundVolume,
                            onValueChange = { soundVolume = it },
                            valueRange = 0.05f..1f,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Reading Light & 20-20-20 Eye Care Card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        Column {
                            Text(
                                text = "20-20-20 Göz Dinlendirme",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Her 20 dk'da 20 sn uzağa bakmayı hatırlatır",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Switch(checked = eyeRestEnabled, onCheckedChange = { eyeRestEnabled = it })
                }

                OutlinedButton(
                    onClick = { readingLightEnabled = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_reading_light_button"),
                ) {
                    Icon(Icons.Rounded.LightMode, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sıcak Okuma Işığını Aç")
                }
            }
        }
    }

    if (showEyeRestPrompt) {
        AlertDialog(
            onDismissRequest = { showEyeRestPrompt = false },
            title = { Text("Gözlerini Dinlendir (20-20-20)", fontFamily = LoraFontFamily) },
            text = {
                Text("20 dakikadır odaklanarak okuyorsun. Şimdi 20 saniye boyunca uzağa bakıp gözlerini dinlendir.")
            },
            confirmButton = {
                Button(onClick = { showEyeRestPrompt = false }) { Text("Dinlendim, Devam Et") }
            },
        )
    }

    if (readingLightEnabled) {
        val lampColor = Color(
            red = (1.0f * readingLightBrightness).coerceIn(0.25f, 1f),
            green = ((0.96f - readingLightWarmth * 0.28f) * readingLightBrightness).coerceIn(0.18f, 1f),
            blue = ((0.88f - readingLightWarmth * 0.56f) * readingLightBrightness).coerceIn(0.08f, 1f),
        )
        androidx.compose.ui.window.Dialog(
            onDismissRequest = { readingLightEnabled = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(lampColor)
                    .padding(24.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xCC121417),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Gece Okuma Işığı • $formattedTime",
                            fontFamily = LoraFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFFFAF4E8),
                        )
                        Text("Parlaklık", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD5DCE8))
                        Slider(
                            value = readingLightBrightness,
                            onValueChange = { readingLightBrightness = it },
                            valueRange = 0.35f..1f,
                        )
                        Text("Sıcaklık (Amber)", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD5DCE8))
                        Slider(
                            value = readingLightWarmth,
                            onValueChange = { readingLightWarmth = it },
                            valueRange = 0.1f..1f,
                        )
                        Button(
                            onClick = { readingLightEnabled = false },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Işığı Kapat")
                        }
                    }
                }
            }
        }
    }

    if (showFinishDialog) {
        val prevPage = userBook?.currentPage?.toInt() ?: 0
        var newPageText by remember { mutableStateOf(if (prevPage > 0) prevPage.toString() else "") }
        val durationMins = ((sessionSecondsToSave + 30) / 60).coerceAtLeast(1)

        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("Oturumu Kaydet", fontFamily = LoraFontFamily) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "$durationMins dakikalık okumanız istatistiklerinize ve serinize eklenecek.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = newPageText,
                        onValueChange = { if (it.all(Char::isDigit) && it.length <= 5) newPageText = it },
                        label = { Text("Şu an hangi sayfadasınız?") },
                        placeholder = { Text(if (prevPage > 0) "Önceki: $prevPage" else "Örn: 42") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("timer_new_page_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsedPage = newPageText.toIntOrNull()
                        val readDelta = if (parsedPage != null && parsedPage > prevPage) parsedPage - prevPage else 0
                        onSaveSession(sessionSecondsToSave.coerceAtLeast(1), parsedPage, readDelta)
                        soundEngine.stop()
                        showFinishDialog = false
                        onBack()
                    },
                    modifier = Modifier.testTag("confirm_save_session_button"),
                ) {
                    Text("Kaydet")
                }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) { Text("Devam Et") }
            },
        )
    }
}
