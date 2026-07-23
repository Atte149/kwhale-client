package com.theveloper.pixelplay.presentation.kwhale

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.theveloper.pixelplay.data.kwhale.KwhaleRepository
import com.theveloper.pixelplay.data.network.kwhale.KwhaleTrack
import com.theveloper.pixelplay.presentation.components.MiniPlayerHeight
import com.theveloper.pixelplay.presentation.viewmodel.PlayerViewModel
import com.theveloper.pixelplay.ui.theme.ExpTitleTypography
import com.theveloper.pixelplay.ui.theme.GoogleSansRounded
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import racra.compose.smooth_corner_rect_library.AbsoluteSmoothCornerShape
import javax.inject.Inject

@HiltViewModel
class ForYouViewModel @Inject constructor(
    private val kwhaleRepository: KwhaleRepository
) : ViewModel() {
    private val _tracks = MutableStateFlow<List<KwhaleTrack>>(emptyList())
    val tracks = _tracks.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()

    val isLoggedIn = kwhaleRepository.isLoggedIn

    private fun List<Map<String, Any>>.toTracks(): List<KwhaleTrack> =
        mapNotNull { rec ->
            val id = rec["id"]?.toString() ?: return@mapNotNull null
            val navidromeId = rec["navidrome_id"]?.toString()
            KwhaleTrack(
                source = "library",
                provider = "navidrome",
                providerId = navidromeId ?: id,
                title = rec["title"]?.toString() ?: "",
                artist = rec["artist"]?.toString() ?: "",
                album = rec["album"]?.toString(),
                coverUrl = rec["coverUrl"]?.toString(),
                inLibrary = navidromeId != null,
                navidromeId = navidromeId
            )
        }

    fun loadRecommendations(type: String = "hybrid") {
        viewModelScope.launch {
            if (!kwhaleRepository.isLoggedIn.value) {
                _error.value = "KWhale API не подключён"
                return@launch
            }
            _isLoading.value = true
            _error.value = null
            val result = withContext(Dispatchers.IO) {
                kwhaleRepository.getRecommendations(type = type, limit = 30)
            }
            if (result.isSuccess) {
                _tracks.value = result.getOrThrow().toTracks()
            } else {
                _error.value = result.exceptionOrNull()?.message ?: "Не удалось загрузить рекомендации"
            }
            _isLoading.value = false
        }
    }

    fun retry() {
        if (kwhaleRepository.isLoggedIn.value) {
            loadRecommendations()
        } else {
            viewModelScope.launch {
                val ok = kwhaleRepository.ensureSession()
                if (ok) loadRecommendations()
                else _error.value = "KWhale API не подключён. Зайдите в Настройки → Аккаунты → KWhale API."
            }
        }
    }

    fun promptRecommendations(prompt: String) {
        viewModelScope.launch {
            if (!kwhaleRepository.isLoggedIn.value) {
                _error.value = "KWhale API не подключён"
                return@launch
            }
            _isLoading.value = true
            _error.value = null
            val result = withContext(Dispatchers.IO) {
                kwhaleRepository.promptRecommendations(prompt)
            }
            if (result.isSuccess) {
                _tracks.value = result.getOrThrow().toTracks()
            } else {
                _error.value = result.exceptionOrNull()?.message ?: "Не удалось сгенерировать"
            }
            _isLoading.value = false
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForYouScreen(
    playerViewModel: PlayerViewModel = hiltViewModel(),
    forYouViewModel: ForYouViewModel = hiltViewModel(),
    paddingValues: PaddingValues = PaddingValues(),
    onSettingsClick: () -> Unit = {}
) {
    val tracks by forYouViewModel.tracks.collectAsStateWithLifecycle()
    val isLoading by forYouViewModel.isLoading.collectAsStateWithLifecycle()
    val error by forYouViewModel.error.collectAsStateWithLifecycle()
    val kwhaleLoggedIn by forYouViewModel.isLoggedIn.collectAsStateWithLifecycle()
    val acquireStatuses by playerViewModel.onlineAcquireStatuses.collectAsStateWithLifecycle()
    val colors = MaterialTheme.colorScheme

    var selectedTab by remember { mutableStateOf("hybrid") }
    var prompt by remember { mutableStateOf("") }
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(selectedTab, kwhaleLoggedIn) {
        if (kwhaleLoggedIn) forYouViewModel.loadRecommendations(selectedTab)
    }

    // AI animation
    val infiniteTransition = rememberInfiniteTransition(label = "ai_anim")
    val iconRotation by infiniteTransition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(3000, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "rotation"
    )
    val iconScale by infiniteTransition.animateFloat(
        initialValue = 1f, targetValue = 1.15f,
        animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scale"
    )

    // Bouncy button
    val buttonScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "btnScale"
    )
    val buttonCornerRadius by animateDpAsState(
        targetValue = if (isPressed || isLoading) 24.dp else 50.dp,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "btnCorner"
    )
    val buttonShape = remember(buttonCornerRadius) {
        AbsoluteSmoothCornerShape(
            cornerRadiusTL = buttonCornerRadius, smoothnessAsPercentBL = 60,
            cornerRadiusTR = buttonCornerRadius, smoothnessAsPercentBR = 60,
            cornerRadiusBL = buttonCornerRadius, smoothnessAsPercentTL = 60,
            cornerRadiusBR = buttonCornerRadius, smoothnessAsPercentTR = 60
        )
    }

    val smoothShape = remember {
        AbsoluteSmoothCornerShape(
            cornerRadiusTL = 16.dp, smoothnessAsPercentBL = 60,
            cornerRadiusTR = 16.dp, smoothnessAsPercentBR = 60,
            cornerRadiusBL = 16.dp, smoothnessAsPercentTL = 60,
            cornerRadiusBR = 16.dp, smoothnessAsPercentTR = 60
        )
    }
    val promptShape = remember {
        AbsoluteSmoothCornerShape(
            cornerRadiusTL = 24.dp, smoothnessAsPercentBL = 60,
            cornerRadiusTR = 24.dp, smoothnessAsPercentBR = 60,
            cornerRadiusBL = 24.dp, smoothnessAsPercentTL = 60,
            cornerRadiusBR = 24.dp, smoothnessAsPercentTR = 60
        )
    }
    val textFieldColors = TextFieldDefaults.colors(
        focusedContainerColor = colors.surfaceContainerHigh,
        unfocusedContainerColor = colors.surfaceContainerHigh,
        disabledContainerColor = colors.surfaceContainerHigh,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
    )

    val bottomGradient = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to colors.background.copy(alpha = 0f),
            0.7f to colors.background.copy(alpha = 0f),
            1f to colors.background.copy(alpha = 0.8f)
        )
    )

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = 48.dp,
                bottom = MiniPlayerHeight + paddingValues.calculateBottomPadding() + 100.dp
            )
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Surface(
                        modifier = Modifier.size(56.dp).then(
                            if (isLoading) Modifier.rotate(iconRotation).scale(iconScale) else Modifier
                        ),
                        shape = AbsoluteSmoothCornerShape(
                            cornerRadiusTL = 10.dp, smoothnessAsPercentBL = 60,
                            cornerRadiusTR = 44.dp, smoothnessAsPercentBR = 60,
                            cornerRadiusBL = 44.dp, smoothnessAsPercentTL = 60,
                            cornerRadiusBR = 44.dp, smoothnessAsPercentTR = 60
                        ),
                        color = if (isLoading) colors.primaryContainer else colors.tertiaryContainer,
                        tonalElevation = 2.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.AutoAwesome, null,
                                modifier = Modifier.size(28.dp),
                                tint = if (isLoading) colors.onPrimaryContainer else colors.onTertiaryContainer
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Для тебя",
                            style = ExpTitleTypography.displayMedium.copy(fontSize = 28.sp, fontWeight = FontWeight.Bold),
                            color = colors.primary
                        )
                        Text(
                            "Рекомендации на основе твоей библиотеки",
                            style = MaterialTheme.typography.titleMedium,
                            fontFamily = GoogleSansRounded,
                            color = colors.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onSettingsClick) {
                        Icon(Icons.Rounded.Settings, "Настройки", tint = colors.onSurfaceVariant)
                    }
                }
            }

            // AI Prompt card
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
                    OutlinedTextField(
                        value = prompt,
                        shape = promptShape,
                        colors = textFieldColors,
                        onValueChange = { prompt = it },
                        placeholder = {
                            Text(
                                "Опиши настроение, вайб или сценарий…",
                                color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                            )
                        },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        minLines = 2,
                        maxLines = 4
                    )

                    AnimatedVisibility(
                        visible = error != null,
                        enter = fadeIn() + scaleIn(initialScale = 0.9f),
                        exit = fadeOut() + scaleOut(targetScale = 0.9f)
                    ) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            shape = smoothShape,
                            color = colors.errorContainer,
                            onClick = { forYouViewModel.retry() }
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Restore, null, tint = colors.error, modifier = Modifier.size(16.dp))
                                Text(error ?: "", color = colors.onErrorContainer, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Generate button
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .scale(buttonScale)
                            .clip(buttonShape)
                            .background(
                                if (prompt.isBlank() && !isLoading) colors.surfaceContainerHighest
                                else colors.primaryContainer
                            )
                            .pointerInput(prompt, isLoading) {
                                detectTapGestures(
                                    onPress = {
                                        if (prompt.isNotBlank() && !isLoading) {
                                            isPressed = true
                                            tryAwaitRelease()
                                            isPressed = false
                                            forYouViewModel.promptRecommendations(prompt)
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = colors.onPrimaryContainer
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(20.dp),
                                    tint = if (prompt.isBlank()) colors.onSurfaceVariant else colors.onPrimaryContainer)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Сгенерировать",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontFamily = GoogleSansRounded,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (prompt.isBlank()) colors.onSurfaceVariant else colors.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            // Tab pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("hybrid" to "Для тебя", "discovery" to "Открытия").forEach { (type, label) ->
                        FilterChip(
                            selected = selectedTab == type,
                            onClick = { selectedTab = type },
                            label = { Text(label) },
                            shape = CircleShape,
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = colors.secondaryContainer,
                                selectedLabelColor = colors.onSecondaryContainer
                            )
                        )
                    }
                }
            }

            // Section header
            if (tracks.isNotEmpty()) {
                item {
                    Text(
                        "Рекомендации",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = colors.onSurface,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                    )
                }
            }

            // Not connected state
            if (!kwhaleLoggedIn) {
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = colors.onSurfaceVariant, modifier = Modifier.size(48.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("KWhale API не подключён", style = MaterialTheme.typography.titleMedium, color = colors.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Подключите KWhale API в Настройки → Аккаунты для рекомендаций",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        FilledTonalButton(onClick = { forYouViewModel.retry() }, shape = smoothShape) {
                            Text("Повторить")
                        }
                    }
                }
            }

            // Loading state (when no tracks yet)
            if (isLoading && tracks.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = colors.primary)
                    }
                }
            }

            // Track list
            if (tracks.isNotEmpty()) {
                items(tracks) { track ->
                    OnlineTrackTile(
                        track = track,
                        status = acquireStatuses["${track.provider}:${track.providerId}"],
                        onPlayClick = { playerViewModel.playOnlineTrack(track) },
                        onDownloadClick = { playerViewModel.acquireOnlineTrack(track) }
                    )
                }
            }
        }

        // Bottom gradient overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = paddingValues.calculateBottomPadding())
                .height(80.dp)
                .background(bottomGradient)
        )
    }
}