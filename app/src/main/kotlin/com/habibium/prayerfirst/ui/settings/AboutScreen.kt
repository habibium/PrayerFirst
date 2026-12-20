package com.habibium.prayerfirst.ui.settings

import androidx.annotation.RawRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.habibium.prayerfirst.R
import com.habibium.prayerfirst.ui.common.NavigationRow
import com.habibium.prayerfirst.ui.common.RowIcon
import com.habibium.prayerfirst.ui.common.segmentedShapes
import com.habibium.prayerfirst.ui.preview.PreviewTheme
import com.habibium.prayerfirst.ui.preview.ScreenPreviews
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val PrayTimesUrl = "https://praytimes.org"
private const val GeoNamesUrl = "https://www.geonames.org"
private const val GoogleSansFlexUrl = "https://github.com/googlefonts/googlesans-flex"
private const val MaterialSymbolsUrl = "https://github.com/google/material-design-icons"

@Composable
fun AboutScreen(onBack: () -> Unit) {
  val context = LocalContext.current
  val version = remember(context) {
    runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
  }
  AboutContent(version = version, onBack = onBack)
}

@Composable
fun AboutContent(version: String, onBack: () -> Unit) {
  val uriHandler = LocalUriHandler.current
  var showFontLicense by rememberSaveable { mutableStateOf(false) }

  SettingsScaffold(title = stringResource(R.string.about_title), onBack = onBack) {
    item(key = "header") {
      Column(
        modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Box(
          modifier = Modifier.size(112.dp).background(MaterialTheme.colorScheme.primaryContainer, MaterialShapes.Cookie9Sided.toShape()),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            painter = painterResource(R.drawable.ic_launcher_monochrome),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.size(104.dp),
          )
        }
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
        if (version.isNotEmpty()) {
          Text(
            text = stringResource(R.string.about_version, version),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
    settingsSection("credits", R.string.about_section_credits) {
      NavigationRow(
        title = stringResource(R.string.about_prayer_times),
        summary = stringResource(R.string.about_prayer_times_credit),
        icon = R.drawable.ic_schedule,
        onClick = { uriHandler.openUri(PrayTimesUrl) },
        shapes = segmentedShapes(0, 2),
        trailing = { RowIcon(R.drawable.ic_open_in_new) },
      )
      NavigationRow(
        title = stringResource(R.string.about_city_data),
        summary = stringResource(R.string.about_city_data_credit),
        icon = R.drawable.ic_public,
        onClick = { uriHandler.openUri(GeoNamesUrl) },
        shapes = segmentedShapes(1, 2),
        trailing = { RowIcon(R.drawable.ic_open_in_new) },
      )
    }
    settingsSection("licenses", R.string.about_section_licenses) {
      NavigationRow(
        title = stringResource(R.string.about_font),
        summary = stringResource(R.string.about_font_license),
        icon = R.drawable.ic_description,
        onClick = { showFontLicense = true },
        shapes = segmentedShapes(0, 2),
      )
      NavigationRow(
        title = stringResource(R.string.about_icons),
        summary = stringResource(R.string.about_icons_license),
        icon = R.drawable.ic_description,
        onClick = { uriHandler.openUri(MaterialSymbolsUrl) },
        shapes = segmentedShapes(1, 2),
        trailing = { RowIcon(R.drawable.ic_open_in_new) },
      )
    }
  }

  if (showFontLicense) {
    LicenseDialog(
      title = stringResource(R.string.about_font),
      license = R.raw.license_google_sans_flex,
      onOpenSource = { uriHandler.openUri(GoogleSansFlexUrl) },
      onDismiss = { showFontLicense = false },
    )
  }
}

@Composable
private fun LicenseDialog(title: String, @RawRes license: Int, onOpenSource: () -> Unit, onDismiss: () -> Unit) {
  val resources = LocalResources.current
  val text by produceState("", license) {
    value = withContext(Dispatchers.IO) {
      resources.openRawResource(license).bufferedReader().use { it.readText() }
    }
  }
  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(title) },
    text = {
      Text(
        text = text,
        style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
        modifier = Modifier.verticalScroll(rememberScrollState()),
      )
    },
    dismissButton = { TextButton(onClick = onOpenSource) { Text(stringResource(R.string.about_view_source)) } },
    confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_done)) } },
  )
}

@ScreenPreviews
@Composable
private fun AboutPreview() {
  PreviewTheme { AboutContent(version = "0.1.0", onBack = {}) }
}
