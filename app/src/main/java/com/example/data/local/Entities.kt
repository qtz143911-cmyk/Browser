package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val category: String = "General",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "workflows")
data class WorkflowEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String,
    val targetDomain: String,
    val goalPrompt: String,
    /** JSON array of SavedWorkflowStep objects for deterministic replay. */
    val stepsJson: String,
    val useAiPromptOnly: Boolean = false,
    val runCount: Int = 0,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "trusted_domains")
data class TrustedDomainEntity(
    @PrimaryKey val domain: String,
    val addedAt: Long = System.currentTimeMillis(),
    val note: String = "User approved"
)

@Entity(tableName = "audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val domain: String,
    val goalSummary: String,
    val securityMode: String,
    val stepsExecuted: Int,
    val stepsTotal: Int,
    val status: String,
    val timestamp: Long = System.currentTimeMillis()
)
