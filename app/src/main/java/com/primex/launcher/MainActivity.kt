package com.primex.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val background = Color.rgb(16, 17, 20)
    private var contentViewReady = false
    private var firstResume = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        renderHome()
    }

    override fun onResume() {
        super.onResume()
        // Skip the initial resume; refresh only after returning from another app.
        if (firstResume) firstResume = false
        else if (contentViewReady) renderHome()
    }

    private fun renderHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(24), dp(20), dp(12))
            setBackgroundColor(background)
        }

        val heading = TextView(this).apply {
            text = "PRIME"
            textSize = 25f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            letterSpacing = 0.12f
        }
        root.addView(heading)

        val subtitle = TextView(this).apply {
            text = "YOUR APPS"
            textSize = 11f
            setTextColor(0xFF9A9BA1.toInt())
            letterSpacing = 0.16f
            setPadding(0, dp(5), 0, dp(18))
        }
        root.addView(subtitle)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val grid = GridLayout(this).apply {
            columnCount = 4
            useDefaultMargins = false
        }

        val apps = loadLaunchableApps()
        if (apps.isEmpty()) {
            val empty = TextView(this).apply {
                text = "No launchable apps found"
                textSize = 14f
                setTextColor(Color.LTGRAY)
                gravity = Gravity.CENTER
            }
            root.addView(empty)
        } else {
            val cellWidth = (resources.displayMetrics.widthPixels - dp(40)) / 4
            apps.forEach { info ->
                val cell = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(3), dp(8), dp(3), dp(12))
                    isClickable = true
                    isFocusable = true
                    setOnClickListener {
                        val launch = packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)
                        if (launch != null) startActivity(launch)
                    }
                }
                val icon = ImageView(this).apply {
                    setImageDrawable(info.loadIcon(packageManager))
                    scaleType = ImageView.ScaleType.FIT_CENTER
                    contentDescription = info.loadLabel(packageManager).toString()
                }
                cell.addView(icon, LinearLayout.LayoutParams(dp(44), dp(44)))
                val label = TextView(this).apply {
                    text = info.loadLabel(packageManager).toString()
                    textSize = 11f
                    setTextColor(0xFFE8E8EA.toInt())
                    gravity = Gravity.CENTER
                    maxLines = 1
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(0, dp(6), 0, 0)
                }
                cell.addView(label, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
                ))
                grid.addView(cell, GridLayout.LayoutParams().apply {
                    width = cellWidth
                    height = GridLayout.LayoutParams.WRAP_CONTENT
                })
            }
            scroll.addView(grid)
            root.addView(scroll, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
            ))
        }

        setContentView(root)
        contentViewReady = true
    }

    private fun loadLaunchableApps(): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
