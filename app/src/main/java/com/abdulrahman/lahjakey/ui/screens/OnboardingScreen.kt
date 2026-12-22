package com.abdulrahman.lahjakey.ui.screens

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.abdulrahman.lahjakey.AppContainer
import com.abdulrahman.lahjakey.data.preferences.UserPreferences
import com.abdulrahman.lahjakey.domain.model.ConnectionTestResult
import com.abdulrahman.lahjakey.ui.localization.LocalAppStrings
import com.abdulrahman.lahjakey.ui.theme.LocalKeyboardPalette
import kotlinx.coroutines.launch

@Composable
fun OnboardingScreen(
    container: AppContainer,
    prefs: UserPreferences,
    onFinish: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = LocalAppStrings.current
    val palette = LocalKeyboardPalette.current
    val ar = strings.isArabic

    var step by remember { mutableIntStateOf(0) }
    var isEnabled by remember { mutableStateOf(isLahjaImeEnabled(context)) }
    var isSelected by remember { mutableStateOf(isLahjaImeSelected(context)) }

    var apiKeyInput by remember { mutableStateOf("") }
    var isTesting by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<ConnectionTestResult?>(null) }
    var testPadText by remember { mutableStateOf("") }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isEnabled = isLahjaImeEnabled(context)
                isSelected = isLahjaImeSelected(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val totalSteps = 5
    val progress = (step + 1).toFloat() / totalSteps.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Keyboard, null, tint = palette.onAccent)
                    }
                    Column {
                        Text(
                            text = strings.appDisplayName,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (ar) "الخطوة ${step + 1} من $totalSteps" else "Step ${step + 1} of $totalSteps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(onClick = {
                    scope.launch {
                        container.preferencesRepository.setOnboardingCompleted(true)
                        onFinish()
                    }
                }) {
                    Text(if (ar) "تخطي" else "Skip")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
        }

        AnimatedContent(
            targetState = step,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 18.dp),
            label = "onboarding_step"
        ) { currentStep ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (currentStep) {
                    0 -> StepCard(
                        icon = Icons.Rounded.Language,
                        title = if (ar) "1. تفعيل كيبورد لهجة كي" else "1. Enable LahjaKey",
                        description = if (ar) {
                            "افتح إعدادات لوحات المفاتيح في أندرويد وفعّل خيار «لهجة كي / LahjaKey» للتمكن من استخدامه في جميع التطبيقات."
                        } else {
                            "Open Android Input Method settings and toggle on LahjaKey so it can be used across all your apps."
                        }
                    ) {
                        StatusPill(
                            active = isEnabled,
                            activeText = if (ar) "تم التفعيل بنجاح" else "Enabled",
                            inactiveText = if (ar) "غير مفعّل بعد" else "Not enabled yet"
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (ar) "فتح إعدادات لوحة المفاتيح" else "Open Keyboard Settings")
                        }
                    }

                    1 -> StepCard(
                        icon = Icons.Rounded.TouchApp,
                        title = if (ar) "2. اختيار لهجة كي كلوحة افتراضية" else "2. Select LahjaKey",
                        description = if (ar) {
                            "اختر «لهجة كي» من نافذة تبديل لوحات المفاتيح ليظهر فوراً عند الكتابة."
                        } else {
                            "Choose LahjaKey from the system input method picker so it becomes your active keyboard."
                        }
                    ) {
                        StatusPill(
                            active = isSelected,
                            activeText = if (ar) "الكيبورد المختار حالياً" else "Active keyboard",
                            inactiveText = if (ar) "لم يتم اختياره بعد" else "Not selected yet"
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                                imm?.showInputMethodPicker()
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (ar) "اختيار لوحة المفاتيح" else "Pick Input Method")
                        }
                    }

                    2 -> StepCard(
                        icon = Icons.Rounded.Key,
                        title = if (ar) "3. مفتاح Gemini API (مشفّر محلياً)" else "3. Gemini API Key (Encrypted)",
                        description = if (ar) {
                            "أدخل مفتاح Google AI Studio الخاص بك. يُحفظ مشفّراً باستخدام Android Keystore (AES-GCM) على جهازك فقط ولا يُرسل لأي طرف ثالث."
                        } else {
                            "Enter your Google AI Studio API key. It is encrypted locally with Android Keystore AES-GCM and never shared or logged."
                        }
                    ) {
                        if (prefs.hasApiKey) {
                            StatusPill(
                                active = true,
                                activeText = if (ar) "يوجد مفتاح محفوظ ومشفّر" else "Encrypted key saved",
                                inactiveText = ""
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        OutlinedTextField(
                            value = apiKeyInput,
                            onValueChange = { apiKeyInput = it },
                            label = { Text(if (ar) "مفتاح Gemini API" else "Gemini API Key") },
                            placeholder = { Text("AIza...") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        isTesting = true
                                        testResult = null
                                        if (apiKeyInput.isNotBlank()) {
                                            container.preferencesRepository.saveApiKey(apiKeyInput)
                                        }
                                        testResult = container.conversionRepository.testConnection(
                                            apiKeyOverride = apiKeyInput.takeIf { it.isNotBlank() }
                                        )
                                        isTesting = false
                                    }
                                },
                                enabled = !isTesting && (apiKeyInput.isNotBlank() || prefs.hasApiKey),
                                modifier = Modifier.weight(1f)
                            ) {
                                if (isTesting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                } else {
                                    Text(if (ar) "حفظ واختبار الاتصال" else "Save & Test")
                                }
                            }
                        }
                        testResult?.let { result ->
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (result.success) palette.success.copy(alpha = 0.14f) else palette.dangerContainer)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = if (ar) result.arabicMessage else result.englishMessage,
                                    color = if (result.success) palette.success else palette.danger,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    3 -> StepCard(
                        icon = Icons.Rounded.BatteryChargingFull,
                        title = if (ar) "4. نصيحة البطارية (Honor MagicOS وأجهزة أندرويد)" else "4. Battery Tip (Honor MagicOS & OEMs)",
                        description = if (ar) {
                            "لضمان عدم توقف لهجة كي في الخلفية على أجهزة Honor وHuawei وXiaomi وSamsung، يُفضّل ضبط البطارية على «إدارة يدوية / غير مقيد»."
                        } else {
                            "On Honor MagicOS, Huawei, Xiaomi, or Samsung devices, allow unrestricted background activity so the keyboard stays instant."
                        }
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TipBullet(
                                if (ar) "Honor MagicOS: الإعدادات ← التطبيقات ← تشغيل التطبيقات ← لهجة كي ← تشغيل يدوي (تشغيل تلقائي + عمل بالخلفية)."
                                else "Honor MagicOS: Settings → Apps → App Launch → LahjaKey → Manage Manually."
                            )
                            TipBullet(
                                if (ar) "أندرويد 16: يمكنك ترك تحسين البطارية «غير مقيد» لضمان استجابة لحظية عند فتح الكيبورد."
                                else "Android 16: Set Battery usage to Unrestricted for instant cold start."
                            )
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (ar) "فتح إعدادات البطارية" else "Open Battery Settings")
                            }
                        }
                    }

                    4 -> StepCard(
                        icon = Icons.Rounded.RocketLaunch,
                        title = if (ar) "5. جاهز! جرّب الكيبورد هنا" else "5. Ready! Try the Keyboard",
                        description = if (ar) {
                            "اضغط داخل الحقل أدناه واكتب جملة مثل «كيف حالك؟»، ثم اضغط زر «عراقي» أو «مصري» من شريط اللهجات داخل الكيبورد!"
                        } else {
                            "Tap inside the test box below, type a sentence like «كيف حالك؟», and tap a dialect chip right on the keyboard bar!"
                        }
                    ) {
                        OutlinedTextField(
                            value = testPadText,
                            onValueChange = { testPadText = it },
                            label = { Text(if (ar) "مساحة تجربة مباشرة" else "Live Test Pad") },
                            placeholder = { Text(if (ar) "اكتب هنا وجرّب التحويل أو /email" else "Type here or test /email") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (step > 0) {
                OutlinedButton(
                    onClick = { step-- },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (ar) "السابق" else "Back")
                }
            }
            Button(
                onClick = {
                    if (step < totalSteps - 1) {
                        step++
                    } else {
                        scope.launch {
                            container.preferencesRepository.setOnboardingCompleted(true)
                            onFinish()
                        }
                    }
                },
                modifier = Modifier.weight(1.4f)
            ) {
                Text(
                    if (step < totalSteps - 1) {
                        if (ar) "التالي" else "Next"
                    } else {
                        if (ar) "ابدأ الاستخدام" else "Get Started"
                    }
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun StepCard(
    icon: ImageVector,
    title: String,
    description: String,
    content: @Composable () -> Unit
) {
    val palette = LocalKeyboardPalette.current
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(0.8.dp, palette.keyBorder, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(palette.accentSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = palette.accent, modifier = Modifier.size(26.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            content()
        }
    }
}

@Composable
private fun StatusPill(active: Boolean, activeText: String, inactiveText: String) {
    val palette = LocalKeyboardPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) palette.success.copy(alpha = 0.16f) else palette.chipSurface)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = if (active) palette.success else palette.keyHintText,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = if (active) activeText else inactiveText,
            color = if (active) palette.success else palette.keyHintText,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TipBullet(text: String) {
    val palette = LocalKeyboardPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(palette.chipSurface)
            .padding(12.dp)
    ) {
        Text(
            text = "• $text",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun isLahjaImeEnabled(context: Context): Boolean {
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager ?: return false
    return imm.enabledInputMethodList.any { it.packageName == context.packageName }
}

private fun isLahjaImeSelected(context: Context): Boolean {
    val defaultIme = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
    return defaultIme?.startsWith("${context.packageName}/") == true
}
