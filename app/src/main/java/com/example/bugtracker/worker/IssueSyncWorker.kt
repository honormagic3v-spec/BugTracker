
package com.example.bugtracker.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import androidx.room.Room
import com.example.bugtracker.data.IssueDatabase
import com.example.bugtracker.network.RetrofitClient
import com.example.bugtracker.repository.IssueRepository
import retrofit2.HttpException
import java.io.IOException

class IssueSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {

        val database = Room.databaseBuilder(
            applicationContext,
            IssueDatabase::class.java,
            "bug_tracker_database"
        ).build()

        val repository = IssueRepository(
            database.issueDao(),
            RetrofitClient.apiService
        )

        return try {
            repository.syncUnsyncedIssues()
            Result.success()

        } catch (e: IOException) {
            Result.retry()

        } catch (e: HttpException) {
            if (e.code() >= 500) {
                Result.retry()
            } else {
                Result.failure()
            }

        } catch (e: Exception) {
            Result.failure()

        } finally {
            database.close()
        }
    }
}