package com.horizon.workdeck.window

import android.content.Context
import android.content.Intent
import android.graphics.drawable.Drawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.horizon.workdeck.R

data class AppLaunchItem(
    val label: String,
    val packageName: String,
    val icon: Drawable
)

class ShortcutBubbleWindow(
    context: Context,
    windowManager: WindowManager,
    onWindowClosed: (String) -> Unit
) : BaseFloatingWindow(
    context = context,
    windowManager = windowManager,
    title = "App Launcher",
    bubbleIconRes = R.drawable.ic_apps,
    startAsBubble = true,
    onWindowClosed = onWindowClosed
) {
    override fun onCreateContentView(container: FrameLayout): View {
        val view = LayoutInflater.from(context).inflate(R.layout.view_window_apps, container, false)
        val recyclerView = view.findViewById<RecyclerView>(R.id.rvAppShortcuts)

        val installedApps = loadLaunchableApps()
        recyclerView.layoutManager = GridLayoutManager(context, 3)
        recyclerView.adapter = AppShortcutAdapter(installedApps) { item ->
            val launchIntent = context.packageManager.getLaunchIntentForPackage(item.packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
                minimizeToBubble()
            }
        }
        return view
    }

    private fun loadLaunchableApps(): List<AppLaunchItem> {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        return pm.queryIntentActivities(mainIntent, 0)
            .filter { it.activityInfo.packageName != context.packageName }
            .map { resolveInfo ->
                AppLaunchItem(
                    label = resolveInfo.loadLabel(pm).toString(),
                    packageName = resolveInfo.activityInfo.packageName,
                    icon = resolveInfo.loadIcon(pm)
                )
            }
            .sortedBy { it.label.lowercase() }
    }

    private class AppShortcutAdapter(
        private val items: List<AppLaunchItem>,
        private val onClick: (AppLaunchItem) -> Unit
    ) : RecyclerView.Adapter<AppShortcutAdapter.ViewHolder>() {

        class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
            val ivIcon: ImageView = view.findViewById(R.id.ivShortcutIcon)
            val tvName: TextView = view.findViewById(R.id.tvShortcutName)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_app_shortcut, parent, false)
            return ViewHolder(view)
        }

        override fun onBindViewHolder(holder: ViewHolder, position: Int) {
            val item = items[position]
            holder.ivIcon.setImageDrawable(item.icon)
            holder.tvName.text = item.label
            holder.itemView.setOnClickListener { onClick(item) }
        }

        override fun getItemCount(): Int = items.size
    }
}
