package com.adrian.pricepulse

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.delay
import com.adrian.pricepulse.ui.theme.PulseIntro
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.adrian.pricepulse.notifications.NotificationHelper
import com.adrian.pricepulse.work.DailySummaryWorker
import com.adrian.pricepulse.ui.home.HomeScreen
import com.adrian.pricepulse.ui.theme.PricePulseTheme

class MainActivity : ComponentActivity() {

    private var openHistoryProductId by mutableLongStateOf(0L)
    private var sharedUrl by mutableStateOf<String?>(null)

    override fun attachBaseContext(newBase: android.content.Context) {
        val language = newBase.getSharedPreferences("ui", android.content.Context.MODE_PRIVATE).getString("language", "ro") ?: "ro"
        val config = android.content.res.Configuration(newBase.resources.configuration)
        config.setLocale(java.util.Locale.forLanguageTag(language))
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    fun setAppLanguage(language: String) {
        getSharedPreferences("ui", MODE_PRIVATE).edit().putString("language", language).apply()
        recreate()
    }

    private var amoledEnabled by mutableStateOf(false)
    fun setAmoled(enabled: Boolean) {
        getSharedPreferences("ui", MODE_PRIVATE).edit().putBoolean("amoled", enabled).apply()
        amoledEnabled = enabled
        updateSystemBars()
    }
    private fun updateSystemBars() {
        val color = if (amoledEnabled) android.graphics.Color.BLACK else android.graphics.Color.rgb(11,17,27)
        window.statusBarColor = color
        window.navigationBarColor = color
    }
    private var unlocked by mutableStateOf(false)
    private var authenticating = false
    private var authSignal: android.os.CancellationSignal? = null
    private val lockLauncher = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { result ->
        authenticating = false
        unlocked = result.resultCode == RESULT_OK
        if (!unlocked) finish()
    }
    fun toggleLock() {
        val prefs = getSharedPreferences("ui", MODE_PRIVATE)
        if (prefs.getBoolean("lock", false)) { prefs.edit().putBoolean("lock", false).apply(); unlocked = true }
        else {
            val km = getSystemService(android.app.KeyguardManager::class.java) ?: return
            if (km.isDeviceSecure) { prefs.edit().putBoolean("lock", true).apply(); unlocked = false; authenticate() }
            else android.widget.Toast.makeText(this, com.adrian.pricepulse.ui.theme.localized(this, "Set a device screen lock first", "Configurează mai întâi blocarea ecranului telefonului"), android.widget.Toast.LENGTH_LONG).show()
        }
    }
    private fun authenticate() {
        if (authenticating) return
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val manager = getSystemService(android.hardware.biometrics.BiometricManager::class.java)
            val modes = android.hardware.biometrics.BiometricManager.Authenticators.BIOMETRIC_STRONG or android.hardware.biometrics.BiometricManager.Authenticators.DEVICE_CREDENTIAL
            if (manager?.canAuthenticate(modes) == android.hardware.biometrics.BiometricManager.BIOMETRIC_SUCCESS) {
                authenticating = true
                val signal = android.os.CancellationSignal(); authSignal = signal
                android.hardware.biometrics.BiometricPrompt.Builder(this)
                    .setTitle("PricePulse")
                    .setSubtitle(com.adrian.pricepulse.ui.theme.localized(this, "Unlock application", "Deblochează aplicația"))
                    .setAllowedAuthenticators(modes).build()
                    .authenticate(signal, mainExecutor, object : android.hardware.biometrics.BiometricPrompt.AuthenticationCallback() {
                        override fun onAuthenticationSucceeded(result: android.hardware.biometrics.BiometricPrompt.AuthenticationResult?) { authenticating = false; unlocked = true }
                        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) { authenticating = false; unlocked = false; if (!isFinishing) finish() }
                    })
                return
            }
        }
        val km = getSystemService(android.app.KeyguardManager::class.java) ?: return
        val intent = km.createConfirmDeviceCredentialIntent("PricePulse", com.adrian.pricepulse.ui.theme.localized(this, "Unlock application", "Deblochează aplicația"))
        if (intent != null) { authenticating = true; lockLauncher.launch(intent) } else finish()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        openHistoryProductId = extractHistoryProductId(intent)
        sharedUrl = extractSharedUrl(intent)

        amoledEnabled = getSharedPreferences("ui", MODE_PRIVATE).getBoolean("amoled", false)
        updateSystemBars()
        DailySummaryWorker.schedule(applicationContext)
        unlocked = !getSharedPreferences("ui", MODE_PRIVATE).getBoolean("lock", false)
        
        setContent {
            PricePulseTheme(amoled = amoledEnabled) {
                var intro by remember { mutableStateOf(savedInstanceState == null && sharedUrl == null && openHistoryProductId == 0L && (android.os.Build.VERSION.SDK_INT < 26 || android.animation.ValueAnimator.areAnimatorsEnabled())) }
                LaunchedEffect(Unit) { if (intro) { delay(4000); intro = false } }
                if (!unlocked) androidx.compose.material3.Surface { androidx.compose.material3.Text("PricePulse 🔒") } else if (intro) PulseIntro() else HomeScreen(
                    initialHistoryProductId = openHistoryProductId,
                    onHistoryIntentConsumed = {
                        openHistoryProductId = 0L
                    },
                    sharedUrl = sharedUrl,
                    onSharedUrlConsumed = { sharedUrl = null }
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (!unlocked && !authenticating && getSharedPreferences("ui", MODE_PRIVATE).getBoolean("lock", false)) authenticate()
    }
    override fun onStop() {
        super.onStop()
        if (!authenticating && getSharedPreferences("ui", MODE_PRIVATE).getBoolean("lock", false)) unlocked = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openHistoryProductId = extractHistoryProductId(intent)
        sharedUrl = extractSharedUrl(intent)
    }

    /** Textul partajat ("Share") poate contine titlu + link: extragem primul URL. */
    private fun extractSharedUrl(intent: Intent?): String? {
        if (intent?.action != Intent.ACTION_SEND) return null
        val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return null
        return Regex("""https?://\S+""").find(text)?.value
    }

    private fun extractHistoryProductId(intent: Intent?): Long {
        return intent?.getLongExtra(
            NotificationHelper.EXTRA_OPEN_PRODUCT_HISTORY_ID,
            0L
        ) ?: 0L
    }
}
