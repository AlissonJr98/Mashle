package com.mashle.app.data.local

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import net.zetetic.database.sqlcipher.SupportOpenHelperFactory
import java.io.File

/**
 * Implementação Android do driver do SQLDelight protegido por SQLCipher + Android Keystore.
 *
 * Também realiza migração automática e segura (uma única vez) caso exista o banco antigo
 * não criptografado das etapas anteriores (mashle.db), apagando o arquivo antigo em seguida
 * para que nenhum dado em texto puro permaneça no aparelho.
 */
class AndroidDatabaseDriverFactory(
    private val context: Context
) : DatabaseDriverFactory {

    override fun createDriver(): SqlDriver {
        // Carrega a biblioteca nativa do SQLCipher antes de abrir o banco
        System.loadLibrary("sqlcipher")

        val keyManager = DatabaseKeyManager(context)
        val passphrase = keyManager.getOrCreatePassphrase()

        val legacyData = readLegacyPlainDatabaseIfPresent()

        val supportFactory = SupportOpenHelperFactory(passphrase)
        val driver = AndroidSqliteDriver(
            schema = MashleDatabase.Schema,
            context = context,
            name = ENCRYPTED_DATABASE_NAME,
            factory = supportFactory
        )

        if (legacyData != null) {
            migrateLegacyDataIntoEncryptedDb(driver, legacyData)
            deleteLegacyPlainDatabaseFiles()
        }

        return driver
    }

    private fun readLegacyPlainDatabaseIfPresent(): LegacySnapshot? {
        val legacyFile = context.getDatabasePath(LEGACY_PLAIN_DATABASE_NAME)
        val encryptedFile = context.getDatabasePath(ENCRYPTED_DATABASE_NAME)
        if (!legacyFile.exists() || encryptedFile.exists()) return null
        if (!hasPlainSqliteHeader(legacyFile)) return null

        return runCatching {
            val db = SQLiteDatabase.openDatabase(
                legacyFile.path,
                null,
                SQLiteDatabase.OPEN_READONLY
            )
            db.use { plainDb ->
                val profile = plainDb.rawQuery(
                    "SELECT name, birth_date, sex, height_cm, target_weight_kg FROM user_profile WHERE id = 1",
                    null
                ).use { cursor ->
                    if (cursor.moveToFirst()) {
                        LegacyProfile(
                            name = cursor.getString(0),
                            birthDate = cursor.getString(1),
                            sex = cursor.getString(2),
                            heightCm = cursor.getDouble(3),
                            targetWeightKg = cursor.getDouble(4)
                        )
                    } else {
                        null
                    }
                }

                val weights = mutableListOf<LegacyWeight>()
                plainDb.rawQuery(
                    "SELECT weight_kg, recorded_at_epoch_millis, note FROM weight_entry ORDER BY id ASC",
                    null
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        weights += LegacyWeight(
                            weightKg = cursor.getDouble(0),
                            recordedAt = cursor.getLong(1),
                            note = if (cursor.isNull(2)) null else cursor.getString(2)
                        )
                    }
                }

                val measurements = mutableListOf<LegacyMeasurement>()
                plainDb.rawQuery(
                    "SELECT recorded_at_epoch_millis, waist_cm, hip_cm, chest_cm, arm_cm, thigh_cm, neck_cm FROM measurement_entry ORDER BY id ASC",
                    null
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        measurements += LegacyMeasurement(
                            recordedAt = cursor.getLong(0),
                            waistCm = if (cursor.isNull(1)) null else cursor.getDouble(1),
                            hipCm = if (cursor.isNull(2)) null else cursor.getDouble(2),
                            chestCm = if (cursor.isNull(3)) null else cursor.getDouble(3),
                            armCm = if (cursor.isNull(4)) null else cursor.getDouble(4),
                            thighCm = if (cursor.isNull(5)) null else cursor.getDouble(5),
                            neckCm = if (cursor.isNull(6)) null else cursor.getDouble(6)
                        )
                    }
                }

                LegacySnapshot(profile, weights, measurements)
            }
        }.getOrNull()
    }

    private fun migrateLegacyDataIntoEncryptedDb(driver: SqlDriver, snapshot: LegacySnapshot) {
        val db = MashleDatabase(driver)
        val queries = db.mashleDatabaseQueries
        queries.transaction {
            snapshot.profile?.let { p ->
                queries.upsertProfile(
                    name = p.name,
                    birthDate = p.birthDate,
                    sex = p.sex,
                    heightCm = p.heightCm,
                    targetWeightKg = p.targetWeightKg
                )
            }
            snapshot.weights.forEach { w ->
                queries.insertWeight(
                    weightKg = w.weightKg,
                    recordedAtEpochMillis = w.recordedAt,
                    note = w.note
                )
            }
            snapshot.measurements.forEach { m ->
                queries.insertMeasurement(
                    recordedAtEpochMillis = m.recordedAt,
                    waistCm = m.waistCm,
                    hipCm = m.hipCm,
                    chestCm = m.chestCm,
                    armCm = m.armCm,
                    thighCm = m.thighCm,
                    neckCm = m.neckCm
                )
            }
        }
    }

    private fun deleteLegacyPlainDatabaseFiles() {
        val basePath = context.getDatabasePath(LEGACY_PLAIN_DATABASE_NAME).path
        listOf("", "-wal", "-shm", "-journal").forEach { suffix ->
            runCatching { File(basePath + suffix).delete() }
        }
    }

    private fun hasPlainSqliteHeader(file: File): Boolean = runCatching {
        val header = ByteArray(16)
        file.inputStream().use { input ->
            if (input.read(header) < 16) return@runCatching false
        }
        String(header, Charsets.US_ASCII) == "SQLite format 3\u0000"
    }.getOrDefault(false)

    private data class LegacyProfile(
        val name: String,
        val birthDate: String,
        val sex: String,
        val heightCm: Double,
        val targetWeightKg: Double
    )

    private data class LegacyWeight(
        val weightKg: Double,
        val recordedAt: Long,
        val note: String?
    )

    private data class LegacyMeasurement(
        val recordedAt: Long,
        val waistCm: Double?,
        val hipCm: Double?,
        val chestCm: Double?,
        val armCm: Double?,
        val thighCm: Double?,
        val neckCm: Double?
    )

    private data class LegacySnapshot(
        val profile: LegacyProfile?,
        val weights: List<LegacyWeight>,
        val measurements: List<LegacyMeasurement>
    )
}
