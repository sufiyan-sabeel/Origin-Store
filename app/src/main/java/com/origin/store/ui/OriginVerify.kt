package com.origin.store.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.origin.store.R
import com.origin.store.data.AppItem
import com.origin.store.platform.ApkInsights
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.security.MessageDigest

/**
 * Origin Verify.
 *
 * The point of this screen is to say precisely what was checked and what was not.
 * A file can be intact and correctly signed and still be something you should not
 * install, so nothing here is allowed to read as "safe".
 */
object VerifyDigest {
    /** SHA-256 of a file on disk, computed off the main thread. Null when it cannot be read. */
    suspend fun sha256(file: File?): String? {
        if (file == null || !file.isFile) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val md = MessageDigest.getInstance("SHA-256")
                file.inputStream().use { input ->
                    val buf = ByteArray(256 * 1024)
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        md.update(buf, 0, n)
                    }
                }
                md.digest().joinToString("") { b -> "%02x".format(b) }
            }.getOrNull()
        }
    }

    /** Groups a hex digest in fours so a fingerprint can be compared by eye. */
    fun group(digest: String): String = digest.chunked(4).joinToString(" ")
}

/**
 * The verification report card. [file] is the APK this report was read from; when it is
 * gone (the user cleared the download) the hash line says so instead of guessing.
 */
@Composable
fun OriginVerifyCard(app: AppItem, report: ApkInsights.Report, file: File?) {
    val cs = MaterialTheme.colorScheme
    val ty = MaterialTheme.typography
    val clip = LocalClipboardManager.current
    val ctx = LocalContext.current
    var digest by remember(file?.absolutePath) { mutableStateOf<String?>(null) }
    var hashing by remember(file?.absolutePath) { mutableStateOf(file != null) }

    LaunchedEffect(file?.absolutePath) {
        if (file == null) { hashing = false; return@LaunchedEffect }
        digest = VerifyDigest.sha256(file)
        hashing = false
    }

    // What each line actually proves. Kept next to the data it describes, not in a help page.
    val rows = listOf(
        Triple(
            stringResource(R.string.verify_integrity),
            if (hashing) stringResource(R.string.verify_hashing)
            else digest?.let { VerifyDigest.group(it) } ?: stringResource(R.string.verify_hash_unavailable),
            stringResource(R.string.verify_integrity_note)
        ),
        Triple(
            stringResource(R.string.verify_signature),
            report.signer?.let { VerifyDigest.group(it) } ?: stringResource(R.string.verify_unsigned),
            stringResource(R.string.verify_signature_note)
        ),
        Triple(
            stringResource(R.string.verify_metadata),
            stringResource(R.string.verify_metadata_value, app.packageName.orEmpty().ifEmpty { "?" }, report.minSdk, report.targetSdk),
            stringResource(R.string.verify_metadata_note)
        ),
        Triple(
            stringResource(R.string.verify_threat_intel),
            stringResource(R.string.verify_threat_intel_value),
            stringResource(R.string.verify_threat_intel_note)
        ),
    )

    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Sym.VerifiedFilled, null, Modifier.size(18.dp), tint = cs.primary)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.verify_title), style = ty.labelLarge, color = cs.primary)
        }
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), color = cs.surfaceContainerHigh) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                rows.forEach { (label, value, note) ->
                    Column(Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(label, style = ty.bodyMedium, modifier = Modifier.weight(1f))
                            if (value.length > 16) TextButton({ clip.setText(AnnotatedString(value.replace(" ", ""))) }) {
                                Text(stringResource(R.string.verify_copy), style = ty.labelSmall)
                            }
                        }
                        Text(
                            value,
                            style = ty.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = if (value == stringResource(R.string.verify_hash_unavailable) || value == stringResource(R.string.verify_unsigned)) cs.error else cs.onSurface,
                        )
                        Text(note, style = ty.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
                    }
                }
            }
        }
        Text(
            stringResource(R.string.verify_footer),
            style = ty.bodySmall,
            color = cs.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, top = 8.dp).fillMaxWidth(),
        )
        if (report.debugSigned) {
            Text(
                stringResource(R.string.verify_debug_signed),
                style = ty.bodySmall,
                color = cs.error,
                modifier = Modifier.padding(start = 4.dp, top = 6.dp).background(cs.errorContainer, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}
