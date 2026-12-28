package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.ai.ActionType
import com.example.data.ai.PracticePageType
import com.example.data.ai.SavedWorkflowStep
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject

@Database(
    entities = [
        BookmarkEntity::class,
        HistoryEntity::class,
        WorkflowEntity::class,
        TrustedDomainEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class PilotTabDatabase : RoomDatabase() {
    abstract fun dao(): PilotTabDao

    companion object {
        @Volatile
        private var INSTANCE: PilotTabDatabase? = null

        fun getInstance(context: Context): PilotTabDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: buildDatabase(context.applicationContext).also { INSTANCE = it }
            }
        }

        private fun buildDatabase(context: Context): PilotTabDatabase {
            lateinit var db: PilotTabDatabase
            db = Room.databaseBuilder(context, PilotTabDatabase::class.java, "pilottab_secure.db")
                .fallbackToDestructiveMigration(true)
                .addCallback(object : Callback() {
                    override fun onCreate(sqliteDb: SupportSQLiteDatabase) {
                        super.onCreate(sqliteDb)
                        CoroutineScope(Dispatchers.IO).launch {
                            seedInitialData(db.dao())
                        }
                    }
                })
                .build()
            return db
        }

        private suspend fun seedInitialData(dao: PilotTabDao) {
            dao.insertTrustedDomain(
                TrustedDomainEntity(
                    domain = "lab.pilottab.internal",
                    note = "Built-in offline Practice Lab"
                )
            )
            dao.insertBookmark(
                BookmarkEntity(
                    title = "Security Assessment Lab",
                    url = PracticePageType.QUIZ.url,
                    category = "Practice Lab"
                )
            )
            dao.insertBookmark(
                BookmarkEntity(
                    title = "Access Request Form",
                    url = PracticePageType.FORM.url,
                    category = "Practice Lab"
                )
            )
            dao.insertBookmark(
                BookmarkEntity(
                    title = "Operations Checklist",
                    url = PracticePageType.TASKS.url,
                    category = "Practice Lab"
                )
            )
            dao.insertBookmark(
                BookmarkEntity(
                    title = "Wikipedia",
                    url = "https://en.m.wikipedia.org",
                    category = "Web"
                )
            )

            val quizSteps = encodeSteps(
                listOf(
                    SavedWorkflowStep(ActionType.CLICK, "#q1-b", "", "Choose HTTPS + TLS encryption", false),
                    SavedWorkflowStep(ActionType.CHECK, "#q2-a", "", "Select least-privilege access", false),
                    SavedWorkflowStep(ActionType.CHECK, "#q2-c", "", "Select MFA enforcement", false),
                    SavedWorkflowStep(ActionType.SELECT, "#q3-select", "403 Forbidden", "Pick HTTP status for unauthorized access", false),
                    SavedWorkflowStep(ActionType.TYPE, "#q4-input", "Zero Trust", "Enter security architecture principle", false),
                    SavedWorkflowStep(ActionType.CLICK, "#q5-c", "", "Choose SHA-256 salted hashing", false),
                    SavedWorkflowStep(ActionType.CLICK, "#btn-grade", "", "Submit quiz for grading", true)
                )
            )
            dao.insertWorkflow(
                WorkflowEntity(
                    name = "Complete Security Assessment",
                    description = "Answers all 5 questions in the Practice Lab quiz and pauses before final submit.",
                    targetDomain = "lab.pilottab.internal",
                    goalPrompt = "Read each question carefully and complete the Security Assessment Lab accurately, then pause before clicking submit.",
                    stepsJson = quizSteps
                )
            )

            val formSteps = encodeSteps(
                listOf(
                    SavedWorkflowStep(ActionType.TYPE, "#full-name", "Jordan Alvarez", "Enter applicant full name", false),
                    SavedWorkflowStep(ActionType.TYPE, "#work-email", "jordan.alvarez@example.org", "Enter work email", false),
                    SavedWorkflowStep(ActionType.SELECT, "#role-select", "Security Analyst", "Select team role", false),
                    SavedWorkflowStep(ActionType.CHECK, "#perm-audit", "", "Enable read-only audit access", false),
                    SavedWorkflowStep(ActionType.TYPE, "#justification", "Automated quarterly compliance review and dashboard inspection.", "Provide business justification", false),
                    SavedWorkflowStep(ActionType.CLICK, "#btn-submit-form", "", "Submit access request form", true)
                )
            )
            dao.insertWorkflow(
                WorkflowEntity(
                    name = "Autofill Access Request Form",
                    description = "Populates the onboarding form while automatically skipping protected password fields.",
                    targetDomain = "lab.pilottab.internal",
                    goalPrompt = "Fill the onboarding form using my saved profile details and never touch password fields.",
                    stepsJson = formSteps
                )
            )

            val checklistSteps = encodeSteps(
                listOf(
                    SavedWorkflowStep(ActionType.CLICK, "#task-1 .task-toggle", "", "Complete TLS certificate verification", false),
                    SavedWorkflowStep(ActionType.CLICK, "#task-2 .task-toggle", "", "Complete domain allowlist audit", false),
                    SavedWorkflowStep(ActionType.SELECT, "#priority-filter", "All", "Show all tasks to verify status", false)
                )
            )
            dao.insertWorkflow(
                WorkflowEntity(
                    name = "Run Operations Check-Off",
                    description = "Completes top verification tasks in the interactive Operations Checklist.",
                    targetDomain = "lab.pilottab.internal",
                    goalPrompt = "Review open high-priority tasks and mark the first two compliance checks done.",
                    stepsJson = checklistSteps
                )
            )
        }

        fun encodeSteps(steps: List<SavedWorkflowStep>): String {
            val array = JSONArray()
            steps.forEach { step ->
                val obj = JSONObject()
                obj.put("type", step.type.wireName)
                obj.put("selector", step.selector)
                obj.put("value", step.value)
                obj.put("reason", step.reason)
                obj.put("sensitive", step.sensitive)
                array.put(obj)
            }
            return array.toString()
        }

        fun decodeSteps(json: String): List<SavedWorkflowStep> {
            if (json.isBlank()) return emptyList()
            return try {
                val arr = JSONArray(json)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            SavedWorkflowStep(
                                type = ActionType.fromWire(obj.optString("type", "WAIT")),
                                selector = obj.optString("selector", ""),
                                value = obj.optString("value", ""),
                                reason = obj.optString("reason", ""),
                                sensitive = obj.optBoolean("sensitive", false)
                            )
                        )
                    }
                }
            } catch (_: Exception) {
                emptyList()
            }
        }
    }
}
