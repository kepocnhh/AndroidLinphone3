package test.android.linphone3

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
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
            root.addView(view)
        }
        val passwordView = EditText(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            view.hint = "password"
            root.addView(view)
        }
        Button(context).also { view ->
            view.layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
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
        setContentView(root)
        lifecycle.coroutineScope.launch {
            CallService.states.collect { state ->
                logger.debug("state: $state")
                when (state) {
                    CallService.State.Registered -> {
                        // todo
                    }
                    null -> {
                        // todo
                    }
                }
            }
        }
    }
}
