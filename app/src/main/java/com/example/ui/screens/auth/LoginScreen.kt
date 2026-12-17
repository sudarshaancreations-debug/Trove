package com.example.ui.screens.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PorcelainCard
import com.example.ui.theme.LocalTroveColors
import kotlinx.coroutines.launch

private data class OnboardingSlide(
    val icon: ImageVector,
    val badge: String,
    val title: String,
    val subtitle: String
)

@Composable
fun AuthErrorBanner(
    errorState: AuthErrorState?,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    AnimatedVisibility(visible = errorState != null, modifier = modifier) {
        if (errorState != null) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = tc.alertSoft,
                border = BorderStroke(1.dp, tc.alert.copy(alpha = 0.35f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("auth_error_banner")
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = stringResource(errorState.titleRes),
                            tint = tc.alert,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(errorState.titleRes),
                                style = MaterialTheme.typography.titleSmall,
                                color = tc.alert,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = stringResource(errorState.messageRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = tc.inkPrimary
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("auth_error_dismiss_button")
                        ) {
                            Text(
                                text = stringResource(R.string.auth_err_dismiss),
                                color = tc.inkMuted
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("auth_error_retry_button")
                        ) {
                            Text(
                                text = stringResource(R.string.auth_err_retry),
                                color = tc.alert,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LoginContent(
    isLoading: Boolean,
    isCheckingAutoSignIn: Boolean,
    authError: AuthErrorState?,
    onGoogleSignInClick: () -> Unit,
    onDismissError: () -> Unit,
    onSwitchToRegister: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    val scope = rememberCoroutineScope()

    val slides = remember {
        listOf(
            OnboardingSlide(
                icon = Icons.Filled.Explore,
                badge = "01 · Capture Anything",
                title = "Save & Auto-Organize Inspiration",
                subtitle = "Import social reels, photos, audio notes, PDFs, recipes, and travel places. Gemini extracts entities and sorts them into smart collections."
            ),
            OnboardingSlide(
                icon = Icons.Filled.CalendarMonth,
                badge = "02 · AI Plan Studio",
                title = "Turn Saved Ideas into Action",
                subtitle = "Generate budget-aware trips, shopping lists, meal plans, and routines from your saved items — and schedule them with conflict checks."
            ),
            OnboardingSlide(
                icon = Icons.Filled.AccountBalanceWallet,
                badge = "03 · Smart Spending",
                title = "Safe-to-Spend & Instant Card Deals",
                subtitle = "Track planned vs. actual expenses, run AI contingency checks, and compare instant bank card discounts — never sharing card numbers or CVV."
            )
        )
    }
    val pagerState = rememberPagerState(pageCount = { slides.size })

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Botanical Editorial Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(196.dp)
                .clip(RoundedCornerShape(28.dp))
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_botanical_hero_1795963329988),
                contentDescription = "Saveyo botanical editorial illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                tc.canvas.copy(alpha = 0.94f),
                                tc.canvas.copy(alpha = 0.56f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Text(
                        text = "Your AI\nLifestyle &\nSpending Hub",
                        style = MaterialTheme.typography.headlineLarge,
                        color = tc.inkPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Turn saved reels, recipes & trips into budget-smart plans.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkMuted,
                        modifier = Modifier.fillMaxWidth(0.66f)
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // Interactive 3-Slide Onboarding Carousel
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("onboarding_pager")
        ) { page ->
            val slide = slides[page]
            PorcelainCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tc.accentSoft)
                    ) {
                        Icon(
                            imageVector = slide.icon,
                            contentDescription = null,
                            tint = tc.accentPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = slide.badge,
                            style = MaterialTheme.typography.labelSmall,
                            color = tc.accentPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = tc.inkPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = slide.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        // Carousel Indicators + Next Control
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(slides.size) { index ->
                    val active = pagerState.currentPage == index
                    val dotColor by animateColorAsState(
                        targetValue = if (active) tc.accentPrimary else tc.border,
                        label = "onboarding_dot_color"
                    )
                    Box(
                        modifier = Modifier
                            .height(8.dp)
                            .width(if (active) 24.dp else 8.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            }
                    )
                }
            }
            if (pagerState.currentPage < slides.lastIndex) {
                TextButton(
                    onClick = {
                        scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("onboarding_next_button")
                ) {
                    Text("Next →", color = tc.accentPrimary, fontWeight = FontWeight.SemiBold)
                }
            } else {
                Text(
                    text = "Ready to start",
                    style = MaterialTheme.typography.labelMedium,
                    color = tc.success,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Dedicated Sign In Card
        PorcelainCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.auth_login_heading),
                style = MaterialTheme.typography.headlineSmall,
                color = tc.inkPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.auth_login_subheading),
                style = MaterialTheme.typography.bodySmall,
                color = tc.inkMuted
            )

            if (authError != null) {
                Spacer(Modifier.height(12.dp))
                AuthErrorBanner(
                    errorState = authError,
                    onRetry = onGoogleSignInClick,
                    onDismiss = onDismissError
                )
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onGoogleSignInClick,
                enabled = !isLoading && !isCheckingAutoSignIn,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tc.lemon,
                    contentColor = tc.lemonInk
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading || isCheckingAutoSignIn) {
                    CircularProgressIndicator(
                        color = tc.lemonInk,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(
                            if (isCheckingAutoSignIn) R.string.auth_checking_session else R.string.auth_login_loading
                        ),
                        style = MaterialTheme.typography.labelLarge
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.auth_login_cta),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.auth_login_switch_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )
                TextButton(
                    onClick = onSwitchToRegister,
                    enabled = !isLoading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("go_to_register_button")
                ) {
                    Text(
                        text = stringResource(R.string.auth_login_switch_action),
                        style = MaterialTheme.typography.labelLarge,
                        color = tc.accentPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = tc.inkMuted,
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.auth_login_security_note),
                style = MaterialTheme.typography.labelSmall,
                color = tc.inkMuted,
                textAlign = TextAlign.Center
            )
        }
    }
}
