package com.agenttim1.v27_6.data.repository

import com.agenttim1.v27_6.data.local.*
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class TripRepository(private val db: MasterTripDatabase) {
    private val dao = db.tripDao()

    fun observeLeg01Records(): Flow<List<Leg01RecordEntity>> = dao.observeLeg01Records()
    fun observeSyncQueue(): Flow<List<SyncQueueEntity>> = dao.observeSyncQueue()

    suspend fun seedLeg01IfEmpty() {
        val now = System.currentTimeMillis()
        val initial = listOf(
            Leg01RecordEntity("GHA-01", "SYN", "GitHub Owner / Username", "botbag", false, "WAJIB", true, now),
            Leg01RecordEntity("GHA-02", "SYN", "GitHub Repository Name", "myidtravel", false, "WAJIB", true, now),
            Leg01RecordEntity("GHA-03", "AND", "GitHub Branch & Workflow File", "main / build-apk.yml", false, "INFO", true, now),

            Leg01RecordEntity("FLT-01", "FLT", "Nomor Penerbangan (6 & 8 Jan 2027)", "[xxxperlu data]", false, "ZED", false, now),
            Leg01RecordEntity("FLT-02", "FLT", "Jam ETD / ETA (6 & 8 Jan 2027)", "[xxxperlu data]", false, "ZED", false, now),
            Leg01RecordEntity("FLT-03", "FLT", "Status Subload / Load Factor / On-Spot per PNR (SELF+13F, ISTRI, 19F, 18M)", "[xxxperlu data]", false, "ZED", false, now),
            Leg01RecordEntity("FLT-04", "FLT", "Harga Tiket Komersial Pembanding (IDR)", "[999999perlu data]", true, "KOMERSIAL", false, now),
            Leg01RecordEntity("FLT-05", "FLT", "Ketersediaan & Aturan Bagasi Komersial vs ZED", "[xxxperlu data]", false, "KOMERSIAL", false, now),
            Leg01RecordEntity("FLT-06", "FLT", "Best Booking Time (Komersial / Cadangan ZED)", "[xxxperlu data]", false, "KOMERSIAL", false, now),

            Leg01RecordEntity("HTL-01", "HTL", "Breakfast vs Room-Only (Vienna Hotel Chongxi Road)", "[xxxperlu data]", false, "INFO", false, now),
            Leg01RecordEntity("HTL-02", "HTL", "Smoking / Non-Smoking Preference", "[xxxperlu data]", false, "INFO", false, now),
            Leg01RecordEntity("HTL-03", "HTL", "Best Spot Properti / Area", "[xxxperlu data]", false, "INFO", false, now),
            Leg01RecordEntity("HTL-04", "HTL", "Shuttle Gratis (Rp0) H-1 Vienna Hotel Chongxi Road", "[xxxperlu data]", false, "INFO", false, now),
            Leg01RecordEntity("TRN-01", "TRN", "Biaya Segmen 1: Bandara -> Hotel (CNY/IDR)", "[999999perlu data]", true, "INFO", false, now),
            Leg01RecordEntity("TRN-02", "TRN", "Biaya Segmen 2: Hotel -> Atraksi (CNY/IDR)", "[999999perlu data]", true, "INFO", false, now),
            Leg01RecordEntity("TRN-03", "TRN", "Biaya Segmen 3: Atraksi -> Atraksi (CNY/IDR)", "[999999perlu data]", true, "INFO", false, now),
            Leg01RecordEntity("TRN-04", "TRN", "Biaya Segmen 4: Hotel -> Bandara (CNY/IDR)", "[999999perlu data]", true, "INFO", false, now),

            Leg01RecordEntity("BAG-01", "BAG", "Jumlah Koper Besar Aktual (Maks 4)", "[999999perlu data]", true, "WAJIB", false, now),
            Leg01RecordEntity("BAG-02", "BAG", "Jumlah Cabin Bag Aktual (Maks 4)", "[999999perlu data]", true, "WAJIB", false, now),
            Leg01RecordEntity("BAG-03", "BAG", "Daypack / Tas Kecil per PNR", "[xxxperlu data]", false, "OPSIONAL", false, now),
            Leg01RecordEntity("FIN-01", "FIN", "Kurs CNY -> IDR Terkunci (v27_6-App)", "[999999perlu data]", true, "WAJIB", false, now),

            Leg01RecordEntity("CHK-W1", "BAG", "Cek Paspor, Boarding/Subload ZED & PNR-SELF+13F Bersama", "[xxxperlu data]", false, "WAJIB", false, now),
            Leg01RecordEntity("CHK-O1", "BAG", "Siapkan Daypack, Powerbank & Tas Lipat Suvenir (Jika Aman)", "[xxxperlu data]", false, "OPSIONAL", false, now)
        )
        dao.upsertAll(initial)
    }

    suspend fun saveFieldEdit(id: String, newValue: String, ownerAgent: String) {
        val now = System.currentTimeMillis()
        dao.updateFieldValue(id, newValue, now)
        dao.enqueueSyncOp(
            SyncQueueEntity(
                opId = UUID.randomUUID().toString(),
                ownerAgent = ownerAgent,
                legCode = "LEG-01",
                actionType = "UPDATE_FIELD",
                payloadSummary = "$id -> $newValue",
                versionTag = "v27_6-App",
                syncStatus = "PENDING_OFFLINE",
                timestampEpochMs = now
            )
        )
    }

    suspend fun toggleDone(id: String, done: Boolean) {
        val now = System.currentTimeMillis()
        dao.toggleDone(id, done, now)
        dao.enqueueSyncOp(
            SyncQueueEntity(
                opId = UUID.randomUUID().toString(),
                ownerAgent = "AGENT-5/BAG",
                legCode = "LEG-01",
                actionType = "TOGGLE_DONE",
                payloadSummary = "$id -> done=$done",
                versionTag = "v27_6-App",
                syncStatus = "PENDING_OFFLINE",
                timestampEpochMs = now
            )
        )
    }

    suspend fun logGitHubDispatch(summary: String, synced: Boolean) {
        val now = System.currentTimeMillis()
        dao.enqueueSyncOp(
            SyncQueueEntity(
                opId = UUID.randomUUID().toString(),
                ownerAgent = "AGENT-8/SYN+AGENT-9/AND",
                legCode = "LEG-01",
                actionType = "GITHUB_ACTIONS_DISPATCH",
                payloadSummary = summary,
                versionTag = "v27_6-App",
                syncStatus = if (synced) "GITHUB_DISPATCHED" else "PENDING_OFFLINE",
                timestampEpochMs = now
            )
        )
    }
}
