package com.example.animlauncher

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Intent
import android.graphics.drawable.Drawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.AnimationUtils
import android.widget.BaseAdapter
import android.widget.GridView
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity

data class AppItem(val label: String, val icon: Drawable, val component: ComponentName)

class MainActivity : AppCompatActivity() {

    private lateinit var grid: GridView
    private var apps: List<AppItem> = emptyList()
    private var lastCount = -1

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        grid = findViewById(R.id.grid)

        // Launcher-də geri düyməsi heç nə etməməlidir
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {}
        })

        grid.setOnItemClickListener { _, view, position, _ -> launch(apps[position], view) }
        loadApps()
    }

    override fun onResume() {
        super.onResume()
        if (queryCount() != lastCount) loadApps()
        // Tətbiqdən qayıdanda "bağlanış" effekti: şəbəkə içəri yaxınlaşır
        grid.startAnimation(AnimationUtils.loadAnimation(this, R.anim.grid_in))
    }

    private fun mainIntent() =
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)

    private fun queryCount() =
        packageManager.queryIntentActivities(mainIntent(), 0)
            .count { it.activityInfo.packageName != packageName }

    private fun loadApps() {
        val pm = packageManager
        val list = pm.queryIntentActivities(mainIntent(), 0)
            .filter { it.activityInfo.packageName != packageName }
            .map {
                AppItem(
                    it.loadLabel(pm).toString(),
                    it.loadIcon(pm),
                    ComponentName(it.activityInfo.packageName, it.activityInfo.name)
                )
            }
            .sortedBy { it.label.lowercase() }
        lastCount = list.size
        apps = list
        grid.adapter = AppAdapter()
    }

    // Açılış effekti: tətbiq ikonun yerindən böyüyərək açılır
    private fun launch(item: AppItem, view: View) {
        val intent = mainIntent()
            .setComponent(item.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val options = ActivityOptions.makeScaleUpAnimation(view, 0, 0, view.width, view.height)
        try {
            startActivity(intent, options.toBundle())
        } catch (e: Exception) {
            Toast.makeText(this, "Açıla bilmədi", Toast.LENGTH_SHORT).show()
        }
    }

    private inner class AppAdapter : BaseAdapter() {
        override fun getCount() = apps.size
        override fun getItem(position: Int) = apps[position]
        override fun getItemId(position: Int) = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val v = convertView
                ?: LayoutInflater.from(parent.context).inflate(R.layout.item_app, parent, false)
            val item = apps[position]
            v.findViewById<ImageView>(R.id.icon).setImageDrawable(item.icon)
            v.findViewById<TextView>(R.id.label).text = item.label
            return v
        }
    }
}
