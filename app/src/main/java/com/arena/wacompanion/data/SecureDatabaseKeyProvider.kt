package com.arena.wacompanion.data

import android.content.Context
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.security.SecureRandom
import javax.inject.Inject
import javax.inject.Singleton

/** Keeps SQLCipher key material out of the database and normal preferences. */
@Singleton
class SecureDatabaseKeyProvider @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = EncryptedSharedPreferences.create(
        context,
        "secure_database_key",
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    fun passphrase(): ByteArray {
        preferences.getString(KEY, null)?.let { return Base64.decode(it, Base64.NO_WRAP) }
        val generated = ByteArray(32).also(SecureRandom()::nextBytes)
        preferences.edit().putString(KEY, Base64.encodeToString(generated, Base64.NO_WRAP)).commit()
        return generated
    }

    private companion object { const val KEY = "passphrase" }
}
