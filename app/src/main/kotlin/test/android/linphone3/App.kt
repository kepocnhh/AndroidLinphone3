package test.android.linphone3

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import kotlinx.coroutines.Dispatchers
import test.android.linphone3.entity.Channels
import test.android.linphone3.provider.Contexts
import test.android.linphone3.provider.FinalLoggers
import test.android.linphone3.provider.Injection
import test.android.linphone3.provider.Loggers

internal class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val contexts = Contexts(
            main = Dispatchers.Main,
            default = Dispatchers.Default,
        )
        val loggers: Loggers = FinalLoggers
        _injection = Injection(
            contexts = contexts,
            loggers = loggers,
        )
    }

    companion object {
        private var _injection: Injection? = null
        val injection get() = checkNotNull(_injection) { "No injection!" }

        val channels = Channels(
            call = NotificationChannel(
                "f9bac368-b7f4-4ea7-a74a-50c1a72ed50c",
                "${BuildConfig.APPLICATION_ID}:call",
                NotificationManager.IMPORTANCE_HIGH,
            ),
        )
    }
}
