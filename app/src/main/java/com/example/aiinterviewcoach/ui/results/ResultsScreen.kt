package com.example.aiinterviewcoach.ui.results

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
fun ResultsScreen(
    sessionId: String,
    sessionViewModel: SessionViewModel,
    onRestart: () -> Unit,
    viewModel: ResultsViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val company by sessionViewModel.company.collectAsState()
    val domain by sessionViewModel.domain.collectAsState()
    val userName by sessionViewModel.userName.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.loadResults(sessionId, company, domain, userName)
    }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    LaunchedEffect(uiState.reportSaved) {
        if (uiState.reportSaved) {
            snackbarHostState.showSnackbar("Report saved to Downloads!")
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
                            Text(
                                if (uiState.isGeneratingReport) "Generating your feedback report..."
                                else "Loading results...",
                                color = TextSecondary
                            )
                        }
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(horizontal = 20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))

                        // Title
                        Text(
                            "PERFORMANCE\nREPORT",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Black, color = ElectricBlue,
                                letterSpacing = 2.sp, textAlign = TextAlign.Center, lineHeight = 36.sp
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Text("$company • $domain", style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary, textAlign = TextAlign.Center), modifier = Modifier.fillMaxWidth())

                        Spacer(modifier = Modifier.height(24.dp))

                        // Overall Score
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("OVERALL SCORE", style = MaterialTheme.typography.labelMedium.copy(color = TextHint, letterSpacing = 2.sp))
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    "${uiState.overallScore.toInt()}%",
                                    style = MaterialTheme.typography.displayLarge.copy(
                                        fontSize = 56.sp, fontWeight = FontWeight.Black,
                                        color = when {
                                            uiState.overallScore >= 70 -> AccentGreen
                                            uiState.overallScore >= 40 -> AccentOrange
                                            else -> AccentRed
                                        }
                                    )
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                val report = uiState.report
                                if (report != null) {
                                    Surface(shape = RoundedCornerShape(4.dp), color = when (report.readiness_recommendation) {
                                        "Ready" -> AccentGreen.copy(alpha = 0.2f)
                                        "Partially Ready" -> AccentOrange.copy(alpha = 0.2f)
                                        else -> AccentRed.copy(alpha = 0.2f)
                                    }) {
                                        Text(report.readiness_recommendation.uppercase(), modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                            style = MaterialTheme.typography.labelMedium.copy(color = when (report.readiness_recommendation) {
                                                "Ready" -> AccentGreen; "Partially Ready" -> AccentOrange; else -> AccentRed
                                            }))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Round Scores
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScoreCard("APTITUDE", uiState.aptitudeScore, Modifier.weight(1f))
                            ScoreCard("CODING", uiState.codingScore, Modifier.weight(1f))
                            ScoreCard("INTERVIEW", uiState.interviewScore, Modifier.weight(1f))
                        }

                        val report = uiState.report
                        if (report != null) {
                            Spacer(modifier = Modifier.height(16.dp))

                            // Executive Summary
                            ReportSection("EXECUTIVE SUMMARY", Icons.Default.Description) {
                                Text(report.overall_summary, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary, lineHeight = 22.sp))
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Performance Breakdown
                            ReportSection("APTITUDE ANALYSIS", Icons.Default.Psychology) {
                                Text(report.performance_breakdown.aptitude, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            ReportSection("CODING ANALYSIS", Icons.Default.Code) {
                                Text(report.performance_breakdown.coding, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            ReportSection("INTERVIEW ANALYSIS", Icons.Default.RecordVoiceOver) {
                                Text(report.performance_breakdown.interview, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Mistakes
                            if (report.mistakes_identified.isNotEmpty()) {
                                ReportSection("MISTAKES IDENTIFIED", Icons.Default.ErrorOutline) {
                                    report.mistakes_identified.forEach { mistake ->
                                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text("• ", style = MaterialTheme.typography.bodyMedium.copy(color = AccentRed))
                                            Text(mistake, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            // Skill Gaps
                            if (report.skill_gaps.isNotEmpty()) {
                                ReportSection("SKILL GAPS", Icons.Default.TrendingDown) {
                                    report.skill_gaps.forEach { gap ->
                                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text("• ", style = MaterialTheme.typography.bodyMedium.copy(color = AccentOrange))
                                            Text(gap, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            // Improvement Roadmap
                            if (report.improvement_suggestions.isNotEmpty()) {
                                ReportSection("IMPROVEMENT ROADMAP", Icons.Default.TrendingUp) {
                                    report.improvement_suggestions.forEachIndexed { index, suggestion ->
                                        Row(modifier = Modifier.padding(vertical = 2.dp)) {
                                            Text("${index + 1}. ", style = MaterialTheme.typography.bodyMedium.copy(color = ElectricBlue, fontWeight = FontWeight.Bold))
                                            Text(suggestion, style = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary))
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }

                            // Confidence Rating
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("CONFIDENCE RATING", style = MaterialTheme.typography.labelMedium.copy(color = TextHint))
                                    Text("${report.confidence_rating}/10",
                                        style = MaterialTheme.typography.headlineMedium.copy(color = ElectricBlue, fontWeight = FontWeight.Black))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        // Download Report
                        Button(
                            onClick = { viewModel.downloadReport() },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ElectricBlue)
                        ) {
                            Icon(Icons.Default.Download, contentDescription = null, tint = androidx.compose.ui.graphics.Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("DOWNLOAD REPORT (DOCX)", style = MaterialTheme.typography.labelLarge.copy(color = androidx.compose.ui.graphics.Color.White, letterSpacing = 1.sp))
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Restart
                        OutlinedButton(
                            onClick = onRestart,
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ElectricBlue)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("START NEW INTERVIEW", style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.sp))
                        }

                        Spacer(modifier = Modifier.height(32.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreCard(label: String, score: Float, modifier: Modifier = Modifier) {
    GlassCard(modifier = modifier, cornerRadius = 12.dp) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(label, style = MaterialTheme.typography.labelSmall.copy(color = TextHint, letterSpacing = 1.sp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "${score.toInt()}%",
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Black,
                    color = when { score >= 70 -> AccentGreen; score >= 40 -> AccentOrange; else -> AccentRed }
                )
            )
        }
    }
}

@Composable
private fun ReportSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    content: @Composable () -> Unit
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.labelMedium.copy(color = ElectricBlue, letterSpacing = 2.sp))
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}
