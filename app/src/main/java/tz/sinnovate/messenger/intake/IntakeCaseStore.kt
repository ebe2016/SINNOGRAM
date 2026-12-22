/*
 * File: IntakeCaseStore.kt
 * Purpose: SIN-A06.03 & SIN-A06.05 – Fictional in-memory case store with confirmation
 *          deduplication, opaque case references, allowlisted status transitions, and
 *          replay/out-of-order event protection.
 * What it does: Ensures repeat clicks/confirmations return the same opaque case_ref without
 *               creating duplicates, rejects unrecognised status codes or extra fields,
 *               and prevents replayed or out-of-order events from moving status backward,
 *               while letting a valid newer ERP revision move action_needed -> form_submitted
 *               after a correction (same case_ref).
 * Guardrails:   Fictional sandbox only — zero network calls, zero live WhatsApp/ERP writes,
 *               and never stores Q04 or any sensitive client fields.
 */
package tz.sinnovate.messenger

data class IntakeCaseRecord(
    val caseRef: String,
    val idempotencyKey: String,
    val routeCode: String,
    val language: IntakeLang,
    val confirmedAnswers: Map<String, String>,
    val status: SafeCaseStatus,
    val ruleVersion: String,
    val processedEventIds: Set<String> = emptySet(),
    val confirmationCount: Int = 1,
    val revision: Int = 1
)

data class StatusEventResult(
    val applied: Boolean,
    val reason: String,
    val record: IntakeCaseRecord?
)

class IntakeCaseStore {
    private var seq = 0
    private val byRef = LinkedHashMap<String, IntakeCaseRecord>()
    private val refByKey = LinkedHashMap<String, String>()

    /**
     * Creates one fictional opaque case per unique idempotencyKey.
     * Repeat confirmations/clicks with the same key return the existing case_ref (no duplicates).
     */
    fun createOrGetCase(
        idempotencyKey: String,
        routeCode: String,
        language: IntakeLang,
        confirmedAnswers: Map<String, String>
    ): IntakeCaseRecord {
        val existingRef = refByKey[idempotencyKey]
        if (existingRef != null) {
            val existing = byRef[existingRef]
            if (existing != null) {
                val updated = existing.copy(confirmationCount = existing.confirmationCount + 1)
                byRef[existingRef] = updated
                return updated
            }
        }
        // Only retain allowlisted SINNOGRAM question IDs (Q01–Q03). Never Q04 or arbitrary keys.
        val safeAnswers = LinkedHashMap<String, String>()
        for ((k, v) in confirmedAnswers) {
            if (IntakeQuestionBank.isAllowedInSinnogram(k) && v.isNotBlank()) {
                safeAnswers[k] = v
            }
        }
        seq += 1
        val ref = "SIN-CASE-MOCK-" + seq.toString().padStart(4, '0')
        val rec = IntakeCaseRecord(
            caseRef = ref,
            idempotencyKey = idempotencyKey,
            routeCode = routeCode,
            language = language,
            confirmedAnswers = safeAnswers,
            status = SafeCaseStatus.LINK_READY,
            ruleVersion = IntakeQuestionBank.RULE_VERSION
        )
        byRef[ref] = rec
        refByKey[idempotencyKey] = ref
        return rec
    }

    fun get(caseRef: String): IntakeCaseRecord? = byRef[caseRef]

    fun count(): Int = byRef.size

    fun allCases(): List<IntakeCaseRecord> = byRef.values.toList()

    /**
     * Applies an allowlisted status event with deduplication, per-revision monotonic ordering,
     * and ERP revision tracking (SIN-A06.05).
     * - Within the same revision, statuses are strictly monotonic
     *   (link_ready -> form_submitted -> under_review -> action_needed); backward, repeated,
     *   or out-of-order events are rejected.
     * - A valid NEWER ERP revision (revision > current) received while the case is in
     *   action_needed may move action_needed -> form_submitted after a correction; that newer
     *   revision then continues monotonically (form_submitted -> under_review). The case_ref
     *   never changes.
     * - Events from an OLDER revision, duplicate event IDs, and same-revision backward
     *   transitions never displace the current status or duplicate the case.
     * - revision == null means "same revision as the case" (legacy callers).
     */
    fun applyStatusEvent(
        caseRef: String,
        eventId: String,
        rawStatusCode: String,
        ignoredExtraFields: Map<String, String> = emptyMap(),
        revision: Int? = null
    ): StatusEventResult {
        val current = byRef[caseRef]
            ?: return StatusEventResult(false, "case_not_found", null)
        if (eventId.isBlank()) {
            return StatusEventResult(false, "missing_event_id", current)
        }
        if (eventId in current.processedEventIds) {
            return StatusEventResult(false, "duplicate_event", current)
        }
        val target = SafeCaseStatus.fromCode(rawStatusCode.trim().lowercase())
            ?: return StatusEventResult(false, "unrecognised_status", current)
        val eventRevision = revision ?: current.revision
        if (eventRevision < 1) {
            return StatusEventResult(false, "invalid_revision", current)
        }
        if (eventRevision < current.revision) {
            // Stale event from an older ERP revision: record the id, never change status/revision.
            val updated = current.copy(processedEventIds = current.processedEventIds + eventId)
            byRef[caseRef] = updated
            return StatusEventResult(false, "stale_revision_ignored", updated)
        }
        if (eventRevision > current.revision) {
            // Correction cycle: only action_needed -> form_submitted opens a newer revision.
            if (current.status == SafeCaseStatus.ACTION_NEEDED && target == SafeCaseStatus.FORM_SUBMITTED) {
                val _ignoredCount = ignoredExtraFields.size
                val next = current.copy(
                    status = target,
                    revision = eventRevision,
                    processedEventIds = current.processedEventIds + eventId
                )
                byRef[caseRef] = next
                return StatusEventResult(
                    true,
                    if (_ignoredCount > 0) "correction_revision_applied_extra_fields_ignored" else "correction_revision_applied",
                    next
                )
            }
            val updated = current.copy(processedEventIds = current.processedEventIds + eventId)
            byRef[caseRef] = updated
            return StatusEventResult(false, "newer_revision_not_applicable", updated)
        }
        if (target.rank < current.status.rank) {
            // Record eventId so repeated stale replays are also ignored, without moving backward.
            val updated = current.copy(processedEventIds = current.processedEventIds + eventId)
            byRef[caseRef] = updated
            return StatusEventResult(false, "out_of_order_ignored", updated)
        }
        if (target.rank == current.status.rank) {
            val updated = current.copy(processedEventIds = current.processedEventIds + eventId)
            byRef[caseRef] = updated
            return StatusEventResult(false, "already_at_status", updated)
        }
        // Strictly ignore any extra fields (never store or log them).
        val _ignoredCount = ignoredExtraFields.size
        val next = current.copy(
            status = target,
            processedEventIds = current.processedEventIds + eventId
        )
        byRef[caseRef] = next
        return StatusEventResult(true, if (_ignoredCount > 0) "applied_extra_fields_ignored" else "applied", next)
    }

    fun clear() {
        seq = 0
        byRef.clear()
        refByKey.clear()
    }
}
