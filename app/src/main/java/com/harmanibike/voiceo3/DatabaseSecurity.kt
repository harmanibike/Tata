package com.harmanibike.voiceo3

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import net.zetetic.database.sqlcipher.SQLiteDatabase
import java.io.File
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.spec.GCMParameterSpec

internal data class DatabaseSecurityBootstrap(
    val passphrase: ByteArray,
    val legacyDatabase: File?
)

/**
 * Creates and protects a random SQLCipher key with a non-exportable Android Keystore key.
 * The database passphrase itself is stored only as AES-GCM ciphertext in app-private preferences.
 */
internal object DatabaseSecurity {
    private const val KEY_ALIAS = "tata_ai_database_wrap_key_v1"
    private const val PREFS_NAME = "tata_database_security"
    private const val PREF_IV = "wrapped_key_iv"
    private const val PREF_CIPHERTEXT = "wrapped_database_key"
    private const val DATABASE_NAME = "tata_ai.db"
    private const val LEGACY_SUFFIX = ".plaintext-migration"
    private const val GCM_TAG_BITS = 128

    fun prepare(context: Context): DatabaseSecurityBootstrap {
        System.loadLibrary("sqlcipher")

        val databaseFile = context.getDatabasePath(DATABASE_NAME)
        val legacyFile = File(databaseFile.parentFile, DATABASE_NAME + LEGACY_SUFFIX)
        val passphrase = loadOrCreatePassphrase(context, databaseFile)

        if (isPlaintextSQLite(databaseFile)) {
            check(!legacyFile.exists()) {
                "Database lama dan salinan migrasi sama-sama ditemukan. Data dipertahankan; perlu pemeriksaan sebelum melanjutkan."
            }
            checkpointPlaintextDatabase(databaseFile)
            listOf(File(databaseFile.path + "-wal"), File(databaseFile.path + "-shm")).forEach { sidecar ->
                check(!sidecar.exists() || sidecar.delete()) {
                    "File sementara database lama tidak dapat dibersihkan. Database asli tetap dipertahankan."
                }
            }
            check(databaseFile.renameTo(legacyFile)) {
                "Database lama tidak dapat dipindahkan untuk enkripsi. Data asli tidak dihapus."
            }
        }

        return DatabaseSecurityBootstrap(passphrase, legacyFile.takeIf { it.exists() })
    }

    private fun loadOrCreatePassphrase(context: Context, databaseFile: File): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val ivText = prefs.getString(PREF_IV, null)
        val cipherText = prefs.getString(PREF_CIPHERTEXT, null)

        if (ivText != null || cipherText != null) {
            check(!ivText.isNullOrBlank() && !cipherText.isNullOrBlank()) {
                "Kunci database Tata tidak lengkap. Database tidak akan dihapus atau dibuat ulang."
            }
            val key = getOrCreateWrappingKey(create = false)
            val iv = Base64.decode(ivText, Base64.NO_WRAP)
            val encrypted = Base64.decode(cipherText, Base64.NO_WRAP)
            return Cipher.getInstance("AES/GCM/NoPadding").run {
                init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                doFinal(encrypted)
            }
        }

        check(!databaseFile.exists() || isPlaintextSQLite(databaseFile) || databaseFile.length() == 0L) {
            "Database terenkripsi ditemukan tetapi kunci pemulihannya tidak tersedia. Data asli dipertahankan; jangan hapus aplikasi atau database."
        }

        val passphrase = ByteArray(32).also(SecureRandom()::nextBytes)
        val wrappingKey = getOrCreateWrappingKey(create = true)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, wrappingKey)
        val encrypted = cipher.doFinal(passphrase)
        val saved = prefs.edit()
            .putString(PREF_IV, Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
            .putString(PREF_CIPHERTEXT, Base64.encodeToString(encrypted, Base64.NO_WRAP))
            .commit()
        check(saved) { "Kunci keamanan database tidak dapat disimpan. Database belum dibuka." }
        return passphrase
    }

    private fun getOrCreateWrappingKey(create: Boolean): java.security.Key {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val existing = keyStore.getKey(KEY_ALIAS, null)
        if (existing != null) return existing
        check(create) { "Kunci Android Keystore Tata tidak ditemukan. Database tidak akan dihapus." }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun isPlaintextSQLite(file: File): Boolean {
        if (!file.isFile || file.length() < 16L) return false
        val expected = "SQLite format 3\u0000".toByteArray(Charsets.US_ASCII)
        return runCatching {
            file.inputStream().use { input ->
                val actual = ByteArray(expected.size)
                input.read(actual) == actual.size && actual.contentEquals(expected)
            }
        }.getOrDefault(false)
    }

    private fun checkpointPlaintextDatabase(file: File) {
        val database = android.database.sqlite.SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            android.database.sqlite.SQLiteDatabase.OPEN_READWRITE
        )
        try {
            val checkpointed = database.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { cursor ->
                cursor.moveToFirst() && cursor.getInt(0) == 0 && cursor.getInt(1) == cursor.getInt(2)
            }
            check(checkpointed) {
                "Database lama masih memiliki transaksi yang belum tersimpan. Data asli dipertahankan untuk dicoba kembali."
            }
        } finally {
            database.close()
        }
    }
}
