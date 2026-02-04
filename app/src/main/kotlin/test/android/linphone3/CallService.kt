package test.android.linphone3

import android.app.Service
import android.content.Intent
import android.os.IBinder

internal class CallService : Service() {
    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
