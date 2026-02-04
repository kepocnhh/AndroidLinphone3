package test.android.linphone3

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import androidx.activity.ComponentActivity
import androidx.lifecycle.coroutineScope
import kotlinx.coroutines.launch

internal class MainActivity : ComponentActivity() {
    private val logger = App.injection.loggers.create("[Main]")

    private fun onRegister(
        host: String?,
        port: String?,
        username: String?,
        password: String?,
    ) {
        if (host.isNullOrEmpty()) return
        if (username.isNullOrEmpty()) return
        val intent = Intent(this, CallService::class.java)
        intent.action = CallService.RegisterAction
        intent.putExtra("host", host)
        intent.putExtra("port", port?.toIntOrNull())
        intent.putExtra("username", username)
        intent.putExtra("password", password)
        startService(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val context: Context = this
        val root = LinearLayout(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            view.orientation = LinearLayout.VERTICAL
            view.gravity = Gravity.CENTER_VERTICAL
        }
        val hostView = EditText(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.hint = "host"
            view.setText("192.168.88.231") // todo
            root.addView(view)
        }
        val portView = EditText(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.hint = "port"
            root.addView(view)
        }
        val usernameView = EditText(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.hint = "username"
            view.setText("101") // todo
            root.addView(view)
        }
        val passwordView = EditText(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.hint = "password"
            view.setText("101") // todo
            root.addView(view)
        }
        val registerView = Button(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.text = "register"
            view.setOnClickListener { _ ->
                onRegister(
                    host = hostView.text?.toString(),
                    port = portView.text?.toString(),
                    username = usernameView.text?.toString(),
                    password = passwordView.text?.toString(),
                )
            }
            root.addView(view)
        }
        val exitView = Button(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.text = "exit"
            view.setOnClickListener { _ ->
                val intent = Intent(this, CallService::class.java)
                intent.action = CallService.ExitAction
                startService(intent)
            }
            root.addView(view)
        }
        val hangupView = Button(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.text = "hangup"
            view.setOnClickListener { _ ->
                val intent = Intent(this, CallService::class.java)
                intent.action = CallService.HangupAction
                startService(intent)
            }
            root.addView(view)
        }
        val acceptView = Button(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.text = "accept"
            view.setOnClickListener { _ ->
                val intent = Intent(this, CallService::class.java)
                intent.action = CallService.AcceptAction
                startService(intent)
            }
            root.addView(view)
        }
        setContentView(root)
        lifecycle.coroutineScope.launch {
            CallService.states.collect { state ->
                logger.debug("state: $state")
                registerView.visibility = when (state) {
                    null -> View.VISIBLE
                    else -> View.GONE
                }
                exitView.visibility = when (state) {
                    CallService.State.Registered -> View.VISIBLE
                    else -> View.GONE
                }
                hangupView.visibility = when (state) {
                    is CallService.State.Incoming -> View.VISIBLE
                    is CallService.State.StreamsRunning -> View.VISIBLE
                    else -> View.GONE
                }
                acceptView.visibility = when (state) {
                    is CallService.State.Incoming -> View.VISIBLE
                    else -> View.GONE
                }
                hostView.isEnabled = state == null
                portView.isEnabled = state == null
                usernameView.isEnabled = state == null
                passwordView.isEnabled = state == null
            }
        }
        val permissions = arrayOf(
            Manifest.permission.POST_NOTIFICATIONS,
            Manifest.permission.RECORD_AUDIO,
        )
        requestPermissions(permissions, 0)
    }
}
