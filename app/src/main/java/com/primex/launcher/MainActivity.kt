package com.primex.launcher

import android.app.Activity
import android.app.WallpaperManager
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.RippleDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.AbsListView
import android.widget.BaseAdapter
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.GridView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextClock
import android.widget.TextView
import java.util.Locale

class MainActivity : Activity() {
    private enum class Screen { HOME, DRAWER, SETTINGS }

    private data class AppEntry(
        val resolveInfo: ResolveInfo,
        val packageName: String,
        val label: String
    )

    private data class TileHolder(val icon: ImageView, val label: TextView)

    private val pageBackground = 0xFF101116.toInt()
    private val panel = 0xB820222B.toInt()
    private val accent = 0xFFFF9B45.toInt()
    private val muted = 0xFFB0B1BA.toInt()
    private val preferences by lazy {
        getSharedPreferences("prime_launcher_settings", MODE_PRIVATE)
    }

    private var currentScreen = Screen.HOME
    private var firstResume = true
    private var apps: List<AppEntry> = emptyList()
    private var drawerAdapter: AppGridAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
            View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        refreshApps()
        showHome()
    }

    override fun onResume() {
        super.onResume()
        if (firstResume) {
            firstResume = false
        } else {
            refreshApps()
            when (currentScreen) {
                Screen.HOME -> showHome()
                Screen.DRAWER -> showDrawer()
                Screen.SETTINGS -> showSettings()
            }
        }
    }

    @Deprecated("Deprecated by Android, retained for API 23 compatibility")
    override fun onBackPressed() {
        when (currentScreen) {
            Screen.HOME -> super.onBackPressed()
            Screen.DRAWER, Screen.SETTINGS -> showHome()
        }
    }

    private fun refreshApps() {
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        apps = packageManager.queryIntentActivities(launcherIntent, 0)
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val packageName = activityInfo.packageName
                if (packageName == this.packageName) return@mapNotNull null
                val label = try {
                    info.loadLabel(packageManager)?.toString() ?: packageName
                } catch (_: Exception) {
                    packageName
                }
                AppEntry(info, packageName, label)
            }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }

        val saved = preferences.getString(KEY_FAVORITES, null)
        if (saved == null) {
            val preferredPackages = listOf(
                "com.android.settings",
                "com.android.chrome",
                "com.android.camera2",
                "com.google.android.dialer",
                "com.android.dialer"
            )
            val defaults = preferredPackages.filter { pkg -> apps.any { it.packageName == pkg } }.take(5)
            val initial = if (defaults.isNotEmpty()) defaults else apps.take(4).map { it.packageName }
            saveFavorites(initial)
        } else {
            saveFavorites(favoritePackages().filter { pkg -> apps.any { it.packageName == pkg } })
        }
    }

    private fun favoritePackages(): List<String> {
        return preferences.getString(KEY_FAVORITES, null)
            ?.split('|')
            ?.filter { it.isNotBlank() }
            ?: emptyList()
    }

    private fun saveFavorites(packages: List<String>) {
        preferences.edit().putString(KEY_FAVORITES, packages.distinct().take(5).joinToString("|")).apply()
    }

    private fun showHome() {
        currentScreen = Screen.HOME
        drawerAdapter = null
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(14))
            setBackgroundColor(Color.TRANSPARENT)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        brand.addView(TextView(this).apply {
            text = "PRIME"
            textSize = 20f
            setTextColor(Color.WHITE)
            letterSpacing = 0.14f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        })
        brand.addView(TextView(this).apply {
            text = "HOME, SIMPLIFIED"
            textSize = 9f
            setTextColor(muted)
            letterSpacing = 0.13f
            setPadding(dp(1), dp(2), 0, 0)
        })
        header.addView(brand, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(iconButton("settings", "Settings") { showSettings() },
            LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(header)

        val hero = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
        }
        hero.addView(TextView(this).apply {
            text = "A QUIETER KIND OF POWER"
            textSize = 10f
            letterSpacing = 0.18f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accent)
        })
        hero.addView(TextClock(this).apply {
            format12Hour = "h:mm"
            format24Hour = "HH:mm"
            textSize = 82f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            includeFontPadding = false
            setPadding(0, dp(8), 0, dp(3))
            gravity = Gravity.START
            contentDescription = "Current time"
        })
        hero.addView(TextClock(this).apply {
            format12Hour = "EEEE, d MMMM"
            format24Hour = "EEEE, d MMMM"
            textSize = 14f
            setTextColor(0xFFA6A8B0.toInt())
            setPadding(dp(2), 0, 0, 0)
            contentDescription = "Current date"
        })
        root.addView(hero, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ).apply { topMargin = dp(12); bottomMargin = dp(16) })

        val searchCard = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = rippleBackground(0xC91A1C24.toInt(), dp(20).toFloat())
            setPadding(dp(16), 0, dp(16), 0)
            isClickable = true
            isFocusable = true
            setOnClickListener { showDrawer(focusSearch = true) }
        }
        searchCard.addView(LauncherIconView("search"), LinearLayout.LayoutParams(dp(22), dp(22)))
        searchCard.addView(TextView(this).apply {
            text = "Search your apps"
            textSize = 14f
            setTextColor(0xFF9B9DA6.toInt())
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(13), 0, 0, 0)
        }, LinearLayout.LayoutParams(0, dp(56), 1f))
        searchCard.addView(TextView(this).apply {
            text = "↵"
            textSize = 18f
            setTextColor(0xFF777A83.toInt())
        })
        root.addView(searchCard, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(56)
        ))

        val favoritesHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(2), dp(28), dp(2), dp(12))
        }
        favoritesHeader.addView(TextView(this).apply {
            text = "FAVOURITES"
            textSize = 11f
            letterSpacing = 0.16f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(0xFFE3E4E8.toInt())
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        favoritesHeader.addView(TextView(this).apply {
            text = "YOUR EVERYDAY APPS"
            textSize = 9f
            letterSpacing = 0.08f
            setTextColor(muted)
        })
        root.addView(favoritesHeader)

        val dock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = roundedDrawable(0x70232630, dp(22).toFloat())
            setPadding(dp(7), dp(8), dp(7), dp(8))
        }
        val favoriteEntries = favoritePackages().mapNotNull { pkg -> apps.firstOrNull { it.packageName == pkg } }
        if (favoriteEntries.isEmpty()) {
            dock.addView(TextView(this).apply {
                text = "Pin apps from the app drawer"
                textSize = 12f
                setTextColor(muted)
                gravity = Gravity.CENTER
                setPadding(dp(8), dp(18), dp(8), dp(18))
            })
        } else {
            favoriteEntries.forEach { entry ->
                dock.addView(favoriteTile(entry), LinearLayout.LayoutParams(0, dp(92), 1f).apply {
                    marginStart = dp(3)
                    marginEnd = dp(3)
                })
            }
        }
        root.addView(dock)

        val drawerButton = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = rippleBackground(accent, dp(18).toFloat())
            isClickable = true
            isFocusable = true
            setOnClickListener { showDrawer() }
        }
        drawerButton.addView(LauncherIconView("grid", Color.BLACK),
            LinearLayout.LayoutParams(dp(19), dp(19)))
        drawerButton.addView(TextView(this).apply {
            text = "  EXPLORE APPS"
            textSize = 12f
            letterSpacing = 0.1f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.BLACK)
        })
        root.addView(drawerButton, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(54)
        ).apply { topMargin = dp(16) })
        installScreen(root)
    }

    private fun favoriteTile(entry: AppEntry): View {
        val tile = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(2), dp(5), dp(2), dp(4))
            isClickable = true
            isFocusable = true
            background = rippleBackground(0x241A1C24, dp(16).toFloat())
            setOnClickListener { launchApp(entry) }
            setOnLongClickListener {
                showAppMenu(entry, this)
                true
            }
        }
        tile.addView(ImageView(this).apply {
            setImageDrawable(loadAppIcon(entry))
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = entry.label
        }, LinearLayout.LayoutParams(dp(43), dp(43)))
        tile.addView(TextView(this).apply {
            text = entry.label
            textSize = 10.5f
            setTextColor(0xFFE6E7EB.toInt())
            gravity = Gravity.CENTER
            maxLines = 1
            ellipsize = android.text.TextUtils.TruncateAt.END
            setPadding(0, dp(7), 0, 0)
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
        return tile
    }

    private fun showDrawer(focusSearch: Boolean = false) {
        currentScreen = Screen.DRAWER
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(12))
            setBackgroundColor(pageBackground)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(iconButton("back", "Back to home") { showHome() },
            LinearLayout.LayoutParams(dp(44), dp(44)))
        val title = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(12), 0, 0, 0)
        }
        title.addView(TextView(this).apply {
            text = "Your apps"
            textSize = 22f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(Color.WHITE)
        })
        title.addView(TextView(this).apply {
            text = apps.size.toString() + " installed"
            textSize = 11f
            setTextColor(muted)
            setPadding(dp(1), dp(2), 0, 0)
        })
        header.addView(title, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        header.addView(iconButton("settings", "Settings") { showSettings() },
            LinearLayout.LayoutParams(dp(44), dp(44)))
        root.addView(header)

        val search = EditText(this).apply {
            hint = "Search apps"
            textSize = 14f
            setTextColor(Color.WHITE)
            setHintTextColor(muted)
            isSingleLine = true
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            background = null
            setPadding(dp(12), 0, dp(12), 0)
        }
        val searchPanel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedDrawable(0xC91A1C24.toInt(), dp(19).toFloat())
            setPadding(dp(15), 0, dp(10), 0)
            addView(LauncherIconView("search"), LinearLayout.LayoutParams(dp(21), dp(21)))
            addView(search, LinearLayout.LayoutParams(0, dp(54), 1f))
        }
        root.addView(searchPanel, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, dp(56)
        ).apply { topMargin = dp(22); bottomMargin = dp(12) })

        root.addView(TextView(this).apply {
            text = "INSTALLED APPLICATIONS"
            textSize = 9f
            letterSpacing = 0.15f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(0xFF858892.toInt())
            setPadding(dp(3), dp(7), 0, dp(8))
        })

        val grid = GridView(this).apply {
            numColumns = gridColumns()
            horizontalSpacing = dp(7)
            verticalSpacing = dp(13)
            stretchMode = GridView.STRETCH_COLUMN_WIDTH
            clipToPadding = false
            setPadding(0, dp(5), 0, dp(8))
            selector = android.graphics.drawable.ColorDrawable(Color.TRANSPARENT)
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val empty = TextView(this).apply {
            text = "No matching apps"
            textSize = 14f
            setTextColor(muted)
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, dp(28), 0, dp(28))
        }
        drawerAdapter = AppGridAdapter(apps)
        grid.adapter = drawerAdapter
        grid.emptyView = empty
        grid.setOnItemClickListener { _, _, position, _ ->
            drawerAdapter?.getItem(position)?.let { launchApp(it) }
        }
        grid.setOnItemLongClickListener { parent, view, position, _ ->
            val entry = parent.getItemAtPosition(position) as? AppEntry
            if (entry != null) showAppMenu(entry, view)
            true
        }
        root.addView(grid, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        root.addView(empty)

        search.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val query = s?.toString()?.trim()?.lowercase(Locale.getDefault()).orEmpty()
                val filtered = if (query.isEmpty()) apps else apps.filter {
                    it.label.lowercase(Locale.getDefault()).contains(query) ||
                        it.packageName.lowercase(Locale.getDefault()).contains(query)
                }
                drawerAdapter?.replace(filtered)
                empty.visibility = if (filtered.isEmpty()) View.VISIBLE else View.GONE
            }
            override fun afterTextChanged(s: Editable?) = Unit
        })
        installScreen(root)
        if (focusSearch) {
            search.requestFocus()
            search.setSelection(search.text.length)
        }
    }

    private inner class AppGridAdapter(initialItems: List<AppEntry>) : BaseAdapter() {
        private var items = initialItems
        fun replace(next: List<AppEntry>) {
            items = next
            notifyDataSetChanged()
        }
        override fun getCount(): Int = items.size
        override fun getItem(position: Int): AppEntry = items[position]
        override fun getItemId(position: Int): Long = items[position].packageName.hashCode().toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val tile: LinearLayout
            val holder: TileHolder
            if (convertView == null) {
                tile = LinearLayout(this@MainActivity).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    minimumHeight = dp(92)
                    setPadding(dp(3), dp(5), dp(3), dp(5))
                    background = rippleBackground(0x00101114, dp(14).toFloat())
                    isFocusable = true
                    isClickable = true
                    layoutParams = AbsListView.LayoutParams(
                        AbsListView.LayoutParams.MATCH_PARENT, dp(98)
                    )
                }
                val icon = ImageView(this@MainActivity).apply {
                    scaleType = ImageView.ScaleType.FIT_CENTER
                }
                tile.addView(icon, LinearLayout.LayoutParams(dp(47), dp(47)))
                val label = TextView(this@MainActivity).apply {
                    textSize = 11f
                    setTextColor(0xFFE8E9ED.toInt())
                    gravity = Gravity.CENTER
                    maxLines = 2
                    ellipsize = android.text.TextUtils.TruncateAt.END
                    setPadding(0, dp(7), 0, 0)
                }
                tile.addView(label, LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ))
                holder = TileHolder(icon, label)
                tile.tag = holder
            } else {
                tile = convertView as LinearLayout
                holder = tile.tag as TileHolder
            }
            val entry = items[position]
            holder.icon.setImageDrawable(loadAppIcon(entry))
            holder.icon.contentDescription = entry.label
            holder.label.text = entry.label
            holder.label.visibility = if (showAppLabels()) View.VISIBLE else View.GONE
            tile.contentDescription = entry.label
            return tile
        }
    }

    private fun showAppMenu(entry: AppEntry, anchor: View) {
        val popup = PopupMenu(this, anchor)
        val pinned = favoritePackages().contains(entry.packageName)
        popup.menu.add(if (pinned) "Remove from favourites" else "Pin to home")
        popup.menu.add("App info")
        if ((entry.resolveInfo.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) == 0) {
            popup.menu.add("Uninstall")
        }
        popup.setOnMenuItemClickListener { item ->
            when (item.title.toString()) {
                "Pin to home" -> {
                    val favorites = favoritePackages().toMutableList()
                    if (favorites.size >= 5) {
                        AlertDialog.Builder(this)
                            .setMessage("The home dock holds up to five apps. Remove one first.")
                            .setPositiveButton("OK", null)
                            .show()
                    } else {
                        favorites.add(entry.packageName)
                        saveFavorites(favorites)
                        if (currentScreen == Screen.HOME) showHome() else showDrawer()
                    }
                }
                "Remove from favourites" -> {
                    saveFavorites(favoritePackages().filterNot { it == entry.packageName })
                    if (currentScreen == Screen.HOME) showHome() else showDrawer()
                }
                "App info" -> openAppInfo(entry)
                "Uninstall" -> uninstallApp(entry)
            }
            true
        }
        popup.show()
    }

    private fun showSettings() {
        currentScreen = Screen.SETTINGS
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(22), dp(20), dp(16))
            setBackgroundColor(pageBackground)
        }
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(actionButton("‹", 44) { showHome() }.apply {
            textSize = 30f
            contentDescription = "Back to home"
        })
        header.addView(TextView(this).apply {
            text = "SETTINGS"
            textSize = 15f
            letterSpacing = 0.12f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.WHITE)
            setPadding(dp(12), 0, 0, 0)
        })
        root.addView(header)

        val scroll = ScrollView(this).apply {
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val settingsContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(20), 0, 0)
        }

        settingsContent.addView(settingHeading("APPEARANCE"))
        val labelsSwitch = Switch(this).apply {
            isChecked = showAppLabels()
            setOnCheckedChangeListener { _, checked ->
                preferences.edit().putBoolean(KEY_SHOW_LABELS, checked).apply()
            }
        }
        settingsContent.addView(settingRow("App labels", "Show names beneath app icons", labelsSwitch))

        val columnsButton = actionButton(gridColumns().toString() + " COLUMNS  ›", 48) {
            val options = arrayOf("3 columns", "4 columns", "5 columns")
            val selected = gridColumns() - 3
            AlertDialog.Builder(this)
                .setTitle("App grid")
                .setSingleChoiceItems(options, selected) { dialog, which ->
                    preferences.edit().putInt(KEY_GRID_COLUMNS, which + 3).apply()
                    dialog.dismiss()
                    showSettings()
                }
                .setNegativeButton("CANCEL", null)
                .show()
        }
        settingsContent.addView(settingRow("App grid", "Choose how many app columns to display", columnsButton))

        settingsContent.addView(settingHeading("MOTION"))
        val motionSwitch = Switch(this).apply {
            isChecked = preferences.getBoolean(KEY_REDUCE_MOTION, false)
            setOnCheckedChangeListener { _, checked ->
                preferences.edit().putBoolean(KEY_REDUCE_MOTION, checked).apply()
            }
        }
        settingsContent.addView(settingRow("Reduce motion", "Use fewer screen transition animations", motionSwitch))

        settingsContent.addView(settingHeading("HOME SCREEN"))
        settingsContent.addView(actionRow(
            "Default home app",
            "Open Android home app settings",
            "OPEN"
        ) {
            try {
                startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            }
        })
        settingsContent.addView(actionRow(
            "Reset favourites",
            "Restore the default home dock",
            "RESET"
        ) {
            AlertDialog.Builder(this)
                .setTitle("Reset favourites?")
                .setMessage("Your dock will be restored to its initial apps.")
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("RESET") { _, _ ->
                    preferences.edit().remove(KEY_FAVORITES).apply()
                    refreshApps()
                    showHome()
                }
                .show()
        })

        settingsContent.addView(TextView(this).apply {
            text = "PRIME LAUNCHER  •  VERSION 0.2.0"
            textSize = 9f
            letterSpacing = 0.1f
            setTextColor(0xFF696C75.toInt())
            setPadding(dp(2), dp(30), 0, dp(12))
        })
        scroll.addView(settingsContent)
        root.addView(scroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        installScreen(root)
    }

    private fun settingHeading(value: String): View {
        return TextView(this).apply {
            text = value
            textSize = 10f
            letterSpacing = 0.15f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(accent)
            setPadding(dp(3), dp(18), 0, dp(8))
        }
    }

    private fun settingRow(title: String, description: String, control: View): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = roundedDrawable(panel, dp(18).toFloat())
            setPadding(dp(14), dp(10), dp(10), dp(10))
        }
        val textColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        textColumn.addView(TextView(this).apply {
            text = title
            textSize = 13f
            setTextColor(Color.WHITE)
        })
        textColumn.addView(TextView(this).apply {
            text = description
            textSize = 10f
            setTextColor(muted)
            setPadding(0, dp(3), 0, 0)
        })
        row.addView(textColumn, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(control)
        row.layoutParams = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(8) }
        return row
    }

    private fun actionRow(title: String, description: String, action: String, callback: () -> Unit): View {
        return settingRow(title, description, actionButton(action, 40, callback))
    }

    private fun actionButton(textValue: String, height: Int, callback: () -> Unit): TextView {
        return TextView(this).apply {
            text = textValue
            textSize = 10f
            letterSpacing = 0.06f
            typeface = Typeface.create("sans-serif-medium", Typeface.BOLD)
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = rippleBackground(0xB83B2B20.toInt(), dp(15).toFloat())
            isClickable = true
            isFocusable = true
            setPadding(dp(12), 0, dp(12), 0)
            minWidth = dp(height)
            minHeight = dp(height)
            setOnClickListener { callback() }
        }
    }

    private fun iconButton(kind: String, description: String, callback: () -> Unit): View {
        return FrameLayout(this).apply {
            background = rippleBackground(0xB822242D.toInt(), dp(22).toFloat())
            isClickable = true
            isFocusable = true
            contentDescription = description
            setOnClickListener { callback() }
            addView(LauncherIconView(kind), FrameLayout.LayoutParams(
                dp(20), dp(20), Gravity.CENTER
            ))
        }
    }

    private inner class LauncherIconView(
        private val kind: String,
        color: Int = Color.WHITE
    ) : View(this@MainActivity) {
        private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.STROKE
            strokeWidth = dp(2).toFloat()
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val scale = minOf(width, height).toFloat() / 24f
            canvas.save()
            canvas.translate((width - 24f * scale) / 2f, (height - 24f * scale) / 2f)
            canvas.scale(scale, scale)
            when (kind) {
                "search" -> {
                    canvas.drawCircle(10f, 10f, 6.2f, iconPaint)
                    canvas.drawLine(14.7f, 14.7f, 20.5f, 20.5f, iconPaint)
                }
                "settings" -> {
                    canvas.drawCircle(12f, 12f, 7.5f, iconPaint)
                    canvas.drawCircle(12f, 12f, 2.7f, iconPaint)
                    for (angle in 0..7) {
                        val radians = Math.toRadians(angle * 45.0)
                        val x1 = 12f + kotlin.math.cos(radians).toFloat() * 8.3f
                        val y1 = 12f + kotlin.math.sin(radians).toFloat() * 8.3f
                        val x2 = 12f + kotlin.math.cos(radians).toFloat() * 10f
                        val y2 = 12f + kotlin.math.sin(radians).toFloat() * 10f
                        canvas.drawLine(x1, y1, x2, y2, iconPaint)
                    }
                }
                "back" -> {
                    val path = android.graphics.Path().apply {
                        moveTo(19f, 12f)
                        lineTo(5f, 12f)
                        moveTo(11f, 6f)
                        lineTo(5f, 12f)
                        lineTo(11f, 18f)
                    }
                    canvas.drawPath(path, iconPaint)
                }
                "grid" -> {
                    canvas.drawRoundRect(3f, 3f, 10f, 10f, 1.5f, 1.5f, iconPaint)
                    canvas.drawRoundRect(14f, 3f, 21f, 10f, 1.5f, 1.5f, iconPaint)
                    canvas.drawRoundRect(3f, 14f, 10f, 21f, 1.5f, 1.5f, iconPaint)
                    canvas.drawRoundRect(14f, 14f, 21f, 21f, 1.5f, 1.5f, iconPaint)
                }
            }
            canvas.restore()
        }
    }

    private fun launchApp(entry: AppEntry) {
        val launchIntent = packageManager.getLaunchIntentForPackage(entry.packageName)
        if (launchIntent != null) {
            try {
                startActivity(launchIntent)
            } catch (_: Exception) {
                openAppInfo(entry)
            }
        } else {
            openAppInfo(entry)
        }
    }

    private fun openAppInfo(entry: AppEntry) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:" + entry.packageName)
        }
        startActivity(intent)
    }

    private fun uninstallApp(entry: AppEntry) {
        val intent = Intent(Intent.ACTION_DELETE).apply {
            data = Uri.parse("package:" + entry.packageName)
        }
        try {
            startActivity(intent)
        } catch (_: Exception) {
            openAppInfo(entry)
        }
    }

    private fun loadAppIcon(entry: AppEntry) = try {
        entry.resolveInfo.loadIcon(packageManager)
    } catch (_: Exception) {
        getDrawable(android.R.drawable.sym_def_app_icon)
    }

    private fun gridColumns(): Int = preferences.getInt(KEY_GRID_COLUMNS, 4).coerceIn(3, 5)
    private fun showAppLabels(): Boolean = preferences.getBoolean(KEY_SHOW_LABELS, true)

    private fun animationsAllowed(): Boolean {
        if (preferences.getBoolean(KEY_REDUCE_MOTION, false)) return false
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

    private fun installScreen(view: View) {
        val backdrop = FrameLayout(this).apply {
            val wallpaper = try {
                WallpaperManager.getInstance(this@MainActivity).drawable
            } catch (_: Exception) {
                null
            }
            background = wallpaper ?: ColorDrawable(pageBackground)
        }
        backdrop.addView(View(this).apply {
            background = ColorDrawable(0xB8101118.toInt())
            isClickable = false
        }, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        view.setBackgroundColor(Color.TRANSPARENT)
        backdrop.addView(view, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        setContentView(backdrop)
        if (Build.VERSION.SDK_INT >= 35) {
            val left = view.paddingLeft
            val top = view.paddingTop
            val right = view.paddingRight
            val bottom = view.paddingBottom
            view.setOnApplyWindowInsetsListener { target, insets ->
                target.setPadding(
                    left + insets.systemWindowInsetLeft,
                    top + insets.systemWindowInsetTop,
                    right + insets.systemWindowInsetRight,
                    bottom + insets.systemWindowInsetBottom
                )
                insets
            }
            view.requestApplyInsets()
        }
        if (animationsAllowed()) {
            view.alpha = 0f
            view.animate().alpha(1f).setDuration(140L).start()
        }
    }

    private fun rippleBackground(color: Int, radius: Float): RippleDrawable {
        return RippleDrawable(
            ColorStateList.valueOf(0x33FFFFFF),
            roundedDrawable(color, radius),
            roundedDrawable(Color.WHITE, radius)
        )
    }

    private fun roundedDrawable(color: Int, radius: Float): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = radius
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_GRID_COLUMNS = "grid_columns"
        private const val KEY_SHOW_LABELS = "show_labels"
        private const val KEY_REDUCE_MOTION = "reduce_motion"
    }
}
