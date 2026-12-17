package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.AnnouncementEntity
import com.example.data.local.RunningTextEntity
import com.example.data.model.MosqueSettings
import com.example.data.model.PrayerTimeSlot
import com.example.data.model.VerifiedPrayerSchedule
import com.example.ui.viewmodel.MasajidunUiState
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.net.BindException
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.URI
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

data class WebTvServerStatus(
    val isRunning: Boolean = false,
    val port: Int = DEFAULT_WEB_TV_PORT,
    val urls: List<String> = emptyList(),
    val errorMessage: String? = null
)

@JsonClass(generateAdapter = true)
internal data class WebStateSnapshotDto(
    val schema: String = "masajidun_tv_state_v1",
    val generatedAtMillis: Long,
    val settings: WebSettingsDto,
    val runningTexts: List<WebTickerDto>,
    val announcements: List<WebAnnouncementDto>,
    val schedule: WebScheduleDto?,
    val prayerSlots: List<WebPrayerSlotDto>,
    val formattedDayName: String,
    val formattedGregorianDate: String,
    val formattedHijriDate: String,
    val formattedHijriArabic: String,
    val nextPrayerName: String?,
    val isOnline: Boolean,
    val isSyncingPrayer: Boolean,
    val prayerSyncError: String?,
    val effectiveMode: String,
    val activePrayerEvent: String,
    val azanRemainingSeconds: Int,
    val azanTotalSeconds: Int,
    val iqamahRemainingSeconds: Int,
    val iqamahTotalSeconds: Int,
    val isIqamahBannerActive: Boolean,
    val sholatRemainingSeconds: Int,
    val isSimulationRunning: Boolean
)

/** Strictly allowlisted display-only settings. Excludes passwords, hashes, and raw file URIs. */
@JsonClass(generateAdapter = true)
internal data class WebSettingsDto(
    val mosqueName: String,
    val mosqueAddress: String,
    val mosqueLocationLabel: String,
    val selectedCityName: String,
    val selectedCountryName: String,
    val timezone: String,
    val calculationMethod: String,
    val asrSchool: String,
    val hasCustomLogo: Boolean,
    val logoVersion: String,
    val hasCustomBg: Boolean,
    val bgVersion: String,
    val theme: String,
    val customBgTopHex: String,
    val customBgBottomHex: String,
    val customOrnamentHex: String,
    val customAccentHex: String,
    val backgroundGradientStyle: String,
    val showBackdropTexture: Boolean,
    val ambientGlowEnabled: Boolean,
    val backgroundImageDim: Float,
    val ornamentStyle: String,
    val ornamentFrameStyle: String,
    val ornamentScale: String,
    val ornamentAnimationEnabled: Boolean,
    val clockStyle: String,
    val fontScale: String,
    val layoutPreset: String,
    val patternOpacity: Float,
    val azanDurationSeconds: Int,
    val iqamahSubuhMinutes: Int,
    val iqamahDzuhurMinutes: Int,
    val iqamahAsharMinutes: Int,
    val iqamahMaghribMinutes: Int,
    val iqamahIsyaMinutes: Int,
    val sholatDurationMinutes: Int,
    val autoPrayerModeEnabled: Boolean,
    val autoJumatModeEnabled: Boolean,
    val alertSoundEnabled: Boolean,
    val alertBlinkEnabled: Boolean,
    val iqamahFinalBeepEnabled: Boolean,
    val iqamahWarningSeconds: Int,
    val preAzanAlertEnabled: Boolean,
    val alertToneType: String,
    val jumatKhatib: String,
    val jumatImam: String,
    val jumatMuadzin: String,
    val jumatTopic: String,
    val runningTextSpeed: Float,
    val runningTextEnabled: Boolean,
    val runningTextBgHex: String,
    val runningTextColorHex: String,
    val runningTextBadgeHex: String,
    val runningTextBorderHex: String,
    val runningTextBadgeLabel: String,
    val runningTextSeparator: String,
    val runningTextFontSizeSp: Int,
    val runningTextBold: Boolean,
    val showIslamicInsights: Boolean,
    val showSeconds: Boolean,
    val showTerbitTime: Boolean
)

@JsonClass(generateAdapter = true)
internal data class WebTickerDto(
    val id: Int,
    val content: String,
    val isEnabled: Boolean,
    val sortOrder: Int
)

@JsonClass(generateAdapter = true)
internal data class WebAnnouncementDto(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val speakerOrOrganizer: String,
    val scheduleText: String,
    val isActive: Boolean
)

@JsonClass(generateAdapter = true)
internal data class WebScheduleDto(
    val gregorianDateIso: String,
    val hijriDay: String,
    val hijriMonthEn: String,
    val hijriMonthAr: String,
    val hijriYear: String,
    val terbitTime: String,
    val sourceLabel: String,
    val methodLabel: String,
    val isFromCache: Boolean,
    val syncedAtMillis: Long
)

@JsonClass(generateAdapter = true)
internal data class WebPrayerSlotDto(
    val prayer: String,
    val time24: String,
    val hour: Int,
    val minute: Int,
    val isNext: Boolean,
    val isCurrentActive: Boolean
)

private const val DEFAULT_WEB_TV_PORT = 8080
private const val MAX_PORT_ATTEMPTS = 10
private const val MAX_CONCURRENT_CONNECTIONS = 16
private const val SOCKET_TIMEOUT_MS = 4000
private const val MAX_REQUEST_LINE_BYTES = 1024
private const val MAX_HEADER_LINES = 32
private const val MAX_HEADER_TOTAL_BYTES = 4096
private const val MAX_MEDIA_BYTES = 15L * 1024L * 1024L

private val ALLOWED_MEDIA_MIME = mapOf(
    "jpg" to "image/jpeg",
    "jpeg" to "image/jpeg",
    "png" to "image/png",
    "webp" to "image/webp",
    "gif" to "image/gif"
)

private val SECURITY_HEADERS = buildString {
    append("X-Content-Type-Options: nosniff\r\n")
    append("Referrer-Policy: no-referrer\r\n")
    append("X-Frame-Options: SAMEORIGIN\r\n")
    append(
        "Content-Security-Policy: default-src 'self'; " +
            "img-src 'self' data: blob:; " +
            "style-src 'self' 'unsafe-inline'; " +
            "font-src 'self'; " +
            "connect-src 'self' https://api.aladhan.com https://geocoding-api.open-meteo.com; " +
            "script-src 'self'; " +
            "worker-src 'self'; " +
            "manifest-src 'self'; " +
            "object-src 'none'; " +
            "base-uri 'none'; " +
            "frame-ancestors 'self'\r\n"
    )
}

private val WEB_TEXT_FILES = listOf(
    "index.html",
    "manifest.json",
    "styles.css",
    "data.js",
    "render.js",
    "app.js",
    "sw.js"
)

private val WEB_HOSTING_FILES = listOf(
    "_headers",
    "vercel.json"
)

private val WEB_DRAWABLE_FILES = listOf(
    "assets/img_masjid_twilight.jpg" to R.drawable.img_masjid_twilight_1797473941601,
    "assets/img_masjid_dawn.jpg" to R.drawable.img_masjid_dawn_1797473942101,
    "assets/ic_masajidun_logo.jpg" to R.drawable.ic_masajidun_icon_1797120743366
)

private val WEB_FONT_FILES = listOf(
    "fonts/outfit.ttf" to R.font.outfit,
    "fonts/plus_jakarta_sans.ttf" to R.font.plus_jakarta_sans,
    "fonts/chakra_petch.ttf" to R.font.chakra_petch,
    "fonts/jetbrains_mono.ttf" to R.font.jetbrains_mono,
    "fonts/cinzel.ttf" to R.font.cinzel,
    "fonts/kfgqpc_uthman_taha_naskh.ttf" to R.font.kfgqpc_uthman_taha_naskh,
    "fonts/kfgqpc_uthman_taha_naskh_bold.ttf" to R.font.kfgqpc_uthman_taha_naskh_bold
)

/**
 * Lightweight, strictly read-only embedded HTTP server serving the Masajidun web TV display
 * to smart TVs on the same local Wi-Fi network while the app is open.
 */
class LocalWebTvServer(context: Context) {

    private val appContext = context.applicationContext
    private val mediaBaseDir = File(appContext.filesDir, "masajidun_media")
    private val latestState = AtomicReference<MasajidunUiState?>(null)
    private val running = AtomicBoolean(false)
    private val lock = Any()
    private val connectionPermits = Semaphore(MAX_CONCURRENT_CONNECTIONS)

    @Volatile
    private var cachedStateRef: MasajidunUiState? = null
    @Volatile
    private var cachedJsonBytes: ByteArray = EMPTY_JSON_BYTES

    private var serverSocket: ServerSocket? = null
    private var acceptThread: Thread? = null
    private var workerPool: ExecutorService? = null

    private val _status = MutableStateFlow(WebTvServerStatus())
    val status: StateFlow<WebTvServerStatus> = _status.asStateFlow()

    fun updateState(uiState: MasajidunUiState) {
        latestState.set(uiState)
    }

    fun start() {
        synchronized(lock) {
            if (running.get()) {
                refreshAddressesLocked()
                return
            }
            var boundSocket: ServerSocket? = null
            var chosenPort = DEFAULT_WEB_TV_PORT
            for (offset in 0 until MAX_PORT_ATTEMPTS) {
                val candidate = DEFAULT_WEB_TV_PORT + offset
                try {
                    val s = ServerSocket()
                    s.reuseAddress = true
                    s.bind(InetSocketAddress("0.0.0.0", candidate))
                    boundSocket = s
                    chosenPort = candidate
                    break
                } catch (_: BindException) {
                    // Try next local port
                } catch (e: Exception) {
                    _status.value = WebTvServerStatus(
                        isRunning = false,
                        errorMessage = e.message ?: "Gagal membuka port server lokal."
                    )
                    return
                }
            }
            if (boundSocket == null) {
                _status.value = WebTvServerStatus(
                    isRunning = false,
                    errorMessage = "Port 8080–8089 sedang digunakan aplikasi lain."
                )
                return
            }

            serverSocket = boundSocket
            val pool = Executors.newCachedThreadPool { r ->
                Thread(r, "masajidun-web-worker").apply { isDaemon = true }
            }
            workerPool = pool
            running.set(true)

            val ips = discoverLanIpv4Addresses()
            _status.value = WebTvServerStatus(
                isRunning = true,
                port = chosenPort,
                urls = ips.map { "http://$it:$chosenPort" },
                errorMessage = null
            )

            acceptThread = Thread({ acceptLoop(boundSocket, pool) }, "masajidun-web-accept").apply {
                isDaemon = true
                start()
            }
        }
    }

    fun refreshAddresses() {
        synchronized(lock) {
            if (running.get()) refreshAddressesLocked()
        }
    }

    private fun refreshAddressesLocked() {
        val current = _status.value
        val ips = discoverLanIpv4Addresses()
        _status.value = current.copy(urls = ips.map { "http://$it:${current.port}" })
    }

    fun stop() {
        synchronized(lock) {
            running.set(false)
            try {
                serverSocket?.close()
            } catch (_: Exception) {
            }
            serverSocket = null
            acceptThread?.interrupt()
            acceptThread = null
            workerPool?.shutdownNow()
            workerPool = null
            _status.value = WebTvServerStatus(isRunning = false)
        }
    }

    private fun acceptLoop(socket: ServerSocket, pool: ExecutorService) {
        while (running.get() && !socket.isClosed) {
            try {
                val client = socket.accept()
                if (!connectionPermits.tryAcquire()) {
                    safeClose(client)
                    continue
                }
                try {
                    pool.execute {
                        try {
                            handleClient(client)
                        } finally {
                            safeClose(client)
                            connectionPermits.release()
                        }
                    }
                } catch (e: Exception) {
                    safeClose(client)
                    connectionPermits.release()
                    throw e
                }
            } catch (_: SocketException) {
                break
            } catch (_: Exception) {
                if (!running.get()) break
            }
        }
    }

    private fun handleClient(client: Socket) {
        client.soTimeout = SOCKET_TIMEOUT_MS
        val input = BufferedInputStream(client.getInputStream())
        val output = client.getOutputStream()

        val requestLine = readLineBounded(input, MAX_REQUEST_LINE_BYTES) ?: return
        val parts = requestLine.split(' ')
        if (parts.size < 2) {
            writeTextResponse(output, 400, "Bad Request", "Bad Request", headOnly = false)
            return
        }
        val method = parts[0]
        val rawTarget = parts[1]

        // Drain headers within strict bounds
        var headerCount = 0
        var headerBytes = 0
        while (true) {
            val line = readLineBounded(input, MAX_REQUEST_LINE_BYTES) ?: return
            if (line.isEmpty()) break
            headerCount++
            headerBytes += line.length + 2
            if (headerCount > MAX_HEADER_LINES || headerBytes > MAX_HEADER_TOTAL_BYTES) {
                writeTextResponse(output, 431, "Request Header Fields Too Large", "Headers Too Large", headOnly = false)
                return
            }
        }

        if (!isAllowedHttpMethod(method)) {
            writeTextResponse(
                output, 405, "Method Not Allowed", "Method Not Allowed",
                headOnly = false, extraHeaders = "Allow: GET, HEAD\r\n"
            )
            return
        }
        val headOnly = method == "HEAD"

        val path = sanitizeRequestPath(rawTarget)
        if (path == null) {
            writeTextResponse(output, 400, "Bad Request", "Invalid Path", headOnly = headOnly)
            return
        }

        when (path) {
            "/", "/index.html" -> serveAsset(output, "web/index.html", "text/html; charset=utf-8", "no-cache", headOnly)
            "/manifest.json" -> serveAsset(output, "web/manifest.json", "application/manifest+json; charset=utf-8", "public, max-age=300", headOnly)
            "/styles.css" -> serveAsset(output, "web/styles.css", "text/css; charset=utf-8", "no-cache", headOnly)
            "/data.js" -> serveAsset(output, "web/data.js", "application/javascript; charset=utf-8", "no-cache", headOnly)
            "/render.js" -> serveAsset(output, "web/render.js", "application/javascript; charset=utf-8", "no-cache", headOnly)
            "/app.js" -> serveAsset(output, "web/app.js", "application/javascript; charset=utf-8", "no-cache", headOnly)
            "/sw.js" -> serveAsset(output, "web/sw.js", "application/javascript; charset=utf-8", "no-cache", headOnly)
            "/assets/img_masjid_twilight.jpg" -> serveRawRes(output, R.drawable.img_masjid_twilight_1797473941601, "image/jpeg", headOnly)
            "/assets/img_masjid_dawn.jpg" -> serveRawRes(output, R.drawable.img_masjid_dawn_1797473942101, "image/jpeg", headOnly)
            "/assets/ic_masajidun_logo.jpg", "/favicon.ico" -> serveRawRes(output, R.drawable.ic_masajidun_icon_1797120743366, "image/jpeg", headOnly)
            "/fonts/outfit.ttf" -> serveRawRes(output, R.font.outfit, "font/ttf", headOnly)
            "/fonts/plus_jakarta_sans.ttf" -> serveRawRes(output, R.font.plus_jakarta_sans, "font/ttf", headOnly)
            "/fonts/chakra_petch.ttf" -> serveRawRes(output, R.font.chakra_petch, "font/ttf", headOnly)
            "/fonts/jetbrains_mono.ttf" -> serveRawRes(output, R.font.jetbrains_mono, "font/ttf", headOnly)
            "/fonts/cinzel.ttf" -> serveRawRes(output, R.font.cinzel, "font/ttf", headOnly)
            "/fonts/kfgqpc_uthman_taha_naskh.ttf" -> serveRawRes(output, R.font.kfgqpc_uthman_taha_naskh, "font/ttf", headOnly)
            "/fonts/kfgqpc_uthman_taha_naskh_bold.ttf" -> serveRawRes(output, R.font.kfgqpc_uthman_taha_naskh_bold, "font/ttf", headOnly)
            "/assets/custom_logo" -> serveCustomMedia(output, latestState.get()?.settings?.logoUri.orEmpty(), headOnly)
            "/assets/custom_bg" -> serveCustomMedia(output, latestState.get()?.settings?.backgroundImageUri.orEmpty(), headOnly)
            "/api/state" -> serveStateJson(output, headOnly)
            else -> writeTextResponse(output, 404, "Not Found", "Not Found", headOnly = headOnly)
        }
    }

    private fun serveStateJson(output: OutputStream, headOnly: Boolean) {
        val current = latestState.get()
        if (current == null) {
            writeTextResponse(output, 503, "Service Unavailable", "{}", headOnly = headOnly)
            return
        }
        val bytes = if (current === cachedStateRef) {
            cachedJsonBytes
        } else {
            val serialized = buildWebStateJson(current, mediaBaseDir).toByteArray(StandardCharsets.UTF_8)
            cachedJsonBytes = serialized
            cachedStateRef = current
            serialized
        }
        writeBytesResponse(output, 200, "OK", "application/json; charset=utf-8", "no-store", bytes, headOnly)
    }

    private fun serveAsset(output: OutputStream, assetPath: String, contentType: String, cacheControl: String, headOnly: Boolean) {
        try {
            val bytes = appContext.assets.open(assetPath).use { it.readBytes() }
            writeBytesResponse(output, 200, "OK", contentType, cacheControl, bytes, headOnly)
        } catch (_: Exception) {
            writeTextResponse(output, 404, "Not Found", "Not Found", headOnly = headOnly)
        }
    }

    private fun serveRawRes(output: OutputStream, resId: Int, contentType: String, headOnly: Boolean) {
        try {
            val bytes = appContext.resources.openRawResource(resId).use { it.readBytes() }
            writeBytesResponse(output, 200, "OK", contentType, "public, max-age=86400", bytes, headOnly)
        } catch (_: Exception) {
            writeTextResponse(output, 404, "Not Found", "Not Found", headOnly = headOnly)
        }
    }

    private fun serveCustomMedia(output: OutputStream, uriString: String, headOnly: Boolean) {
        val file = resolveConfinedMediaFile(mediaBaseDir, uriString)
        if (file == null) {
            writeTextResponse(output, 404, "Not Found", "Not Found", headOnly = headOnly)
            return
        }
        val ext = file.extension.lowercase(Locale.US)
        val mime = ALLOWED_MEDIA_MIME[ext] ?: "application/octet-stream"
        val length = file.length()
        val header = buildString {
            append("HTTP/1.1 200 OK\r\n")
            append("Content-Type: $mime\r\n")
            append("Content-Length: $length\r\n")
            append("Cache-Control: public, max-age=3600\r\n")
            append("Connection: close\r\n")
            append(SECURITY_HEADERS)
            append("\r\n")
        }
        output.write(header.toByteArray(StandardCharsets.US_ASCII))
        if (!headOnly) {
            file.inputStream().use { copyStream(it, output) }
        }
        output.flush()
    }

    private fun writeBytesResponse(
        output: OutputStream,
        code: Int,
        reason: String,
        contentType: String,
        cacheControl: String,
        bytes: ByteArray,
        headOnly: Boolean,
        extraHeaders: String = ""
    ) {
        val header = buildString {
            append("HTTP/1.1 $code $reason\r\n")
            append("Content-Type: $contentType\r\n")
            append("Content-Length: ${bytes.size}\r\n")
            append("Cache-Control: $cacheControl\r\n")
            append("Connection: close\r\n")
            append(SECURITY_HEADERS)
            if (extraHeaders.isNotEmpty()) append(extraHeaders)
            append("\r\n")
        }
        output.write(header.toByteArray(StandardCharsets.US_ASCII))
        if (!headOnly && bytes.isNotEmpty()) {
            output.write(bytes)
        }
        output.flush()
    }

    private fun writeTextResponse(
        output: OutputStream,
        code: Int,
        reason: String,
        body: String,
        headOnly: Boolean,
        extraHeaders: String = ""
    ) {
        writeBytesResponse(
            output = output,
            code = code,
            reason = reason,
            contentType = "text/plain; charset=utf-8",
            cacheControl = "no-store",
            bytes = body.toByteArray(StandardCharsets.UTF_8),
            headOnly = headOnly,
            extraHeaders = extraHeaders
        )
    }

    private fun readLineBounded(input: InputStream, maxBytes: Int): String? {
        val buf = ByteArrayOutputStream(128)
        while (true) {
            val b = input.read()
            if (b == -1) return if (buf.size() == 0) null else buf.toString("ISO-8859-1")
            if (b == '\n'.code) {
                val raw = buf.toByteArray()
                val len = if (raw.isNotEmpty() && raw[raw.size - 1] == '\r'.code.toByte()) raw.size - 1 else raw.size
                return String(raw, 0, len, StandardCharsets.ISO_8859_1)
            }
            if (buf.size() >= maxBytes) return null
            buf.write(b)
        }
    }

    private fun safeClose(socket: Socket) {
        try {
            socket.close()
        } catch (_: Exception) {
        }
    }

    companion object {
        private val EMPTY_JSON_BYTES = "{}".toByteArray(StandardCharsets.UTF_8)
        private val moshi: Moshi = Moshi.Builder().build()
        private val snapshotAdapter = moshi.adapter(WebStateSnapshotDto::class.java)

        internal fun isAllowedHttpMethod(method: String): Boolean =
            method == "GET" || method == "HEAD"

        internal fun sanitizeRequestPath(rawTarget: String): String? {
            if (rawTarget.isEmpty() || rawTarget.length > MAX_REQUEST_LINE_BYTES) return null
            if (rawTarget.any { it == '\u0000' || it == '\r' || it == '\n' || it == '\\' }) return null
            val pathOnly = rawTarget.substringBefore('?').substringBefore('#')
            if (!pathOnly.startsWith("/")) return null
            val lower = pathOnly.lowercase(Locale.US)
            if (
                lower.contains("..") ||
                lower.contains("//") ||
                lower.contains("%2e") ||
                lower.contains("%2f") ||
                lower.contains("%5c") ||
                lower.contains("%00")
            ) {
                return null
            }
            return pathOnly
        }

        internal fun resolveConfinedMediaFile(baseDir: File, uriString: String): File? {
            if (uriString.isBlank() || uriString.contains('\u0000')) return null
            val rawLower = uriString.lowercase(Locale.US)
            if (rawLower.contains("%2e") || rawLower.contains("%00") || rawLower.contains("..")) return null
            val extractedPath = when {
                uriString.startsWith("file:", ignoreCase = true) -> {
                    try {
                        val parsed = URI(uriString)
                        if (parsed.isOpaque || !parsed.authority.isNullOrEmpty()) null else parsed.path
                    } catch (_: Exception) {
                        null
                    }
                }
                uriString.startsWith("/") -> uriString
                else -> null
            } ?: return null

            return try {
                val canonicalBase = baseDir.canonicalFile
                val canonicalTarget = File(extractedPath).canonicalFile
                val basePrefix = canonicalBase.path.let {
                    if (it.endsWith(File.separator)) it else it + File.separator
                }
                val ext = canonicalTarget.extension.lowercase(Locale.US)
                if (!canonicalTarget.path.startsWith(basePrefix)) return null
                if (!ALLOWED_MEDIA_MIME.containsKey(ext)) return null
                if (!canonicalTarget.isFile || !canonicalTarget.canRead()) return null
                if (canonicalTarget.length() !in 1L..MAX_MEDIA_BYTES) return null
                canonicalTarget
            } catch (_: Exception) {
                null
            }
        }

        internal fun buildWebStateJson(uiState: MasajidunUiState, mediaBaseDir: File?): String {
            val s = uiState.settings
            val logoFile = if (mediaBaseDir != null) resolveConfinedMediaFile(mediaBaseDir, s.logoUri) else null
            val bgFile = if (mediaBaseDir != null) resolveConfinedMediaFile(mediaBaseDir, s.backgroundImageUri) else null
            val dto = WebStateSnapshotDto(
                generatedAtMillis = System.currentTimeMillis(),
                settings = s.toWebDto(
                    hasCustomLogo = logoFile != null,
                    logoVersion = logoFile?.lastModified()?.toString() ?: "0",
                    hasCustomBg = bgFile != null,
                    bgVersion = bgFile?.lastModified()?.toString() ?: "0"
                ),
                runningTexts = uiState.runningTexts.map { it.toWebDto() },
                announcements = uiState.announcements.map { it.toWebDto() },
                schedule = uiState.prayerSchedule?.toWebDto(),
                prayerSlots = uiState.prayerSlots.map { it.toWebDto() },
                formattedDayName = uiState.formattedDayName,
                formattedGregorianDate = uiState.formattedGregorianDate,
                formattedHijriDate = uiState.formattedHijriDate,
                formattedHijriArabic = uiState.formattedHijriArabic,
                nextPrayerName = uiState.nextPrayerName?.name,
                isOnline = uiState.isOnline,
                isSyncingPrayer = uiState.isSyncingPrayer,
                prayerSyncError = uiState.prayerSyncError,
                effectiveMode = uiState.effectiveMode.name,
                activePrayerEvent = uiState.activePrayerEvent.name,
                azanRemainingSeconds = uiState.azanRemainingSeconds,
                azanTotalSeconds = uiState.azanTotalSeconds,
                iqamahRemainingSeconds = uiState.iqamahRemainingSeconds,
                iqamahTotalSeconds = uiState.iqamahTotalSeconds,
                isIqamahBannerActive = uiState.isIqamahBannerActive,
                sholatRemainingSeconds = uiState.sholatRemainingSeconds,
                isSimulationRunning = uiState.isSimulationRunning
            )
            return snapshotAdapter.toJson(dto)
        }

        internal fun discoverLanIpv4Addresses(): List<String> {
            val found = mutableListOf<String>()
            try {
                val interfaces = NetworkInterface.getNetworkInterfaces() ?: return emptyList()
                while (interfaces.hasMoreElements()) {
                    val iface = interfaces.nextElement()
                    if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress && !addr.isLinkLocalAddress) {
                            addr.hostAddress?.let { found.add(it) }
                        }
                    }
                }
            } catch (_: Exception) {
            }
            return found.distinct().sortedByDescending { ip ->
                ip.startsWith("192.168.") || ip.startsWith("10.") || ip.startsWith("172.")
            }
        }

        /**
         * Exports a complete, self-contained standalone web package (HTML/CSS/JS + images + fonts)
         * ready to upload to Netlify Drop, GitHub Pages, Vercel, Cloudflare Pages, or cPanel.
         */
        fun exportStandaloneWebZip(context: Context, outputStream: OutputStream) {
            val appCtx = context.applicationContext
            ZipOutputStream(outputStream).use { zip ->
                for (name in WEB_TEXT_FILES) {
                    zip.putNextEntry(ZipEntry(name))
                    appCtx.assets.open("web/$name").use { copyStream(it, zip) }
                    zip.closeEntry()
                }
                for (name in WEB_HOSTING_FILES) {
                    zip.putNextEntry(ZipEntry(name))
                    appCtx.assets.open("web/$name").use { copyStream(it, zip) }
                    zip.closeEntry()
                }
                zip.putNextEntry(ZipEntry(".nojekyll"))
                zip.closeEntry()
                for ((entryName, resId) in WEB_DRAWABLE_FILES) {
                    zip.putNextEntry(ZipEntry(entryName))
                    appCtx.resources.openRawResource(resId).use { copyStream(it, zip) }
                    zip.closeEntry()
                }
                for ((entryName, resId) in WEB_FONT_FILES) {
                    zip.putNextEntry(ZipEntry(entryName))
                    appCtx.resources.openRawResource(resId).use { copyStream(it, zip) }
                    zip.closeEntry()
                }
                zip.putNextEntry(ZipEntry("README.txt"))
                zip.write(EXPORT_README_TEXT.toByteArray(StandardCharsets.UTF_8))
                zip.closeEntry()
            }
        }

        private fun copyStream(input: InputStream, output: OutputStream) {
            val buffer = ByteArray(16 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                output.write(buffer, 0, read)
            }
        }

        private val EXPORT_README_TEXT = """
            MASAJIDUN — VERSI WEB TV MASJID (STANDALONE)
            ============================================

            1. Hosting Gratis (Netlify Drop / Vercel / Cloudflare Pages / GitHub Pages):
               - Ekstrak file masajidun-web.zip ini ke satu folder.
               - Unggah isi folder (index.html, styles.css, *.js, assets/, fonts/) ke:
                 * https://app.netlify.com/drop (tarik & lepas folder, langsung dapat tautan HTTPS)
                 * Cloudflare Pages / Vercel / GitHub Pages / cPanel public_html.
               - Buka tautan di browser Smart TV / Android TV masjid.

            2. Mode Layar Penuh Kiosk TV:
               - Tambahkan ?tv=1 di akhir alamat (contoh: https://masjid-anda.netlify.app/?tv=1)
                 agar langsung tampil layar penuh tanpa bilah bawah.
               - Ketuk layar atau tekan Enter/OK untuk membuka kontrol HUD.
               - Pintasan keyboard/remote: tombol 1-7 ganti mode, panah kiri/kanan geser mode,
                 F toggle layar penuh, Esc keluar.

            3. Pengaturan Mandiri:
               - Semua pengaturan (nama masjid, kota, jadwal salat otomatis Aladhan API,
                 tema, ornamen, running text, pengumuman) tersimpan di browser TV tanpa login.
               - Gunakan tombol Ekspor/Impor JSON di Panel Admin untuk mencadangkan konfigurasi.
        """.trimIndent()
    }
}

private fun MosqueSettings.toWebDto(
    hasCustomLogo: Boolean,
    logoVersion: String,
    hasCustomBg: Boolean,
    bgVersion: String
) = WebSettingsDto(
    mosqueName = mosqueName,
    mosqueAddress = mosqueAddress,
    mosqueLocationLabel = mosqueLocationLabel,
    selectedCityName = selectedCityName,
    selectedCountryName = selectedCountryName,
    timezone = timezone.name,
    calculationMethod = calculationMethod.name,
    asrSchool = asrSchool.name,
    hasCustomLogo = hasCustomLogo,
    logoVersion = logoVersion,
    hasCustomBg = hasCustomBg,
    bgVersion = bgVersion,
    theme = theme.name,
    customBgTopHex = customBgTopHex,
    customBgBottomHex = customBgBottomHex,
    customOrnamentHex = customOrnamentHex,
    customAccentHex = customAccentHex,
    backgroundGradientStyle = backgroundGradientStyle.name,
    showBackdropTexture = showBackdropTexture,
    ambientGlowEnabled = ambientGlowEnabled,
    backgroundImageDim = backgroundImageDim,
    ornamentStyle = ornamentStyle.name,
    ornamentFrameStyle = ornamentFrameStyle.name,
    ornamentScale = ornamentScale.name,
    ornamentAnimationEnabled = ornamentAnimationEnabled,
    clockStyle = clockStyle.name,
    fontScale = fontScale.name,
    layoutPreset = layoutPreset.name,
    patternOpacity = patternOpacity,
    azanDurationSeconds = azanDurationSeconds,
    iqamahSubuhMinutes = iqamahSubuhMinutes,
    iqamahDzuhurMinutes = iqamahDzuhurMinutes,
    iqamahAsharMinutes = iqamahAsharMinutes,
    iqamahMaghribMinutes = iqamahMaghribMinutes,
    iqamahIsyaMinutes = iqamahIsyaMinutes,
    sholatDurationMinutes = sholatDurationMinutes,
    autoPrayerModeEnabled = autoPrayerModeEnabled,
    autoJumatModeEnabled = autoJumatModeEnabled,
    alertSoundEnabled = alertSoundEnabled,
    alertBlinkEnabled = alertBlinkEnabled,
    iqamahFinalBeepEnabled = iqamahFinalBeepEnabled,
    iqamahWarningSeconds = iqamahWarningSeconds,
    preAzanAlertEnabled = preAzanAlertEnabled,
    alertToneType = alertToneType.name,
    jumatKhatib = jumatKhatib,
    jumatImam = jumatImam,
    jumatMuadzin = jumatMuadzin,
    jumatTopic = jumatTopic,
    runningTextSpeed = runningTextSpeed,
    runningTextEnabled = runningTextEnabled,
    runningTextBgHex = runningTextBgHex,
    runningTextColorHex = runningTextColorHex,
    runningTextBadgeHex = runningTextBadgeHex,
    runningTextBorderHex = runningTextBorderHex,
    runningTextBadgeLabel = runningTextBadgeLabel,
    runningTextSeparator = runningTextSeparator,
    runningTextFontSizeSp = runningTextFontSizeSp,
    runningTextBold = runningTextBold,
    showIslamicInsights = showIslamicInsights,
    showSeconds = showSeconds,
    showTerbitTime = showTerbitTime
)

private fun RunningTextEntity.toWebDto() = WebTickerDto(
    id = id,
    content = content,
    isEnabled = isEnabled,
    sortOrder = sortOrder
)

private fun AnnouncementEntity.toWebDto() = WebAnnouncementDto(
    id = id,
    title = title,
    description = description,
    category = category,
    speakerOrOrganizer = speakerOrOrganizer,
    scheduleText = scheduleText,
    isActive = isActive
)

private fun VerifiedPrayerSchedule.toWebDto() = WebScheduleDto(
    gregorianDateIso = gregorianDateIso,
    hijriDay = hijriDay,
    hijriMonthEn = hijriMonthEn,
    hijriMonthAr = hijriMonthAr,
    hijriYear = hijriYear,
    terbitTime = terbitTime,
    sourceLabel = sourceLabel,
    methodLabel = methodLabel,
    isFromCache = isFromCache,
    syncedAtMillis = syncedAtMillis
)

private fun PrayerTimeSlot.toWebDto() = WebPrayerSlotDto(
    prayer = prayer.name,
    time24 = time24,
    hour = hour,
    minute = minute,
    isNext = isNext,
    isCurrentActive = isCurrentActive
)
