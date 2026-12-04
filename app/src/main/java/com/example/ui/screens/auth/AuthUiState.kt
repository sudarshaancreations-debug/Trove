package com.example.ui.screens.auth

import androidx.annotation.StringRes
import com.example.R

enum class AuthMode {
    LOGIN,
    REGISTER
}

enum class AuthErrorCategory {
    NETWORK,
    NO_CREDENTIAL,
    ACCOUNT_DISABLED,
    CONFIGURATION,
    GENERIC
}

data class AuthErrorState(
    val category: AuthErrorCategory,
    @StringRes val titleRes: Int,
    @StringRes val messageRes: Int,
    val detailHint: String? = null
) {
    companion object {
        fun network() = AuthErrorState(
            category = AuthErrorCategory.NETWORK,
            titleRes = R.string.auth_err_title_network,
            messageRes = R.string.auth_err_msg_network
        )

        fun noCredential() = AuthErrorState(
            category = AuthErrorCategory.NO_CREDENTIAL,
            titleRes = R.string.auth_err_title_no_credential,
            messageRes = R.string.auth_err_msg_no_credential
        )

        fun accountDisabled() = AuthErrorState(
            category = AuthErrorCategory.ACCOUNT_DISABLED,
            titleRes = R.string.auth_err_title_disabled,
            messageRes = R.string.auth_err_msg_disabled
        )

        fun configuration() = AuthErrorState(
            category = AuthErrorCategory.CONFIGURATION,
            titleRes = R.string.auth_err_title_config,
            messageRes = R.string.auth_err_msg_config
        )

        fun generic(detailHint: String? = null) = AuthErrorState(
            category = AuthErrorCategory.GENERIC,
            titleRes = R.string.auth_err_title_generic,
            messageRes = R.string.auth_err_msg_generic,
            detailHint = detailHint
        )
    }
}

/**
 * Validated profile draft captured during Registration before Firebase Auth Google Sign-In
 * and applied to the user's Firestore profile upon account initialization.
 */
data class RegistrationProfileDraft(
    val displayName: String,
    val currency: String,
    val monthlyIncome: Double,
    val monthlyBudgetLimit: Double,
    val aiTone: String
)

data class RegistrationFormState(
    val fullName: String = "",
    val currency: String = "INR",
    val monthlyIncomeText: String = "60000",
    val monthlyBudgetText: String = "20000",
    val aiTone: String = "BALANCED",
    val acceptedTerms: Boolean = false,
    @StringRes val fullNameErrorRes: Int? = null,
    @StringRes val monthlyIncomeErrorRes: Int? = null,
    @StringRes val monthlyBudgetErrorRes: Int? = null,
    @StringRes val termsErrorRes: Int? = null,
    val hasAttemptedSubmit: Boolean = false
) {
    val hasAnyValidationError: Boolean
        get() = fullNameErrorRes != null ||
            monthlyIncomeErrorRes != null ||
            monthlyBudgetErrorRes != null ||
            termsErrorRes != null
}

data class RegistrationValidationResult(
    val updatedState: RegistrationFormState,
    val draft: RegistrationProfileDraft?
)

object AuthValidator {
    val supportedCurrencies = listOf("INR", "USD", "EUR", "GBP")
    val supportedAiTones = listOf(
        "BALANCED" to "Balanced",
        "STRICT_SAVER" to "Strict Saver",
        "EXPLORER" to "Explorer"
    )

    private const val MAX_MONETARY_AMOUNT = 100_000_000.0
    private val validNamePattern = Regex("^[\\p{L}\\p{N} .,'\\-]+$")

    fun currencySymbol(code: String): String = when (code) {
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> "₹"
    }

    @StringRes
    fun validateFullName(raw: String): Int? {
        val trimmed = raw.trim()
        return when {
            trimmed.isEmpty() -> R.string.auth_error_name_required
            trimmed.length < 2 -> R.string.auth_error_name_short
            trimmed.length > 80 -> R.string.auth_error_name_long
            !validNamePattern.matches(trimmed) -> R.string.auth_error_name_invalid_chars
            else -> null
        }
    }

    @StringRes
    fun validateMonthlyIncome(raw: String): Int? {
        val cleaned = raw.trim().replace(",", "")
        if (cleaned.isEmpty()) return R.string.auth_error_income_required
        val parsed = cleaned.toDoubleOrNull()
        return when {
            parsed == null || parsed.isNaN() || parsed.isInfinite() || parsed <= 0.0 ->
                R.string.auth_error_income_invalid
            parsed > MAX_MONETARY_AMOUNT -> R.string.auth_error_income_max
            else -> null
        }
    }

    @StringRes
    fun validateMonthlyBudget(rawBudget: String, rawIncome: String): Int? {
        val cleanedBudget = rawBudget.trim().replace(",", "")
        if (cleanedBudget.isEmpty()) return R.string.auth_error_budget_required
        val budget = cleanedBudget.toDoubleOrNull()
        if (budget == null || budget.isNaN() || budget.isInfinite() || budget <= 0.0) {
            return R.string.auth_error_budget_invalid
        }
        val income = rawIncome.trim().replace(",", "").toDoubleOrNull()
        if (income != null && income > 0.0 && budget > income) {
            return R.string.auth_error_budget_exceeds_income
        }
        if (budget > MAX_MONETARY_AMOUNT) {
            return R.string.auth_error_budget_invalid
        }
        return null
    }

    fun validateRegistrationForm(state: RegistrationFormState): RegistrationValidationResult {
        val nameErr = validateFullName(state.fullName)
        val incomeErr = validateMonthlyIncome(state.monthlyIncomeText)
        val budgetErr = validateMonthlyBudget(state.monthlyBudgetText, state.monthlyIncomeText)
        val termsErr = if (!state.acceptedTerms) R.string.auth_error_terms_required else null

        val validated = state.copy(
            fullNameErrorRes = nameErr,
            monthlyIncomeErrorRes = incomeErr,
            monthlyBudgetErrorRes = budgetErr,
            termsErrorRes = termsErr,
            hasAttemptedSubmit = true
        )

        if (validated.hasAnyValidationError) {
            return RegistrationValidationResult(updatedState = validated, draft = null)
        }

        val income = state.monthlyIncomeText.trim().replace(",", "").toDouble()
            .coerceIn(1.0, MAX_MONETARY_AMOUNT)
        val budget = state.monthlyBudgetText.trim().replace(",", "").toDouble()
            .coerceIn(1.0, income)
        val safeCurrency = state.currency.takeIf { it in supportedCurrencies } ?: "INR"
        val safeTone = state.aiTone.takeIf { tone -> supportedAiTones.any { it.first == tone } } ?: "BALANCED"

        return RegistrationValidationResult(
            updatedState = validated,
            draft = RegistrationProfileDraft(
                displayName = state.fullName.trim().take(80),
                currency = safeCurrency,
                monthlyIncome = income,
                monthlyBudgetLimit = budget,
                aiTone = safeTone
            )
        )
    }
}
