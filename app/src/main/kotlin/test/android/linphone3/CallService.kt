package test.android.linphone3

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.IBinder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.linphone.core.Account
import org.linphone.core.Core
import org.linphone.core.CoreListenerStub
import org.linphone.core.Factory
import org.linphone.core.LogCollectionState
import org.linphone.core.LogLevel
import org.linphone.core.RegistrationState

internal class CallService : Service() {
    sealed interface State {
        object Registered : State
    }

    private val job = SupervisorJob()
    private val coroutineScope = CoroutineScope(App.injection.contexts.main + job)
    private val channel: NotificationChannel = App.channels.call
    private val N_ID: Int = System.currentTimeMillis().toInt()
    private val logger = App.injection.loggers.create("[Call|Service]")
    private var core: Core? = null
    private val listener = object : CoreListenerStub() {
        override fun onAccountRegistrationStateChanged(
            core: Core,
            account: Account,
            state: RegistrationState?,
            message: String,
        ) {
            logger.debug("state: $state")
            coroutineScope.launch {
                _states.value = when (state) {
                    RegistrationState.Ok -> State.Registered
                    else -> null
                }
            }
            // todo
        }
    }

    override fun onCreate() {
        super.onCreate()
        //
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(channel.id) == null) {
            nm.createNotificationChannel(channel)
        }
        //
        Factory.instance().also {
            it.enableLogCollection(LogCollectionState.Enabled)
            it.enableLogcatLogs(true)
            it.loggingService.setLogLevel(LogLevel.Message)
            it.setLoggerDomain("[Linphone|${it.hashCode()}]")
        }
        val configPath: String? = null
        val factoryConfigPath: String? = null
        val systemContext: Any = this
        val core = Factory.instance().createCore(configPath, factoryConfigPath, systemContext).also { core ->
            core.setUserAgent(BuildConfig.APPLICATION_ID, BuildConfig.VERSION_NAME)
        }
        core.addListener(listener)
        this.core = core
        //
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun onRegister(bundle: Bundle) {
        val host = bundle.getString("host")
        if (host.isNullOrEmpty()) {
            logger.warning("No host!")
            return
        }
        val port = bundle.getInt("port", 5060)
        val username = bundle.getString("username")
        if (username.isNullOrEmpty()) {
            logger.warning("No username!")
            return
        }
        val password = bundle.getString("password")
        val core = core
        if (core == null) {
            logger.warning("No core!")
            return
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            RegisterAction -> {
                val bundle = intent.extras
                if (bundle == null) {
                    logger.warning("No bundle!")
                } else {
                    onRegister(bundle = bundle)
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        job.cancel()
        try {
            core?.also {
                it.clearAccounts()
                it.clearAllAuthInfo()
                it.removeListener(listener)
                it.stop()
            }
        } catch (error: Throwable) {
            logger.warning("core stop error: $error")
        }
        core = null
    }

    companion object {
        const val RegisterAction = "test.android.linphone3.call.RegisterAction"

        private val _states = MutableStateFlow<State?>(null)
        val states = _states.asStateFlow()
    }
}
