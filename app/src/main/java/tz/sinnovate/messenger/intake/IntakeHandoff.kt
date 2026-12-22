/*
 * File: IntakeHandoff.kt
 * Purpose: SIN-A06.03 & SIN-A06.05 – Minimum data exchange contract and disabled mock handoff
 *          between SINNOGRAM and SVT ERP (A30 pending).
 * What it does: Hard-disables live handoff (LIVE_HANDOFF_ENABLED = false), defines the strict
 *               allowlist of safe status events and payload fields, and builds the mocked
 *               "Continue securely / Endelea kwa usalama" handoff card with zero live URLs,
 *               zero network calls, and zero sensitive data.
 * Guardrails:   Do NOT enable LIVE_HANDOFF_ENABLED until SVT ERP intake (A30) is built,
 *               access controls pass independent testing, and rollout is explicitly approved.
 */
package tz.sinnovate.messenger

enum class SafeCaseStatus(
    val code: String,
    val rank: Int,
    val enLabel: String,
    val ksLabel: String
) {
    LINK_READY("link_ready", 1, "Link ready", "Kiungo kiko tayari"),
    FORM_SUBMITTED("form_submitted", 2, "Form submitted", "Fomu imewasilishwa"),
    UNDER_REVIEW("under_review", 3, "Under review", "Inakaguliwa"),
    ACTION_NEEDED("action_needed", 4, "Action needed; open SVT ERP", "Hatua inahitajika; fungua SVT ERP");

    fun label(lang: IntakeLang): String = if (lang == IntakeLang.KS) ksLabel else enLabel

    companion object {
        fun fromCode(code: String): SafeCaseStatus? = values().firstOrNull { it.code == code }
    }
}

data class MockHandoffCard(
    val caseRef: String,
    val status: SafeCaseStatus,
    val statusLabel: String,
    val buttonLabel: String,
    val buttonEnabled: Boolean,
    val liveUrl: String?,
    val fallbackNotice: String,
    val safePayload: Map<String, String>
)

object IntakeHandoff {
    /**
     * Hard guardrail: stays false until SVT ERP intake (A30) is built,
     * access controls pass independent testing, and rollout is approved.
     */
    const val LIVE_HANDOFF_ENABLED: Boolean = false

    const val ROUTE_NEW_MAINLAND = "new_mainland_business"
    const val ROUTE_ZANZIBAR_TO_MAINLAND = "zanzibar_to_mainland_expansion"
    const val ROUTE_OFFICER_REVIEW = "officer_review_required"

    val ALLOWLISTED_PAYLOAD_KEYS: Set<String> = setOf(
        "case_ref",
        "route_code",
        "language",
        "business_intent",
        "existing_jurisdiction",
        "target_location",
        "status",
        "rule_version",
        "erp_next_step"
    )

    val FORBIDDEN_KEYS: Set<String> = setOf(
        "Q04",
        "mainland_ownership_structure",
        "nida",
        "tin",
        "passport",
        "id_number",
        "ownership",
        "shareholders",
        "beneficial_owner",
        "document_url",
        "file_link",
        "address",
        "token"
    )

    fun sanitizePayload(raw: Map<String, String>): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        for ((k, v) in raw) {
            if (k in ALLOWLISTED_PAYLOAD_KEYS && k !in FORBIDDEN_KEYS && v.isNotBlank()) {
                out[k] = v
            }
        }
        return out
    }

    fun buttonLabel(lang: IntakeLang): String =
        if (lang == IntakeLang.KS) "Endelea kwa usalama (Mfano — imezimwa)"
        else "Continue securely (Mock — disabled)"

    fun fallbackNotice(lang: IntakeLang): String =
        if (lang == IntakeLang.KS) {
            "Kiungo hai cha SVT ERP kimezimwa (Awamu ya 1 — mfano pekee). Hakuna data halisi, hakuna ujumbe wa WhatsApp unaotumwa, na hakuna muunganisho wa ERP hadi moduli ya SVT ERP (A30) ikamilike na kuidhinishwa. Kwenye mfumo halisi, kiungo cha maandishi kitatumika kama WhatsApp haiwezi kuonyesha kitufe."
        } else {
            "Live SVT ERP handoff is disabled (Phase 1 mock only). No live WhatsApp message or ERP request is sent until SVT ERP intake (A30) is built, access controls pass testing, and rollout is approved. In production, a visible text/link fallback is used if the WhatsApp channel cannot render a button."
        }

    fun buildMockCard(record: IntakeCaseRecord, lang: IntakeLang): MockHandoffCard {
        val raw = LinkedHashMap<String, String>()
        raw["case_ref"] = record.caseRef
        raw["route_code"] = record.routeCode
        raw["language"] = lang.code
        record.confirmedAnswers[IntakeQuestionBank.Q01_ID]?.let { raw["business_intent"] = it }
        record.confirmedAnswers[IntakeQuestionBank.Q02_ID]?.let { raw["existing_jurisdiction"] = it }
        record.confirmedAnswers[IntakeQuestionBank.Q03_ID]?.let { raw["target_location"] = it }
        raw["status"] = record.status.code
        raw["rule_version"] = record.ruleVersion
        if (record.routeCode == ROUTE_ZANZIBAR_TO_MAINLAND) {
            raw["erp_next_step"] = "Q04_ownership_in_erp_only"
        }
        return MockHandoffCard(
            caseRef = record.caseRef,
            status = record.status,
            statusLabel = record.status.label(lang),
            buttonLabel = buttonLabel(lang),
            buttonEnabled = LIVE_HANDOFF_ENABLED,
            liveUrl = null, // Never generate or expose a live ERP URL in Phase 1
            fallbackNotice = fallbackNotice(lang),
            safePayload = sanitizePayload(raw)
        )
    }
}
