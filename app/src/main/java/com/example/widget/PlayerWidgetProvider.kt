package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Widget with the cover, the dotted waveform and the player buttons. */
open class PlayerWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = WidgetAction.of(intent.action)
        if (action == null) {
            super.onReceive(context, intent)
        } else {
            // Binding to the service is not allowed from a receiver's own context.
            runAsync { performWidgetAction(context.applicationContext, action) }
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, widgetIds: IntArray) {
        runAsync { SonoraWidgets.refresh(context.applicationContext) }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        widgetId: Int,
        newOptions: Bundle
    ) {
        runAsync { SonoraWidgets.refresh(context.applicationContext) }
    }

    private fun runAsync(block: suspend () -> Unit) {
        // Null when the receiver is called directly, not by a broadcast.
        val pending: PendingResult? = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w("SonoraWidget", "Widget update failed", e)
            } finally {
                pending?.finish()
            }
        }
    }
}

/** The same player as a small square: the cover drawn with dots and one button. */
class SquareWidgetProvider : PlayerWidgetProvider()
