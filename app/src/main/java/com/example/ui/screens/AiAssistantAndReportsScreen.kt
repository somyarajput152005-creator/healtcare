package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.config.BrandConfig
import com.example.data.model.AiTaskState
import com.example.data.model.ChatMessage
import com.example.data.model.Hospital
import com.example.data.model.MedicalReport
import com.example.data.model.UiState
import com.example.ui.components.Emergency112Banner
import com.example.ui.components.StatusBadge
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.MonoFontFamily

@Composable
fun AiAssistantAndReportsScreen(
    initialTab: Int,
    hospitalsState: UiState<List<Hospital>>,
    chatMessagesState: UiState<List<ChatMessage>>,
    chatAiState: AiTaskState<String>,
    reportsState: UiState<List<MedicalReport>>,
    reportAiState: AiTaskState<MedicalReport>,
    onSendChat: (String, String, List<ChatMessage>, List<Hospital>) -> Unit,
    onAnalyzeReport: (Bitmap?, String, String, String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var language by remember { mutableStateOf("en") }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("AI Health Hub", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(
                    selected = language == "en",
                    onClick = { language = "en" },
                    label = { Text("English") }
                )
                FilterChip(
                    selected = language == "hi",
                    onClick = { language = "hi" },
                    label = { Text("हिन्दी") }
                )
            }
        }

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("AI Assistant") },
                icon = { Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Report Analyzer") },
                icon = { Icon(Icons.Filled.Description, null, modifier = Modifier.size(18.dp)) }
            )
        }

        if (selectedTab == 0) {
            val hospitals = (hospitalsState as? UiState.Success)?.data.orEmpty()
            val messages = (chatMessagesState as? UiState.Success)?.data.orEmpty()
            AiChatPane(
                language = language,
                messages = messages,
                aiState = chatAiState,
                onSend = { prompt -> onSendChat(prompt, language, messages, hospitals) }
            )
        } else {
            val reports = (reportsState as? UiState.Success)?.data.orEmpty()
            ReportAnalyzerPane(
                language = language,
                savedReports = reports,
                aiState = reportAiState,
                onAnalyze = onAnalyzeReport
            )
        }
    }
}

@Composable
private fun AiChatPane(
    language: String,
    messages: List<ChatMessage>,
    aiState: AiTaskState<String>,
    onSend: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val prompts = if (language == "hi") listOf(
        "HbA1c टेस्ट का क्या मतलब होता है?",
        "PM-JAY आयुष्मान भारत कार्ड कैसे उपयोग करें?",
        "घुटने के दर्द के लिए किस डॉक्टर से मिलें?",
        "अस्पताल बिल के मुख्य खर्च समझाइए"
    ) else listOf(
        "What does an HbA1c test measure?",
        "Which specialty for persistent chest tightness?",
        "How does PM-JAY / Ayushman Bharat work?",
        "Compare OPD & room fee terms"
    )

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                        Text(
                            if (language == "hi") BrandConfig.AI_MEDICAL_DISCLAIMER_HI else BrandConfig.AI_MEDICAL_DISCLAIMER_EN,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (messages.isEmpty()) {
                item {
                    Emergency112Banner()
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (language == "hi") "त्वरित प्रश्न पूछें:" else "Quick questions:",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        prompts.forEach { p ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth().clickable { onSend(p) }
                            ) {
                                Text(p, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(14.dp))
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                val isUser = msg.sender == "user"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        contentColor = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        shape = RoundedCornerShape(18.dp),
                        border = if (isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(0.86f)
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            when (aiState) {
                is AiTaskState.Loading -> item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text("Thinking with Gemini AI...", style = MaterialTheme.typography.bodyMedium)
                    }
                }
                is AiTaskState.Streaming -> item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth(0.88f)
                    ) {
                        Text(aiState.partialText, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(14.dp))
                    }
                }
                is AiTaskState.Error -> item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            aiState.message,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                else -> {}
            }
        }

        // Composer Row
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = {
                        Text(if (language == "hi") "अपना स्वास्थ्य सवाल लिखें..." else "Ask about symptoms, terms, costs, schemes...")
                    },
                    maxLines = 3,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).testTag("chat_input")
                )
                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSend(input.trim())
                            input = ""
                        }
                    },
                    enabled = input.isNotBlank() && aiState !is AiTaskState.Loading && aiState !is AiTaskState.Streaming,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary)
                        .testTag("chat_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send message",
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportAnalyzerPane(
    language: String,
    savedReports: List<MedicalReport>,
    aiState: AiTaskState<MedicalReport>,
    onAnalyze: (Bitmap?, String, String, String) -> Unit
) {
    val context = LocalContext.current
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pickedSourceType by remember { mutableStateOf("image") }
    var pastedReportText by remember { mutableStateOf("") }
    var pickedFileName by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
                    pickedBitmap = BitmapFactory.decodeStream(stream, null, opts)
                    pickedSourceType = "image"
                    pickedFileName = "Selected Image"
                }
            } catch (_: Exception) {
                pickedFileName = "Could not decode image"
            }
        }
    }

    val pdfDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            pickedFileName = uri.lastPathSegment ?: "Selected Document"
            pickedSourceType = "pdf"
            // If text-readable document, read snippet; otherwise notify user image/paste works best on device
            try {
                val mime = context.contentResolver.getType(uri).orEmpty()
                if (mime.startsWith("image/")) {
                    context.contentResolver.openInputStream(uri)?.use {
                        pickedBitmap = BitmapFactory.decodeStream(it)
                        pickedSourceType = "image"
                    }
                } else if (mime.startsWith("text/")) {
                    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use {
                        pastedReportText = it.readText().take(5000)
                        pickedSourceType = "text"
                    }
                } else {
                    pickedSourceType = "pdf"
                }
            } catch (_: Exception) {}
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = AmberContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.Warning, null, tint = AmberWarning, modifier = Modifier.size(18.dp))
                    Text(
                        if (language == "hi") BrandConfig.AI_MEDICAL_DISCLAIMER_HI else BrandConfig.AI_MEDICAL_DISCLAIMER_EN,
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberWarning
                    )
                }
            }
        }

        // Upload & Input Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (pickedBitmap != null) {
                        Image(
                            bitmap = pickedBitmap!!.asImageBitmap(),
                            contentDescription = "Selected medical report",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_report_empty),
                            contentDescription = "Medical report upload illustration",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(14.dp)),
                            contentScale = ContentScale.Crop
                        )
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("pick_report_image_button")
                        ) {
                            Icon(Icons.Filled.PhotoLibrary, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Photo / JPG")
                        }
                        OutlinedButton(
                            onClick = {
                                pdfDocPicker.launch(arrayOf("application/pdf", "image/*", "text/plain"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).testTag("pick_report_doc_button")
                        ) {
                            Icon(Icons.Filled.Description, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("PDF / File")
                        }
                    }

                    if (pickedFileName != null) {
                        Text(
                            "Attached: $pickedFileName" + (if (pickedSourceType == "pdf") " (For scanned PDFs, paste key lines below or upload JPG/PNG photo for direct vision OCR.)" else ""),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = pastedReportText,
                        onValueChange = { pastedReportText = it },
                        label = { Text("Or paste lab report text / clinician notes") },
                        placeholder = { Text("e.g., Hemoglobin: 10.8 g/dL (Ref 12.0-15.5), HbA1c: 6.4% (Ref <5.7%), Pending: Vitamin D") },
                        minLines = 3,
                        maxLines = 6,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().testTag("report_text_input")
                    )

                    Button(
                        onClick = {
                            onAnalyze(pickedBitmap, pastedReportText, pickedSourceType, language)
                        },
                        enabled = (pickedBitmap != null || pastedReportText.isNotBlank()) && aiState !is AiTaskState.Loading,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("analyze_report_button")
                    ) {
                        if (aiState is AiTaskState.Loading) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                            Spacer(Modifier.width(8.dp))
                            Text("Analyzing with Gemini...")
                        } else {
                            Icon(Icons.Filled.AutoAwesome, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (language == "hi") "रिपोर्ट का विश्लेषण करें" else "Analyze Report (${language.uppercase()})")
                        }
                    }
                }
            }
        }

        // Latest Error / Live Result
        when (aiState) {
            is AiTaskState.Error -> item {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = RoundedCornerShape(14.dp)) {
                    Text(
                        aiState.message,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
            is AiTaskState.Success -> item {
                ReportDetailCard(aiState.data, highlight = true)
            }
            else -> {}
        }

        // Saved Reports History
        if (savedReports.isNotEmpty()) {
            item {
                Text("Saved Report Analyses", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            items(savedReports, key = { it.id }) { report ->
                ReportDetailCard(report, highlight = false)
            }
        }
    }
}

@Composable
private fun ReportDetailCard(report: MedicalReport, highlight: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            if (highlight) 2.dp else 1.dp,
            if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
        )
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(report.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                StatusBadge(
                    label = if (report.outOfRangeCount > 0) "${report.outOfRangeCount} Outside Range" else "Within Range",
                    containerColor = if (report.outOfRangeCount > 0) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = if (report.outOfRangeCount > 0) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                )
            }

            Text(report.summary, style = MaterialTheme.typography.bodyMedium)

            if (report.parameters.isNotEmpty()) {
                HorizontalDivider()
                Text("Extracted Parameters", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                report.parameters.forEach { p ->
                    val flagged = p.flag == "high" || p.flag == "low" || p.flag == "borderline"
                    Surface(
                        color = if (flagged) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(p.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    "${p.value} ${p.unit} (${p.flag.uppercase()})",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                    color = if (flagged) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                            Text(
                                "Printed Ref: ${p.referenceRange}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (p.explanation.isNotBlank()) {
                                Text(p.explanation, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            if (report.completedTests.isNotEmpty() || report.pendingOrderedTests.isNotEmpty()) {
                Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    report.completedTests.forEach {
                        StatusBadge("Done: $it", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer, Icons.Filled.CheckCircle)
                    }
                    report.pendingOrderedTests.forEach {
                        StatusBadge("Pending: $it", AmberContainer, AmberWarning, Icons.Filled.Info)
                    }
                }
            }

            Text(
                report.disclaimer,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
