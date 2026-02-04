package test.android.linphone3

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.linphone.core.Account
import org.linphone.core.Call
import org.linphone.core.Core
import org.linphone.core.CoreListenerStub
import org.linphone.core.Factory
import org.linphone.core.GlobalState
import org.linphone.core.LogCollectionState
import org.linphone.core.RegistrationState
import org.linphone.core.TransportType

internal class CallService : Service() {
    sealed interface State {
        data object Stopped : State
        data object Registered : State
    }

    private val job = SupervisorJob()
    private val coroutineScope = CoroutineScope(App.injection.contexts.main + job)
    private val channel: NotificationChannel = App.channels.call
    private val N_ID: Int = System.currentTimeMillis().toInt()
    private val logger = App.injection.loggers.create("[Call|Service]")
    private var core: Core? = null
    private val listener = object : CoreListenerStub() {
        override fun onGlobalStateChanged(core: Core, state: GlobalState?, message: String) {
            logger.debug("GlobalState: $state")
            val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            when (state) {
                GlobalState.Startup -> {
                    val notification = buildNotification()
                    nm.notify(N_ID, notification)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        var mask = ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            mask = mask or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                        }
                        startForeground(N_ID, notification, mask)
                    } else {
                        startForeground(N_ID, notification)
                    }
                }
                GlobalState.Shutdown -> {
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    nm.cancel(N_ID)
                    stopSelf()
                }
                else -> {
                    // noop
                }
            }
        }

        override fun onAccountRegistrationStateChanged(
            core: Core,
            account: Account,
            state: RegistrationState?,
            message: String,
        ) {
            logger.debug("RegistrationState: $state")
            when (state) {
                RegistrationState.Ok -> {
                    _states.value = State.Registered
                }
                else -> {
                    // noop
                }
            }
        }

        override fun onCallStateChanged(
            core: Core,
            call: Call,
            state: Call.State?,
            message: String,
        ) {
            logger.debug("Call.State: $state")
            // todo
        }
    }

    private fun buildNotification(): Notification {
        val context: Context = this
        val contentIntent = PendingIntent.getActivity(context, 1, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val builder = NotificationCompat.Builder(context, channel.id)
            .setSmallIcon(android.R.drawable.ic_popup_sync)
            .setContentText("Call") // todo strings
            .setAutoCancel(false)
            .setOngoing(true)
            .setSilent(false)
            .setContentIntent(contentIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        if (core?.defaultAccount?.state == RegistrationState.Ok) {
            val intent = Intent(context, CallService::class.java)
            intent.action = ExitAction
            val stopIntent = PendingIntent.getService(context, 1, intent, PendingIntent.FLAG_IMMUTABLE)
            val action = NotificationCompat.Action.Builder(-1, "exit", stopIntent).build() // todo strings
            builder.addAction(action)
        }
        return builder.build()
    }

    override fun onCreate() {
        logger.debug("on create")
        super.onCreate()
        //
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(channel.id) == null) {
            nm.createNotificationChannel(channel)
        }
        //
        Factory.instance().also {
            it.enableLogCollection(LogCollectionState.Enabled)
//            it.enableLogcatLogs(true)
//            it.loggingService.setLogLevel(LogLevel.Message)
//            it.setLoggerDomain("[Linphone|${it.hashCode()}]")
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
        coroutineScope.launch {
            withContext(App.injection.contexts.default) {
                _states.collect { state ->
                    when (state) {
                        State.Registered -> {
                            val notification = buildNotification()
                            nm.notify(N_ID, notification)
                        }
                        State.Stopped -> {
                            // noop
                        }
                    }
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    private fun onRegister(bundle: Bundle) {
        val host = bundle.getString("host")
        if (host.isNullOrEmpty()) error("No host!")
        val port = bundle.getInt("port", 5060)
        val username = bundle.getString("username")
        if (username.isNullOrEmpty()) error("No username!")
        val password = bundle.getString("password")
        val core = core ?: error("No core!")
        val domain = "$host:$port"
        val userid: String? = null
        val ha1: String? = null
        val realm: String? = null
        val algorithm: String? = null
        val authInfo = Factory.instance().createAuthInfo(
            username,
            userid,
            password,
            ha1,
            realm,
            domain,
            algorithm,
        )
        core.addAuthInfo(authInfo)
        val params = core.createAccountParams()
        params.identityAddress = Factory.instance().createAddress("sip:$username@$domain")
        val serverAddress = Factory.instance().createAddress("sip:$domain")
            ?: error("No server address!")
        serverAddress.transport = TransportType.Udp
        params.serverAddress = serverAddress
        params.isRegisterEnabled = true
        val account = core.createAccount(params)
        core.addAccount(account)
        core.defaultAccount = account
        core.start()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            RegisterAction -> {
                try {
                    val bundle = intent.extras ?: error("No bundle!")
                    onRegister(bundle = bundle)
                } catch (error: Throwable) {
                    logger.warning("on register error: $error")
                }
            }
            ExitAction -> {
                try {
                    core?.stop()
                } catch (error: Throwable) {
                    logger.warning("exit error: $error")
                }
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        logger.debug("on destroy")
        super.onDestroy()
        _states.value = State.Stopped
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
        const val ExitAction = "test.android.linphone3.call.ExitAction"

        private val _states = MutableStateFlow<State>(State.Stopped)
        val states = _states.asStateFlow()
    }
}
