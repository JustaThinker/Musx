package com.musx.player.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/** BitChord's encrypted preference recovery: repair stale Keystore keysets, then migrate fallback data. */
internal object EncryptedAuthPreferences {
    private const val TAG = "MusxAuth"
    private const val KEYSET_ENTRY = "__androidx_security_crypto_encrypted_prefs_key_keyset__"
    private val opened = HashMap<String, SharedPreferences>()

    @Synchronized
    fun open(context: Context, name: String, fallbackName: String): SharedPreferences =
        opened.getOrPut(name) { resolve(context.applicationContext, name, fallbackName) }

    private fun resolve(context: Context, name: String, fallbackName: String): SharedPreferences {
        val encrypted = try {
            create(context, name)
        } catch (e: Throwable) {
            val stale = isUnverifiable(e) && context.getSharedPreferences(name, Context.MODE_PRIVATE).contains(KEYSET_ENTRY)
            if (!stale) {
                Log.w(TAG, "Encrypted store unavailable; using fallback preferences", e)
                return context.getSharedPreferences(fallbackName, Context.MODE_PRIVATE)
            }
            context.deleteSharedPreferences(name)
            try { create(context, name) } catch (retry: Throwable) {
                Log.w(TAG, "Could not recreate encrypted auth store; using fallback preferences", retry)
                return context.getSharedPreferences(fallbackName, Context.MODE_PRIVATE)
            }
        }
        moveFallback(context, fallbackName, encrypted)
        return encrypted
    }

    private fun create(context: Context, name: String): SharedPreferences = EncryptedSharedPreferences.create(
        context, name,
        MasterKey.Builder(context).setKeyScheme(MasterKey.KeyScheme.AES256_GCM).build(),
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
    )

    private fun moveFallback(context: Context, fallbackName: String, encrypted: SharedPreferences) {
        val plain = context.getSharedPreferences(fallbackName, Context.MODE_PRIVATE)
        val values = plain.all
        if (values.isEmpty()) return
        val edit = encrypted.edit()
        values.forEach { (key, value) -> when (value) {
            is String -> edit.putString(key, value)
            is Boolean -> edit.putBoolean(key, value)
            is Int -> edit.putInt(key, value)
            is Long -> edit.putLong(key, value)
            is Float -> edit.putFloat(key, value)
            is Set<*> -> edit.putStringSet(key, value.filterIsInstance<String>().toSet())
        } }
        if (!edit.commit()) return
        val stored = encrypted.all
        if (values.keys.any { stored[it] != values[it] }) return
        context.deleteSharedPreferences(fallbackName)
    }

    private fun isUnverifiable(error: Throwable): Boolean = generateSequence(error) { it.cause }
        .take(8).any {
            it is javax.crypto.AEADBadTagException ||
                it.javaClass.name.endsWith("InvalidProtocolBufferException") ||
                (it.javaClass.name == "android.security.KeyStoreException" && it.message.orEmpty().contains("VERIFICATION_FAILED", true))
        }
}
