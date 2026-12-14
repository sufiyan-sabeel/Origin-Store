package com.origin.store.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.origin.store.R
import com.origin.store.data.Net
import com.origin.store.data.json
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Release flow.
 *
 * Reads a project's own release history from GitHub and shows the shape of it: how often it
 * ships, when the last release landed, and how many times each asset has been downloaded.
 * Nothing is cached into the catalog and nothing is invented: if GitHub does not answer, the
 * section says so instead of showing an empty timeline.
 */
@Serializable
internal data class GhAsset(val name: String = "", val size: Long = 0, val download_count: Int = 0)

@Serializable
internal data class GhRelease(
    val tag_name: String = "",
    val name: String = "",
    val published_at: String? = null,
    val prerelease: Boolean = false,
    val draft: Boolean = false,
    val assets: List<GhAsset> = emptyList(),
)

internal object ReleaseFlow {
    /** Newest first, drafts dropped. Null means "could not read it", which differs from "no releases". */
    suspend fun load(repo: String, token: String = ""): List<GhRelease>? = withContext(Dispatchers.IO) {
        runCatching {
            val headers = if (token.isNotEmpty()) mapOf("Authorization" to "Bearer $token") else emptyMap()
            val raw = Net.text("https://api.github.com/repos/$repo/releases?per_page=10", headers, noStore = true)
            json.decodeFromString(ListSerializer(GhRelease.serializer()), raw).filter { !it.draft }
        }.getOrNull()
    }

    fun downloads(r: GhRelease): Long = r.assets.sumOf { it.download_count.toLong() }

    /** 1234 -> 1.2k, so a timeline row stays on one line. */
    fun compact(n: Long): String = when {
        n >= 1_000_000 -> String.format(Locale.US, "%.1fM", n / 1_000_000.0)
        n >= 1_000 -> String.format(Locale.US, "%.1fk", n / 1_000.0)
        else -> n.toString()
    }

    fun date(iso: String?): String {
        if (iso.isNullOrBlank()) return ""
        return runCatching {
            val inFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
            val outFmt = SimpleDateFormat("d MMM yyyy", Locale.US)
            inFmt.parse(iso)?.let { outFmt.format(it) }.orEmpty()
        }.getOrDefault(iso.take(10))
    }
}

private sealed interface FlowState {
    data object Loading : FlowState
    data object Failed : FlowState
    data object Empty : FlowState
    data class Loaded(val releases: List<GhRelease>) : FlowState
}

/** One card in the app's facts pane. Callers only pass a repo they know exists. */
@Composable
fun ReleaseFlowSection(repo: String) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    var state by remember(repo) { mutableStateOf<FlowState>(FlowState.Loading) }

    LaunchedEffect(repo) {
        state = FlowState.Loading
        val list = ReleaseFlow.load(repo)
        state = when {
            list == null -> FlowState.Failed
            list.isEmpty() -> FlowState.Empty
            else -> FlowState.Loaded(list)
        }
    }

    Column(Modifier.padding(horizontal = 16.dp).padding(top = 20.dp)) {
        SectionTitle(stringResource(R.string.flow_title))
        Surface(Modifier.fillMaxWidth().padding(top = 8.dp), shape = RoundedCornerShape(24.dp), color = cs.surfaceContainer) {
            Column(Modifier.padding(16.dp)) {
                when (val s = state) {
                    FlowState.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                        LoadingIndicator(Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.flow_loading), style = ty.bodyMedium, color = cs.onSurfaceVariant)
                    }

                    FlowState.Failed -> Text(
                        stringResource(R.string.flow_unavailable),
                        style = ty.bodyMedium, color = cs.onSurfaceVariant,
                    )

                    FlowState.Empty -> Text(
                        stringResource(R.string.flow_no_releases),
                        style = ty.bodyMedium, color = cs.onSurfaceVariant,
                    )

                    is FlowState.Loaded -> {
                        val releases = s.releases
                        val total = releases.sumOf { ReleaseFlow.downloads(it) }
                        val newest = releases.first()
                        Text(stringResource(R.string.flow_summary, releases.size, ReleaseFlow.compact(total)), style = ty.titleMedium)
                        Text(stringResource(R.string.flow_latest, newest.tag_name, ReleaseFlow.date(newest.published_at)), style = ty.bodySmall, color = cs.onSurfaceVariant)
                        Spacer(Modifier.size(14.dp))
                        val shown = releases.take(5)
                        shown.forEachIndexed { i, r ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                                // Timeline rail: a dot per release, a line down to the next one
                                Column(Modifier.width(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(Modifier.size(9.dp).background(if (i == 0) cs.primary else cs.outline, CircleShape))
                                    if (i < shown.size - 1) Box(Modifier.size(width = 2.dp, height = 30.dp).background(cs.outlineVariant))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.fillMaxWidth().padding(bottom = if (i < shown.size - 1) 10.dp else 0.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(r.tag_name, style = ty.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (r.prerelease) {
                                            Spacer(Modifier.width(6.dp))
                                            Text(stringResource(R.string.flow_prerelease), style = ty.labelSmall, color = cs.tertiary)
                                        }
                                        Spacer(Modifier.weight(1f))
                                        Text(ReleaseFlow.date(r.published_at), style = ty.bodySmall, color = cs.onSurfaceVariant)
                                    }
                                    Text(stringResource(R.string.flow_row_meta, r.assets.size, ReleaseFlow.compact(ReleaseFlow.downloads(r))),
                                        style = ty.bodySmall, color = cs.onSurfaceVariant)
                                }
                            }
                        }
                        Text(stringResource(R.string.flow_footer), style = ty.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
                    }
                }
            }
        }
    }
}
