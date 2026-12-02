
package com.example.bugtracker.repository

import com.example.bugtracker.data.Issue
import com.example.bugtracker.data.IssueDao
import com.example.bugtracker.network.ApiIssue
import com.example.bugtracker.network.ApiService
import kotlinx.coroutines.flow.Flow

class IssueRepository(
    private val issueDao: IssueDao,
    private val apiService: ApiService
) {

    val allIssues: Flow<List<Issue>> =
        issueDao.getAllIssues()

    suspend fun insertIssue(issue: Issue) {
        issueDao.insertIssue(issue)
    }

    suspend fun updateIssue(issue: Issue) {
        issueDao.updateIssue(issue)
    }

    suspend fun deleteIssue(issue: Issue) {
        issueDao.deleteIssue(issue)
    }

    suspend fun syncUnsyncedIssues() {
        val unsyncedIssues = issueDao.getUnsyncedIssues()

        for (issue in unsyncedIssues) {
            val apiIssue = ApiIssue(
                title = issue.title,
                body = issue.description
            )

            apiService.createIssue(apiIssue)

            issueDao.updateIssue(
                issue.copy(isSynced = true)
            )
        }
    }
}