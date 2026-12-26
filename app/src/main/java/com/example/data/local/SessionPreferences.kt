package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.appearance.AppIconOption
import com.example.ui.theme.CustomPaletteConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.holdOnDataStore: DataStore<Preferences> by preferencesDataStore(name = "holdon_prefs")

data class SyncMetadata(
    val lastSyncAt: Long = 0L,
    val lastSyncCount: Int = 0,
)

class SessionPreferences(private val context: Context) {
    private val keyGuestMode = booleanPreferencesKey("guest_mode_enabled")
    private val keyLastSyncAt = longPreferencesKey("last_cloud_sync_at")
    private val keyLastSyncCount = intPreferencesKey("last_cloud_sync_count")
    private val keySelectedIconId = stringPreferencesKey("selected_app_icon_id")
    private val keyPaletteBgHex = stringPreferencesKey("palette_bg_hex")
    private val keyPalettePrimaryHex = stringPreferencesKey("palette_primary_hex")
    private val keyPaletteSecondaryHex = stringPreferencesKey("palette_secondary_hex")
    private val keyLastDismissedClipboardUrl = stringPreferencesKey("last_dismissed_clipboard_url")
    private val keyLastSavedClipboardUrl = stringPreferencesKey("last_saved_clipboard_url")

    val guestModeFlow: Flow<Boolean> = context.holdOnDataStore.data.map { prefs ->
        prefs[keyGuestMode] ?: false
    }

    val syncMetadataFlow: Flow<SyncMetadata> = context.holdOnDataStore.data.map { prefs ->
        SyncMetadata(
            lastSyncAt = prefs[keyLastSyncAt] ?: 0L,
            lastSyncCount = prefs[keyLastSyncCount] ?: 0,
        )
    }

    val selectedIconIdFlow: Flow<String> = context.holdOnDataStore.data.map { prefs ->
        prefs[keySelectedIconId] ?: AppIconOption.DEFAULT.id
    }

    val customPaletteFlow: Flow<CustomPaletteConfig> = context.holdOnDataStore.data.map { prefs ->
        CustomPaletteConfig(
            backgroundHex = prefs[keyPaletteBgHex] ?: CustomPaletteConfig.DEFAULT_BG_HEX,
            primaryHex = prefs[keyPalettePrimaryHex] ?: CustomPaletteConfig.DEFAULT_PRIMARY_HEX,
            secondaryHex = prefs[keyPaletteSecondaryHex] ?: CustomPaletteConfig.DEFAULT_SECONDARY_HEX,
        )
    }

    val lastDismissedClipboardUrlFlow: Flow<String> = context.holdOnDataStore.data.map { prefs ->
        prefs[keyLastDismissedClipboardUrl].orEmpty()
    }

    val lastSavedClipboardUrlFlow: Flow<String> = context.holdOnDataStore.data.map { prefs ->
        prefs[keyLastSavedClipboardUrl].orEmpty()
    }

    suspend fun setGuestMode(enabled: Boolean) {
        context.holdOnDataStore.edit { prefs ->
            prefs[keyGuestMode] = enabled
        }
    }

    suspend fun recordCloudSync(timestamp: Long, itemCount: Int) {
        context.holdOnDataStore.edit { prefs ->
            prefs[keyLastSyncAt] = timestamp
            prefs[keyLastSyncCount] = itemCount
        }
    }

    suspend fun setSelectedIconId(iconId: String) {
        context.holdOnDataStore.edit { prefs ->
            prefs[keySelectedIconId] = iconId
        }
    }

    suspend fun setCustomPalette(palette: CustomPaletteConfig) {
        context.holdOnDataStore.edit { prefs ->
            prefs[keyPaletteBgHex] = palette.backgroundHex
            prefs[keyPalettePrimaryHex] = palette.primaryHex
            prefs[keyPaletteSecondaryHex] = palette.secondaryHex
        }
    }

    suspend fun setLastDismissedClipboardUrl(normalizedUrl: String) {
        context.holdOnDataStore.edit { prefs ->
            prefs[keyLastDismissedClipboardUrl] = normalizedUrl
        }
    }

    suspend fun setLastSavedClipboardUrl(normalizedUrl: String) {
        context.holdOnDataStore.edit { prefs ->
            prefs[keyLastSavedClipboardUrl] = normalizedUrl
        }
    }
}
