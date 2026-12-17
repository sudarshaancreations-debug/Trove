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
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

private const val DEMO_USERNAME = "test@saveyo.local"
private const val DEMO_PASSWORD = "saveyo-demo-123"

private enum class DemoTab(val label: String) { Home("Home"), Collections("Collections"), Spending("Spending"), Profile("Profile") }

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
        Text("SAVEYO", style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold)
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
    var tab by remember { mutableStateOf(DemoTab.Home) }
    var url by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var result by remember { mutableStateOf<DemoAnalysis?>(null) }
    var savedCount by remember { mutableStateOf(0) }

    androidx.compose.material3.Scaffold(bottomBar = {
        NavigationBar { DemoTab.entries.forEach { item ->
            NavigationBarItem(tab == item, { tab = item }, icon = { androidx.compose.material3.Icon(item.icon(), item.label) }, label = { Text(item.label) })
        } }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(20.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Saveyo demo workspace", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            when (tab) {
                DemoTab.Home -> {
                    Text("Your local demo dashboard.")
                    Text("Saved analyses: $savedCount", style = MaterialTheme.typography.titleLarge)
                    Button(onClick = { tab = DemoTab.Collections }, Modifier.fillMaxWidth()) { Text("View collections") }
                    Button(onClick = { tab = DemoTab.Spending }, Modifier.fillMaxWidth()) { Text("View spending") }
                }
                DemoTab.Collections -> {
                    Text("Collections", style = MaterialTheme.typography.titleLarge)
                    result?.let { analysis -> DemoResultCard(analysis) } ?: Text("Analyze a link from Home to create a collection.")
                    TextButton(onClick = { tab = DemoTab.Home }) { Text("Add another link") }
                }
                DemoTab.Spending -> {
                    Text("Safe to spend", style = MaterialTheme.typography.titleLarge)
                    DemoSummary("Monthly demo budget", "₹20,000")
                    DemoSummary("Spent", "₹0")
                    Text("Real expense sync is enabled after Firebase setup.")
                }
                DemoTab.Profile -> {
                    Text("Profile", style = MaterialTheme.typography.titleLarge)
                    Text("Demo account: $DEMO_USERNAME")
                    Text("This local account does not upload data.")
                }
            }
            if (tab == DemoTab.Home) {
                Text("Paste an Instagram link and its caption or notes. A URL alone cannot reveal restricted reel contents.")
                OutlinedTextField(url, { url = it }, Modifier.fillMaxWidth(), label = { Text("Instagram reel or post URL") })
                OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), minLines = 5, label = { Text("Caption / notes / ingredients") })
                Button(onClick = { result = analyzeDemo(url, notes); savedCount++ }, enabled = url.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text("Analyze and organize") }
                result?.let { DemoResultCard(it) }
            }
        }
    }
}

private fun DemoTab.icon() = when (this) {
    DemoTab.Home -> Icons.Default.Home
    DemoTab.Collections -> Icons.Default.CollectionsBookmark
    DemoTab.Spending -> Icons.Default.AccountBalanceWallet
    DemoTab.Profile -> Icons.Default.Person
}

@Composable private fun DemoSummary(label: String, value: String) { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp)) { Text(label); Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold) } } }

@Composable private fun DemoResultCard(analysis: DemoAnalysis) { Card(Modifier.fillMaxWidth()) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { Text("Collection: ${analysis.collection}", style = MaterialTheme.typography.titleLarge); Text("Status: ${analysis.status}"); if (analysis.ingredients.isNotEmpty()) { Text("Ingredients", fontWeight = FontWeight.Bold); analysis.ingredients.forEach { Text("• $it") } }; Text(analysis.message) } } }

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
