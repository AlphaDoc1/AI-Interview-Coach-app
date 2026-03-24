package com.example.aiinterviewcoach.ui.interview

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aiinterviewcoach.navigation.SessionViewModel
import com.example.aiinterviewcoach.ui.theme.*

@Composable
fun InterviewScreen(
    sessionId: String,
    sessionViewModel: SessionViewModel,
    onInterviewComplete: () -> Unit,
    viewModel: InterviewViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val company by sessionViewModel.company.collectAsState()
    val domain by sessionViewModel.domain.collectAsState()
    val resumeText by sessionViewModel.resumeText.collectAsState()
    val context = LocalContext.current

    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
        viewModel.initialize(company, domain, resumeText)
    }

    // Auto-scroll to latest message
    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    GradientBackground {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = androidx.compose.ui.graphics.Color.Transparent
        ) { padding ->
            when {
                uiState.isLoading -> {
                    Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = ElectricBlue)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Setting up your interview...", color = TextSecondary)
                        }
                    }
                }

                uiState.isInterviewComplete -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(72.dp))
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            "INTERVIEW\nCOMPLETE",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Black, color = ElectricBlue, textAlign = TextAlign.Center
                            )
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "${uiState.interviewScore}%",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 64.sp, fontWeight = FontWeight.Black,
                                        color = when {
                                            uiState.interviewScore >= 70 -> AccentGreen
                                            uiState.interviewScore >= 40 -> AccentOrange
                                            else -> AccentRed
                                        }
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(uiState.scoreReasoning, style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary), textAlign = TextAlign.Center)
                            }
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                        Button(
                            onClick = { viewModel.updateScoreInSupabase(sessionId) { onInterviewComplete() } },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                        ) {
                            Text("VIEW FINAL RESULTS", style = MaterialTheme.typography.labelLarge.copy(color = androidx.compose.ui.graphics.Color.White, letterSpacing = 2.sp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)
                    ) {
                        // Header
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("AI INTERVIEW", style = MaterialTheme.typography.labelLarge.copy(color = ElectricBlue, letterSpacing = 3.sp))
                            val m = uiState.timeRemaining / 60
                            val s = uiState.timeRemaining % 60
                            Text("${m}:${String.format("%02d", s)}", style = MaterialTheme.typography.titleMedium.copy(
                                color = if (uiState.timeRemaining <= 120) AccentRed else TextSecondary
                            ))
                        }

                        LinearProgressIndicator(
                            progress = { uiState.timeRemaining / 1200f },
                            modifier = Modifier.fillMaxWidth().height(4.dp),
                            color = when { uiState.timeRemaining > 600 -> ElectricBlue; uiState.timeRemaining > 120 -> AccentOrange; else -> AccentRed },
                            trackColor = SurfaceCard
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Chat messages
                        LazyColumn(
                            state = listState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(uiState.messages) { msg ->
                                val isInterviewer = msg.role == "interviewer"
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = if (isInterviewer) Arrangement.Start else Arrangement.End
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(
                                            topStart = 16.dp, topEnd = 16.dp,
                                            bottomStart = if (isInterviewer) 4.dp else 16.dp,
                                            bottomEnd = if (isInterviewer) 16.dp else 4.dp
                                        ),
                                        color = if (isInterviewer) SurfaceElevated else ElectricBlue.copy(alpha = 0.2f),
                                        modifier = Modifier.widthIn(max = 300.dp)
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp)) {
                                            Text(
                                                if (isInterviewer) "INTERVIEWER" else "YOU",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = if (isInterviewer) AccentPurple else ElectricBlue
                                                )
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(msg.message, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                                        }
                                    }
                                }
                            }

                            // Processing indicator
                            if (uiState.isProcessing) {
                                item {
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Surface(shape = RoundedCornerShape(16.dp), color = SurfaceElevated) {
                                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = ElectricBlue, strokeWidth = 2.dp)
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Text("Interviewer is thinking...", style = MaterialTheme.typography.bodySmall.copy(color = TextHint))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Live input display
                        if (uiState.currentUserInput.isNotBlank()) {
                            Surface(shape = RoundedCornerShape(8.dp), color = SurfaceCard, modifier = Modifier.fillMaxWidth()) {
                                Text(uiState.currentUserInput, modifier = Modifier.padding(8.dp),
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextHint, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        // Controls
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Mic button with waveform animation
                            val pulseAnim = rememberInfiniteTransition(label = "pulse")
                            val scale by pulseAnim.animateFloat(
                                initialValue = 1f,
                                targetValue = 1.2f,
                                animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
                                label = "scale"
                            )

                            FloatingActionButton(
                                onClick = {
                                    if (uiState.isListening) viewModel.stopListening()
                                    else viewModel.startListening()
                                },
                                containerColor = if (uiState.isListening) AccentRed else ElectricBlue,
                                modifier = Modifier.size(64.dp).then(
                                    if (uiState.isListening) Modifier.scale(scale) else Modifier
                                ),
                                shape = CircleShape
                            ) {
                                Icon(
                                    if (uiState.isListening) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(32.dp)
                                )
                            }

                            // Status
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    when {
                                        uiState.isSpeaking -> "🔊 Speaking..."
                                        uiState.isListening -> "🎤 Listening..."
                                        uiState.isProcessing -> "💭 Processing..."
                                        else -> "Tap mic to speak"
                                    },
                                    style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary)
                                )
                            }

                            // End interview
                            OutlinedButton(
                                onClick = { viewModel.endInterview() },
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentRed)
                            ) {
                                Text("END", style = MaterialTheme.typography.labelLarge)
                            }
                        }
                    }
                }
            }
        }
    }
}
