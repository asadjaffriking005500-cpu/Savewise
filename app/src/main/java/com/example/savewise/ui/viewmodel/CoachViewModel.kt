package com.example.savewise.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.savewise.data.remote.AiSavingsCoachService
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.domain.model.BudgetHealth
import com.example.savewise.domain.model.CoachStructuredPlan
import com.example.savewise.domain.model.MonthlyComparison
import com.example.savewise.domain.model.MonthlySummary
import com.example.savewise.domain.model.SavingsGoal
import com.example.savewise.domain.usecase.RuleBasedCoachEngine
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class CoachMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isRuleBasedFallback: Boolean = false
)

sealed interface CoachUiState {
    data object Idle : CoachUiState
    data object Loading : CoachUiState
    data class Streaming(val text: String) : CoachUiState
    data object Success : CoachUiState
    data class AuthRequired(val message: String) : CoachUiState
    data class Error(val message: String) : CoachUiState
}

class CoachViewModel(
    private val coachService: AiSavingsCoachService = AiSavingsCoachService()
) : ViewModel() {

    private val _uiState = MutableStateFlow<CoachUiState>(CoachUiState.Idle)
    val uiState: StateFlow<CoachUiState> = _uiState.asStateFlow()

    private val _messages = MutableStateFlow<List<CoachMessage>>(emptyList())
    val messages: StateFlow<List<CoachMessage>> = _messages.asStateFlow()

    private val _structuredPlan = MutableStateFlow<CoachStructuredPlan?>(null)
    val structuredPlan: StateFlow<CoachStructuredPlan?> = _structuredPlan.asStateFlow()

    private val chatHistory = mutableListOf<Content>()

    fun askCoach(
        isGuest: Boolean,
        prompt: String,
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage,
        comparisons: List<MonthlyComparison> = emptyList()
    ) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return

        if (isGuest || !coachService.canUseCloudAi()) {
            val authMsg = if (language == AppLanguage.UR_ROMAN) {
                "Cloud Gemini AI sirf Google Sign-In accounts ke liye hai. Offline Rule-Based Mashwara neeche maujood hai."
            } else {
                "Cloud Gemini AI analyzes authenticated accounts only. Sign in with Google in Settings, or use the Offline Rule-Based Coach below."
            }
            _uiState.value = CoachUiState.AuthRequired(authMsg)
            return
        }

        _messages.value = _messages.value + CoachMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = cleanPrompt
        )
        _uiState.value = CoachUiState.Loading

        val contextSnapshot = coachService.buildFinancialSnapshotContext(
            summary = summary,
            goals = goals,
            budgetHealth = budgetHealth,
            language = language,
            comparisons = comparisons
        )

        viewModelScope.launch {
            try {
                var finalReply = ""
                coachService.streamAdvice(
                    userPrompt = cleanPrompt,
                    history = chatHistory.toList(),
                    snapshotContext = contextSnapshot
                ).collect { partial ->
                    finalReply = partial
                    _uiState.value = CoachUiState.Streaming(partial)
                }

                if (finalReply.isNotBlank()) {
                    chatHistory.add(content("user") { text(cleanPrompt) })
                    chatHistory.add(content("model") { text(finalReply) })
                    _messages.value = _messages.value + CoachMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isUser = false,
                        text = finalReply
                    )
                    _uiState.value = CoachUiState.Success
                } else {
                    _uiState.value = CoachUiState.Error("Gemini returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e("CoachVM", "AI Coach timed out", e)
                _uiState.value = CoachUiState.Error(
                    "AI Coach request timed out. You can retry or generate an Offline Rule-Based Report below."
                )
            } catch (e: SecurityException) {
                Log.w("CoachVM", "Cloud AI requires Google authentication", e)
                _uiState.value = CoachUiState.AuthRequired(
                    e.localizedMessage ?: "Sign in with Google to use Cloud Gemini AI."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("CoachVM", "AI Coach error", e)
                _uiState.value = CoachUiState.Error(
                    e.localizedMessage ?: "Unable to reach Gemini AI right now."
                )
            }
        }
    }

    fun generateSmartPlan(
        isGuest: Boolean,
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage,
        comparisons: List<MonthlyComparison> = emptyList()
    ) {
        if (isGuest || !coachService.canUseCloudAi()) {
            _structuredPlan.value = RuleBasedCoachEngine.generateStructuredPlan(
                summary = summary,
                goals = goals,
                budgetHealth = budgetHealth,
                language = language,
                comparisons = comparisons
            )
            val authMsg = if (language == AppLanguage.UR_ROMAN) {
                "Guest mode mein offline rule-based plan dikhaya ja raha hai. Gemini AI analysis ke liye Google Sign-In karein."
            } else {
                "Showing offline rule-based analysis in Guest Mode. Sign in with Google for Cloud Gemini AI analysis."
            }
            _uiState.value = CoachUiState.AuthRequired(authMsg)
            return
        }

        _uiState.value = CoachUiState.Loading
        viewModelScope.launch {
            val result = coachService.generateStructuredCoachPlan(
                summary = summary,
                goals = goals,
                budgetHealth = budgetHealth,
                language = language,
                comparisons = comparisons
            )
            result.onSuccess { plan ->
                _structuredPlan.value = plan
                _uiState.value = CoachUiState.Success
            }.onFailure { err ->
                if (err is SecurityException) {
                    _uiState.value = CoachUiState.AuthRequired(
                        err.localizedMessage ?: "Sign in with Google to use Cloud Gemini AI."
                    )
                } else {
                    _uiState.value = CoachUiState.Error(
                        err.localizedMessage ?: "Could not generate AI savings plan right now."
                    )
                }
            }
        }
    }

    fun generateOfflineStructuredPlan(
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage,
        comparisons: List<MonthlyComparison> = emptyList()
    ) {
        _structuredPlan.value = RuleBasedCoachEngine.generateStructuredPlan(
            summary = summary,
            goals = goals,
            budgetHealth = budgetHealth,
            language = language,
            comparisons = comparisons
        )
        _uiState.value = CoachUiState.Success
    }

    fun showBuiltInRuleBasedReport(
        summary: MonthlySummary,
        goals: List<SavingsGoal>,
        budgetHealth: List<BudgetHealth>,
        language: AppLanguage,
        comparisons: List<MonthlyComparison> = emptyList()
    ) {
        _structuredPlan.value = RuleBasedCoachEngine.generateStructuredPlan(
            summary = summary,
            goals = goals,
            budgetHealth = budgetHealth,
            language = language,
            comparisons = comparisons
        )
        val report = RuleBasedCoachEngine.generateFallbackCoachReport(
            summary = summary,
            goals = goals,
            budgetHealth = budgetHealth,
            language = language,
            comparisons = comparisons
        )
        _messages.value = _messages.value + CoachMessage(
            id = "r_${System.currentTimeMillis()}",
            isUser = false,
            text = report,
            isRuleBasedFallback = true
        )
        _uiState.value = CoachUiState.Success
    }

    fun clearConversation() {
        chatHistory.clear()
        _messages.value = emptyList()
        _structuredPlan.value = null
        _uiState.value = CoachUiState.Idle
    }
}
