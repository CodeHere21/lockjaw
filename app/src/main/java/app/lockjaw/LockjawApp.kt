package app.lockjaw

import android.app.Application
import app.lockjaw.data.Store

class LockjawApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Store.init(this)
    }
}
