package com.example.shoppinglist.utils

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

object AppUtils {
    fun reloadApp(context: Context) {
        Log.d("AppUtils", "Reloading application...")
        try {
            val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            intent?.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
            )
            context.startActivity(intent)


            if (context is Activity) {
                context.finish()
            }


            android.os.Process.killProcess(android.os.Process.myPid())
        } catch (e: Exception) {
            Log.e("AppUtils", "Error reloading app: ${e.message}", e)
        }
    }

    @Composable
    fun rememberReloadApp(): () -> Unit {
        val context = LocalContext.current
        return { reloadApp(context) }
    }
}