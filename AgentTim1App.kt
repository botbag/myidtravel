package com.agenttim1.v27_6

import android.app.Application
import com.agenttim1.v27_6.data.local.MasterTripDatabase
import com.agenttim1.v27_6.data.repository.TripRepository

class AgentTim1App : Application() {
    val database: MasterTripDatabase by lazy { MasterTripDatabase.getInstance(this) }
    val repository: TripRepository by lazy { TripRepository(database) }
}
