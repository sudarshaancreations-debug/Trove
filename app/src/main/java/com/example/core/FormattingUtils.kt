package com.example.core

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.CalendarContract
import android.widget.Toast
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

private val indianLocale: Locale = Locale.forLanguageTag("en-IN")

fun formatInr(amount: Double, currencyCode: String = "INR"): String {
    val formatter = NumberFormat.getNumberInstance(indianLocale).apply {
        maximumFractionDigits = 0
        minimumFractionDigits = 0
    }
    val rounded = amount.roundToLong()
    val prefix = when (currencyCode.uppercase(Locale.US)) {
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        else -> "₹"
    }
    return if (rounded < 0) "-$prefix${formatter.format(-rounded)}" else "$prefix${formatter.format(rounded)}"
}

fun formatShortDate(epochMillis: Long): String {
    if (epochMillis <= 0L) return "Today"
    val sdf = SimpleDateFormat("dd MMM", Locale.getDefault())
    return sdf.format(Date(epochMillis))
}

fun formatIsoDate(epochMillis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return sdf.format(Date(epochMillis))
}

fun openInGoogleMaps(context: Context, query: String) {
    if (query.isBlank()) return
    val encoded = Uri.encode(query)
    val geoUri = Uri.parse("geo:0,0?q=$encoded")
    val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        context.startActivity(mapIntent)
    } catch (_: Exception) {
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$encoded")
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        } catch (_: Exception) {
            Toast.makeText(context, "Unable to open Maps for $query", Toast.LENGTH_SHORT).show()
        }
    }
}

fun openDirectionsInGoogleMaps(context: Context, destination: String) {
    if (destination.isBlank()) return
    val encoded = Uri.encode(destination)
    val navUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$encoded")
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, navUri))
    } catch (_: Exception) {
        openInGoogleMaps(context, destination)
    }
}

fun openExternalUrl(context: Context, url: String) {
    if (url.isBlank()) return
    val normalized = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(normalized)))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
    }
}

fun exportToExternalCalendar(
    context: Context,
    title: String,
    location: String,
    description: String,
    startMillis: Long
) {
    val intent = Intent(Intent.ACTION_INSERT).apply {
        data = CalendarContract.Events.CONTENT_URI
        putExtra(CalendarContract.Events.TITLE, title)
        putExtra(CalendarContract.Events.EVENT_LOCATION, location)
        putExtra(CalendarContract.Events.DESCRIPTION, description)
        putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
        putExtra(CalendarContract.EXTRA_EVENT_END_TIME, startMillis + 2 * 60 * 60 * 1000L)
    }
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No calendar app available on this device", Toast.LENGTH_SHORT).show()
    }
}

fun shareExportedData(context: Context, title: String, content: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, content)
    }
    try {
        context.startActivity(Intent.createChooser(shareIntent, "Export Saveyo Data"))
    } catch (_: Exception) {
        Toast.makeText(context, "Unable to share exported data", Toast.LENGTH_SHORT).show()
    }
}
