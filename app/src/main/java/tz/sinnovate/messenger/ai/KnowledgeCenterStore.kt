/*
 * File: KnowledgeCenterStore.kt
 * Purpose: Knowledge Center (Train AI) persistence, cloud suggestion aggregation, and proposal workflow.
 * What it does:
 *   - Aggregates cloud suggestions from Reply Review (daily reports + open findings), Instruction Supervisor
 *     (latest report recommendations), Instruction Register draft rows, and on-demand AI improvement suggestions.
 *   - Stores user proposals and dismissed cloud suggestion keys in an app-private JSON file
 *     (filesDir/knowledge_center_proposals.json) so data survives app restarts and updates without altering Prefs.
 *   - Moves suggestions from the upper Cloud Suggestions split into the lower User Proposals split for editing.
 *   - Accepts a proposal ONLY on the user's explicit tap, saving through prefs.setSystemPromptNow +
 *     InstructionRegister.afterSave(source) so Google Sheets sync and the Cloud API bot stay in sync.
 *   - Retires an approved INS-NNNN rule by removing its line from systemPrompt and reconciling InstructionRegister.
 * Created: 2026-12-20
 */
package tz.sinnovate.messenger

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

object KnowledgeCenterStore {

    const val ST_CLOUD = "cloud"
    const val ST_PROPOSAL = "proposal"
    const val ST_ACCEPTED = "accepted"
    const val ST_REJECTED = "rejected"
    const val ST_DISMISSED = "dismissed"

    const val SRC_REVIEW = InstructionRegister.SRC_REVIEW
    const val SRC_SUPERVISOR = "supervisor"
    const val SRC_SCREENSHOT = InstructionRegister.SRC_SCREENSHOT
    const val SRC_DRAFT = "register-draft"
    const val SRC_AI_SUGGEST = "ai-suggest"

    private const val FILE_NAME = "knowledge_center_proposals.json"
    private val lock = Any()

    data class Proposal(
        val id: String,
        val text: String,
        val source: String,
        val sourceRef: String = "",
        val reason: String = "",
        val state: String = ST_PROPOSAL,
        val evidenceImageId: String = "",
        val evidenceB64: String = "",
        val createdAt: Long = System.currentTimeMillis(),
        val updatedAt: Long = System.currentTimeMillis()
    )

    data class CloudItem(
        val id: String,
        val text: String,
        val source: String,
        val sourceRef: String,
        val reason: String,
        val replyDay: String = "",
        val replyIndex: Int = -1
    )

    // ---------------- pure rules (mirrored in Python tests) ----------------

    fun appendRuleText(existingPrompt: String, ruleText: String): String {
        val clean = ruleText.trim()
        if (clean.isEmpty()) return existingPrompt
        val target = InstructionRegister.norm(clean)
        if (existingPrompt.lineSequence().any { InstructionRegister.norm(it) == target }) {
            return existingPrompt
        }
        return listOf(existingPrompt.trimEnd(), clean).filter { it.isNotBlank() }.joinToString("\n")
    }

    fun removeRuleText(existingPrompt: String, ruleText: String): String {
        val target = InstructionRegister.norm(ruleText)
        if (target.isEmpty()) return existingPrompt
        return existingPrompt.lineSequence()
            .filterNot { it.isNotBlank() && InstructionRegister.norm(it) == target }
            .joinToString("\n")
            .trim()
    }

    fun parseAiSuggestionsJson(raw: String): List<Pair<String, String>> {
        val trimmed = raw.trim()
        val arrStart = trimmed.indexOf('[')
        val arrEnd = trimmed.lastIndexOf(']')
        val jsonStr = if (arrStart >= 0 && arrEnd > arrStart) {
            trimmed.substring(arrStart, arrEnd + 1)
        } else {
            val obj = runCatching { JSONObject(ScreenshotTeaching.jsonPart(trimmed)) }.getOrNull()
            obj?.optJSONArray("suggestions")?.toString() ?: return emptyList()
        }
        val arr = runCatching { JSONArray(jsonStr) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val sug = o.optString("suggestion", o.optString("instruction", "")).trim()
            val reason = o.optString("reason", o.optString("observation", "")).trim()
            if (sug.isNotEmpty()) out.add(sug to reason)
        }
        return out
    }

    fun dedupeCloudItems(
        candidates: List<CloudItem>,
        dismissedRefs: Set<String>,
        activeNorms: Set<String>
    ): List<CloudItem> {
        val seen = mutableSetOf<String>()
        val out = mutableListOf<CloudItem>()
        for (c in candidates) {
            val normText = InstructionRegister.norm(c.text)
            if (normText.isEmpty()) continue
            if (c.sourceRef in dismissedRefs) continue
            if (normText in activeNorms) continue
            if (!seen.add(normText)) continue
            out.add(c)
        }
        return out
    }

    fun sourceLabel(source: String): String = when (source) {
        SRC_REVIEW -> "Reply review"
        SRC_SUPERVISOR -> "Supervisor"
        SRC_SCREENSHOT -> "Screenshot"
        SRC_DRAFT -> "Register draft"
        SRC_AI_SUGGEST -> "AI suggestion"
        else -> source.ifBlank { "Cloud" }
    }

    // ---------------- storage ----------------

    private fun file(ctx: Context): File = File(ctx.applicationContext.filesDir, FILE_NAME)

    private fun loadRaw(ctx: Context): Pair<List<Proposal>, Set<String>> {
        val f = file(ctx)
        if (!f.exists()) return emptyList<Proposal>() to emptySet()
        return try {
            val root = JSONObject(f.readText(Charsets.UTF_8))
            val arr = root.optJSONArray("proposals") ?: JSONArray()
            val list = (0 until arr.length()).mapNotNull { i ->
                val o = arr.optJSONObject(i) ?: return@mapNotNull null
                Proposal(
                    id = o.optString("id"),
                    text = o.optString("text"),
                    source = o.optString("source"),
                    sourceRef = o.optString("sourceRef"),
                    reason = o.optString("reason"),
                    state = o.optString("state", ST_PROPOSAL),
                    evidenceImageId = o.optString("evidenceImageId"),
                    evidenceB64 = o.optString("evidenceB64"),
                    createdAt = o.optLong("createdAt"),
                    updatedAt = o.optLong("updatedAt")
                )
            }
            val disArr = root.optJSONArray("dismissed") ?: JSONArray()
            val dismissed = (0 until disArr.length()).map { disArr.optString(it) }.filter { it.isNotEmpty() }.toSet()
            list to dismissed
        } catch (_: Exception) {
            emptyList<Proposal>() to emptySet()
        }
    }

    private fun saveRaw(ctx: Context, list: List<Proposal>, dismissed: Set<String>) {
        val arr = JSONArray()
        for (p in list) {
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("text", p.text)
                    .put("source", p.source)
                    .put("sourceRef", p.sourceRef)
                    .put("reason", p.reason)
                    .put("state", p.state)
                    .put("evidenceImageId", p.evidenceImageId)
                    .put("evidenceB64", p.evidenceB64)
                    .put("createdAt", p.createdAt)
                    .put("updatedAt", p.updatedAt)
            )
        }
        val disArr = JSONArray()
        dismissed.toList().takeLast(500).forEach { disArr.put(it) }
        val root = JSONObject().put("proposals", arr).put("dismissed", disArr)
        val f = file(ctx)
        val tmp = File(f.parentFile, "$FILE_NAME.tmp")
        tmp.writeText(root.toString(), Charsets.UTF_8)
        tmp.renameTo(f)
    }

    // ---------------- queries ----------------

    fun userProposals(ctx: Context): List<Proposal> = synchronized(lock) {
        loadRaw(ctx).first.filter { it.state == ST_PROPOSAL }.sortedByDescending { it.updatedAt }
    }

    fun cloudSuggestions(ctx: Context): List<CloudItem> = synchronized(lock) {
        val (stored, dismissed) = loadRaw(ctx)
        val activeNorms = mutableSetOf<String>()
        stored.filter { it.state == ST_PROPOSAL || it.state == ST_ACCEPTED || it.state == ST_DISMISSED }
            .forEach { activeNorms.add(InstructionRegister.norm(it.text)) }
        InstructionRegister.load(ctx)
            .filter { it.status == InstructionRegister.ST_APPROVED }
            .forEach { activeNorms.add(InstructionRegister.norm(it.text)) }

        val candidates = mutableListOf<CloudItem>()

        // 1. On-demand AI suggestions stored locally as ST_CLOUD
        stored.filter { it.state == ST_CLOUD }.sortedByDescending { it.createdAt }.forEach { p ->
            candidates.add(CloudItem(p.id, p.text, p.source, p.sourceRef.ifEmpty { "cloud:" + p.id }, p.reason))
        }

        // 2. Reply Review daily report suggestions (state == "new")
        try {
            ReplyReview.reports(ctx).sortedByDescending { it.day }.take(10).forEach { rep ->
                rep.suggestions.forEachIndexed { idx, sug ->
                    if (sug.state == "new" && sug.text.isNotBlank()) {
                        val ref = "review:${rep.day}:$idx"
                        candidates.add(
                            CloudItem(
                                id = ref,
                                text = sug.text.trim(),
                                source = SRC_REVIEW,
                                sourceRef = ref,
                                reason = "Daily reply review (${rep.day})",
                                replyDay = rep.day,
                                replyIndex = idx
                            )
                        )
                    }
                }
            }
            ReplyReview.openFindings(ctx).take(15).forEach { f ->
                val sug = f.item.suggestion.trim()
                if (sug.isNotEmpty()) {
                    val ref = "finding:${f.item.id}"
                    candidates.add(
                        CloudItem(
                            id = ref,
                            text = sug,
                            source = SRC_REVIEW,
                            sourceRef = ref,
                            reason = ReplyReviewLogic.categoryLabel(f.item.category) + ": " + f.item.why.take(120)
                        )
                    )
                }
            }
        } catch (_: Exception) { }

        // 3. Instruction Supervisor latest recommendations
        try {
            InstructionSupervisor.latest(ctx)?.let { rep ->
                rep.findings.forEachIndexed { idx, f ->
                    val rec = f.recommendation.trim()
                    if (rec.isNotEmpty()) {
                        val ref = "sup:${rep.runId}:${f.id.ifEmpty { idx.toString() }}"
                        candidates.add(
                            CloudItem(
                                id = ref,
                                text = rec,
                                source = SRC_SUPERVISOR,
                                sourceRef = ref,
                                reason = "${f.type.uppercase()} (${f.severity}): ${f.finding.take(120)}"
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) { }

        // 4. Instruction Register draft rules
        try {
            InstructionRegister.load(ctx)
                .filter { it.status == InstructionRegister.ST_DRAFT && it.text.isNotBlank() }
                .forEach { r ->
                    val ref = "draft:${r.id}"
                    candidates.add(
                        CloudItem(
                            id = ref,
                            text = r.text.trim(),
                            source = SRC_DRAFT,
                            sourceRef = ref,
                            reason = "Register draft ${r.id}" + if (r.notes.isNotBlank()) " · ${r.notes.take(100)}" else ""
                        )
                    )
                }
        } catch (_: Exception) { }

        dedupeCloudItems(candidates, dismissed, activeNorms)
    }

    // ---------------- mutations ----------------

    fun sendToProposals(ctx: Context, item: CloudItem): Proposal = synchronized(lock) {
        val (list, dismissed) = loadRaw(ctx)
        val now = System.currentTimeMillis()
        val updated = list.map { p ->
            if (p.state == ST_CLOUD && (p.id == item.id || p.sourceRef == item.sourceRef)) {
                p.copy(state = ST_PROPOSAL, updatedAt = now)
            } else p
        }.toMutableList()
        val existing = updated.firstOrNull {
            it.state == ST_PROPOSAL && InstructionRegister.norm(it.text) == InstructionRegister.norm(item.text)
        }
        val prop = existing ?: Proposal(
            id = "prop_" + UUID.randomUUID().toString().take(8),
            text = item.text.trim(),
            source = item.source,
            sourceRef = item.sourceRef,
            reason = item.reason,
            state = ST_PROPOSAL,
            createdAt = now,
            updatedAt = now
        ).also { updated.add(it) }
        saveRaw(ctx, updated, dismissed + item.sourceRef)
        prop
    }

    fun dismissCloudItem(ctx: Context, item: CloudItem) {
        synchronized(lock) {
            val (list, dismissed) = loadRaw(ctx)
            val now = System.currentTimeMillis()
            val updated = list.map { p ->
                if (p.state == ST_CLOUD && (p.id == item.id || p.sourceRef == item.sourceRef)) {
                    p.copy(state = ST_DISMISSED, updatedAt = now)
                } else p
            }
            saveRaw(ctx, updated, dismissed + item.sourceRef)
        }
        if (item.replyDay.isNotEmpty() && item.replyIndex >= 0) {
            try { ReplyReview.setSuggestion(ctx, item.replyDay, item.replyIndex, "dismissed") } catch (_: Exception) { }
        }
    }

    fun addProposalFromScreenshot(
        ctx: Context,
        suggestionText: String,
        note: String,
        imageId: String,
        evidenceB64: String
    ): Proposal = synchronized(lock) {
        val (list, dismissed) = loadRaw(ctx)
        val now = System.currentTimeMillis()
        val p = Proposal(
            id = "prop_" + UUID.randomUUID().toString().take(8),
            text = suggestionText.trim(),
            source = SRC_SCREENSHOT,
            sourceRef = "screenshot:$imageId",
            reason = note.trim().ifEmpty { "Marked screenshot teaching" },
            state = ST_PROPOSAL,
            evidenceImageId = imageId,
            evidenceB64 = evidenceB64,
            createdAt = now,
            updatedAt = now
        )
        saveRaw(ctx, list + p, dismissed)
        p
    }

    // A094 (SIN-A06): a proposal sent from a reply-review finding's ⋮ menu ("Send to Instructions Centre")
    fun addProposalFromFinding(ctx: Context, text: String, findingId: String, reason: String): Proposal = synchronized(lock) {
        val (list, dismissed) = loadRaw(ctx)
        val now = System.currentTimeMillis()
        val p = Proposal(id = "prop_" + UUID.randomUUID().toString().take(8), text = text.trim(), source = SRC_REVIEW,
            sourceRef = "finding:$findingId", reason = reason.trim(), state = ST_PROPOSAL, createdAt = now, updatedAt = now)
        saveRaw(ctx, list + p, dismissed)
        p
    }

    fun nextRuleNumber(ctx: Context): String = try { InstructionRegister.nextNumber(ctx) } catch (_: Exception) { "INS-…" }

    fun updateProposalText(ctx: Context, id: String, newText: String) = synchronized(lock) {
        val clean = newText.trim()
        if (clean.isEmpty()) return@synchronized
        val (list, dismissed) = loadRaw(ctx)
        val now = System.currentTimeMillis()
        val updated = list.map { if (it.id == id) it.copy(text = clean, updatedAt = now) else it }
        saveRaw(ctx, updated, dismissed)
    }

    fun rejectProposal(ctx: Context, id: String) = synchronized(lock) {
        val (list, dismissed) = loadRaw(ctx)
        val now = System.currentTimeMillis()
        val updated = list.map { if (it.id == id) it.copy(state = ST_REJECTED, updatedAt = now) else it }
        saveRaw(ctx, updated, dismissed)
    }

    /**
     * Accepts a proposal ONLY when the user explicitly taps Accept.
     * Saves through prefs.setSystemPromptNow + InstructionRegister.afterSave(source).
     * Returns the created/matched INS-NNNN rule ID (or "" if saving failed).
     */
    fun acceptProposal(ctx: Context, id: String, editedText: String? = null): String {
        val proposal = synchronized(lock) {
            loadRaw(ctx).first.firstOrNull { it.id == id }
        } ?: return ""
        val finalText = (editedText ?: proposal.text).trim()
        if (finalText.isEmpty()) return ""
        val prefs = Prefs(ctx)
        val updatedPrompt = appendRuleText(prefs.systemPrompt, finalText)
        if (!prefs.setSystemPromptNow(updatedPrompt)) return ""
        SectionSave.updateDraft("system_prompt") { existing -> appendRuleText(existing, finalText) }
        val regSource = when (proposal.source) {
            SRC_SCREENSHOT -> InstructionRegister.SRC_SCREENSHOT
            SRC_REVIEW -> InstructionRegister.SRC_REVIEW
            else -> InstructionRegister.SRC_SETTINGS
        }
        InstructionRegister.afterSave(ctx, regSource, proposal.evidenceB64, finalText)
        val matchedRuleId = InstructionRegister.load(ctx)
            .lastOrNull {
                it.status == InstructionRegister.ST_APPROVED &&
                    InstructionRegister.norm(it.text) == InstructionRegister.norm(finalText)
            }?.id ?: ""
        if (proposal.evidenceImageId.isNotEmpty() && matchedRuleId.isNotEmpty()) {
            ImageLibraryStore.linkRule(ctx, proposal.evidenceImageId, matchedRuleId)
        }
        synchronized(lock) {
            val (list, dismissed) = loadRaw(ctx)
            val now = System.currentTimeMillis()
            val updated = list.map {
                if (it.id == id) it.copy(text = finalText, state = ST_ACCEPTED, evidenceB64 = "", updatedAt = now)
                else it
            }
            saveRaw(ctx, updated, dismissed)
        }
        return matchedRuleId
    }

    fun retireApprovedRule(ctx: Context, rule: InstructionRegister.Rule): Boolean {
        val prefs = Prefs(ctx)
        val updatedPrompt = removeRuleText(prefs.systemPrompt, rule.text)
        if (updatedPrompt == prefs.systemPrompt) return false
        if (!prefs.setSystemPromptNow(updatedPrompt)) return false
        SectionSave.updateDraft("system_prompt") { existing -> removeRuleText(existing, rule.text) }
        InstructionRegister.afterSave(ctx, InstructionRegister.SRC_SETTINGS)
        return true
    }

    /**
     * Calls the configured AI to generate 1–4 fresh improvement suggestions for the upper Cloud Suggestions split.
     * Must be called from a background thread.
     */
    fun suggestImprovements(ctx: Context, prefs: Prefs): Int {
        val currentRules = prefs.systemPrompt.take(4000)
        val recentMistakes = try {
            ReplyReview.openFindings(ctx).take(8).joinToString("\n") { f ->
                "- [${f.item.category}] ${f.item.why}"
            }
        } catch (_: Exception) { "" }
        val system = "You are an AI training advisor for Sinnovate Institute's WhatsApp assistant. " +
            "Review the current instructions and recent mistakes, and propose 1 to 4 concise, actionable, " +
            "non-duplicate instruction lines to improve reply quality. Return ONLY a JSON array of objects, " +
            "each with keys \"suggestion\" (one clear rule sentence) and \"reason\" (short rationale)."
        val userMsg = "CURRENT INSTRUCTIONS:\n$currentRules\n\nRECENT MISTAKES:\n" +
            recentMistakes.ifBlank { "(none recorded)" }
        val (_, raw) = AiClient.askWithFallback(prefs, system, listOf(AiClient.Msg("user", userMsg)))
        val pairs = parseAiSuggestionsJson(raw)
        if (pairs.isEmpty()) return 0
        synchronized(lock) {
            val (list, dismissed) = loadRaw(ctx)
            val now = System.currentTimeMillis()
            val added = pairs.map { (sug, reason) ->
                val uid = "cloud_" + UUID.randomUUID().toString().take(8)
                Proposal(
                    id = uid,
                    text = sug,
                    source = SRC_AI_SUGGEST,
                    sourceRef = "ai:$uid",
                    reason = reason.ifBlank { "Suggested by AI advisor" },
                    state = ST_CLOUD,
                    createdAt = now,
                    updatedAt = now
                )
            }
            saveRaw(ctx, list + added, dismissed)
            return added.size
        }
    }
}
