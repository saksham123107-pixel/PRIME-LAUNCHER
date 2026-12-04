package com.primex.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.ResolveInfo
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val pageBackgroundColor = Color.rgb(16, 17, 20)
    private val surface = Color.rgb(29, 31, 37)
    private val accent = Color.rgb(255, 138, 0)
    private var contentViewReady = false
    private var firstResume = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = pageBackgroundColor
        window.navigationBarColor = pageBackgroundColor
        renderHome()
    }

    override fun onResume() {
        super.onResume()
        if (firstResume) firstResume = false
        else if (contentViewReady) renderHome()
    }

    private fun renderHome() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(14))
            setBackgroundColor(pageBackgroundColor)
        }

        val topRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(TextView(this).apply {
            text = "PRIME"
            textSize = 27f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            letterSpacing = 0.13f
        })
        brand.addView(TextView(this).apply {
            text = "YOUR SPACE. YOUR SPEED."
            textSize = 9f
            setTextColor(0xFF858891.toInt())
            letterSpacing = 0.13f
            setPadding(0, dp(2), 0, 0)
        })
        topRow.addView(brand, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        topRow.addView(TextView(this).apply {
            text = "●  LIGHT"
            textSize = 10f
            setTextColor(0xFFFFB45C.toInt())
            letterSpacing = 0.06f
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = roundedDrawable(0xFF292117.toInt(), dp(18).toFloat())
        })
        root.addView(topRow)

        val search = EditText(this).apply {
            hint = "Search your apps"
            textSize = 14f
            setTextColor(0xFFF3F3F5.toInt())
            setHintTextColor(0xFF858891.toInt())
            isSingleLine = true
            background = null
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(14), 0, dp(14), 0)
        }
        val searchShell = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedDrawable(surface, dp(16).toFloat())
            setPadding(dp(4), 0, dp(4), 0)
            addView(TextView(this@MainActivity).apply {
                text = "⌕"
                textSize = 25f
                setTextColor(accent)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(42), dp(50)))
            addView(search, LinearLayout.LayoutParams(0, dp(50), 1f))
        }
        root.addView(searchShell, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(54)
        ).apply { topMargin = dp(24) })

        val section = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(24), dp(2), dp(12))
        }
        section.addView(TextView(this@MainActivity).apply {
            text = "ALL APPS"
            textSize = 11f
            setTextColor(0xFFB8BAC2.toInt())
            letterSpacing = 0.15f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        val countLabel = TextView(this).apply {
            textSize = 10f
            setTextColor(0xFF858891.toInt())
        }
        section.addView(countLabel)
        root.addView(section)

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setPadding(0, 0, 0, dp(8))
        }
        val contentColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val grid = GridLayout(this).apply {
            columnCount = 4
            useDefaultMargins = false
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }
        val emptyState = TextView(this).apply {
            text = "No apps found"
            textSize = 13f
            setTextColor(0xFF858891.toInt())
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, dp(36), 0, dp(36))
        }

        val apps = loadLaunchableApps()
        if (apps.isEmpty()) {
            emptyState.text = "No launchable apps found"
            emptyState.visibility = View.VISIBLE
        }
        val cellWidth = (resources.displayMetrics.widthPixels - dp(44)) / 4
        val cells = ArrayList<Pair<View, String>>(apps.size)
        val animateTiles = animationsEnabled()
        apps.forEachIndexed { index, info ->
            val labelText = info.loadLabel(packageManager).toString()
            val cell = createAppCell(info, labelText)
            grid.addView(cell, GridLayout.LayoutParams().apply {
                width = cellWidth
                height = dp(98)
                setMargins(0, dp(2), 0, dp(8))
            })
            cells.add(cell to labelText.lowercase())

            if (animateTiles && index < 12) {
                cell.alpha = 0f
                cell.translationY = dp(8).toFloat()
                cell.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(index * 12L)
                    .setDuration(180L)
                    .start()
            }
        }

        countLabel.text = "${apps.size} INSTALLED"
        contentColumn.addView(grid)
        contentColumn.addView(emptyState)
        scroll.addView(contentColumn)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim()?.lowercase().orEmpty()
                var visibleCount = 0
                cells.forEach { (view, label) ->
                    val visible = query.isEmpty() || label.contains(query)
                    view.visibility = if (visible) View.VISIBLE else View.GONE
                    if (visible) visibleCount++
                }
                emptyState.visibility = if (visibleCount == 0) View.VISIBLE else View.GONE
                countLabel.text = if (query.isEmpty()) {
                    "${apps.size} INSTALLED"
                } else {
                    "$visibleCount FOUND"
                }
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        setContentView(root)
        contentViewReady = true
    }

    private fun createAppCell(info: ResolveInfo, labelText: String): View {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(7), dp(4), dp(5))
            isClickable = true
            isFocusable = true
            background = RippleDrawable(
                ColorStateList.valueOf(0x33FFFFFF),
                roundedDrawable(0xFF1D1F25.toInt(), dp(16).toFloat()),
                roundedDrawable(Color.WHITE, dp(16).toFloat())
            )
            contentDescription = labelText
            setOnClickListener {
                val launch = packageManager.getLaunchIntentForPackage(info.activityInfo.packageName)
                if (launch != null) startActivity(launch)
            }
        }

        val icon = ImageView(this).apply {
            setImageDrawable(info.loadIcon(packageManager))
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = labelText
        }
        cell.addView(icon, LinearLayout.LayoutParams(dp(42), dp(42)))
        cell.addView(TextView(this).apply {
            text = labelText
            textSize = 10.5f
            setTextColor(0xFFE8E8EA.toInt())
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(8), 0, 0)
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        return cell
    }

    private fun loadLaunchableApps(): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(packageManager).toString().lowercase() }
    }

    private fun animationsEnabled(): Boolean {
        return try {
            Settings.Global.getFloat(
                contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        } catch (_: Exception) {
            true
        }
    }

    private fun roundedDrawable(color: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
