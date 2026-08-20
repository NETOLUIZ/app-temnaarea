package com.temnaarea.app.printer.queue

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.concurrent.ConcurrentHashMap

class PrintQueue(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("temnaarea_print_queue", Context.MODE_PRIVATE)
    private val gson = Gson()

    private val jobsMap = ConcurrentHashMap<String, PrintJob>()

    init {
        loadPersistedJobs()
    }

    @Synchronized
    private fun loadPersistedJobs() {
        val json = prefs.getString("saved_jobs", null) ?: return
        try {
            val type = object : TypeToken<List<PrintJob>>() {}.type
            val list: List<PrintJob> = gson.fromJson(json, type) ?: emptyList()
            for (job in list) {
                // Reset any 'PRINTING' state back to 'PENDING' on cold restart
                if (job.status == PrintJobStatus.PRINTING) {
                    job.status = PrintJobStatus.PENDING
                }
                jobsMap[job.printJobId] = job
            }
        } catch (_: Exception) {}
    }

    @Synchronized
    private fun persistJobs() {
        try {
            // Keep the last 100 jobs to avoid unbounded disk growth
            val sortedList = jobsMap.values.sortedByDescending { it.createdAt }.take(100)
            val json = gson.toJson(sortedList)
            prefs.edit().putString("saved_jobs", json).apply()
        } catch (_: Exception) {}
    }

    /**
     * Checks if a print job ID has already been executed successfully.
     * Prevents accidental double printing (e.g. on network retries).
     */
    fun isJobAlreadyPrinted(printJobId: String): Boolean {
        val existing = jobsMap[printJobId] ?: return false
        return existing.status == PrintJobStatus.PRINTED
    }

    fun getJob(printJobId: String): PrintJob? {
        return jobsMap[printJobId]
    }

    @Synchronized
    fun enqueue(job: PrintJob): Boolean {
        if (isJobAlreadyPrinted(job.printJobId)) {
            return false // Duplicate already printed
        }
        jobsMap[job.printJobId] = job
        persistJobs()
        return true
    }

    @Synchronized
    fun markPrinting(printJobId: String) {
        val job = jobsMap[printJobId] ?: return
        job.status = PrintJobStatus.PRINTING
        job.attempts += 1
        persistJobs()
    }

    @Synchronized
    fun markPrinted(printJobId: String) {
        val job = jobsMap[printJobId] ?: return
        job.status = PrintJobStatus.PRINTED
        job.printedAt = System.currentTimeMillis()
        job.errorMessage = null
        persistJobs()
    }

    @Synchronized
    fun markFailed(printJobId: String, error: String) {
        val job = jobsMap[printJobId] ?: return
        job.status = PrintJobStatus.FAILED
        job.errorMessage = error
        persistJobs()
    }

    fun getPendingJobs(): List<PrintJob> {
        return jobsMap.values
            .filter { it.status == PrintJobStatus.PENDING && it.attempts < it.maxAttempts }
            .sortedBy { it.createdAt }
    }

    fun getPendingJobsCount(): Int {
        return getPendingJobs().size
    }
}
