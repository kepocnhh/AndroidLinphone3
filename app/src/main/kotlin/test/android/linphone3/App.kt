package test.android.linphone3

import android.app.Application
import kotlinx.coroutines.Dispatchers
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
    }
}
