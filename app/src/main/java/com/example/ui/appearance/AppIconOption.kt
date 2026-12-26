package com.example.ui.appearance

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.annotation.DrawableRes
import com.example.MainActivity
import com.example.R

enum class AppIconOption(
    val id: String,
    val titleZh: String,
    val subtitleEn: String,
    val aliasSuffix: String,
    @param:DrawableRes val previewResId: Int,
) {
    DYNAMIC_POCKET(
        id = "dynamic_pocket",
        titleZh = "隨手收納",
        subtitleEn = "Dynamic Pocket",
        aliasSuffix = "IconDynamicPocketAlias",
        previewResId = R.drawable.icon_preview_dynamic_pocket,
    ),
    GLOWING_CLIP(
        id = "glowing_clip",
        titleZh = "暫存光速夾",
        subtitleEn = "Glowing Vault-Clip",
        aliasSuffix = "IconGlowingClipAlias",
        previewResId = R.drawable.icon_preview_glowing_clip,
    ),
    FRIENDLY_HAND(
        id = "friendly_hand",
        titleZh = "託付掌心",
        subtitleEn = "Friendly Catch/Hand",
        aliasSuffix = "IconFriendlyHandAlias",
        previewResId = R.drawable.icon_preview_friendly_hand,
    ),
    MONOGRAM_LOOP(
        id = "monogram_loop",
        titleZh = "字母 H 與無限環",
        subtitleEn = "Monogram H + Infinite Loop",
        aliasSuffix = "IconMonogramLoopAlias",
        previewResId = R.drawable.icon_preview_monogram_loop,
    ),
    MAGNET_BOX(
        id = "magnet_box",
        titleZh = "磁吸收集箱",
        subtitleEn = "Magnet Box",
        aliasSuffix = "IconMagnetBoxAlias",
        previewResId = R.drawable.icon_preview_magnet_box,
    ),
    QUICK_BOOKMARK(
        id = "quick_bookmark",
        titleZh = "一鍵書籤",
        subtitleEn = "Quick Bookmark & Spark",
        aliasSuffix = "IconQuickBookmarkAlias",
        previewResId = R.drawable.icon_preview_quick_bookmark,
    ),
    NESTED_FOLD(
        id = "nested_fold",
        titleZh = "層疊檔案夾",
        subtitleEn = "Nested Archive Fold",
        aliasSuffix = "IconNestedFoldAlias",
        previewResId = R.drawable.icon_preview_nested_fold,
    ),
    MASCOT_POCKET(
        id = "mascot_pocket",
        titleZh = "陪伴系小盒",
        subtitleEn = "Playful Mascot Pocket",
        aliasSuffix = "IconMascotPocketAlias",
        previewResId = R.drawable.icon_preview_mascot_pocket,
    );

    companion object {
        val DEFAULT: AppIconOption = DYNAMIC_POCKET

        fun fromId(id: String?): AppIconOption =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

object AppIconManager {
    /**
     * Switches the active launcher activity-alias while keeping MainActivity permanently enabled
     * so ACTION_SEND share intents continue working across icon changes.
     *
     * Note: AGP expands leading-dot manifest names (`.Icon*Alias`) against `namespace`
     * (`com.example`), while `context.packageName` returns `applicationId`
     * (`com.aistudio.holdon.vkrpzm`).
     */
    fun applyIcon(context: Context, target: AppIconOption): Result<Unit> = runCatching {
        val pm = context.packageManager
        val appPackage = context.packageName
        val aliasNamespace = MainActivity::class.java.`package`?.name ?: "com.example"

        val targetComponent = ComponentName(appPackage, "$aliasNamespace.${target.aliasSuffix}")
        pm.setComponentEnabledSetting(
            targetComponent,
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP,
        )

        AppIconOption.entries.forEach { option ->
            if (option != target) {
                val component = ComponentName(appPackage, "$aliasNamespace.${option.aliasSuffix}")
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }.onFailure { err ->
        Log.e("AppIconManager", "Failed to switch app icon to ${target.id}", err)
    }
}
