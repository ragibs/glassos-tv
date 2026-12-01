package io.github.abhishekkaisar.glassos

import android.graphics.Canvas
import android.graphics.RectF
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Right-hand glass settings panel. */
class SettingsView(private val act: HomeScreen) : FrameLayout(act.ctx) {
    var isOpen = false
        private set
    private val scrim = View(context).apply { setBackgroundColor(0x73000000) }
    private val panelW = dpi(410f)
    private val margin = dpi(26f)
    val panel = GlassBox(context, dp(36f)).apply {
        glass.tint = 0.10f
        glass.dark = 0.30f
        glass.sheen = 0.10f
        shadowAlpha = 0.5f
    }
    private val list = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = true
        clipToPadding = false
    }
    private val nameRow = RowView(context, "Name")
    private val photoRow = RowView(context, "Profile photo")
    private val countryRow = RowView(context, "Country")
    private val shelfRow = RowView(context, "Top Shelf")
    private val keyRow = RowView(context, "TMDB API key")
    private val saverRow = RowView(context, "Screensaver")
    private val albumRow = RowView(context, "Album link")
    private val saverWaitRow = RowView(context, "Start after")
    private val saverSecondsRow = RowView(context, "Photo duration")
    private val captionsRow = RowView(context, "Photo captions")
    private val appsRow = RowView(context, "Top row apps")
    private val hiddenRow = RowView(context, "Hidden apps")
    private val permsRow = RowView(context, "Permissions")
    private val setupRow = RowView(context, "Run setup again")
    private val aboutRow = RowView(context, "About")
    /** Shows the installed version; OK asks GitHub for a newer one, and installs it once one is found. */
    private val softwareRow = RowView(context, "Software update")
    private var updating = false
    private val uninstallRow = RowView(context, "Prepare to uninstall")
    private val soundRow = RowView(context, "Focus sounds")
    private val transparencyRow = RowView(context, "Reduce transparency")
    private val editRow = RowView(context, "Edit top row")
    private val bgRow = RowView(context, "Background").apply { isFocusable = false; isClickable = false }
    private val allRow = RowView(context, "Show all apps")
    private val replaceRow = RowView(context, "Replace ${Platform.name(context)} home")
    private val fireSettingsRow = RowView(context, "${Platform.name(context)} settings")
    private val fireHomeRow = RowView(context, "${Platform.name(context)} home")
    /** Android TV and Google TV: make GlassOS the default home app. */
    private val homeAppRow = RowView(context, "Home screen")
    private val scroll = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        isSmoothScrollingEnabled = true
    }
    private val thumbsRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; clipChildren = false; clipToPadding = false }
    private val thumbsScroll = HorizontalScrollView(context).apply {
        isHorizontalScrollBarEnabled = false
        isHorizontalFadingEdgeEnabled = false
        setFadingEdgeLength(0)
        clipChildren = true
        clipToPadding = false
        isFillViewport = false
        overScrollMode = View.OVER_SCROLL_NEVER
    }
    private val thumbs = ArrayList<ThumbView>()

    init {
        visibility = View.GONE
        clipChildren = false
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(panel, LayoutParams(panelW, LayoutParams.MATCH_PARENT, Gravity.END).apply { setMargins(margin, margin, margin, margin) })
        val pad = dpi(22f)
        list.setPadding(pad, dpi(8f), pad, dpi(8f))
        scroll.addView(list, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        // On API 25 a parent's clipChildren sets its children's clip, so the panel clips the scroll to its bounds,
        // inset from the rounded corners.
        panel.clipChildren = true
        panel.addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT).apply {
            topMargin = dpi(12f); bottomMargin = dpi(14f)
        })
        if (android.os.Build.VERSION.SDK_INT >= 23) scroll.setOnScrollChangeListener { _, _, _, _, _ -> invalidateDeep(list) }

        val title = TextView(context).apply {
            text = "Settings"
            textSize = 26f
            typeface = Fonts.medium
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(dpi(6f), 0, 0, dpi(8f))
        }
        list.addView(title)
        val rowLp = { LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpi(48f)).apply { bottomMargin = dpi(5f) } }
        list.addView(nameRow, rowLp())
        list.addView(photoRow, rowLp())
        list.addView(countryRow, rowLp())
        list.addView(shelfRow, rowLp())
        list.addView(keyRow, rowLp())
        list.addView(saverRow, rowLp())
        list.addView(albumRow, rowLp())
        list.addView(saverWaitRow, rowLp())
        list.addView(saverSecondsRow, rowLp())
        list.addView(captionsRow, rowLp())
        // Above Focus sounds, whose Down goes to the chosen background thumbnail.
        list.addView(transparencyRow, rowLp())
        list.addView(soundRow, rowLp())
        list.addView(bgRow, rowLp())
        val bgLabel = TextView(context).apply {
            text = "When Top Shelf art is unavailable"
            textSize = 15f
            typeface = Fonts.medium
            setTextColor(0x99FFFFFF.toInt())
            setPadding(dpi(20f), dpi(8f), 0, dpi(2f))
        }
        list.addView(bgLabel)
        // The scroll clips the row to the row's own bounds, so the room for a focused (1.1x) thumbnail and its glow is
        // the row's padding; the scroll's would sit outside that clip. The strip moves up by the extra room so the
        // layout stays where it was.
        thumbsRow.setPadding(dpi(18f), dpi(18f), dpi(18f), dpi(18f))
        thumbsScroll.addView(thumbsRow, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
        list.addView(thumbsScroll, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
            leftMargin = -dpi(14f); rightMargin = -dpi(14f); topMargin = -dpi(6f); bottomMargin = dpi(2f)
        })
        list.addView(editRow, rowLp())
        list.addView(appsRow, rowLp())
        list.addView(hiddenRow, rowLp())
        list.addView(allRow, rowLp())
        list.addView(replaceRow, rowLp())
        list.addView(permsRow, rowLp())
        if (!Platform.isFireTv(context)) list.addView(homeAppRow, rowLp())
        list.addView(fireSettingsRow, rowLp())
        if (Platform.stockHome(context) != null) list.addView(fireHomeRow, rowLp())
        list.addView(setupRow, rowLp())
        list.addView(uninstallRow, rowLp())
        list.addView(softwareRow, rowLp())
        list.addView(aboutRow, rowLp())

        fun step(row: View, s: SetupView.Step) { resumeRow = row; act.openSetup(s, single = true) }
        nameRow.onClick = { step(nameRow, SetupView.Step.NAME) }
        photoRow.onClick = { step(photoRow, SetupView.Step.PHOTO) }
        countryRow.onClick = { step(countryRow, SetupView.Step.COUNTRY) }
        keyRow.onClick = { step(keyRow, SetupView.Step.TMDB_KEY) }
        albumRow.onClick = { step(albumRow, SetupView.Step.ALBUM) }
        // Choosing the album before a link is saved asks for the link; the album is chosen once it checks out.
        saverRow.onClick = {
            val ids = Screensaver.SOURCES.map { it.first }
            val next = ids[(ids.indexOf(act.prefs.screensaver) + 1) % ids.size]
            if (next == Screensaver.SYNOLOGY && act.prefs.synologyLink.isEmpty()) step(saverRow, SetupView.Step.ALBUM)
            else { act.prefs.screensaver = next; updateValues() }
        }
        saverWaitRow.onClick = {
            val m = Screensaver.MINUTES
            act.prefs.screensaverMinutes = m[(m.indexOf(act.prefs.screensaverMinutes) + 1) % m.size]
            updateValues()
        }
        saverSecondsRow.onClick = {
            val s = Screensaver.SECONDS
            act.prefs.screensaverSeconds = s[(s.indexOf(act.prefs.screensaverSeconds) + 1) % s.size]
            updateValues()
        }
        captionsRow.onClick = {
            act.prefs.screensaverCaptions = !act.prefs.screensaverCaptions
            updateValues()
        }
        appsRow.onClick = { step(appsRow, SetupView.Step.APPS) }
        hiddenRow.onClick = { step(hiddenRow, SetupView.Step.HIDDEN) }
        permsRow.onClick = { step(permsRow, SetupView.Step.PERMISSIONS) }
        homeAppRow.onClick = { step(homeAppRow, SetupView.Step.HOME) }
        setupRow.onClick = { resumeRow = setupRow; act.openSetup() }
        aboutRow.onClick = { step(aboutRow, SetupView.Step.ABOUT) }
        softwareRow.onClick = {
            if (!updating) Updater.available(context)?.let { installUpdate(it) } ?: checkForUpdate()
        }
        // Device admin blocks uninstalling; an app may always remove its own admin.
        uninstallRow.onClick = {
            Power.removeAdmin(context)
            act.setReplaceHome(false)
            updateValues()
            // Removing the admin lands a moment later; refresh the permissions count once it has.
            postDelayed({ if (isOpen) updateValues() }, 800)
            val msg = if (Platform.isFireTv(context) || !Platform.isDefaultHome(context)) "Device admin removed and ${Platform.name(context)} home restored. You can uninstall GlassOS now."
                else "Device admin removed. Choose your old home in Settings > Apps > Default apps (or on Home), then uninstall GlassOS."
            android.widget.Toast.makeText(context, msg, android.widget.Toast.LENGTH_LONG).show()
        }
        shelfRow.onClick = {
            // The album is offered once its link is set (Screensaver > Album link).
            val ids = HeroRepo.SOURCES.map { it.first }.filter { it != HeroRepo.SRC_SYNOLOGY || act.prefs.synologyLink.isNotEmpty() }
            act.setTopShelf(ids[(ids.indexOf(act.prefs.topShelf) + 1) % ids.size])
            updateValues()
        }
        soundRow.onClick = {
            act.prefs.sound = !act.prefs.sound
            updateValues()
        }
        transparencyRow.onClick = {
            act.setReduceTransparency(!act.prefs.reduceTransparency)
            updateValues()
        }
        editRow.onClick = { close { act.enterEdit() } }
        allRow.onClick = { close { act.focusAllApps() } }
        replaceRow.onClick = {
            act.setReplaceHome(!act.prefs.replaceHome)
            updateValues()
        }
        fireSettingsRow.onClick = { close { act.openFireSettings() } }
        fireHomeRow.onClick = { close { act.openAmazonHome() } }
        for (r in listOf(fireSettingsRow, fireHomeRow, photoRow, appsRow, setupRow, aboutRow)) { r.valueView.text = "›"; r.valueView.textSize = 24f }
        allRow.valueView.text = "›"
        editRow.valueView.text = "›"
        allRow.valueView.textSize = 24f
        editRow.valueView.textSize = 24f
    }

    /** The installed version, or the newer one waiting to be installed. */
    private fun showVersion() {
        softwareRow.valueView.text = Updater.available(context)?.let { "Install ${it.version}" } ?: Updater.current(context)
    }

    private fun checkForUpdate() {
        val app = context.applicationContext
        updating = true
        softwareRow.valueView.text = "Checking…"
        Thread {
            val reached = Updater.check(app)
            val r = Updater.available(app)
            post {
                updating = false
                showVersion()
                val msg = when {
                    !reached -> "Could not reach GitHub. Try again later."
                    r == null -> "GlassOS ${Updater.current(app)} is up to date"
                    else -> "GlassOS ${r.version} is available. Press OK again to install it."
                }
                android.widget.Toast.makeText(app, msg, android.widget.Toast.LENGTH_LONG).show()
            }
        }.apply { priority = Thread.MIN_PRIORITY }.start()
    }

    /** Downloads [r] and opens Android's installer, as Control Center's update row does; the row shows the progress. */
    private fun installUpdate(r: Updater.Release) {
        val app = context.applicationContext
        updating = true
        softwareRow.valueView.text = "0%"
        Thread {
            val err = Updater.downloadAndInstall(app, r) { p -> post { if (softwareRow.valueView.text.toString() != "$p%") softwareRow.valueView.text = "$p%" } }
            post {
                updating = false
                showVersion()
                if (err != null) android.widget.Toast.makeText(app, err, android.widget.Toast.LENGTH_LONG).show()
            }
        }.apply { priority = Thread.MIN_PRIORITY }.start()
    }

    private fun updateValues() {
        soundRow.valueView.text = if (act.prefs.sound) "On" else "Off"
        transparencyRow.valueView.text = if (act.prefs.reduceTransparency) "On" else "Off"
        val hiddenCount = act.prefs.hidden.count { p -> HomeShare.apps?.any { it.pkg == p } ?: true }
        hiddenRow.valueView.text = if (hiddenCount == 0) "None" else "$hiddenCount"
        nameRow.valueView.text = act.prefs.name.ifEmpty { "Not set" }
        countryRow.valueView.text = java.util.Locale("", act.prefs.effectiveCountry).displayCountry
        shelfRow.valueView.text = HeroRepo.sourceLabel(act.prefs.topShelf)
        keyRow.valueView.text = when {
            act.prefs.tmdbKey.isNotEmpty() -> "Your key"
            BuildConfig.TMDB_API_KEY.isNotEmpty() -> "Built in"
            else -> "Not set"
        }
        val saver = act.prefs.screensaver
        saverRow.valueView.text = Screensaver.label(saver)
        albumRow.valueView.text = if (act.prefs.synologyLink.isEmpty()) "Not set" else act.prefs.synologyAlbum.ifEmpty { "Set" }
        saverWaitRow.valueView.text = "${act.prefs.screensaverMinutes} min"
        saverSecondsRow.valueView.text = "${act.prefs.screensaverSeconds} s"
        captionsRow.valueView.text = if (act.prefs.screensaverCaptions) "On" else "Off"
        if (!updating) showVersion()
        // The link is the album's only: dimmed for the user's own photos and with the screensaver off.
        albumRow.available = saver == Screensaver.SYNOLOGY || act.prefs.topShelf == HeroRepo.SRC_SYNOLOGY
        val on = saver != Screensaver.OFF
        saverWaitRow.available = on
        saverSecondsRow.available = on
        captionsRow.available = on
        val grants = Grants.available(context)
        permsRow.valueView.text = "${grants.count { it.isGranted(context) }} of ${grants.size}"
        bgRow.valueView.text = WallpaperStore.label(act.prefs.scene)
        // As the default home, GlassOS opens on Home itself and the watcher never runs: there is nothing to replace.
        val isHome = Platform.isDefaultHome(context)
        replaceRow.available = !isHome
        replaceRow.valueView.text = if (isHome) "Not needed" else if (act.prefs.replaceHome) "On" else "Off"
        homeAppRow.valueView.text = if (isHome) "GlassOS" else "Not GlassOS"
    }

    fun refreshThumbs() {
        thumbsRow.removeAllViews()
        thumbs.clear()
        val ids = WallpaperStore.scenes.map { it.first } + listOf(HeroRepo.PHOTOS) + act.userImageIds()
        val tw = dpi(136f)
        val th = dpi(76f)
        val current = act.prefs.scene
        for ((i, id) in ids.withIndex()) {
            val t = ThumbView(context, tw, th, id, WallpaperStore.label(id))
            t.id = View.generateViewId()
            t.chosen = id == current
            t.onClick = {
                act.setWallpaper(id)
                thumbs.forEach { it.chosen = it.wallId == id }
                updateValues()
            }
            thumbsRow.addView(t, LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                if (i > 0) leftMargin = dpi(16f)
            })
            thumbs.add(t)
        }
        act.loadThumbs(thumbs)
        val chosen = thumbs.firstOrNull { it.chosen } ?: thumbs.firstOrNull()
        soundRow.nextFocusDownId = chosen?.id ?: View.NO_ID
        editRow.nextFocusUpId = chosen?.id ?: View.NO_ID
        if (chosen != null) thumbsScroll.post { thumbsScroll.scrollTo((chosen.left - dpi(18f)).coerceAtLeast(0), 0) }
    }

    /** The row that opened a setup step; Settings comes back with it focused rather than at the top. */
    private var resumeRow: View? = null

    /** Focuses the row a setup step was opened from, or the first row. */
    private fun focusStart() {
        val r = resumeRow
        resumeRow = null
        if (r != null) { r.requestFocus(); return }
        scroll.scrollTo(0, 0)
        nameRow.requestFocus()
    }

    fun open(instant: Boolean = false) {
        if (isOpen) return
        isOpen = true
        updateValues()
        refreshThumbs()
        visibility = View.VISIBLE
        if (instant) {
            scrim.alpha = 1f
            panel.translationX = 0f
            focusStart()
            return
        }
        scrim.alpha = 0f
        scrim.animate().alpha(1f).setDuration(220).start()
        val off = (panelW + margin).toFloat()
        panel.translationX = off
        panel.animate().translationX(0f).setDuration(320)
            .setInterpolator(android.view.animation.DecelerateInterpolator(2f))
            .setUpdateListener { invalidateDeep(panel) }
            .withEndAction { invalidateDeep(panel) }
            .start()
        focusStart()
    }

    fun close(instant: Boolean = false, after: (() -> Unit)? = null) {
        if (!isOpen) return
        isOpen = false
        if (instant) {
            visibility = View.GONE
            act.onSettingsClosed()
            after?.invoke()
            return
        }
        val off = (panelW + margin).toFloat()
        scrim.animate().alpha(0f).setDuration(200).start()
        panel.animate().translationX(off).setDuration(220)
            .setInterpolator(android.view.animation.AccelerateInterpolator(1.5f))
            .setUpdateListener { invalidateDeep(panel) }
            .withEndAction {
                visibility = View.GONE
                act.onSettingsClosed()
                after?.invoke()
            }.start()
    }
}


/**
 * Options for the app being moved (Menu while it wiggles): a small glass card in the middle of the screen, in the
 * style of the settings rows. Each action closes the card first.
 */
class AppMenu(private val act: HomeScreen) : FrameLayout(act.ctx) {
    var isOpen = false
        private set
    private val scrim = View(context).apply { setBackgroundColor(0x59000000) }
    val panel = GlassBox(context, dp(30f)).apply {
        glass.tint = 0.10f
        glass.dark = 0.30f
        glass.sheen = 0.10f
        shadowAlpha = 0.5f
    }
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; clipChildren = false; clipToPadding = false }
    private val title = TextView(context).apply {
        textSize = 22f
        typeface = Fonts.medium
        setTextColor(0xFFFFFFFF.toInt())
        gravity = Gravity.CENTER
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    private var onClosed: (() -> Unit)? = null

    init {
        visibility = View.GONE
        clipChildren = false
        addView(scrim, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT))
        addView(panel, LayoutParams(dpi(380f), LayoutParams.WRAP_CONTENT, Gravity.CENTER))
        val pad = dpi(18f)
        list.setPadding(pad, dpi(16f), pad, dpi(12f))
        // A long list (a TV input's icons) scrolls inside the card, which stays within 80% of the screen's height.
        val scroll = object : ScrollView(context) {
            override fun onMeasure(w: Int, h: Int) =
                super.onMeasure(w, MeasureSpec.makeMeasureSpec(resources.displayMetrics.heightPixels * 8 / 10, MeasureSpec.AT_MOST))
            override fun onScrollChanged(l: Int, t: Int, ol: Int, ot: Int) {
                super.onScrollChanged(l, t, ol, ot)
                invalidateDeep(panel)
            }
        }.apply { isVerticalScrollBarEnabled = false; isVerticalFadingEdgeEnabled = true; setFadingEdgeLength(dpi(24f)) }
        scroll.addView(list, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        panel.addView(scroll, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
    }

    /** Shows [items] (label to action) under [heading]; [closed] runs whenever the card closes, before any action. */
    fun open(heading: String, items: List<Pair<String, () -> Unit>>, closed: () -> Unit) {
        if (isOpen) return
        isOpen = true
        onClosed = closed
        list.removeAllViews()
        title.text = heading
        list.addView(title, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT).apply { bottomMargin = dpi(10f) })
        var first: View? = null
        for ((label, action) in items) {
            val row = RowView(context, label)
            row.titleView.gravity = Gravity.CENTER
            row.onClick = { close(); action() }
            list.addView(row, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dpi(48f)).apply { bottomMargin = dpi(5f) })
            if (first == null) first = row
        }
        visibility = View.VISIBLE
        alpha = 0f
        animate().alpha(1f).setDuration(160).withEndAction { invalidateDeep(panel) }.start()
        first?.requestFocus()
        invalidateDeep(panel)
    }

    fun close() {
        if (!isOpen) return
        isOpen = false
        animate().cancel()
        visibility = View.GONE
        val c = onClosed
        onClosed = null
        c?.invoke()
    }
}
