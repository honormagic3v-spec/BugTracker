
package com.example.bugtracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.bugtracker.data.Issue
import com.example.bugtracker.data.IssueDatabase
import com.example.bugtracker.network.RetrofitClient
import com.example.bugtracker.repository.IssueRepository
import com.example.bugtracker.viewmodel.IssueViewModel
import com.example.bugtracker.worker.IssueSyncWorker
import com.example.bugtracker.ui.theme.BugTrackerTheme
import java.util.concurrent.TimeUnit

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val database = Room.databaseBuilder(
            applicationContext,
            IssueDatabase::class.java,
            "bug_tracker_database"
        ).build()

        val repository = IssueRepository(
            database.issueDao(),
            RetrofitClient.apiService
        )

        val issueViewModel = ViewModelProvider(
            this,
            IssueViewModelFactory(repository)
        )[IssueViewModel::class.java]

        setContent {
            BugTrackerTheme {
                BugTrackerScreen(issueViewModel)
            }
        }
    }
}

class IssueViewModelFactory(
    private val repository: IssueRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(IssueViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return IssueViewModel(repository) as T
        }

        throw IllegalArgumentException("Unknown ViewModel class")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BugTrackerScreen(viewModel: IssueViewModel) {

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var workMessage by remember { mutableStateOf("") }

    val context = LocalContext.current
    val issues by viewModel.issues.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bug Tracker") }
            )
        }
    ) { padding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Issue Title") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    if (title.isNotBlank()) {
                        viewModel.addIssue(
                            Issue(
                                title = title,
                                description = description,
                                priority = "Medium",
                                status = "Open"
                            )
                        )

                        title = ""
                        description = ""
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Add Issue")
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = {
                    val constraints = Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()

                    val syncRequest =
                        OneTimeWorkRequestBuilder<IssueSyncWorker>()
                            .setConstraints(constraints)
                            .setBackoffCriteria(
                                BackoffPolicy.EXPONENTIAL,
                                30,
                                TimeUnit.SECONDS
                            )
                            .build()

                    WorkManager.getInstance(context)
                        .enqueueUniqueWork(
                            "issue_sync",
                            ExistingWorkPolicy.KEEP,
                            syncRequest
                        )

                    workMessage = "Sync request scheduled"
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Sync Issues")
            }

            if (workMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(workMessage)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Reported Issues",
                style = MaterialTheme.typography.titleLarge
            )


            LazyColumn {
                items(issues) { issue ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp)
                        ) {
                            Text(issue.title)
                            Text(issue.description)
                            Text("Priority: ${issue.priority}")
                            Text("Status: ${issue.status}")

                            Button(
                                onClick = {
                                    viewModel.deleteIssue(issue)
                                }
                            ) {
                                Text("Delete Issue")
                            }
                        }
                    }
                }
            }
        }
    }
}
