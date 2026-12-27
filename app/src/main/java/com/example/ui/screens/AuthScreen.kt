package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AlternateEmail
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.PendingPhoneSignup
import com.example.auth.attemptAutoSignIn
import com.example.auth.normalizeE164Phone
import com.example.auth.onGoogleSignInClicked
import com.example.auth.sendPhoneOtp
import com.example.auth.verifyPhoneOtp
import com.example.ui.components.PulseGradientButton
import com.example.ui.components.ReelMediaImage
import com.example.ui.theme.PulseAmber
import com.example.ui.theme.PulseCoral
import com.example.ui.theme.PulseMint
import com.google.firebase.auth.PhoneAuthProvider
import kotlinx.coroutines.delay

private val QuickCountryCodes = listOf("+91", "+1", "+44", "+971")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var isSignUpMode by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var handle by remember { mutableStateOf("") }
    var countryCode by remember { mutableStateOf("+91") }
    var phoneDigits by remember { mutableStateOf("") }
    var otpCode by remember { mutableStateOf("") }
    var verificationId by remember { mutableStateOf<String?>(null) }
    var resendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
    var resendSeconds by remember { mutableIntStateOf(0) }
    var pendingFormattedPhone by remember { mutableStateOf("") }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var infoMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = { /* Stay on interactive sign-in screen */ }
        )
    }

    LaunchedEffect(resendSeconds) {
        if (resendSeconds > 0) {
            delay(1000L)
            resendSeconds -= 1
        }
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = PulseCoral,
        unfocusedBorderColor = Color(0xFF34344E),
        focusedLabelColor = PulseAmber,
        unfocusedLabelColor = Color(0xFF9C9CB8),
        cursorColor = PulseCoral,
        focusedContainerColor = Color(0xFF10101A),
        unfocusedContainerColor = Color(0xFF10101A)
    )

    val triggerSendOtp: (Boolean) -> Unit = { isResend ->
        errorMessage = null
        infoMessage = null
        val normalized = normalizeE164Phone(countryCode, phoneDigits)
        if (normalized == null) {
            errorMessage = "Enter a valid phone number with country code (e.g. +91 9876543210)."
        } else if (isSignUpMode && fullName.trim().isEmpty()) {
            errorMessage = "Please enter your name to create your creator profile."
        } else {
            if (isSignUpMode) {
                PendingPhoneSignup.set(fullName, handle)
            } else {
                PendingPhoneSignup.consume()
            }
            isLoading = true
            sendPhoneOtp(
                context = context,
                phoneNumberE164 = normalized,
                scope = scope,
                resendToken = if (isResend) resendToken else null,
                onCodeSent = { verId, token ->
                    isLoading = false
                    verificationId = verId
                    resendToken = token
                    pendingFormattedPhone = normalized
                    resendSeconds = 60
                    infoMessage = "6-digit OTP sent via SMS to $normalized"
                },
                onAutoSignedIn = {
                    isLoading = false
                    onAuthSuccess()
                },
                onError = { msg ->
                    isLoading = false
                    errorMessage = msg
                }
            )
        }
    }

    val triggerVerifyOtp: () -> Unit = {
        val verId = verificationId
        if (verId.isNullOrBlank()) {
            errorMessage = "Please request an OTP first."
        } else {
            isLoading = true
            errorMessage = null
            infoMessage = null
            verifyPhoneOtp(
                verificationId = verId,
                smsCode = otpCode,
                scope = scope,
                onAuthSuccess = {
                    isLoading = false
                    onAuthSuccess()
                },
                onError = { msg ->
                    isLoading = false
                    errorMessage = msg
                }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090910))
    ) {
        ReelMediaImage(
            coverKey = "hero",
            contentDescription = "ReelPulse creator studio backdrop",
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 11f)
                .align(Alignment.TopCenter)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x44090910),
                            Color(0xCC090910),
                            Color(0xFF090910),
                            Color(0xFF090910)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .widthIn(max = 500.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Brand Header
            Column(modifier = Modifier.padding(top = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(Brush.linearGradient(listOf(PulseCoral, PulseAmber))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "ReelPulse logo",
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                        Text(
                            text = "CREATOR STUDIO",
                            style = MaterialTheme.typography.labelSmall,
                            color = PulseAmber
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                Text(
                    text = stringResource(R.string.auth_headline),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.auth_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFB5B5CE)
                )
                Spacer(Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FeatureChip(Icons.Rounded.MonetizationOn, "Creator Fund")
                    FeatureChip(Icons.Rounded.AutoAwesome, "VIP Subs")
                    FeatureChip(Icons.Rounded.Bolt, "Live Pulse")
                    FeatureChip(Icons.Rounded.NotificationsActive, "Alerts")
                }
            }

            Spacer(Modifier.height(20.dp))

            // Main Phone Auth Card
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xE6141422),
                border = BorderStroke(1.dp, Color(0xFF2B2B42)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    // Instant 1-Tap Login (No OTP required)
                    PulseGradientButton(
                        text = stringResource(R.string.sign_in_google_instant),
                        icon = Icons.Rounded.Login,
                        onClick = {
                            if (isLoading) return@PulseGradientButton
                            isLoading = true
                            errorMessage = null
                            infoMessage = null
                            PendingPhoneSignup.consume()
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                    errorMessage = "Sign-in cancelled. Tap above to choose an account."
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("google_sign_in_button")
                    )

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Instant 1-tap login • No OTP required",
                        style = MaterialTheme.typography.labelSmall,
                        color = PulseMint,
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )

                    Spacer(Modifier.height(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF2B2B42))
                        Text(
                            text = "OR PHONE NUMBER (OTP)",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF7D7D98),
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        HorizontalDivider(modifier = Modifier.weight(1f), color = Color(0xFF2B2B42))
                    }
                    Spacer(Modifier.height(12.dp))

                    // Sign In / Sign Up Segmented Toggle
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFF0D0D16),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AuthModeTab(
                                label = stringResource(R.string.auth_tab_sign_in),
                                selected = !isSignUpMode,
                                onClick = {
                                    isSignUpMode = false
                                    verificationId = null
                                    otpCode = ""
                                    errorMessage = null
                                    infoMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_tab_sign_in")
                            )
                            AuthModeTab(
                                label = stringResource(R.string.auth_tab_sign_up),
                                selected = isSignUpMode,
                                onClick = {
                                    isSignUpMode = true
                                    verificationId = null
                                    otpCode = ""
                                    errorMessage = null
                                    infoMessage = null
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("auth_tab_sign_up")
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    AnimatedContent(
                        targetState = verificationId != null,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "phone_auth_step"
                    ) { otpStep ->
                        if (!otpStep) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                if (isSignUpMode) {
                                    OutlinedTextField(
                                        value = fullName,
                                        onValueChange = { fullName = it.take(60) },
                                        label = { Text("Full Name") },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Person,
                                                contentDescription = null,
                                                tint = PulseAmber
                                            )
                                        },
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("signup_name_input")
                                    )
                                    OutlinedTextField(
                                        value = handle,
                                        onValueChange = { handle = it.take(32) },
                                        label = { Text("Creator Handle (optional)") },
                                        placeholder = { Text("@yourhandle", color = Color(0xFF6B6B88)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.AlternateEmail,
                                                contentDescription = null,
                                                tint = PulseAmber
                                            )
                                        },
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("signup_handle_input")
                                    )
                                }

                                // Quick country code chips
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    QuickCountryCodes.forEach { code ->
                                        val selected = countryCode == code
                                        Surface(
                                            shape = RoundedCornerShape(999.dp),
                                            color = if (selected) PulseCoral.copy(alpha = 0.25f) else Color(0xFF1A1A2C),
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) PulseCoral else Color(0xFF2F2F48)
                                            ),
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { countryCode = code }
                                                .testTag("country_code_${code.removePrefix("+")}")
                                        ) {
                                            Text(
                                                text = code,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (selected) Color.White else Color(0xFFB5B5CE),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = countryCode,
                                        onValueChange = { raw ->
                                            val digits = raw.filter { it.isDigit() }.take(4)
                                            countryCode = if (digits.isEmpty()) "+" else "+$digits"
                                        },
                                        label = { Text("Code") },
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Next
                                        ),
                                        modifier = Modifier
                                            .width(86.dp)
                                            .testTag("country_code_input")
                                    )
                                    OutlinedTextField(
                                        value = phoneDigits,
                                        onValueChange = { raw ->
                                            phoneDigits = raw.filter { it.isDigit() }.take(12)
                                        },
                                        label = { Text("Phone Number") },
                                        placeholder = { Text("9876543210", color = Color(0xFF6B6B88)) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Phone,
                                                contentDescription = null,
                                                tint = PulseCoral
                                            )
                                        },
                                        singleLine = true,
                                        colors = fieldColors,
                                        shape = RoundedCornerShape(14.dp),
                                        keyboardOptions = KeyboardOptions(
                                            keyboardType = KeyboardType.Phone,
                                            imeAction = ImeAction.Done
                                        ),
                                        keyboardActions = KeyboardActions(onDone = { triggerSendOtp(false) }),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("phone_number_input")
                                    )
                                }

                                if (isLoading) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = PulseCoral,
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 3.dp
                                        )
                                    }
                                } else {
                                    PulseGradientButton(
                                        text = if (isSignUpMode) "Send Sign-Up OTP" else stringResource(R.string.auth_send_otp),
                                        icon = Icons.Rounded.Sms,
                                        onClick = { triggerSendOtp(false) },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("send_otp_button")
                                    )
                                }
                            }
                        } else {
                            // Step 2: 6-digit OTP Verification
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "OTP sent to $pendingFormattedPhone",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    TextButton(
                                        onClick = {
                                            verificationId = null
                                            otpCode = ""
                                            errorMessage = null
                                            infoMessage = null
                                        },
                                        modifier = Modifier.testTag("change_phone_button")
                                    ) {
                                        Text(
                                            text = stringResource(R.string.auth_change_number),
                                            color = PulseAmber,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = otpCode,
                                    onValueChange = { raw ->
                                        otpCode = raw.filter { it.isDigit() }.take(6)
                                    },
                                    label = { Text("6-Digit OTP Code") },
                                    placeholder = { Text("••••••", color = Color(0xFF6B6B88)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = PulseMint
                                        )
                                    },
                                    singleLine = true,
                                    colors = fieldColors,
                                    shape = RoundedCornerShape(14.dp),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Number,
                                        imeAction = ImeAction.Done
                                    ),
                                    keyboardActions = KeyboardActions(onDone = { triggerVerifyOtp() }),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("otp_code_input")
                                )

                                if (isLoading) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator(
                                            color = PulseCoral,
                                            modifier = Modifier.size(28.dp),
                                            strokeWidth = 3.dp
                                        )
                                    }
                                } else {
                                    PulseGradientButton(
                                        text = stringResource(R.string.auth_verify_otp),
                                        icon = Icons.Rounded.CheckCircle,
                                        onClick = triggerVerifyOtp,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("verify_otp_button")
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TextButton(
                                        enabled = resendSeconds == 0 && !isLoading,
                                        onClick = { triggerSendOtp(true) },
                                        modifier = Modifier.testTag("resend_otp_button")
                                    ) {
                                        Text(
                                            text = if (resendSeconds > 0) {
                                                "Resend OTP in ${resendSeconds}s"
                                            } else {
                                                stringResource(R.string.auth_resend_otp)
                                            },
                                            color = if (resendSeconds > 0) Color(0xFF7D7D98) else PulseAmber
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!infoMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = Color(0x2610B981),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = infoMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF86EFAC),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            color = Color(0x33EF4444),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFFFB4B4),
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = "Secured by Firebase Phone OTP & Google Sign-In",
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF7D7D98),
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }
}

@Composable
private fun AuthModeTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = if (selected) PulseCoral else Color.Transparent,
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Color.White else Color(0xFF9C9CB8)
            )
        }
    }
}

@Composable
private fun FeatureChip(icon: ImageVector, label: String) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = Color(0x22FFFFFF)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PulseAmber,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White
            )
        }
    }
}

