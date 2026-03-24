package com.example.aiinterviewcoach.ui.setup

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.aiinterviewcoach.navigation.SessionViewModel
import com.example.aiinterviewcoach.ui.theme.*
import com.example.aiinterviewcoach.util.PdfExtractor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    sessionViewModel: SessionViewModel,
    onStartSession: (sessionId: String) -> Unit,
    onResumeSession: (sessionId: String, lastRound: String) -> Unit,
    setupViewModel: SetupViewModel = viewModel()
) {
    val uiState by setupViewModel.uiState.collectAsState()
    val userName by sessionViewModel.userName.collectAsState()
    val context = LocalContext.current

    var companySearchQuery by remember { mutableStateOf("") }
    var domainSearchQuery by remember { mutableStateOf("") }
    var companyDropdownExpanded by remember { mutableStateOf(false) }
    var domainDropdownExpanded by remember { mutableStateOf(false) }
    var resumeText by remember { mutableStateOf("") }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.error) {
        uiState.error?.let {
            snackbarHostState.showSnackbar(it)
            setupViewModel.clearError()
        }
    }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = uri.lastPathSegment ?: "resume.pdf"
            setupViewModel.updateResume(it, fileName)
            // Extract text from PDF
            resumeText = PdfExtractor.extractText(context, it)
        }
    }

    val filteredCompanies = setupViewModel.companies.filter {
        it.contains(companySearchQuery, ignoreCase = true)
    }
    val filteredDomains = setupViewModel.domains.filter {
        it.contains(domainSearchQuery, ignoreCase = true)
    }

    GradientBackground {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = androidx.compose.ui.graphics.Color.Transparent
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = "INTERVIEW SETUP",
                    style = MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.Black,
                        color = ElectricBlue,
                        letterSpacing = 2.sp
                    )
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Configure your mock interview",
                    style = MaterialTheme.typography.bodyMedium.copy(color = TextSecondary)
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Full Name (pre-filled)
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "CANDIDATE",
                            style = MaterialTheme.typography.labelMedium.copy(color = ElectricBlue, letterSpacing = 2.sp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = userName,
                            onValueChange = { },
                            label = { Text("Full Name") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricBlue,
                                unfocusedBorderColor = CardBorder
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Company Selector
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "TARGET COMPANY",
                            style = MaterialTheme.typography.labelMedium.copy(color = ElectricBlue, letterSpacing = 2.sp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ExposedDropdownMenuBox(
                            expanded = companyDropdownExpanded,
                            onExpandedChange = { companyDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = if (uiState.selectedCompany.isNotEmpty()) uiState.selectedCompany else companySearchQuery,
                                onValueChange = {
                                    companySearchQuery = it
                                    companyDropdownExpanded = true
                                    if (it.isEmpty()) setupViewModel.updateCompany("")
                                },
                                label = { Text("Search company...") },
                                leadingIcon = { Icon(Icons.Default.Business, contentDescription = null) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = companyDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryEditable),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricBlue,
                                    unfocusedBorderColor = CardBorder
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = companyDropdownExpanded,
                                onDismissRequest = { companyDropdownExpanded = false }
                            ) {
                                filteredCompanies.forEach { company ->
                                    DropdownMenuItem(
                                        text = { Text(company) },
                                        onClick = {
                                            setupViewModel.updateCompany(company)
                                            companySearchQuery = company
                                            companyDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Domain Selector
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "TARGET DOMAIN",
                            style = MaterialTheme.typography.labelMedium.copy(color = ElectricBlue, letterSpacing = 2.sp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        ExposedDropdownMenuBox(
                            expanded = domainDropdownExpanded,
                            onExpandedChange = { domainDropdownExpanded = it }
                        ) {
                            OutlinedTextField(
                                value = if (uiState.selectedDomain.isNotEmpty()) uiState.selectedDomain else domainSearchQuery,
                                onValueChange = {
                                    domainSearchQuery = it
                                    domainDropdownExpanded = true
                                    if (it.isEmpty()) setupViewModel.updateDomain("")
                                },
                                label = { Text("Search domain...") },
                                leadingIcon = { Icon(Icons.Default.Code, contentDescription = null) },
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = domainDropdownExpanded) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryEditable),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = ElectricBlue,
                                    unfocusedBorderColor = CardBorder
                                )
                            )
                            ExposedDropdownMenu(
                                expanded = domainDropdownExpanded,
                                onDismissRequest = { domainDropdownExpanded = false }
                            ) {
                                filteredDomains.forEach { domain ->
                                    DropdownMenuItem(
                                        text = { Text(domain) },
                                        onClick = {
                                            setupViewModel.updateDomain(domain)
                                            domainSearchQuery = domain
                                            domainDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Resume Picker
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "RESUME",
                            style = MaterialTheme.typography.labelMedium.copy(color = ElectricBlue, letterSpacing = 2.sp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { pdfLauncher.launch("application/pdf") },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = ElectricBlue
                            )
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                if (uiState.resumeFileName.isNotEmpty()) uiState.resumeFileName
                                else "Upload Resume (PDF)"
                            )
                        }
                        if (uiState.resumeFileName.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "✓ ${uiState.resumeFileName}",
                                style = MaterialTheme.typography.bodySmall.copy(color = AccentGreen)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // Start Button
                Button(
                    onClick = {
                        val bytes = uiState.resumeUri?.let { PdfExtractor.getFileBytes(context, it) }
                        sessionViewModel.updateCompany(uiState.selectedCompany)
                        sessionViewModel.updateDomain(uiState.selectedDomain)
                        sessionViewModel.updateResumeText(resumeText)

                        setupViewModel.createSession(
                            userName = userName,
                            resumeBytes = bytes,
                            resumeText = resumeText
                        ) { sessionId ->
                            sessionViewModel.updateSessionId(sessionId)
                            onStartSession(sessionId)
                        }
                    },
                    enabled = uiState.selectedCompany.isNotBlank() &&
                            uiState.selectedDomain.isNotBlank() &&
                            uiState.resumeUri != null &&
                            !uiState.isLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        disabledContainerColor = ElectricBlueDark.copy(alpha = 0.3f)
                    )
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = androidx.compose.ui.graphics.Color.White,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(Icons.Default.RocketLaunch, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "START INTERVIEW",
                            style = MaterialTheme.typography.labelLarge.copy(
                                color = androidx.compose.ui.graphics.Color.White,
                                letterSpacing = 2.sp
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }
    }
}
