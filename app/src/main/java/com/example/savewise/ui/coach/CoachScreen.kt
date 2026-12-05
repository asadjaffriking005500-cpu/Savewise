package com.example.savewise.ui.coach

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.CoachStructuredPlan
import com.example.savewise.ui.components.EmptyStateCard
import com.example.savewise.ui.components.RoundedSquareIconButton
import com.example.savewise.ui.viewmodel.CoachUiState
import com.example.savewise.ui.viewmodel.CoachViewModel
import com.example.savewise.ui.viewmodel.SaveWiseUiState
import com.example.savewise.utils.StringsProvider
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InfoTeal
import com.example.ui.theme.PastelMint

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoachScreen(
    appState: SaveWiseUiState,
    onBack: () -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    coachViewModel: CoachViewModel = viewModel()
) {
    val language = appState.profile?.language ?: appState.preferences.language
    val strings = StringsProvider.get(language)
    val coachState by coachViewModel.uiState.collectAsStateWithLifecycle()
    val messages by coachViewModel.messages.collectAsStateWithLifecycle()
    val structuredPlan by coachViewModel.structuredPlan.collectAsStateWithLifecycle()
    var inputPrompt by remember { mutableStateOf("") }

    val quickPrompts = if (language == AppLanguage.UR_ROMAN) {
        listOf(
            "Mere mahana kharch ka jaiza lein aur bachat ke mashwaray dein",
            "Main kis category mein kharch kam kar sakta hoon?",
            "Rozana Rs. 100 bacha kar goals kaise poore karoon?"
        )
    } else {
        listOf(
            "Analyze my monthly spending and suggest where to save",
            "Give me a weekly savings strategy based on my budget",
            "How can I reach my savings goals faster?"
        )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (language == AppLanguage.UR_ROMAN) "AI Bachat Coach" else "AI Savings Coach",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    Box(modifier = Modifier.padding(start = 12.dp, end = 6.dp)) {
                        RoundedSquareIconButton(
                            icon = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            onClick = onBack
                        )
                    }
                },
                actions = {
                    Box(modifier = Modifier.padding(end = 12.dp)) {
                        RoundedSquareIconButton(
                            icon = Icons.Filled.Refresh,
                            contentDescription = "Reset chat and analysis",
                            onClick = { coachViewModel.clearConversation() }
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
        ) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                        border = androidx.compose.foundation.BorderStroke(1.dp, PastelMint.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_savings_coach),
                                contentDescription = "AI Savings Coach emblem",
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (language == AppLanguage.UR_ROMAN) "SaveWise Smart Bachat Coach" else "SaveWise AI Coach",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.advisoryDisclaimer,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                if (appState.isGuest) {
                    item {
                        Card(
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Google Sign-In required for Cloud AI",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    text = if (language == AppLanguage.UR_ROMAN) {
                                        "Guest Mode mein Offline Rule-Based Coach istimal karein. Cloud Gemini AI sirf Google Sign-In account ke asli hisab par chalta hai."
                                    } else {
                                        "Guest Mode uses Offline Rule-Based Coaching. Sign in with Google in Settings to analyze your verified ledger with Cloud Gemini AI."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = language == AppLanguage.EN,
                                onClick = { onToggleLanguage(AppLanguage.EN) },
                                label = { Text("English") }
                            )
                            FilterChip(
                                selected = language == AppLanguage.UR_ROMAN,
                                onClick = { onToggleLanguage(AppLanguage.UR_ROMAN) },
                                label = { Text("Roman Urdu") }
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    coachViewModel.generateSmartPlan(
                                        isGuest = appState.isGuest,
                                        summary = appState.summary,
                                        goals = appState.goals,
                                        budgetHealth = appState.budgetHealth,
                                        language = language,
                                        comparisons = appState.monthlyComparisons
                                    )
                                },
                                enabled = coachState !is CoachUiState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("coach_generate_plan")
                            ) {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (language == AppLanguage.UR_ROMAN) "Smart Plan Banayein" else "Smart AI Plan",
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    coachViewModel.showBuiltInRuleBasedReport(
                                        summary = appState.summary,
                                        goals = appState.goals,
                                        budgetHealth = appState.budgetHealth,
                                        language = language,
                                        comparisons = appState.monthlyComparisons
                                    )
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("coach_builtin_report")
                            ) {
                                Text(
                                    text = if (language == AppLanguage.UR_ROMAN) "Offline Report" else "Built-In Report",
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickPrompts.forEach { prompt ->
                            FilterChip(
                                selected = false,
                                onClick = {
                                    coachViewModel.askCoach(
                                        isGuest = appState.isGuest,
                                        prompt = prompt,
                                        summary = appState.summary,
                                        goals = appState.goals,
                                        budgetHealth = appState.budgetHealth,
                                        language = language,
                                        comparisons = appState.monthlyComparisons
                                    )
                                },
                                leadingIcon = {
                                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(prompt.take(36) + if (prompt.length > 36) "..." else "") }
                            )
                        }
                    }
                }

                item {
                    AnimatedVisibility(
                        visible = structuredPlan != null,
                        enter = fadeIn(tween(240)),
                        exit = fadeOut(tween(180))
                    ) {
                        structuredPlan?.let { plan ->
                            StructuredPlanCard(plan = plan)
                        }
                    }
                }

                if (messages.isEmpty() && structuredPlan == null && coachState is CoachUiState.Idle) {
                    item {
                        EmptyStateCard(
                            title = if (language == AppLanguage.UR_ROMAN) "Apne Asli Hisab Ka Jaiza Lein" else "Ready to Analyze Your SaveWise Ledger",
                            subtitle = if (language == AppLanguage.UR_ROMAN) {
                                "Upar 'Smart Plan Banayein' ya 'Offline Report' dabayein taake bachat ke mashwaray, budget tajaweez aur future takhmeena dekhein."
                            } else {
                                "Tap 'Smart AI Plan' or 'Built-In Report' above for personalized saving tips, budget suggestions, and future projections."
                            },
                            icon = Icons.Filled.Insights
                        )
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (msg.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth(0.92f)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                if (!msg.isUser && msg.isRuleBasedFallback) {
                                    Text(
                                        text = if (language == AppLanguage.UR_ROMAN) "Rule-Based Coach (Offline)" else "Rule-Based Coach (Offline)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.height(4.dp))
                                }
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                item {
                    AnimatedContent(
                        targetState = coachState,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "coach_state_panel"
                    ) { s ->
                        when (s) {
                            is CoachUiState.Loading -> {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = if (language == AppLanguage.UR_ROMAN) "Aapke hisab ka jaiza liya ja raha hai..." else "Analyzing your verified SaveWise ledger...",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                            is CoachUiState.Streaming -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier.fillMaxWidth(0.92f)
                                ) {
                                    Text(
                                        text = s.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                            is CoachUiState.AuthRequired -> {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = s.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                        OutlinedButton(
                                            onClick = {
                                                coachViewModel.generateOfflineStructuredPlan(
                                                    summary = appState.summary,
                                                    goals = appState.goals,
                                                    budgetHealth = appState.budgetHealth,
                                                    language = language,
                                                    comparisons = appState.monthlyComparisons
                                                )
                                            },
                                            modifier = Modifier.testTag("coach_offline_plan")
                                        ) {
                                            Text(if (language == AppLanguage.UR_ROMAN) "Offline Plan Refresh Karein" else "Refresh Offline Rule-Based Plan")
                                        }
                                    }
                                }
                            }
                            is CoachUiState.Error -> {
                                Card(
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = s.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Button(
                                            onClick = {
                                                coachViewModel.showBuiltInRuleBasedReport(
                                                    summary = appState.summary,
                                                    goals = appState.goals,
                                                    budgetHealth = appState.budgetHealth,
                                                    language = language,
                                                    comparisons = appState.monthlyComparisons
                                                )
                                            }
                                        ) {
                                            Text(
                                                if (language == AppLanguage.UR_ROMAN) "Offline Rule-Based Report Banayein"
                                                else "Generate Built-In Rule-Based Report"
                                            )
                                        }
                                    }
                                }
                            }
                            else -> Box(Modifier.height(0.dp))
                        }
                    }
                }
            }

            // Input bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = inputPrompt,
                    onValueChange = { inputPrompt = it },
                    placeholder = {
                        Text(
                            if (language == AppLanguage.UR_ROMAN) "Bachat ke baare mein poochein..."
                            else "Ask about your spending or savings..."
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coach_input")
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        val prompt = inputPrompt
                        inputPrompt = ""
                        coachViewModel.askCoach(
                            isGuest = appState.isGuest,
                            prompt = prompt,
                            summary = appState.summary,
                            goals = appState.goals,
                            budgetHealth = appState.budgetHealth,
                            language = language,
                            comparisons = appState.monthlyComparisons
                        )
                    },
                    enabled = inputPrompt.isNotBlank() && coachState !is CoachUiState.Loading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("coach_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send prompt to Coach",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun StructuredPlanCard(plan: CoachStructuredPlan) {
    val isUr = plan.language == AppLanguage.UR_ROMAN
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("coach_structured_plan_card")
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = plan.headline,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (plan.isAiGenerated) EmeraldPrimary.copy(alpha = 0.14f) else InfoTeal.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = if (plan.isAiGenerated) "Gemini AI" else "Offline",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (plan.isAiGenerated) EmeraldPrimary else InfoTeal,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            if (plan.savingTips.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Savings, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isUr) "Bachat Ke Mashwaray" else "Saving Tips",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldPrimary
                        )
                    }
                    plan.savingTips.forEach { tip ->
                        Text("• $tip", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (plan.budgetSuggestions.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Insights, contentDescription = null, tint = InfoTeal, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isUr) "Budget Tajaweez" else "Budget Suggestions",
                            style = MaterialTheme.typography.labelLarge,
                            color = InfoTeal
                        )
                    }
                    plan.budgetSuggestions.forEach { suggestion ->
                        Text("• $suggestion", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (plan.futureProjectionSummary.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.38f)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (isUr) "Mustaqbil Ka Takhmeena" else "Future Projection",
                                style = MaterialTheme.typography.labelLarge,
                                color = EmeraldPrimary
                            )
                        }
                        Text(plan.futureProjectionSummary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Text(
                text = plan.advisoryNote,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
