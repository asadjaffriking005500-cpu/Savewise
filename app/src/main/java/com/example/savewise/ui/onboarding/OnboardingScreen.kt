package com.example.savewise.ui.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.savewise.domain.model.AppLanguage
import com.example.savewise.ui.components.PkrAmountTextField
import com.example.savewise.utils.MoneyFormatter
import com.example.savewise.utils.StringsProvider
import kotlin.math.roundToInt

private data class OnboardingSlide(
    val icon: ImageVector,
    val titleEn: String,
    val descEn: String,
    val titleUr: String,
    val descUr: String
)

private val onboardingSlides = listOf(
    OnboardingSlide(
        icon = Icons.Filled.AccountBalanceWallet,
        titleEn = "Track Daily Expenses",
        descEn = "Log every PKR cash, JazzCash, Easypaisa, and bank expense in seconds with smart categories.",
        titleUr = "Rozana Kharch Track Karein",
        descUr = "Cash, JazzCash, Easypaisa aur bank ka har kharch chand seconds mein darj karein."
    ),
    OnboardingSlide(
        icon = Icons.Filled.Payments,
        titleEn = "Understand Monthly Salary",
        descEn = "Track monthly salary, bonuses, and freelance income with exact month-to-month balance carry-forward.",
        titleUr = "Mahana Tankhwa Samjhein",
        descUr = "Tankhwa, bonus aur freelance aamdani ka hisab rakhein aur har mahinay ka balance aagay le jayein."
    ),
    OnboardingSlide(
        icon = Icons.Filled.AutoAwesome,
        titleEn = "Save Money Intelligently",
        descEn = "Get personalized AI Savings Coach insights in English or Roman Urdu based on your real spending.",
        titleUr = "Aqalmandi Se Bachat Karein",
        descUr = "Apne asli kharch ke mutabiq AI Savings Coach se English ya Roman Urdu mein mashwaray hasil karein."
    ),
    OnboardingSlide(
        icon = Icons.Filled.Flag,
        titleEn = "Achieve Financial Goals",
        descEn = "Build emergency funds, join daily Rs. 100 challenges, manage Udhar, and hit budget targets.",
        titleUr = "Apne Maali Ahdaaf Paayein",
        descUr = "Emergency fund banayein, rozana Rs. 100 challenge mein hissa lein aur Udhar ka mukammal hisab rakhein."
    )
)

@Composable
fun OnboardingFlowScreen(
    initialName: String,
    initialLanguage: AppLanguage,
    onCompleteSetup: (
        fullName: String,
        salaryPaisa: Long,
        salaryDay: Int,
        language: AppLanguage,
        savingsTargetPaisa: Long,
        openingBalancePaisa: Long
    ) -> Unit
) {
    var stepIndex by remember { mutableIntStateOf(0) } // 0..3 slides, 4 = profile setup
    var language by remember { mutableStateOf(initialLanguage) }
    var fullName by remember { mutableStateOf(initialName) }
    var salaryInput by remember { mutableStateOf("") }
    var savingsTargetInput by remember { mutableStateOf("") }
    var openingBalanceInput by remember { mutableStateOf("") }
    var salaryDay by remember { mutableIntStateOf(1) }
    var setupError by remember { mutableStateOf<String?>(null) }
    val strings = StringsProvider.get(language)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        if (stepIndex < onboardingSlides.size) {
            val slide = onboardingSlides[stepIndex]
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SaveWise",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { stepIndex = onboardingSlides.size },
                        modifier = Modifier.testTag("onboarding_skip_slides")
                    ) {
                        Text(strings.skipForNow)
                    }
                }

                AnimatedContent(
                    targetState = slide,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 4 }) togetherWith
                            (fadeOut(tween(160)) + slideOutHorizontally(tween(160)) { -it / 4 })
                    },
                    label = "onboarding_slide_content"
                ) { activeSlide ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Image(
                            painter = painterResource(id = R.drawable.img_onboarding_finance),
                            contentDescription = "SaveWise personal finance illustration",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(24.dp)),
                            contentScale = ContentScale.Crop
                        )
                        Spacer(Modifier.height(24.dp))
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = com.example.ui.theme.PastelMint),
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = activeSlide.icon,
                                    contentDescription = null,
                                    tint = com.example.ui.theme.PastelInk,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = if (language == AppLanguage.UR_ROMAN) activeSlide.titleUr else activeSlide.titleEn,
                            style = MaterialTheme.typography.headlineSmall,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = if (language == AppLanguage.UR_ROMAN) activeSlide.descUr else activeSlide.descEn,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        onboardingSlides.indices.forEach { idx ->
                            val dotWidth by animateDpAsState(
                                targetValue = if (idx == stepIndex) 24.dp else 8.dp,
                                animationSpec = tween(220),
                                label = "dot_width_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(8.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(
                                        if (idx == stepIndex) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                            )
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Button(
                        onClick = { stepIndex++ },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("onboarding_next_button")
                    ) {
                        Text(
                            if (stepIndex == onboardingSlides.lastIndex) {
                                if (language == AppLanguage.UR_ROMAN) "Profile Set Karein" else "Set Up Profile"
                            } else {
                                if (language == AppLanguage.UR_ROMAN) "Aagay Barhein" else "Next"
                            }
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = if (language == AppLanguage.UR_ROMAN) "Apna Financial Profile Banayein" else "Personalize Your SaveWise",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = if (language == AppLanguage.UR_ROMAN) {
                        "Yeh maloomat aapke monthly budget aur savings coaching ke liye istimal hogi. Aap baad mein bhi badal sakte hain."
                    } else {
                        "Configure your PKR salary and savings target, or skip and set it up later in Settings."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(strings.languageSetting, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = language == AppLanguage.EN,
                        onClick = { language = AppLanguage.EN },
                        label = { Text("English") }
                    )
                    FilterChip(
                        selected = language == AppLanguage.UR_ROMAN,
                        onClick = { language = AppLanguage.UR_ROMAN },
                        label = { Text("Roman Urdu") }
                    )
                }

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it; setupError = null },
                    label = { Text(if (language == AppLanguage.UR_ROMAN) "Pura Naam" else "Full Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("onboarding_name_input")
                )

                PkrAmountTextField(
                    value = salaryInput,
                    onValueChange = { salaryInput = it; setupError = null },
                    label = if (language == AppLanguage.UR_ROMAN) "Mahana Tankhwa (Optional)" else "Monthly Salary (PKR, Optional)"
                )

                Column {
                    Text(
                        text = if (language == AppLanguage.UR_ROMAN) {
                            "Tankhwa Ki Tareekh: Har mahinay ki $salaryDay tareekh"
                        } else {
                            "Salary Payment Date: Day $salaryDay of every month"
                        },
                        style = MaterialTheme.typography.labelLarge
                    )
                    Slider(
                        value = salaryDay.toFloat(),
                        onValueChange = { salaryDay = it.roundToInt().coerceIn(1, 31) },
                        valueRange = 1f..31f,
                        steps = 29
                    )
                }

                PkrAmountTextField(
                    value = savingsTargetInput,
                    onValueChange = { savingsTargetInput = it; setupError = null },
                    label = if (language == AppLanguage.UR_ROMAN) "Mahana Bachat Target (Optional)" else "Monthly Savings Target (PKR, Optional)"
                )

                PkrAmountTextField(
                    value = openingBalanceInput,
                    onValueChange = { openingBalanceInput = it; setupError = null },
                    label = if (language == AppLanguage.UR_ROMAN) "Maujooda Cash / Bank Balance (Optional)" else "Current Opening Balance (PKR, Optional)"
                )

                if (setupError != null) {
                    Text(
                        text = setupError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(Modifier.height(6.dp))

                Button(
                    onClick = {
                        val parsedSalary = if (salaryInput.isBlank()) 0L else MoneyFormatter.parseRupeesToPaisa(salaryInput)
                        val parsedTarget = if (savingsTargetInput.isBlank()) 0L else MoneyFormatter.parseRupeesToPaisa(savingsTargetInput)
                        val parsedOpening = if (openingBalanceInput.isBlank()) 0L else MoneyFormatter.parseRupeesToPaisa(openingBalanceInput)
                        if (parsedSalary == null || parsedTarget == null || parsedOpening == null) {
                            setupError = if (language == AppLanguage.UR_ROMAN) {
                                "Barah-e-karam PKR raqam mein sirf durust numbers likhein."
                            } else {
                                "Please enter valid numeric PKR amounts in optional fields."
                            }
                        } else {
                            setupError = null
                            onCompleteSetup(
                                fullName,
                                parsedSalary,
                                salaryDay,
                                language,
                                parsedTarget,
                                parsedOpening
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("onboarding_save_button")
                ) {
                    Text(strings.saveAndContinue)
                }

                OutlinedButton(
                    onClick = {
                        onCompleteSetup(
                            fullName,
                            0L,
                            1,
                            language,
                            0L,
                            0L
                        )
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("onboarding_skip_setup")
                ) {
                    Text(strings.skipForNow)
                }
            }
        }
    }
}
