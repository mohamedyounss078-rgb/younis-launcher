package com.younis.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.*

class MainActivity : Activity() {

    data class AppItem(val label: String, val pkg: String, val icon: Drawable)

    private lateinit var grid: GridView
    private var apps: List<AppItem> = emptyList()

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { /* الشاشة الرئيسية: لا تفعل شيئًا */ }

    override fun onResume() {
        super.onResume()
        apps = loadApps()
        grid.adapter = AppAdapter(apps)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val frame = FrameLayout(this)

        // خلفية: صورة الشعار
        val bgId = resources.getIdentifier("bg", "drawable", packageName)
        if (bgId != 0) {
            frame.addView(ImageView(this).apply {
                setImageResource(bgId)
                scaleType = ImageView.ScaleType.CENTER_CROP
            }, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        } else {
            frame.setBackgroundColor(Color.parseColor("#020B1F"))
        }
        // طبقة تعتيم خفيفة لتظهر الأيقونات بوضوح
        frame.addView(View(this).apply { setBackgroundColor(Color.parseColor("#55000000")) },
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), dp(44), dp(12), dp(14))
        }

        // الساعة والتاريخ
        root.addView(TextClock(this).apply {
            format12Hour = "h:mm"; format24Hour = "HH:mm"
            textSize = 54f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setShadowLayer(8f, 0f, 2f, Color.BLACK)
        })
        root.addView(TextClock(this).apply {
            format12Hour = "EEEE d MMMM"; format24Hour = "EEEE d MMMM"
            textSize = 15f; setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setShadowLayer(6f, 0f, 1f, Color.BLACK)
            setPadding(0, 0, 0, dp(16))
        })

        // شبكة كل التطبيقات
        grid = GridView(this).apply {
            numColumns = 4
            verticalSpacing = dp(16)
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            setOnItemClickListener { _, _, pos, _ ->
                packageManager.getLaunchIntentForPackage(apps[pos].pkg)?.let { startActivity(it) }
            }
        }
        root.addView(grid, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // الدوك السفلي: الهاتف، الرسائل، الكاميرا، المتصفح
        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(10), dp(8), dp(10))
            background = GradientDrawable().apply {
                cornerRadius = dp(28).toFloat()
                setColor(Color.parseColor("#66FFFFFF"))
            }
        }
        val dockIntents = listOf(
            Intent(Intent.ACTION_DIAL),
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:")),
            Intent(MediaStore.ACTION_IMAGE_CAPTURE),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://"))
        )
        for (i in dockIntents) {
            val ri = packageManager.resolveActivity(i, PackageManager.MATCH_DEFAULT_ONLY) ?: continue
            if (ri.activityInfo.packageName == "android") continue
            dock.addView(ImageView(this).apply {
                setImageDrawable(ri.loadIcon(packageManager))
                setOnClickListener { startActivity(i) }
            }, LinearLayout.LayoutParams(0, dp(54), 1f))
        }
        root.addView(dock, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        frame.addView(root, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        setContentView(frame)
    }

    private fun loadApps(): List<AppItem> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .map { AppItem(it.loadLabel(packageManager).toString(), it.activityInfo.packageName, it.loadIcon(packageManager)) }
            .sortedBy { it.label.lowercase() }
    }

    inner class AppAdapter(private val items: List<AppItem>) : BaseAdapter() {
        override fun getCount() = items.size
        override fun getItem(p: Int) = items[p]
        override fun getItemId(p: Int) = p.toLong()
        override fun getView(p: Int, convert: View?, parent: ViewGroup): View {
            val item = items[p]
            return LinearLayout(this@MainActivity).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                addView(ImageView(context).apply { setImageDrawable(item.icon) }, LinearLayout.LayoutParams(dp(54), dp(54)))
                addView(TextView(context).apply {
                    text = item.label; textSize = 12f
                    setTextColor(Color.WHITE); maxLines = 1
                    gravity = Gravity.CENTER
                    ellipsize = TextUtils.TruncateAt.END
                    setShadowLayer(6f, 0f, 1f, Color.BLACK)
                })
            }
        }
    }
}
