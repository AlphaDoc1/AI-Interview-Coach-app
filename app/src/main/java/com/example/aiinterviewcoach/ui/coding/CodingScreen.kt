package com.example.aiinterviewcoach.ui.coding

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aiinterviewcoach.navigation.SessionViewModel
import com.example.aiinterviewcoach.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CodingScreen(
    sessionId: String,
    sessionViewModel: SessionViewModel,
    onRoundComplete: () -> Unit,
    viewModel: CodingViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val company by sessionViewModel.company.collectAsState()
    val domain by sessionViewModel.domain.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    var languageMenuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadQuestions(company, domain)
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
                    Box(
                        modifier = Modifier.fillMaxSize().padding(padding),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            CircularProgressIndicator(color = ElectricBlue)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text("Loading coding challenges...", color = TextSecondary)
                        }
                    }
                }

                uiState.isRoundComplete -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, tint = AccentGreen, modifier = Modifier.size(72.dp))
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            "CODING ROUND\nCOMPLETE",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Black, color = ElectricBlue, textAlign = TextAlign.Center
                            )
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    "${uiState.totalScore.toInt()}%",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 64.sp, fontWeight = FontWeight.Black,
                                        color = when {
                                            uiState.totalScore >= 70 -> AccentGreen
                                            uiState.totalScore >= 40 -> AccentOrange
                                            else -> AccentRed
                                        }
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Average score across ${uiState.questions.size} problems", style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary))
                            }
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                        Button(
                            onClick = { viewModel.updateScoreInSupabase(sessionId) { onRoundComplete() } },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                        ) {
                            Text("PROCEED TO AI INTERVIEW", style = MaterialTheme.typography.labelLarge.copy(color = androidx.compose.ui.graphics.Color.White, letterSpacing = 2.sp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                        }
                    }
                }

                else -> {
                    val currentQ = uiState.questions.getOrNull(uiState.currentIndex)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        // Header
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("CODING", style = MaterialTheme.typography.labelLarge.copy(color = ElectricBlue, letterSpacing = 3.sp))
                            Text("${uiState.currentIndex + 1}/${uiState.questions.size}", style = MaterialTheme.typography.titleMedium.copy(color = TextSecondary))
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        // Timer
                        val minutes = uiState.timeRemaining / 60
                        val seconds = uiState.timeRemaining % 60
                        LinearProgressIndicator(
                            progress = { uiState.timeRemaining / 600f },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = when { uiState.timeRemaining > 300 -> ElectricBlue; uiState.timeRemaining > 60 -> AccentOrange; else -> AccentRed },
                            trackColor = SurfaceCard
                        )
                        Text("${minutes}m ${seconds}s", style = MaterialTheme.typography.bodySmall.copy(color = if (uiState.timeRemaining <= 60) AccentRed else TextHint))

                        Spacer(modifier = Modifier.height(8.dp))

                        if (currentQ != null) {
                            Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                                // Question
                                GlassCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(shape = RoundedCornerShape(4.dp), color = when (currentQ.difficulty) {
                                                "easy" -> AccentGreen.copy(alpha = 0.2f); "hard" -> AccentRed.copy(alpha = 0.2f); else -> AccentOrange.copy(alpha = 0.2f)
                                            }) {
                                                Text(currentQ.difficulty.uppercase(), modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                    style = MaterialTheme.typography.labelSmall.copy(color = when (currentQ.difficulty) {
                                                        "easy" -> AccentGreen; "hard" -> AccentRed; else -> AccentOrange
                                                    }))
                                            }
                                            Spacer(modifier = Modifier.width(8.dp))
                                            TextButton(onClick = { viewModel.toggleHints() }) {
                                                Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(if (uiState.showHints) "Hide Hints" else "Show Hints", style = MaterialTheme.typography.bodySmall)
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(currentQ.questionText, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary, lineHeight = 22.sp))
                                        if (uiState.showHints && currentQ.hints.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(shape = RoundedCornerShape(8.dp), color = ElectricBlue.copy(alpha = 0.1f)) {
                                                Text("💡 ${currentQ.hints}", modifier = Modifier.padding(8.dp),
                                                    style = MaterialTheme.typography.bodySmall.copy(color = ElectricBlue))
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Language selector
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("LANGUAGE", style = MaterialTheme.typography.labelMedium.copy(color = TextHint))
                                    ExposedDropdownMenuBox(expanded = languageMenuExpanded, onExpandedChange = { languageMenuExpanded = it }) {
                                        Surface(shape = RoundedCornerShape(8.dp), color = SurfaceCard) {
                                            Row(modifier = Modifier.menuAnchor().padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Text(uiState.selectedLanguage, color = ElectricBlue, style = MaterialTheme.typography.bodyMedium)
                                                Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = ElectricBlue)
                                            }
                                        }
                                        ExposedDropdownMenu(expanded = languageMenuExpanded, onDismissRequest = { languageMenuExpanded = false }) {
                                            viewModel.languages.forEach { lang ->
                                                DropdownMenuItem(
                                                    text = { Text(lang) },
                                                    onClick = { viewModel.updateLanguage(lang); languageMenuExpanded = false }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Code Editor
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SurfaceDark,
                                    modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 300.dp)
                                ) {
                                    BasicTextField(
                                        value = uiState.code,
                                        onValueChange = { viewModel.updateCode(it) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp)
                                            .verticalScroll(rememberScrollState()),
                                        textStyle = TextStyle(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 13.sp,
                                            color = TextPrimary,
                                            lineHeight = 20.sp
                                        ),
                                        cursorBrush = SolidColor(ElectricBlue),
                                        decorationBox = { innerTextField ->
                                            if (uiState.code.isEmpty()) {
                                                Text("// Write your code here...", style = TextStyle(
                                                    fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = TextHint
                                                ))
                                            }
                                            innerTextField()
                                        }
                                    )
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                // Test Results
                                if (uiState.testResults != null) {
                                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.fillMaxWidth()) {
                                            Text("TEST RESULTS", style = MaterialTheme.typography.labelMedium.copy(color = ElectricBlue, letterSpacing = 2.sp))
                                            Spacer(modifier = Modifier.height(8.dp))
                                            uiState.testResults?.forEach { result ->
                                                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(
                                                        if (result.passed) Icons.Default.CheckCircle else Icons.Default.Cancel,
                                                        contentDescription = null,
                                                        tint = if (result.passed) AccentGreen else AccentRed,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Text("Test ${result.testNumber}: ${result.reason}",
                                                        style = MaterialTheme.typography.bodySmall.copy(color = if (result.passed) AccentGreen else AccentRed),
                                                        maxLines = 2)
                                                }
                                            }
                                            if (uiState.feedback.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(8.dp))
                                                Text(uiState.feedback, style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary))
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            // Action buttons
                            if (uiState.testResults == null) {
                                Button(
                                    onClick = { viewModel.submitCode() },
                                    enabled = uiState.code.isNotBlank() && !uiState.isEvaluating,
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                                ) {
                                    if (uiState.isEvaluating) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = androidx.compose.ui.graphics.Color.White, strokeWidth = 2.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("EVALUATING...", color = androidx.compose.ui.graphics.Color.White)
                                    } else {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text("SUBMIT CODE", style = MaterialTheme.typography.labelLarge.copy(color = androidx.compose.ui.graphics.Color.White))
                                    }
                                }
                            } else {
                                Button(
                                    onClick = { viewModel.nextQuestion() },
                                    modifier = Modifier.fillMaxWidth().height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                                ) {
                                    Text(
                                        if (uiState.currentIndex == uiState.questions.size - 1) "FINISH ROUND" else "NEXT PROBLEM",
                                        style = MaterialTheme.typography.labelLarge.copy(color = androidx.compose.ui.graphics.Color.White)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                        }
                    }
                }
            }
        }
    }
}
