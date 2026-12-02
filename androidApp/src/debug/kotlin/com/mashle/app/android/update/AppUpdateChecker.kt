package com.mashle.app.android.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

private const val GITHUB_LATEST_RELEASE_API =
    "https://api.github.com/repos/AlissonJr98/Mashle/releases/latest"
private const val EXPECTED_APK_NAME = "Mashle-debug.apk"

private data class AvailableUpdate(
    val tagName: String,
    val versionName: String,
    val downloadUrl: String,
    val notes: String
)

/**
 * Pop-up automático de atualização exclusivo para builds de TESTE (debug).
 *
 * Ao abrir o app, consulta a API pública de Releases do GitHub e, se houver uma versão
 * mais nova do que a instalada, exibe um diálogo permitindo baixar e instalar o novo APK
 * com um toque. Nenhum dado do usuário é enviado na consulta.
 */
@Composable
fun DebugUpdateDialog() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var availableUpdate by remember { mutableStateOf<AvailableUpdate?>(null) }
    var isDownloading by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val currentVersionName = remember(context) {
        runCatching {
            val info = context.packageManager.getPackageInfo(context.packageName, 0)
            info.versionName ?: "0.0.0"
        }.getOrDefault("0.0.0")
    }

    LaunchedEffect(Unit) {
        availableUpdate = checkLatestRelease(currentVersionName)
    }

    val update = availableUpdate ?: return

    AlertDialog(
        onDismissRequest = {
            if (!isDownloading) {
                availableUpdate = null
            }
        },
        title = { Text(text = "Atualização disponível!") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Nova versão ${update.tagName} disponível (sua versão atual: v$currentVersionName).",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (update.notes.isNotBlank()) {
                    Text(
                        text = update.notes.take(260),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Baixando atualização... ${(downloadProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                errorMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isDownloading,
                onClick = {
                    if (!context.packageManager.canRequestPackageInstalls()) {
                        errorMessage = "Autorize \"Instalar apps desconhecidos\" para o Mashle e toque novamente em Atualizar."
                        val intent = Intent(
                            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                            Uri.parse("package:${context.packageName}")
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        context.startActivity(intent)
                        return@TextButton
                    }

                    errorMessage = null
                    isDownloading = true
                    downloadProgress = 0f

                    scope.launch {
                        val apkFile = downloadApk(
                            context = context,
                            urlString = update.downloadUrl,
                            onProgress = { progress -> downloadProgress = progress }
                        )
                        isDownloading = false
                        if (apkFile != null) {
                            launchApkInstaller(context, apkFile)
                            availableUpdate = null
                        } else {
                            errorMessage = "Não foi possível baixar a atualização. Verifique sua conexão e tente novamente."
                        }
                    }
                }
            ) {
                Text(text = if (isDownloading) "Baixando..." else "Atualizar agora")
            }
        },
        dismissButton = {
            if (!isDownloading) {
                TextButton(onClick = { availableUpdate = null }) {
                    Text(text = "Depois")
                }
            }
        }
    )
}

private suspend fun checkLatestRelease(currentVersionName: String): AvailableUpdate? =
    withContext(Dispatchers.IO) {
        runCatching {
            val connection = (URL(GITHUB_LATEST_RELEASE_API).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8_000
                readTimeout = 8_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Mashle-Debug-Updater")
            }

            try {
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching null
                val body = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(body)
                val tagName = json.optString("tag_name", "")
                val releaseVersion = extractSemver(tagName) ?: return@runCatching null

                if (!isNewerVersion(remote = releaseVersion, current = currentVersionName)) {
                    return@runCatching null
                }

                val assets = json.optJSONArray("assets") ?: return@runCatching null
                var apkUrl: String? = null
                for (i in 0 until assets.length()) {
                    val asset = assets.getJSONObject(i)
                    if (asset.optString("name") == EXPECTED_APK_NAME) {
                        val candidate = asset.optString("browser_download_url")
                        if (isTrustedGitHubUrl(candidate)) {
                            apkUrl = candidate
                        }
                        break
                    }
                }

                val validUrl = apkUrl ?: return@runCatching null
                val notes = json.optString("body", "").trim()

                AvailableUpdate(
                    tagName = tagName,
                    versionName = releaseVersion,
                    downloadUrl = validUrl,
                    notes = notes
                )
            } finally {
                connection.disconnect()
            }
        }.getOrNull()
    }

private suspend fun downloadApk(
    context: Context,
    urlString: String,
    onProgress: (Float) -> Unit
): File? = withContext(Dispatchers.IO) {
    runCatching {
        if (!isTrustedGitHubUrl(urlString)) return@runCatching null

        val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
        val targetFile = File(updatesDir, EXPECTED_APK_NAME)
        if (targetFile.exists()) targetFile.delete()

        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = true
            connectTimeout = 15_000
            readTimeout = 30_000
            setRequestProperty("User-Agent", "Mashle-Debug-Updater")
        }

        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            val totalBytes = connection.contentLengthLong.coerceAtLeast(1L)
            var downloadedBytes = 0L

            connection.inputStream.use { input ->
                targetFile.outputStream().use { output ->
                    val buffer = ByteArray(8 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloadedBytes += read
                        val progress = (downloadedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
                        withContext(Dispatchers.Main) {
                            onProgress(progress)
                        }
                    }
                }
            }
            targetFile
        } finally {
            connection.disconnect()
        }
    }.getOrNull()
}

private fun launchApkInstaller(context: Context, apkFile: File) {
    val apkUri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.update.fileprovider",
        apkFile
    )
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(apkUri, "application/vnd.android.package-archive")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(intent)
}

private fun isTrustedGitHubUrl(url: String): Boolean =
    url.startsWith("https://github.com/AlissonJr98/Mashle/") ||
        url.startsWith("https://objects.githubusercontent.com/")

private fun extractSemver(raw: String): String? =
    Regex("""(\d+\.\d+\.\d+)""").find(raw)?.groupValues?.getOrNull(1)

private fun isNewerVersion(remote: String, current: String): Boolean {
    val remoteParts = remote.split(".").map { it.toIntOrNull() ?: 0 }
    val currentParts = (extractSemver(current) ?: "0.0.0").split(".").map { it.toIntOrNull() ?: 0 }
    val maxLen = maxOf(remoteParts.size, currentParts.size)
    for (i in 0 until maxLen) {
        val r = remoteParts.getOrElse(i) { 0 }
        val c = currentParts.getOrElse(i) { 0 }
        if (r != c) return r > c
    }
    return false
}
