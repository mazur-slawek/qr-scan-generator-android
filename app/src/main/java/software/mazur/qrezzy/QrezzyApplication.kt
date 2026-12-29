package software.mazur.qrezzy

import android.app.Application
import dev.zacsweers.metro.createGraphFactory
import software.mazur.qrezzy.di.AndroidAppGraph

class QrezzyApplication : Application() {
    val appGraph: AndroidAppGraph by lazy {
        createGraphFactory<AndroidAppGraph.Factory>().create(this)
    }

    override fun onCreate() {
        super.onCreate()
        val crashReporter = appGraph.crashReporter
        crashReporter.setEnabled(!BuildConfig.DEBUG)
        crashReporter.log("QREZZY application started")
    }
}
