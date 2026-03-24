package com.example.aiinterviewcoach.ui.aptitude

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aiinterviewcoach.navigation.SessionViewModel
import com.example.aiinterviewcoach.ui.theme.*

@Composable
fun AptitudeScreen(
    sessionId: String,
    sessionViewModel: SessionViewModel,
    onRoundComplete: () -> Unit,
    viewModel: AptitudeViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val company by sessionViewModel.company.collectAsState()
    val domain by sessionViewModel.domain.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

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
                            Text("Preparing questions...", color = TextSecondary)
                        }
                    }
                }

                uiState.isRoundComplete -> {
                    // Round Summary
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = AccentGreen,
                            modifier = Modifier.size(72.dp)
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Text(
                            "APTITUDE ROUND\nCOMPLETE",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Black,
                                color = ElectricBlue,
                                textAlign = TextAlign.Center
                            )
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    "${uiState.scorePercentage.toInt()}%",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 64.sp,
                                        fontWeight = FontWeight.Black,
                                        color = when {
                                            uiState.scorePercentage >= 70 -> AccentGreen
                                            uiState.scorePercentage >= 40 -> AccentOrange
                                            else -> AccentRed
                                        }
                                    )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "${uiState.score} / ${uiState.questions.size} correct",
                                    style = MaterialTheme.typography.bodyLarge.copy(color = TextSecondary)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(32.dp))
                        Button(
                            onClick = {
                                viewModel.updateScoreInSupabase(sessionId) {
                                    onRoundComplete()
                                }
                            },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                        ) {
                            Text("PROCEED TO CODING ROUND",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = androidx.compose.ui.graphics.Color.White,
                                    letterSpacing = 2.sp
                                )
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(Icons.Default.ArrowForward, contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color.White)
                        }
                    }
                }

                else -> {
                    // Question View
                    val currentQ = uiState.questions.getOrNull(uiState.currentIndex)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        // Header with progress
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "APTITUDE",
                                style = MaterialTheme.typography.labelLarge.copy(
                                    color = ElectricBlue,
                                    letterSpacing = 3.sp
                                )
                            )
                            Text(
                                "${uiState.currentIndex + 1}/${uiState.questions.size}",
                                style = MaterialTheme.typography.titleMedium.copy(color = TextSecondary)
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // Timer progress bar
                        LinearProgressIndicator(
                            progress = { uiState.timeRemaining / 60f },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = when {
                                uiState.timeRemaining > 30 -> ElectricBlue
                                uiState.timeRemaining > 10 -> AccentOrange
                                else -> AccentRed
                            },
                            trackColor = SurfaceCard
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            "${uiState.timeRemaining}s",
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = if (uiState.timeRemaining <= 10) AccentRed else TextHint
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Question card
                        if (currentQ != null) {
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(4.dp),
                                            color = when (currentQ.difficulty) {
                                                "easy" -> AccentGreen.copy(alpha = 0.2f)
                                                "hard" -> AccentRed.copy(alpha = 0.2f)
                                                else -> AccentOrange.copy(alpha = 0.2f)
                                            }
                                        ) {
                                            Text(
                                                currentQ.difficulty.uppercase(),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    color = when (currentQ.difficulty) {
                                                        "easy" -> AccentGreen
                                                        "hard" -> AccentRed
                                                        else -> AccentOrange
                                                    }
                                                )
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        currentQ.questionText,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            color = TextPrimary,
                                            lineHeight = 26.sp
                                        )
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            // Options
                            currentQ.options.forEachIndexed { index, option ->
                                val isSelected = uiState.selectedAnswer == option
                                val letter = ('A' + index).toString()

                                Card(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                        .clickable { viewModel.selectAnswer(option) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = if (isSelected) ElectricBlue.copy(alpha = 0.15f)
                                        else CardBackground
                                    ),
                                    border = BorderStroke(
                                        1.dp,
                                        if (isSelected) ElectricBlue else CardBorder
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (isSelected) ElectricBlue else SurfaceCard
                                        ) {
                                            Text(
                                                letter,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    color = if (isSelected) androidx.compose.ui.graphics.Color.White else TextSecondary
                                                )
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            option,
                                            style = MaterialTheme.typography.bodyLarge.copy(
                                                color = if (isSelected) ElectricBlue else TextPrimary
                                            )
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            // Submit button
                            Button(
                                onClick = { viewModel.submitAnswer() },
                                enabled = uiState.selectedAnswer != null,
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricBlue,
                                    disabledContainerColor = ElectricBlueDark.copy(alpha = 0.3f)
                                )
                            ) {
                                Text(
                                    if (uiState.currentIndex == uiState.questions.size - 1) "FINISH ROUND"
                                    else "NEXT QUESTION",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        color = androidx.compose.ui.graphics.Color.White
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
