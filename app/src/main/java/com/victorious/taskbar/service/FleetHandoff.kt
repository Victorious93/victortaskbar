package com.victorious.taskbar.service

import android.content.Context
import android.content.Intent
import android.widget.Toast

/** No permissions, tokens, prompts or captured screen data are transferred to either app. */
internal object FleetHandoff {
    fun assistant(context: Context) {
        val intent = Intent(FleetEntryPoints.ASSISTANT_ACTION)
            .setClassName(FleetEntryPoints.ASSISTANT_PACKAGE, FleetEntryPoints.ASSISTANT_CLASS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(context, "Victor Assistant needs a compatible DroidCommand-AI installation.", Toast.LENGTH_LONG).show()
        }
    }

    private fun homeIntent() = Intent(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_HOME)
        .setClassName(FleetEntryPoints.LAUNCHER_PACKAGE, FleetEntryPoints.LAUNCHER_HOME_CLASS)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun hasLauncher(context: Context): Boolean = runCatching {
        val info = context.packageManager.getActivityInfo(homeIntent().component!!, 0)
        info.enabled && info.exported && info.applicationInfo.enabled
    }.getOrDefault(false)

    fun launcher(context: Context) {
        val intent = homeIntent()
        if (!hasLauncher(context)) {
            Toast.makeText(context, "VictorLaunch is not installed.", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: Exception) {
            Toast.makeText(context, "VictorLaunch could not open.", Toast.LENGTH_SHORT).show()
        }
    }
}
