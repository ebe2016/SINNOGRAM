/*
 * File: ImageLibraryUi.kt
 * Purpose: Shared modular UI for the Images tab & Multi-Provider AI Image Studio — used in both
 *          the bottom-bar Images tab and the Smart Reply Studio dialog's Images tab.
 * What it does:
 *   - Multi-provider AI Image Studio: choose Gemini (gemini-2.5-flash-image, default) or OpenAI
 *     (gpt-image-1), enter title/tags/prompt, optionally tap "✨ Polish prompt" via AiImageStudio,
 *     then "Generate now" or "Save prompt for later".
 *   - Add image directly from gallery or via live screenshot capture (with gallery fallback).
 *   - Filter chips: All · Source / Teaching · Generated · For Replies (with counts).
 *   - Queued prompt ideas list with one-tap "Generate now" and Delete.
 *   - 2-column thumbnail grid; tapping an image opens a full-screen preview modal with metadata,
 *     "⭐ Mark for Replies" toggle, "✨ Edit with AI" (cross-AI editing with Gemini or OpenAI,
 *     linked via parentId), "📤 Share to WhatsApp" (FileProvider), and Delete.
 * Created: 2026-12-20
 */
package tz.sinnovate.messenger

import android.app.AlertDialog
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.util.concurrent.Executor

object ImageLibraryUi {

    private val main = Handler(Looper.getMainLooper())
    private var activeFilter: String = ImageLibraryStore.FILTER_ALL
    private var selectedProvider: String = AiImageStudio.PROVIDER_GEMINI

    fun render(
        ctx: Context,
        body: LinearLayout,
        prefs: Prefs,
        io: Executor,
        hideOverlay: (() -> Unit)? = null,
        restoreOverlay: (() -> Unit)? = null,
        onRefresh: () -> Unit
    ) {
        body.removeAllViews()
        val dp = { v: Int -> UiKit.dp(ctx, v) }

        // ---- AI Image Studio Card ----
        val studio = UiKit.card(ctx, "AI Image Studio", "🎨")
        studio.addView(
            UiKit.label(
                ctx,
                "Generate new customer reply visuals or save prompt ideas for later. " +
                    "Supports Gemini & OpenAI with cross-AI editing.",
                scale = 0.88f,
                color = UiKit.MUTED
            )
        )

        val providerSpinner: Spinner = UiKit.dropdown(ctx, AiImageStudio.PROVIDERS, selectedProvider) { chosen ->
            selectedProvider = chosen
        }
        studio.addView(UiKit.label(ctx, "Image AI provider", scale = 0.85f, bold = true, color = UiKit.INK).apply {
            setPadding(0, dp(6), 0, dp(2))
        })
        studio.addView(providerSpinner)

        val titleInput = UiKit.input(ctx, "Title (e.g. TRA Tax Audit Poster)", "", lines = 1)
        val tagsInput = UiKit.input(ctx, "Tags (comma-separated, e.g. course, tax, promo)", "", lines = 1)
        val promptInput = UiKit.input(ctx, "Describe the image to generate…", "", lines = 3)
        studio.addView(titleInput)
        studio.addView(tagsInput)
        studio.addView(promptInput)

        val studioStatus = UiKit.label(ctx, "", scale = 0.85f, color = UiKit.MUTED).apply {
            visibility = View.GONE
        }
        studio.addView(studioStatus)

        val polishRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false
            setPadding(0, dp(6), 0, 0)
        }
        lateinit var polishBtn: android.widget.Button
        polishBtn = UiKit.button(ctx, "✨ Polish prompt", primary = false) {
            val rough = promptInput.text.toString().trim()
            if (rough.isEmpty()) {
                promptInput.error = "Type a rough idea first"
                return@button
            }
            polishBtn.isEnabled = false
            studioStatus.text = "Polishing prompt with AI…"
            studioStatus.visibility = View.VISIBLE
            io.execute {
                val res = runCatching { AiImageStudio.polishPrompt(prefs, rough, null) }
                main.post {
                    polishBtn.isEnabled = true
                    res.onSuccess { polished ->
                        promptInput.setText(polished)
                        studioStatus.text = "Prompt polished — review or generate now."
                    }.onFailure { err ->
                        studioStatus.text = "Polish failed: ${err.message ?: "check AI key"}"
                    }
                }
            }
        }
        val saveLaterBtn = UiKit.button(ctx, "💾 Save for later", primary = false) {
            val prompt = promptInput.text.toString().trim()
            if (prompt.isEmpty()) {
                promptInput.error = "Enter a prompt first"
                return@button
            }
            val title = titleInput.text.toString().trim()
            val tags = ImageLibraryStore.parseTags(tagsInput.text.toString())
            ImageLibraryStore.saveQueuedPrompt(
                ctx = ctx,
                title = title,
                prompt = prompt,
                tags = tags,
                provider = selectedProvider,
                model = AiImageStudio.defaultModel(selectedProvider)
            )
            Toast.makeText(ctx.applicationContext, "Prompt saved for later generation", Toast.LENGTH_SHORT).show()
            onRefresh()
        }
        polishRow.addView(polishBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) })
        polishRow.addView(saveLaterBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        studio.addView(polishRow)

        lateinit var genBtn: android.widget.Button
        genBtn = UiKit.button(ctx, "🎨 Generate image now") {
            val prompt = promptInput.text.toString().trim()
            if (prompt.isEmpty()) {
                promptInput.error = "Enter a prompt first"
                return@button
            }
            val title = titleInput.text.toString().trim().ifEmpty { prompt.take(40) }
            val tags = ImageLibraryStore.parseTags(tagsInput.text.toString())
            val prov = selectedProvider
            genBtn.isEnabled = false
            studioStatus.text = "Generating image with ${AiImageStudio.providerLabel(prov)}…"
            studioStatus.visibility = View.VISIBLE
            io.execute {
                val res = runCatching { AiImageStudio.generate(prefs, prov, prompt) }
                main.post {
                    genBtn.isEnabled = true
                    res.onSuccess { out ->
                        ImageLibraryStore.saveBytes(
                            ctx = ctx,
                            bytes = out.bytes,
                            mimeType = out.mimeType,
                            title = title,
                            prompt = prompt,
                            tags = tags,
                            category = ImageLibraryStore.CAT_GENERATED,
                            status = ImageLibraryStore.ST_GENERATED,
                            provider = out.provider,
                            model = out.model,
                            forReplies = true
                        )
                        Toast.makeText(ctx.applicationContext, "Image generated & saved!", Toast.LENGTH_SHORT).show()
                        onRefresh()
                    }.onFailure { err ->
                        studioStatus.text = err.message ?: "Image generation failed."
                    }
                }
            }
        }
        studio.addView(genBtn)

        // Add image row (gallery + screenshot)
        val addRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false
            setPadding(0, dp(6), 0, 0)
        }
        addRow.addView(
            UiKit.button(ctx, "🖼 Add from gallery", primary = false) {
                ImagePicker.pick(ctx) { bmp ->
                    if (bmp != null) {
                        ImageLibraryStore.saveBitmap(
                            ctx = ctx,
                            bitmap = bmp,
                            title = "Saved image",
                            category = ImageLibraryStore.CAT_SOURCE,
                            status = ImageLibraryStore.ST_SAVED,
                            provider = "gallery"
                        )
                        Toast.makeText(ctx.applicationContext, "Added to Images library", Toast.LENGTH_SHORT).show()
                        onRefresh()
                    }
                }
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { rightMargin = dp(6) }
        )
        addRow.addView(
            UiKit.button(ctx, "📷 Capture screen", primary = false) {
                KnowledgeCenterUi.captureScreenOrPick(ctx, io, hideOverlay, restoreOverlay) { bmp, fromCapture ->
                    ImageLibraryStore.saveBitmap(
                        ctx = ctx,
                        bitmap = bmp,
                        title = if (fromCapture) "Captured screen" else "Picked screenshot",
                        category = ImageLibraryStore.CAT_SOURCE,
                        status = ImageLibraryStore.ST_SAVED,
                        provider = if (fromCapture) "screenshot" else "gallery"
                    )
                    Toast.makeText(ctx.applicationContext, "Screenshot saved to Images", Toast.LENGTH_SHORT).show()
                    onRefresh()
                }
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        studio.addView(addRow)
        body.addView(studio)

        // ---- Filter chips ----
        val allEntries = ImageLibraryStore.list(ctx)
        val sourceCount = ImageLibraryStore.filterEntries(allEntries, ImageLibraryStore.FILTER_SOURCE).size
        val genCount = ImageLibraryStore.filterEntries(allEntries, ImageLibraryStore.FILTER_GENERATED).size
        val replyCount = ImageLibraryStore.filterEntries(allEntries, ImageLibraryStore.FILTER_REPLY).size

        val chipRow = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false
            setPadding(0, dp(4), 0, dp(8))
        }
        val filters = listOf(
            ImageLibraryStore.FILTER_ALL to "All (${allEntries.size})",
            ImageLibraryStore.FILTER_SOURCE to "Source ($sourceCount)",
            ImageLibraryStore.FILTER_GENERATED to "Generated ($genCount)",
            ImageLibraryStore.FILTER_REPLY to "For Replies ($replyCount)"
        )
        for ((key, label) in filters) {
            val active = activeFilter == key
            val chip = TextView(ctx).apply {
                text = label
                gravity = Gravity.CENTER
                setTextColor(if (active) Color.WHITE else UiKit.GREEN_DARK)
                typeface = if (active) Look.bold else Look.regular
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setPadding(dp(8), dp(6), dp(8), dp(6))
                background = GradientDrawable().apply {
                    cornerRadius = dp(16).toFloat()
                    setColor(if (active) Look.fill else Look.tint)
                }
                setOnClickListener {
                    activeFilter = key
                    onRefresh()
                }
            }
            chipRow.addView(chip, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                rightMargin = dp(4)
            })
        }
        body.addView(chipRow)

        val visible = ImageLibraryStore.filterEntries(allEntries, activeFilter)
        val queued = visible.filter { it.status == ImageLibraryStore.ST_QUEUED }
        val images = visible.filter { it.status != ImageLibraryStore.ST_QUEUED }

        // ---- Queued prompts section ----
        if (queued.isNotEmpty()) {
            val qCard = UiKit.card(ctx, "Saved prompt ideas (${queued.size})", "📝")
            for (q in queued) {
                val box = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    setPadding(dp(10), dp(8), dp(10), dp(8))
                    background = GradientDrawable().apply {
                        cornerRadius = dp(10).toFloat()
                        setColor(Look.warnBg)
                        setStroke(dp(1), 0xFFFFE082.toInt())
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(6) }
                }
                box.addView(UiKit.label(ctx, q.title, scale = 0.95f, bold = true))
                box.addView(UiKit.label(ctx, q.prompt, scale = 0.85f, color = UiKit.MUTED))
                val qRow = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false; setPadding(0, dp(6), 0, 0) }
                val runBtn = UiKit.button(ctx, "Generate (${AiImageStudio.providerLabel(q.provider).substringBefore(' ')})") {
                    val prov = q.provider.ifBlank { selectedProvider }
                    Toast.makeText(ctx.applicationContext, "Generating with ${AiImageStudio.providerLabel(prov)}…", Toast.LENGTH_SHORT).show()
                    io.execute {
                        val res = runCatching { AiImageStudio.generate(prefs, prov, q.prompt) }
                        main.post {
                            res.onSuccess { out ->
                                ImageLibraryStore.markGenerated(ctx, q.id, out.bytes, out.mimeType, out.provider, out.model)
                                Toast.makeText(ctx.applicationContext, "Generated & saved!", Toast.LENGTH_SHORT).show()
                                onRefresh()
                            }.onFailure { err ->
                                Toast.makeText(ctx.applicationContext, err.message ?: "Generation failed", Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
                val delBtn = UiKit.button(ctx, "Delete", primary = false) {
                    ImageLibraryStore.delete(ctx, q.id)
                    onRefresh()
                }
                qRow.addView(runBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1.3f).apply { rightMargin = dp(6) })
                qRow.addView(delBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 0.7f))
                box.addView(qRow)
                qCard.addView(box)
            }
            body.addView(qCard)
        }

        // ---- 2-column Thumbnail Grid ----
        val gridCard = UiKit.card(ctx, "Library (${images.size})", "🖼")
        if (images.isEmpty()) {
            gridCard.addView(
                UiKit.label(
                    ctx,
                    "No images in this section yet. Generate one above, capture a screenshot, or add from gallery.",
                    scale = 0.9f,
                    color = UiKit.MUTED
                )
            )
        } else {
            var i = 0
            while (i < images.size) {
                val row = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL; isBaselineAligned = false
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply { topMargin = dp(8) }
                }
                row.addView(thumbnailCell(ctx, prefs, io, images[i], onRefresh), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    rightMargin = dp(6)
                })
                if (i + 1 < images.size) {
                    row.addView(thumbnailCell(ctx, prefs, io, images[i + 1], onRefresh), LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
                } else {
                    row.addView(View(ctx), LinearLayout.LayoutParams(0, 1, 1f))
                }
                gridCard.addView(row)
                i += 2
            }
        }
        body.addView(gridCard)
    }

    private fun thumbnailCell(
        ctx: Context,
        prefs: Prefs,
        io: Executor,
        entry: ImageLibraryStore.ImageEntry,
        onRefresh: () -> Unit
    ): LinearLayout {
        val dp = { v: Int -> UiKit.dp(ctx, v) }
        val cell = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(6), dp(6), dp(6), dp(6))
            background = GradientDrawable().apply {
                cornerRadius = dp(10).toFloat()
                setColor(Look.soft)
                setStroke(dp(1), Look.line)
            }
            setOnClickListener { showPreviewModal(ctx, prefs, io, entry, onRefresh) }
        }
        val iv = ImageView(ctx).apply {
            scaleType = ImageView.ScaleType.CENTER_CROP
            setBackgroundColor(Look.line)
        }
        val thumb = ImageLibraryStore.decodeThumbnail(ctx, entry, maxPx = 320)
        if (thumb != null) iv.setImageBitmap(thumb)
        cell.addView(iv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(128)))
        cell.addView(
            UiKit.label(ctx, entry.title, scale = 0.85f, bold = true).apply {
                maxLines = 2
                setPadding(0, dp(4), 0, dp(2))
            }
        )
        val badgeParts = mutableListOf<String>()
        if (entry.forReplies) badgeParts.add("⭐ Replies")
        if (entry.provider.isNotBlank()) badgeParts.add(entry.provider)
        if (entry.parentId.isNotBlank()) badgeParts.add("edited")
        if (badgeParts.isNotEmpty()) {
            cell.addView(UiKit.label(ctx, badgeParts.joinToString(" · "), scale = 0.75f, color = UiKit.MUTED))
        }
        return cell
    }

    // ---- Full-screen Preview Modal + Cross-AI Editing + WhatsApp Share ----

    private fun showPreviewModal(
        ctx: Context,
        prefs: Prefs,
        io: Executor,
        entry: ImageLibraryStore.ImageEntry,
        onRefresh: () -> Unit
    ) {
        val dp = { v: Int -> UiKit.dp(ctx, v) }
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        val fullBmp = ImageLibraryStore.decodeThumbnail(ctx, entry, maxPx = 1280)
        if (fullBmp != null) {
            val iv = ImageView(ctx).apply {
                setImageBitmap(fullBmp)
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            box.addView(iv, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(320)))
        }
        box.addView(UiKit.label(ctx, entry.title, scale = 1.05f, bold = true).apply { setPadding(0, dp(8), 0, dp(4)) })
        if (entry.prompt.isNotBlank()) {
            box.addView(UiKit.label(ctx, "Prompt: ${entry.prompt}", scale = 0.88f, color = UiKit.INK))
        }
        if (entry.tags.isNotEmpty()) {
            box.addView(UiKit.label(ctx, "Tags: ${entry.tags.joinToString(", ")}", scale = 0.82f, color = UiKit.MUTED))
        }
        val meta = buildList {
            add("Category: ${entry.category}")
            if (entry.provider.isNotBlank()) add("Provider: ${entry.provider}")
            if (entry.model.isNotBlank()) add("Model: ${entry.model}")
            if (entry.parentId.isNotBlank()) add("Edited from: ${entry.parentId}")
            if (entry.linkedRuleId.isNotBlank()) add("Rule: ${entry.linkedRuleId}")
        }.joinToString(" · ")
        box.addView(UiKit.label(ctx, meta, scale = 0.8f, color = UiKit.MUTED).apply { setPadding(0, dp(4), 0, dp(8)) })

        lateinit var dialog: AlertDialog
        val replyToggle = UiKit.button(
            ctx,
            if (entry.forReplies) "⭐ Remove from Replies" else "⭐ Mark for Replies",
            primary = false
        ) {
            val nowMarked = ImageLibraryStore.toggleForReplies(ctx, entry.id)
            Toast.makeText(
                ctx.applicationContext,
                if (nowMarked) "Marked for customer replies" else "Removed from Replies",
                Toast.LENGTH_SHORT
            ).show()
            dialog.dismiss()
            onRefresh()
        }
        val editAiBtn = UiKit.button(ctx, "✨ Edit with AI (Cross-AI)") {
            dialog.dismiss()
            showCrossAiEditDialog(ctx, prefs, io, entry, onRefresh)
        }
        val shareBtn = UiKit.button(ctx, "📤 Share to WhatsApp") {
            if (!ImageLibraryStore.shareToWhatsApp(ctx, entry)) {
                Toast.makeText(ctx.applicationContext, "Could not share image", Toast.LENGTH_SHORT).show()
            }
        }
        val deleteBtn = UiKit.button(ctx, "🗑 Delete image", primary = false) {
            val confirm = AlertDialog.Builder(ctx)
                .setTitle("Delete image?")
                .setMessage("Delete \"${entry.title}\" from the library?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete") { _, _ ->
                    ImageLibraryStore.delete(ctx, entry.id)
                    dialog.dismiss()
                    onRefresh()
                }.create()
            KnowledgeCenterUi.showDialogSafe(ctx, confirm)
        }

        box.addView(shareBtn)
        box.addView(editAiBtn)
        box.addView(replyToggle)
        box.addView(deleteBtn)

        dialog = AlertDialog.Builder(ctx)
            .setTitle(entry.title)
            .setView(ScrollView(ctx).apply { addView(box) })
            .setNegativeButton("Close", null)
            .create()
        KnowledgeCenterUi.showDialogSafe(ctx, dialog)
    }

    private fun showCrossAiEditDialog(
        ctx: Context,
        prefs: Prefs,
        io: Executor,
        source: ImageLibraryStore.ImageEntry,
        onRefresh: () -> Unit
    ) {
        val dp = { v: Int -> UiKit.dp(ctx, v) }
        val srcFile = ImageLibraryStore.fileFor(ctx, source)
        if (srcFile == null || !srcFile.exists()) {
            Toast.makeText(ctx.applicationContext, "Source image file is missing", Toast.LENGTH_SHORT).show()
            return
        }
        // Default to the OTHER AI provider so cross-AI editing is one tap away (e.g. Gemini -> OpenAI or OpenAI -> Gemini)
        var editProvider = AiImageStudio.otherProvider(source.provider)
        val box = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        box.addView(
            UiKit.label(
                ctx,
                "Original: ${source.title} (${source.provider.ifBlank { "saved" }}). " +
                    "Choose any AI provider below to edit or enhance this image.",
                scale = 0.88f,
                color = UiKit.MUTED
            )
        )
        val spinner = UiKit.dropdown(ctx, AiImageStudio.PROVIDERS, editProvider) { chosen ->
            editProvider = chosen
        }
        box.addView(UiKit.label(ctx, "Edit with provider", scale = 0.85f, bold = true).apply { setPadding(0, dp(8), 0, dp(2)) })
        box.addView(spinner)

        val editInput = UiKit.input(ctx, "Describe the edit (e.g. make text larger, add Swahili subtitle…)", "", lines = 3)
        box.addView(editInput)
        val status = UiKit.label(ctx, "", scale = 0.85f, color = UiKit.MUTED).apply { visibility = View.GONE }
        box.addView(status)

        lateinit var polishBtn: android.widget.Button
        polishBtn = UiKit.button(ctx, "✨ Polish edit prompt", primary = false) {
            polishBtn.isEnabled = false
            status.text = "Polishing edit prompt with reference image…"
            status.visibility = View.VISIBLE
            io.execute {
                val res = runCatching { AiImageStudio.polishPrompt(prefs, editInput.text.toString(), srcFile) }
                main.post {
                    polishBtn.isEnabled = true
                    res.onSuccess { polished ->
                        editInput.setText(polished)
                        status.text = "Edit prompt polished."
                    }.onFailure { err ->
                        status.text = "Polish failed: ${err.message ?: "check AI key"}"
                    }
                }
            }
        }
        box.addView(polishBtn)

        val dlg = AlertDialog.Builder(ctx)
            .setTitle("Edit with AI")
            .setView(ScrollView(ctx).apply { addView(box) })
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Apply AI edit", null)
            .create()
        KnowledgeCenterUi.showDialogSafe(ctx, dlg)

        val applyBtn = dlg.getButton(AlertDialog.BUTTON_POSITIVE)
        applyBtn.setOnClickListener {
            val instruction = editInput.text.toString().trim()
            if (instruction.isEmpty()) {
                editInput.error = "Enter an edit instruction first"
                return@setOnClickListener
            }
            val prov = editProvider
            applyBtn.isEnabled = false
            status.text = "Editing with ${AiImageStudio.providerLabel(prov)}…"
            status.visibility = View.VISIBLE
            io.execute {
                val res = runCatching { AiImageStudio.edit(prefs, prov, srcFile, instruction) }
                main.post {
                    if (!dlg.isShowing) return@post
                    applyBtn.isEnabled = true
                    res.onSuccess { out ->
                        ImageLibraryStore.saveBytes(
                            ctx = ctx,
                            bytes = out.bytes,
                            mimeType = out.mimeType,
                            title = "${source.title} (edited)",
                            prompt = instruction,
                            tags = source.tags,
                            category = ImageLibraryStore.CAT_GENERATED,
                            status = ImageLibraryStore.ST_GENERATED,
                            linkedRuleId = source.linkedRuleId,
                            parentId = source.id,
                            provider = out.provider,
                            model = out.model,
                            forReplies = source.forReplies
                        )
                        dlg.dismiss()
                        Toast.makeText(ctx.applicationContext, "Edited image saved!", Toast.LENGTH_SHORT).show()
                        onRefresh()
                    }.onFailure { err ->
                        status.text = err.message ?: "AI edit failed."
                    }
                }
            }
        }
    }
}
