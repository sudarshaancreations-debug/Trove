package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val DEMO_USERNAME = "test@trove.local"
private const val DEMO_PASSWORD = "trove-demo-123"

@Composable
fun DemoModeScreen() {
    var signedIn by remember { mutableStateOf(false) }
    if (signedIn) {
        DemoWorkspace()
    } else {
        DemoSignIn(onSuccess = { signedIn = true })
    }
}

@Composable
private fun DemoSignIn(onSuccess: () -> Unit) {
    var username by remember { mutableStateOf(DEMO_USERNAME) }
    var password by remember { mutableStateOf(DEMO_PASSWORD) }
    var error by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("TROVE", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
        Text("Local emulator demo mode", style = MaterialTheme.typography.titleLarge)
        Text("Firebase is not configured in this build. Use the test account below to try the core flow locally.")
        OutlinedTextField(username, { username = it }, Modifier.fillMaxWidth(), label = { Text("Username") })
        OutlinedTextField(password, { password = it }, Modifier.fillMaxWidth(), label = { Text("Password") })
        Button(
            onClick = {
                if (username == DEMO_USERNAME && password == DEMO_PASSWORD) onSuccess()
                else error = "Use the demo username and password shown below."
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Sign in to demo") }
        Text("Username: $DEMO_USERNAME", style = MaterialTheme.typography.labelLarge)
        Text("Password: $DEMO_PASSWORD", style = MaterialTheme.typography.labelLarge)
        if (error.isNotBlank()) Text(error, color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun DemoWorkspace() {
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<DemoAnalysis?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Trove demo workspace", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text("Paste an Instagram link and its caption or notes. A URL alone cannot reveal restricted reel contents.")
        OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text("Instagram reel or post URL") })
        OutlinedTextField(
            notes,
            { notes = it },
            Modifier.fillMaxWidth(),
            minLines = 5,
            label = { Text("Caption / notes / ingredients") }
        )
        Button(onClick = { result = analyzeDemo(url, notes) }, enabled = url.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text("Analyze and organize")
        }
        result?.let { analysis ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Collection: ${analysis.collection}", style = MaterialTheme.typography.titleLarge)
                    Text("Status: ${analysis.status}")
                    if (analysis.ingredients.isNotEmpty()) {
                        Text("Ingredients", fontWeight = FontWeight.Bold)
                        analysis.ingredients.forEach { Text("• $it") }
                    }
                    if (analysis.message.isNotBlank()) Text(analysis.message)
                }
            }
        }
    }
}

internal data class DemoAnalysis(
    val collection: String,
    val status: String,
    val ingredients: List<String>,
    val message: String
)

internal fun analyzeDemo(url: String, notes: String): DemoAnalysis {
    val lower = notes.lowercase()
    val collection = when {
        listOf("recipe", "ingredients", "cook", "food", "masala").any(lower::contains) -> "Food & Recipes"
        listOf("trip", "travel", "hotel", "beach", "flight").any(lower::contains) -> "Travel"
        listOf("shirt", "dress", "fashion", "shop").any(lower::contains) -> "Fashion & Shopping"
        else -> "Saved Ideas"
    }
    val ingredientSection = Regex("(?is)ingredients:\\s*(.*?)(?:\\n\\s*steps:|$)")
        .find(notes)?.groupValues?.getOrNull(1).orEmpty()
    val ingredients = ingredientSection
        .split(',', '\n', ';')
        .map(String::trim)
        .filter { it.length in 2..80 }
        .distinct()
    return if (notes.isBlank()) {
        DemoAnalysis(collection, "LIMITED_ACCESS", emptyList(), "The link was saved, but Instagram content could not be inspected. Paste the caption or upload a screenshot for analysis.")
    } else {
        DemoAnalysis(collection, "ANALYZED", ingredients, "Demo analysis used the supplied caption/notes. The original production flow uses Gemini when Firebase AI is configured. URL: $url")
    }
}
