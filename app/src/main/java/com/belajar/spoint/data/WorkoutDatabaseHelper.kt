package com.belajar.spoint.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.belajar.spoint.model.KmSplit
import com.belajar.spoint.model.SportType
import com.belajar.spoint.model.WorkoutSession
import org.json.JSONArray
import org.json.JSONObject

class WorkoutDatabaseHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_SESSIONS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_TITLE TEXT NOT NULL,
                $COL_SPORT_TYPE TEXT NOT NULL,
                $COL_START_TIME INTEGER NOT NULL,
                $COL_END_TIME INTEGER NOT NULL,
                $COL_MOVING_SECONDS INTEGER NOT NULL,
                $COL_ELAPSED_SECONDS INTEGER NOT NULL,
                $COL_DISTANCE_METERS REAL NOT NULL,
                $COL_AVG_SPEED REAL NOT NULL,
                $COL_MAX_SPEED REAL NOT NULL,
                $COL_SPLITS_JSON TEXT NOT NULL,
                $COL_FUN_FACT_TEXT TEXT NOT NULL,
                $COL_FUN_FACT_CAT TEXT NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SESSIONS")
        onCreate(db)
    }

    fun insertSession(session: WorkoutSession): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_TITLE, session.title)
            put(COL_SPORT_TYPE, session.sportType.name)
            put(COL_START_TIME, session.startTimeMillis)
            put(COL_END_TIME, session.endTimeMillis)
            put(COL_MOVING_SECONDS, session.movingSeconds)
            put(COL_ELAPSED_SECONDS, session.elapsedSeconds)
            put(COL_DISTANCE_METERS, session.distanceMeters)
            put(COL_AVG_SPEED, session.avgSpeedKmh)
            put(COL_MAX_SPEED, session.maxSpeedKmh)
            put(COL_SPLITS_JSON, encodeSplits(session.splits))
            put(COL_FUN_FACT_TEXT, session.funFactText)
            put(COL_FUN_FACT_CAT, session.funFactCategory)
        }
        return db.insert(TABLE_SESSIONS, null, values)
    }

    fun updateTitle(id: Long, newTitle: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_TITLE, newTitle)
        }
        db.update(TABLE_SESSIONS, values, "$COL_ID = ?", arrayOf(id.toString()))
    }

    fun deleteSession(id: Long) {
        writableDatabase.delete(TABLE_SESSIONS, "$COL_ID = ?", arrayOf(id.toString()))
    }

    fun getAllSessions(): List<WorkoutSession> {
        val list = mutableListOf<WorkoutSession>()
        val db = readableDatabase
        db.query(
            TABLE_SESSIONS,
            null,
            null,
            null,
            null,
            null,
            "$COL_START_TIME DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                list.add(readCursor(cursor))
            }
        }
        return list
    }

    fun getSessionById(id: Long): WorkoutSession? {
        val db = readableDatabase
        db.query(
            TABLE_SESSIONS,
            null,
            "$COL_ID = ?",
            arrayOf(id.toString()),
            null,
            null,
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) readCursor(cursor) else null
        }
    }

    private fun readCursor(cursor: android.database.Cursor): WorkoutSession {
        return WorkoutSession(
            id = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ID)),
            title = cursor.getString(cursor.getColumnIndexOrThrow(COL_TITLE)),
            sportType = SportType.valueOf(cursor.getString(cursor.getColumnIndexOrThrow(COL_SPORT_TYPE))),
            startTimeMillis = cursor.getLong(cursor.getColumnIndexOrThrow(COL_START_TIME)),
            endTimeMillis = cursor.getLong(cursor.getColumnIndexOrThrow(COL_END_TIME)),
            movingSeconds = cursor.getLong(cursor.getColumnIndexOrThrow(COL_MOVING_SECONDS)),
            elapsedSeconds = cursor.getLong(cursor.getColumnIndexOrThrow(COL_ELAPSED_SECONDS)),
            distanceMeters = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_DISTANCE_METERS)),
            avgSpeedKmh = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_AVG_SPEED)),
            maxSpeedKmh = cursor.getDouble(cursor.getColumnIndexOrThrow(COL_MAX_SPEED)),
            splits = decodeSplits(cursor.getString(cursor.getColumnIndexOrThrow(COL_SPLITS_JSON))),
            funFactText = cursor.getString(cursor.getColumnIndexOrThrow(COL_FUN_FACT_TEXT)),
            funFactCategory = cursor.getString(cursor.getColumnIndexOrThrow(COL_FUN_FACT_CAT))
        )
    }

    private fun encodeSplits(splits: List<KmSplit>): String {
        val arr = JSONArray()
        splits.forEach { split ->
            arr.put(
                JSONObject().apply {
                    put("kmIndex", split.kmIndex)
                    put("durationSeconds", split.durationSeconds)
                    put("avgSpeedKmh", split.avgSpeedKmh)
                    put("paceSecondsPerKm", split.paceSecondsPerKm)
                    put("isPartial", split.isPartial)
                }
            )
        }
        return arr.toString()
    }

    private fun decodeSplits(json: String): List<KmSplit> {
        val result = mutableListOf<KmSplit>()
        val arr = JSONArray(json)
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            result.add(
                KmSplit(
                    kmIndex = obj.getInt("kmIndex"),
                    durationSeconds = obj.getLong("durationSeconds"),
                    avgSpeedKmh = obj.getDouble("avgSpeedKmh"),
                    paceSecondsPerKm = obj.getLong("paceSecondsPerKm"),
                    isPartial = obj.optBoolean("isPartial", false)
                )
            )
        }
        return result
    }

    companion object {
        private const val DB_NAME = "spoint_workouts.db"
        private const val DB_VERSION = 1

        private const val TABLE_SESSIONS = "workout_sessions"
        private const val COL_ID = "id"
        private const val COL_TITLE = "title"
        private const val COL_SPORT_TYPE = "sport_type"
        private const val COL_START_TIME = "start_time"
        private const val COL_END_TIME = "end_time"
        private const val COL_MOVING_SECONDS = "moving_seconds"
        private const val COL_ELAPSED_SECONDS = "elapsed_seconds"
        private const val COL_DISTANCE_METERS = "distance_meters"
        private const val COL_AVG_SPEED = "avg_speed"
        private const val COL_MAX_SPEED = "max_speed"
        private const val COL_SPLITS_JSON = "splits_json"
        private const val COL_FUN_FACT_TEXT = "fun_fact_text"
        private const val COL_FUN_FACT_CAT = "fun_fact_cat"
    }
}
