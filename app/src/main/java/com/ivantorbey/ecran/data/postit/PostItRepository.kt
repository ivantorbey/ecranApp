package com.ivantorbey.ecran.data.postit

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ivantorbey.ecran.domain.PostIt
import com.ivantorbey.ecran.domain.PostItRules
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.Instant

private val Context.postItStore: DataStore<Preferences> by preferencesDataStore(name = "post_it")

/**
 * The single active family message, stored locally. Any source can write it: the settings
 * screen today, a small web page later.
 */
class PostItRepository(
    context: Context,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val store = context.applicationContext.postItStore

    private object Keys {
        val Message = stringPreferencesKey("message")
        val CreatedAt = longPreferencesKey("created_at")
    }

    val postIt: Flow<PostIt?> = store.data
        .map { prefs ->
            val message = prefs[Keys.Message] ?: return@map null
            val createdAt = prefs[Keys.CreatedAt] ?: return@map null
            PostIt(message, Instant.ofEpochMilli(createdAt))
        }
        .distinctUntilChanged()

    /** Replaces the message (the previous one disappears); an empty text clears it. */
    suspend fun publish(message: String) {
        val text = PostItRules.normalize(message)
        if (text.isEmpty()) return clear()
        store.edit {
            it[Keys.Message] = text
            it[Keys.CreatedAt] = clock.millis()
        }
    }

    suspend fun clear() {
        store.edit {
            it.remove(Keys.Message)
            it.remove(Keys.CreatedAt)
        }
    }
}
