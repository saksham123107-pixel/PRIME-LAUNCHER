package com.primex.launcher

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val bgColor = Color.rgb(16, 17, 20)
    private val accent = Color.rgb(255, 138, 0)
    private val glass = 0x14FFFFFF
    private val glassStroke = 0x1FFFFFFF

    private lateinit var root: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var grid: GridLayout
    private lateinit var dockLabel: TextView
    private lateinit var dockShell: LinearLayout
    private lateinit var dockScroll: HorizontalScrollView
    private lateinit var dockRow: LinearLayout
    private lateinit var emptyState: TextView
    private lateinit var countLabel: TextView
    private lateinit var search: EditText
    private lateinit var defaultHint: TextView

    private val prefs: SharedPreferences by lazy { getSharedPreferences("prime", MODE_PRIVATE) }
    private val favorites = ArrayList<String>()
    private val cells = ArrayList<Pair<View, String>>()
    private var installed: List<ResolveInfo> = emptyList()
    private var installedKey = ""
    private var uiBuilt = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadFavorites()
        buildUi()
        applyEdgeToEdge()
        refreshApps(restoreScroll = false)
    }

    override fun onResume() {
        super.onResume()
        if (uiBuilt) {
            refreshApps(restoreScroll = true)
            updateDefaultHint()
        }
    }

    private fun buildUi() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(14))
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0xC90A0B0D.toInt(), 0xEA0A0B0D.toInt())
            )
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
            setShadowLayer(dp(10).toFloat(), 0f, dp(2).toFloat(), 0x99000000.toInt())
        })
        brand.addView(TextView(this).apply {
            text = "YOUR SPACE. YOUR SPEED."
            textSize = 9f
            setTextColor(0xFFA8ABB4.toInt())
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
            background = glassDrawable(dp(18).toFloat(), 0x2BFF8A00, 0x4DFF8A00)
        })
        root.addView(topRow)

        defaultHint = TextView(this).apply {
            text = "TAP TO SET PRIME AS YOUR HOME APP"
            textSize = 10f
            setTextColor(accent)
            letterSpacing = 0.08f
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            setPadding(dp(12), dp(11), dp(12), dp(11))
            background = glassDrawable(dp(14).toFloat(), 0x24FF8A00, 0x59FF8A00)
            setOnClickListener { openHomeSettings() }
        }
        root.addView(defaultHint, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(16) })
        updateDefaultHint()

        search = EditText(this).apply {
            hint = "Search your apps"
            textSize = 14f
            setTextColor(0xFFF5FFFFFF.toInt())
            setHintTextColor(0xFF8CFFFFFF.toInt())
            setSingleLine(true)
            background = null
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setPadding(dp(14), 0, dp(14), 0)
        }
        val searchShell = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = glassDrawable(dp(18).toFloat())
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

        dockLabel = TextView(this).apply {
            text = "PINNED"
            textSize = 11f
            setTextColor(0xFFB8BAC2.toInt())
            letterSpacing = 0.15f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setPadding(dp(2), dp(24), dp(2), dp(10))
            visibility = View.GONE
        }
        root.addView(dockLabel)

        dockRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        dockScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            overScrollMode = View.OVER_SCROLL_NEVER
            clipToPadding = false
            addView(dockRow, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ))
        }
        dockShell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glassDrawable(dp(22).toFloat())
            setPadding(dp(8), dp(4), dp(8), dp(4))
            addView(dockScroll)
            visibility = View.GONE
        }
        root.addView(dockShell)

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
        countLabel = TextView(this).apply {
            textSize = 10f
            setTextColor(0xFF858891.toInt())
        }
        section.addView(countLabel)
        root.addView(section)

        scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
            setPadding(0, 0, 0, dp(8))
        }
        val contentColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        grid = GridLayout(this).apply {
            columnCount = 4
            useDefaultMargins = false
            alignmentMode = GridLayout.ALIGN_BOUNDS
        }
        emptyState = TextView(this).apply {
            text = "No apps found"
            textSize = 13f
            setTextColor(0xFF858891.toInt())
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, dp(36), 0, dp(36))
        }
        contentColumn.addView(grid)
        contentColumn.addView(emptyState)
        scroll.addView(contentColumn)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                applyFilter()
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })

        setContentView(root)
        applyInsets()
        uiBuilt = true
    }

    private fun refreshApps(restoreScroll: Boolean) {
        val apps = loadLaunchableApps()
        val key = apps.joinToString("|") {
            it.activityInfo.packageName + "/" + it.activityInfo.name
        }
        if (key == installedKey) return
        installedKey = key
        installed = apps
        rebuildSections(if (restoreScroll) scroll.scrollY else 0)
    }

    private fun rebuildSections(scrollY: Int) {
        buildDock()
        buildGrid()
        applyFilter()
        scroll.post { scroll.scrollTo(0, scrollY) }
    }

    private fun buildGrid() {
        grid.removeAllViews()
        cells.clear()
        val pinned = favorites.toHashSet()
        val cellWidth = (resources.displayMetrics.widthPixels - dp(44)) / 4
        val animateTiles = animationsEnabled()
        var position = 0
        installed.forEach { info ->
            if (info.activityInfo.packageName in pinned) return@forEach
            val labelText = info.loadLabel(packageManager).toString()
            val cell = createAppCell(info, labelText)
            grid.addView(cell, GridLayout.LayoutParams().apply {
                width = cellWidth
                height = dp(98)
                setMargins(0, dp(2), 0, dp(8))
            })
            cells.add(cell to labelText.lowercase())

            if (animateTiles && position < 12) {
                cell.alpha = 0f
                cell.translationY = dp(8).toFloat()
                cell.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(position * 12L)
                    .setDuration(180L)
                    .start()
            }
            position++
        }
    }

    private fun buildDock() {
        dockRow.removeAllViews()
        val byPackage = installed.associateBy { it.activityInfo.packageName }
        val pinned = ArrayList<String>()
        favorites.forEach { packageName ->
            val info = byPackage[packageName] ?: return@forEach
            pinned.add(packageName)
            dockRow.addView(createDockCell(info), LinearLayout.LayoutParams(
                dp(66), dp(62)
            ).apply { rightMargin = dp(6) })
        }
        if (pinned.size != favorites.size) {
            favorites.clear()
            favorites.addAll(pinned)
            saveFavorites()
        }
        val visible = pinned.isNotEmpty()
        dockLabel.visibility = if (visible) View.VISIBLE else View.GONE
        dockShell.visibility = if (visible) View.VISIBLE else View.GONE
    }

    private fun applyFilter() {
        val query = search.text?.toString()?.trim()?.lowercase().orEmpty()
        var visibleCount = 0
        cells.forEach { (view, label) ->
            val visible = query.isEmpty() || label.contains(query)
            view.visibility = if (visible) View.VISIBLE else View.GONE
            if (visible) visibleCount++
        }
        emptyState.visibility = if (visibleCount == 0) View.VISIBLE else View.GONE
        emptyState.text = when {
            query.isNotEmpty() -> "No apps match your search"
            installed.size > cells.size -> "Every app is pinned above"
            else -> "No launchable apps found"
        }
        countLabel.text = if (query.isEmpty()) {
            "${cells.size} INSTALLED"
        } else {
            "$visibleCount FOUND"
        }
    }

    private fun createAppCell(info: ResolveInfo, labelText: String): View {
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(4), dp(7), dp(4), dp(5))
            isClickable = true
            isFocusable = true
            background = RippleDrawable(
                ColorStateList.valueOf(0x2EFFFFFF),
                null,
                roundedDrawable(Color.WHITE, dp(20).toFloat())
            )
            contentDescription = labelText
            setOnClickListener { launchApp(info.activityInfo.packageName) }
            setOnLongClickListener {
                toggleFavorite(info.activityInfo.packageName)
                true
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

    private fun createDockCell(info: ResolveInfo): View {
        val labelText = info.loadLabel(packageManager).toString()
        val cell = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(2), dp(6), dp(2), dp(4))
            isClickable = true
            isFocusable = true
            background = RippleDrawable(
                ColorStateList.valueOf(0x2EFFFFFF),
                null,
                roundedDrawable(Color.WHITE, dp(16).toFloat())
            )
            contentDescription = labelText
            setOnClickListener { launchApp(info.activityInfo.packageName) }
            setOnLongClickListener {
                toggleFavorite(info.activityInfo.packageName)
                true
            }
        }
        cell.addView(ImageView(this).apply {
            setImageDrawable(info.loadIcon(packageManager))
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = labelText
        }, LinearLayout.LayoutParams(dp(34), dp(34)))
        cell.addView(TextView(this).apply {
            text = labelText
            textSize = 9f
            setTextColor(0xFFE8E8EA.toInt())
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(5), 0, 0)
        }, LinearLayout.LayoutParams(dp(60), ViewGroup.LayoutParams.WRAP_CONTENT))
        return cell
    }

    private fun launchApp(packageName: String) {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
        if (launch != null) startActivity(launch)
    }

    private fun toggleFavorite(packageName: String) {
        val removed = favorites.remove(packageName)
        if (!removed) favorites.add(packageName)
        saveFavorites()
        Toast.makeText(
            this,
            if (removed) "Removed from favorites" else "Pinned to favorites",
            Toast.LENGTH_SHORT
        ).show()
        rebuildSections(scroll.scrollY)
    }

    private fun loadFavorites() {
        favorites.clear()
        val stored = prefs.getString("favorites", "").orEmpty()
        if (stored.isNotEmpty()) {
            favorites.addAll(stored.split("\n").filter { it.isNotBlank() })
        }
    }

    private fun saveFavorites() {
        prefs.edit().putString("favorites", favorites.joinToString("\n")).apply()
    }

    private fun updateDefaultHint() {
        defaultHint.visibility = if (isDefaultLauncher()) View.GONE else View.VISIBLE
    }

    private fun isDefaultLauncher(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val resolved = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolved?.activityInfo?.packageName == packageName
    }

    private fun openHomeSettings() {
        try {
            startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
        } catch (_: ActivityNotFoundException) {
            startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }

    private fun applyEdgeToEdge() {
        if (Build.VERSION.SDK_INT >= 31) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            val params = window.attributes
            params.blurBehindRadius = dp(40)
            window.attributes = params
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.setSystemBarsAppearance(
                0,
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            )
        } else {
            @Suppress("DEPRECATION")
            window.statusBarColor = bgColor
            @Suppress("DEPRECATION")
            window.navigationBarColor = bgColor
        }
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
    }

    private fun applyInsets() {
        if (Build.VERSION.SDK_INT < 30) return
        root.setOnApplyWindowInsetsListener { view, insets ->
            val bars = insets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            val ime = insets.getInsets(WindowInsets.Type.ime())
            val bottom = maxOf(bars.bottom, ime.bottom)
            view.setPadding(dp(22), dp(28) + bars.top, dp(22), dp(14) + bottom)
            insets
        }
        root.requestApplyInsets()
    }

    @Suppress("DEPRECATION")
    private fun loadLaunchableApps(): List<ResolveInfo> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val found = if (Build.VERSION.SDK_INT >= 33) {
            packageManager.queryIntentActivities(
                intent,
                PackageManager.ResolveInfoFlags.of(0L)
            )
        } else {
            packageManager.queryIntentActivities(intent, 0)
        }
        return found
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

    private fun glassDrawable(
        radius: Float,
        fill: Int = glass,
        stroke: Int = glassStroke
    ): GradientDrawable {
        return GradientDrawable().apply {
            setColor(fill)
            cornerRadius = radius
            setStroke(dp(1), stroke)
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
