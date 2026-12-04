package com.example.ui.screens.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.PorcelainCard
import com.example.ui.theme.LocalTroveColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RegistrationContent(
    formState: RegistrationFormState,
    isLoading: Boolean,
    authError: AuthErrorState?,
    onFormChange: (RegistrationFormState) -> Unit,
    onSubmitRegistration: () -> Unit,
    onDismissError: () -> Unit,
    onSwitchToLogin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tc = LocalTroveColors.current
    val focusManager = LocalFocusManager.current
    val currencySymbol = AuthValidator.currencySymbol(formState.currency)

    BackHandler(enabled = !isLoading) {
        onSwitchToLogin()
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = tc.card,
        unfocusedContainerColor = tc.card,
        errorContainerColor = tc.card,
        focusedBorderColor = tc.accentPrimary,
        unfocusedBorderColor = tc.border,
        errorBorderColor = tc.alert,
        focusedLabelColor = tc.accentPrimary,
        unfocusedLabelColor = tc.inkMuted,
        errorLabelColor = tc.alert,
        cursorColor = tc.accentPrimary,
        focusedTextColor = tc.inkPrimary,
        unfocusedTextColor = tc.inkPrimary
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PorcelainCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = stringResource(R.string.auth_register_heading),
                style = MaterialTheme.typography.headlineSmall,
                color = tc.inkPrimary,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.auth_register_subheading),
                style = MaterialTheme.typography.bodySmall,
                color = tc.inkMuted
            )

            // Firebase Auth / Credential Manager Error Banner
            if (authError != null) {
                Spacer(Modifier.height(12.dp))
                AuthErrorBanner(
                    errorState = authError,
                    onRetry = onSubmitRegistration,
                    onDismiss = onDismissError
                )
            }

            // Form Validation Summary Banner
            AnimatedVisibility(visible = formState.hasAttemptedSubmit && formState.hasAnyValidationError) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = tc.alertSoft,
                    border = BorderStroke(1.dp, tc.alert.copy(alpha = 0.3f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("register_validation_banner")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = tc.alert,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.auth_register_validation_summary),
                            style = MaterialTheme.typography.bodySmall,
                            color = tc.alert,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // 1. Full Name Field
            OutlinedTextField(
                value = formState.fullName,
                onValueChange = { updated ->
                    val sanitized = updated.replace("\n", "").take(80)
                    onFormChange(
                        formState.copy(
                            fullName = sanitized,
                            fullNameErrorRes = if (formState.hasAttemptedSubmit || formState.fullNameErrorRes != null) {
                                AuthValidator.validateFullName(sanitized)
                            } else null
                        )
                    )
                },
                label = { Text(stringResource(R.string.auth_register_name_label)) },
                placeholder = { Text(stringResource(R.string.auth_register_name_placeholder)) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Badge,
                        contentDescription = null,
                        tint = if (formState.fullNameErrorRes != null) tc.alert else tc.inkMuted
                    )
                },
                isError = formState.fullNameErrorRes != null,
                supportingText = formState.fullNameErrorRes?.let { errRes ->
                    {
                        Text(
                            text = stringResource(errRes),
                            color = tc.alert,
                            modifier = Modifier.testTag("register_name_error")
                        )
                    }
                },
                singleLine = true,
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_name_input")
            )

            Spacer(Modifier.height(10.dp))

            // 2. Preferred Currency Chips
            Text(
                text = stringResource(R.string.auth_register_currency_label),
                style = MaterialTheme.typography.labelLarge,
                color = tc.inkPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AuthValidator.supportedCurrencies.forEach { code ->
                    val selected = formState.currency == code
                    FilterChip(
                        selected = selected,
                        enabled = !isLoading,
                        onClick = { onFormChange(formState.copy(currency = code)) },
                        label = {
                            Text(
                                text = "$code (${AuthValidator.currencySymbol(code)})",
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tc.accentPrimary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = tc.surface,
                            labelColor = tc.inkPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("register_currency_$code")
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            // 3. Monthly Income Field
            OutlinedTextField(
                value = formState.monthlyIncomeText,
                onValueChange = { updated ->
                    val filtered = updated.filter { it.isDigit() || it == '.' || it == ',' }.take(14)
                    onFormChange(
                        formState.copy(
                            monthlyIncomeText = filtered,
                            monthlyIncomeErrorRes = if (formState.hasAttemptedSubmit || formState.monthlyIncomeErrorRes != null) {
                                AuthValidator.validateMonthlyIncome(filtered)
                            } else null,
                            monthlyBudgetErrorRes = if (formState.hasAttemptedSubmit || formState.monthlyBudgetErrorRes != null) {
                                AuthValidator.validateMonthlyBudget(formState.monthlyBudgetText, filtered)
                            } else null
                        )
                    )
                },
                label = { Text(stringResource(R.string.auth_register_income_label)) },
                placeholder = { Text(stringResource(R.string.auth_register_income_placeholder)) },
                prefix = { Text("$currencySymbol ", color = tc.inkPrimary, fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.AccountBalanceWallet,
                        contentDescription = null,
                        tint = if (formState.monthlyIncomeErrorRes != null) tc.alert else tc.inkMuted
                    )
                },
                isError = formState.monthlyIncomeErrorRes != null,
                supportingText = formState.monthlyIncomeErrorRes?.let { errRes ->
                    {
                        Text(
                            text = stringResource(errRes),
                            color = tc.alert,
                            modifier = Modifier.testTag("register_income_error")
                        )
                    }
                },
                singleLine = true,
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                keyboardActions = KeyboardActions(
                    onNext = { focusManager.moveFocus(FocusDirection.Down) }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_income_input")
            )

            Spacer(Modifier.height(10.dp))

            // 4. Monthly Lifestyle Budget Limit Field
            OutlinedTextField(
                value = formState.monthlyBudgetText,
                onValueChange = { updated ->
                    val filtered = updated.filter { it.isDigit() || it == '.' || it == ',' }.take(14)
                    onFormChange(
                        formState.copy(
                            monthlyBudgetText = filtered,
                            monthlyBudgetErrorRes = if (formState.hasAttemptedSubmit || formState.monthlyBudgetErrorRes != null) {
                                AuthValidator.validateMonthlyBudget(filtered, formState.monthlyIncomeText)
                            } else null
                        )
                    )
                },
                label = { Text(stringResource(R.string.auth_register_budget_label)) },
                placeholder = { Text(stringResource(R.string.auth_register_budget_placeholder)) },
                prefix = { Text("$currencySymbol ", color = tc.inkPrimary, fontWeight = FontWeight.SemiBold) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Savings,
                        contentDescription = null,
                        tint = if (formState.monthlyBudgetErrorRes != null) tc.alert else tc.inkMuted
                    )
                },
                isError = formState.monthlyBudgetErrorRes != null,
                supportingText = formState.monthlyBudgetErrorRes?.let { errRes ->
                    {
                        Text(
                            text = stringResource(errRes),
                            color = tc.alert,
                            modifier = Modifier.testTag("register_budget_error")
                        )
                    }
                },
                singleLine = true,
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                colors = fieldColors,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = { focusManager.clearFocus() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("register_budget_input")
            )

            Spacer(Modifier.height(10.dp))

            // 5. AI Spending Style Chips
            Text(
                text = stringResource(R.string.auth_register_tone_label),
                style = MaterialTheme.typography.labelLarge,
                color = tc.inkPrimary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                AuthValidator.supportedAiTones.forEach { (key, label) ->
                    val selected = formState.aiTone == key
                    FilterChip(
                        selected = selected,
                        enabled = !isLoading,
                        onClick = { onFormChange(formState.copy(aiTone = key)) },
                        label = {
                            Text(
                                text = label,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = tc.accentPrimary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = tc.surface,
                            labelColor = tc.inkPrimary
                        ),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("register_tone_$key")
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // 6. Privacy & Account Terms Acknowledgement
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (formState.termsErrorRes != null) tc.alertSoft else tc.surface,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (formState.termsErrorRes != null) tc.alert else tc.border
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        enabled = !isLoading,
                        role = Role.Checkbox
                    ) {
                        val nextChecked = !formState.acceptedTerms
                        onFormChange(
                            formState.copy(
                                acceptedTerms = nextChecked,
                                termsErrorRes = if (nextChecked) null else R.string.auth_error_terms_required
                            )
                        )
                    }
                    .testTag("register_terms_checkbox")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp)
                ) {
                    Checkbox(
                        checked = formState.acceptedTerms,
                        onCheckedChange = { checked ->
                            onFormChange(
                                formState.copy(
                                    acceptedTerms = checked,
                                    termsErrorRes = if (checked) null else R.string.auth_error_terms_required
                                )
                            )
                        },
                        enabled = !isLoading,
                        colors = CheckboxDefaults.colors(
                            checkedColor = tc.accentPrimary,
                            uncheckedColor = if (formState.termsErrorRes != null) tc.alert else tc.inkMuted
                        ),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    )
                    Text(
                        text = stringResource(R.string.auth_register_terms_text),
                        style = MaterialTheme.typography.bodySmall,
                        color = tc.inkPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (formState.termsErrorRes != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = stringResource(formState.termsErrorRes),
                    style = MaterialTheme.typography.labelSmall,
                    color = tc.alert,
                    modifier = Modifier
                        .padding(start = 8.dp)
                        .testTag("register_terms_error")
                )
            }

            Spacer(Modifier.height(16.dp))

            // Submit Registration & Authenticate with Firebase Auth (Google Sign-In)
            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSubmitRegistration()
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = tc.lemon,
                    contentColor = tc.lemonInk
                ),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .testTag("register_submit_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = tc.lemonInk,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.auth_register_loading),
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
                        text = stringResource(R.string.auth_register_cta),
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
                    text = stringResource(R.string.auth_register_switch_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = tc.inkMuted
                )
                TextButton(
                    onClick = onSwitchToLogin,
                    enabled = !isLoading,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("go_to_login_button")
                ) {
                    Text(
                        text = stringResource(R.string.auth_register_switch_action),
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
