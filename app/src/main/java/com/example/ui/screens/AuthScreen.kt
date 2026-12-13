package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.firebase.attemptAutoSignIn
import com.example.data.firebase.onGoogleSignInClicked
import com.example.ui.screens.auth.AuthErrorState
import com.example.ui.screens.auth.AuthMode
import com.example.ui.screens.auth.AuthValidator
import com.example.ui.screens.auth.LoginContent
import com.example.ui.screens.auth.RegistrationContent
import com.example.ui.screens.auth.RegistrationFormState
import com.example.ui.screens.auth.RegistrationProfileDraft
import com.example.ui.theme.LocalTroveColors

@Composable
fun AuthScreen(
    onPendingRegistrationDraftChange: (RegistrationProfileDraft?) -> Unit,
    onAuthSuccess: () -> Unit,
    onContinueLocalPreview: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val tc = LocalTroveColors.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var authMode by remember { mutableStateOf(AuthMode.LOGIN) }
    var isLoading by remember { mutableStateOf(false) }
    var isCheckingAutoSignIn by remember { mutableStateOf(true) }
    var authError by remember { mutableStateOf<AuthErrorState?>(null) }
    var registrationForm by remember { mutableStateOf(RegistrationFormState()) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isCheckingAutoSignIn = false
                onPendingRegistrationDraftChange(null)
                onAuthSuccess()
            },
            onUnauthenticated = {
                isCheckingAutoSignIn = false
            },
            scope = scope
        )
    }

    fun launchGoogleAuth(draft: RegistrationProfileDraft?) {
        authError = null
        isLoading = true
        onPendingRegistrationDraftChange(draft)
        onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isLoading = false
                onAuthSuccess()
            },
            onAuthError = { err ->
                isLoading = false
                onPendingRegistrationDraftChange(null)
                authError = err
            },
            scope = scope,
            onAuthCancelled = {
                isLoading = false
                onPendingRegistrationDraftChange(null)
            }
        )
    }

    Box(
        contentAlignment = Alignment.TopCenter,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(tc.canvas, tc.card)
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(4.dp))

            // Brand Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = tc.accentPrimary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.auth_brand_title),
                    style = MaterialTheme.typography.displayMedium,
                    color = tc.inkPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = stringResource(R.string.auth_brand_tagline),
                style = MaterialTheme.typography.bodyMedium,
                color = tc.inkMuted,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(16.dp))

            // Editorial Segmented Mode Switcher: Sign In vs Create Account
            Surface(
                shape = RoundedCornerShape(50),
                color = tc.surface,
                border = BorderStroke(1.dp, tc.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    AuthModePill(
                        label = stringResource(R.string.auth_tab_login),
                        selected = authMode == AuthMode.LOGIN,
                        enabled = !isLoading,
                        onClick = {
                            authError = null
                            authMode = AuthMode.LOGIN
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_mode_login")
                    )
                    AuthModePill(
                        label = stringResource(R.string.auth_tab_register),
                        selected = authMode == AuthMode.REGISTER,
                        enabled = !isLoading,
                        onClick = {
                            authError = null
                            authMode = AuthMode.REGISTER
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("auth_mode_register")
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            AnimatedContent(
                targetState = authMode,
                transitionSpec = {
                    val forward = targetState == AuthMode.REGISTER
                    (fadeIn(tween(220)) + slideInHorizontally(tween(220)) { if (forward) it / 8 else -it / 8 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally(tween(150)) { if (forward) -it / 8 else it / 8 })
                },
                label = "auth_mode_transition"
            ) { mode ->
                when (mode) {
                    AuthMode.LOGIN -> {
                        LoginContent(
                            isLoading = isLoading,
                            isCheckingAutoSignIn = isCheckingAutoSignIn,
                            authError = authError,
                            onGoogleSignInClick = { launchGoogleAuth(draft = null) },
                            onDismissError = { authError = null },
                            onSwitchToRegister = {
                                authError = null
                                authMode = AuthMode.REGISTER
                            }
                        )
                    }

                    AuthMode.REGISTER -> {
                        RegistrationContent(
                            formState = registrationForm,
                            isLoading = isLoading,
                            authError = authError,
                            onFormChange = { updated -> registrationForm = updated },
                            onSubmitRegistration = {
                                val validation = AuthValidator.validateRegistrationForm(registrationForm)
                                registrationForm = validation.updatedState
                                if (validation.draft != null) {
                                    launchGoogleAuth(draft = validation.draft)
                                }
                            },
                            onDismissError = { authError = null },
                            onSwitchToLogin = {
                                authError = null
                                authMode = AuthMode.LOGIN
                            }
                        )
                    }
                }
            }

            if (onContinueLocalPreview != null) {
                Spacer(Modifier.height(10.dp))
                TextButton(
                    onClick = onContinueLocalPreview,
                    enabled = !isLoading,
                    modifier = Modifier.testTag("auth_skip_local_preview")
                ) {
                    Text(
                        text = "Skip to Home (Local Test Preview)",
                        style = MaterialTheme.typography.labelLarge,
                        color = tc.accentPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}

@Composable
private fun AuthModePill(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(50))
            .background(if (selected) tc.accentPrimary else tc.surface)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else tc.inkMuted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
