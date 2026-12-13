package com.agenttim1.v27_6

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agenttim1.v27_6.data.local.Leg01RecordEntity
import com.agenttim1.v27_6.domain.github.GitHubAgentBridge
import com.agenttim1.v27_6.domain.github.GitHubRepoConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val PerluDataRed = Color(0xFFDC2626)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as AgentTim1App
        setContent {
            MaterialTheme {
                AgentTim1GitHubScreen(app = app)
            }
        }
    }
}

@Composable
fun AgentTim1GitHubScreen(app: AgentTim1App) {
    val scope = rememberCoroutineScope()
    val records by app.repository.observeLeg01Records().collectAsState(initial = emptyList())
    val syncQueue by app.repository.observeSyncQueue().collectAsState(initial = emptyList())

    var editingRecord by remember { mutableStateOf<Leg01RecordEntity?>(null) }
    var draftText by remember { mutableStateOf("") }
    var githubToken by remember { mutableStateOf("") }
    var statusBanner by remember { mutableStateOf("Terhubung ke repo botbag/myidtravel (v27_6-App).") }

    LaunchedEffect(Unit) {
        app.repository.seedLeg01IfEmpty()
    }

    val ownerVal = records.find { it.recordId == "GHA-01" }?.fieldValue ?: "botbag"
    val repoVal = records.find { it.recordId == "GHA-02" }?.fieldValue ?: "myidtravel"

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = "Agent Tim 1 (v27_6-App) + GitHub Agent",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "5 Pax / 4 PNR (PNR-SELF+13F bersama) • Offline-First + GitHub Actions Bridge",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = githubToken,
                onValueChange = { githubToken = it },
                label = { Text("GitHub PAT (opsional untuk trigger langsung)") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    scope.launch {
                        val cfg = GitHubRepoConfig(owner = ownerVal, repo = repoVal)
                        val res = withContext(Dispatchers.IO) {
                            GitHubAgentBridge.triggerWorkflowDispatch(cfg, githubToken)
                        }
                        statusBanner = res.message
                        app.repository.logGitHubDispatch(res.message, res.accepted)
                    }
                }
            ) {
                Text("Trigger GitHub Build (${syncQueue.size})")
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(statusBanner, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
        }

        items(records, key = { it.recordId }) { rec ->
            val needsData = rec.fieldValue.contains("perludata", ignoreCase = true)
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "[${rec.ownerAgentLabel()}] ${rec.fieldLabel}",
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        if (rec.priorityTag == "WAJIB" || rec.priorityTag == "OPSIONAL") {
                            Checkbox(
                                checked = rec.isDone,
                                onCheckedChange = { checked ->
                                    scope.launch { app.repository.toggleDone(rec.recordId, checked) }
                                }
                            )
                        }
                    }
                    Text(
                        text = rec.fieldValue,
                        color = if (needsData) PerluDataRed else MaterialTheme.colorScheme.onSurface,
                        fontWeight = if (needsData) FontWeight.Bold else FontWeight.Normal
                    )
                    OutlinedButton(
                        onClick = {
                            editingRecord = rec
                            draftText = rec.fieldValue
                        }
                    ) {
                        Text("Edit Data")
                    }
                }
            }
        }
    }

    editingRecord?.let { target ->
        AlertDialog(
            onDismissRequest = { editingRecord = null },
            title = { Text("Edit: ${target.fieldLabel}") },
            text = {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { draftText = it },
                    singleLine = false
                )
            },
            confirmButton = {
                Button(onClick = {
                    val valueToSave = draftText.ifBlank {
                        if (target.isNumericNominal) "[999999perlu data]" else "[xxxperlu data]"
                    }
                    scope.launch {
                        app.repository.saveFieldEdit(target.recordId, valueToSave, target.sectionOwner)
                    }
                    editingRecord = null
                }) {
                    Text("Simpan")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingRecord = null }) {
                    Text("Batal")
                }
            }
        )
    }
}

private fun Leg01RecordEntity.ownerAgentLabel(): String = when (sectionOwner) {
    "FLT" -> "AGENT-1/FLT"
    "HTL" -> "AGENT-2/HTL"
    "TRN" -> "AGENT-3/TRN"
    "BAG" -> "AGENT-5/BAG"
    "FIN" -> "AGENT-6/FIN"
    "SYN" -> "AGENT-8/SYN"
    "AND" -> "AGENT-9/AND"
    else -> "AGENT-0/ORC"
}
