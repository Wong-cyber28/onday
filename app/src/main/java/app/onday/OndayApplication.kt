package app.onday

import android.app.Application
import app.onday.data.LedgerRepository
import app.onday.data.LedgerStore
import java.io.File

class OndayApplication : Application() {
    lateinit var repository: LedgerRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = LedgerRepository(LedgerStore(File(filesDir, "ledger.json")))
    }
}
