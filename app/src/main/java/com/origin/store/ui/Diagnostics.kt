package com.origin.store.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.origin.store.R
import com.origin.store.data.DiagListing

/**
 * Developer Diagnostics.
 *
 * The numbers come from diagnostics/report.json in the data repository, which resolves every
 * listing against its own source. This screen reports what that file says, including the listings
 * that are not downloadable and the reason given for each, rather than only counting successes.
 */
@Composable
fun DiagnosticsDialog(vm: MainViewModel, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    val report = vm.diag
    var filter by remember { mutableStateOf("all") }
    var open by remember { mutableStateOf<DiagListing?>(null) }

    LaunchedEffect(Unit) { if (vm.diag == null) vm.loadDiagnostics() }

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = cs.surface) {
            Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.diag_title), style = ty.headlineSmallEmphasized)
                        Text(
                            if (vm.diagLoading) stringResource(R.string.diag_loading)
                            else report?.let { stringResource(R.string.diag_subtitle, it.total, it.mirrorRepos) } ?: stringResource(R.string.diag_unavailable),
                            style = ty.bodySmall, color = cs.onSurfaceVariant,
                        )
                    }
                    IconButton({ vm.loadDiagnostics(force = true); vm.haptic(H.SELECTION) }) { Icon(Sym.Refresh, stringResource(R.string.diag_refresh)) }
                    IconButton(onClose) { Icon(Sym.Close, stringResource(R.string.common_close)) }
                }

                // Repository verification is a separate question from catalog diagnostics: it asks
                // whether the signed index is really F-Droid's, and says which key signed it.
                FdroidVerifyCard(vm)

                if (report != null) {
                    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FILTERS.forEach { (key, labelRes) ->
                            val selected = filter == key
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) cs.secondaryContainer else cs.surfaceContainerHigh,
                                contentColor = if (selected) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.clickable { filter = key; vm.haptic(H.SELECTION) },
                            ) {
                                Text(
                                    "${stringResource(labelRes)} ${countFor(key, report.count("downloadable"), report)}",
                                    Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                    style = ty.labelLarge,
                                )
                            }
                        }
                    }

                    val rows = remember(report, filter) {
                        report.listings.filter { filter == "all" || it.state == filter }
                    }

                    if (rows.isEmpty()) {
                        Text(stringResource(R.string.diag_empty), Modifier.padding(20.dp), style = ty.bodyMedium, color = cs.onSurfaceVariant)
                    } else {
                        LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
                            items(rows, key = { it.id }) { row ->
                                DiagRow(row, expanded = open?.id == row.id, onToggle = { open = if (open?.id == row.id) null else row })
                            }
                        }
                    }
                } else {
                    Text(stringResource(R.string.diag_unavailable), Modifier.padding(20.dp), style = ty.bodyMedium, color = cs.onSurfaceVariant)
                }
            }
        }
    }
}

private val FILTERS = listOf(
    "all" to R.string.diag_filter_all,
    "downloadable" to R.string.diag_filter_downloadable,
    "external-only" to R.string.diag_filter_external,
    "no-releases" to R.string.diag_filter_no_releases,
    "pending" to R.string.diag_filter_pending,
    "invalid" to R.string.diag_filter_errors,
)

private fun countFor(key: String, downloadable: Int, report: com.origin.store.data.DiagReport): Int = when (key) {
    "all" -> report.listings.size
    "invalid" -> report.count("invalid") + report.count("error")
    else -> report.count(key)
}

@Composable
private fun DiagRow(row: DiagListing, expanded: Boolean, onToggle: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    val tone = when (row.state) {
        "downloadable" -> cs.primary
        "external-only", "no-releases" -> cs.tertiary
        "invalid", "error" -> cs.error
        else -> cs.onSurfaceVariant
    }
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp).background(cs.surfaceContainer, RoundedCornerShape(18.dp)).clickable(onClick = onToggle).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).background(tone, RoundedCornerShape(999.dp)))
            Spacer(Modifier.width(10.dp))
            Text(row.name.ifEmpty { row.id }, Modifier.weight(1f), style = ty.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(row.state, style = ty.labelSmall, color = tone, maxLines = 1)
        }
        Text(row.id, style = ty.bodySmall, color = cs.onSurfaceVariant, fontFamily = FontFamily.Monospace, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (expanded) {
            Spacer(Modifier.size(6.dp))
            Text(row.reason, style = ty.bodySmall, color = cs.onSurface)
            if (!row.repo.isNullOrBlank()) {
                Text(stringResource(R.string.diag_source, row.host, row.repo), style = ty.bodySmall, color = cs.onSurfaceVariant, fontFamily = FontFamily.Monospace)
            }
            Text(
                when (row.state) {
                    "downloadable" -> stringResource(R.string.diag_why_downloadable)
                    "external-only" -> stringResource(R.string.diag_why_external)
                    "no-releases" -> stringResource(R.string.diag_why_no_releases)
                    "pending" -> stringResource(R.string.diag_why_pending)
                    "invalid" -> stringResource(R.string.diag_why_invalid)
                    else -> stringResource(R.string.diag_why_error)
                },
                Modifier.padding(top = 6.dp), style = ty.bodySmall, color = cs.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun FdroidVerifyCard(vm: MainViewModel) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    val r = vm.fdroidVerification
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).background(cs.surfaceContainerHigh, RoundedCornerShape(18.dp)).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.diag_fdroid_title), style = ty.titleSmall)
                Text(
                    when {
                        vm.verifyingFdroid -> stringResource(R.string.diag_fdroid_checking)
                        r == null -> stringResource(R.string.diag_fdroid_idle)
                        else -> "${r.status}" + (r.fingerprint?.let { " · " + it.take(16) + "…" } ?: "")
                    },
                    style = ty.bodySmall,
                    color = when {
                        r == null -> cs.onSurfaceVariant
                        r.trusted -> cs.primary
                        else -> cs.error
                    },
                    maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
            }
            TextButton(onClick = { vm.verifyFdroidIndex() }, enabled = !vm.verifyingFdroid) {
                Text(if (r == null) stringResource(R.string.diag_fdroid_verify) else stringResource(R.string.diag_fdroid_reverify))
            }
        }
        r?.let {
            Text(it.detail, style = ty.bodySmall, color = cs.onSurfaceVariant)
            it.subject?.let { s -> Text(s, style = ty.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            if (it.trusted) Text(it.fingerprint.orEmpty(), style = ty.bodySmall, color = cs.primary, fontFamily = FontFamily.Monospace, maxLines = 2)
        }
    }
}
