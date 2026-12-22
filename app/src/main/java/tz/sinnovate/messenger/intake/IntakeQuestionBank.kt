/*
 * File: IntakeQuestionBank.kt
 * Purpose: SIN-A06 Phase 1 (SIN-ASG-A06-001) – Approved English and Kiswahili question bank
 *          for Business Registration Intake (Sinnovate Chartered Accountants).
 * What it does: Defines stable question IDs (Q01–Q03 for SINNOGRAM/WhatsApp, plus explicit
 *               SVT ERP-only boundary metadata for Q04 so ownership is never asked, stored,
 *               or echoed in SINNOGRAM or WhatsApp). Every question carries its purpose,
 *               allowed stage, ask-if rule, required flag, EN/KS wording, answer shape and
 *               options, sensitivity, next-step mapping, validation, escalation, checklist
 *               outcome, rule version, and officer approval metadata.
 * Guardrails:   Fictional/prototype data only; live WhatsApp and SVT ERP handoff are disabled.
 *               Pure logic mirrored and verified by tools/test_business_intake_a06.py.
 * Note:         A094 already uses "SIN-A06" in comments for the Material Mistake Sheet ⋮ menus;
 *               Business Registration Intake is kept isolated in intake/ without renaming that feature.
 */
package tz.sinnovate.messenger

enum class IntakeLang(val code: String, val label: String) {
    EN("en", "English"),
    KS("ks", "Kiswahili")
}

enum class IntakeStage(val code: String) {
    WHATSAPP_SINNOGRAM("whatsapp_sinnogram"),
    SVT_ERP_ONLY("svt_erp_only")
}

enum class IntakeSensitivity(val code: String) {
    PUBLIC_GENERAL("public_general"),
    ERP_RESTRICTED_OWNERSHIP("erp_restricted_ownership")
}

enum class AnswerShape(val code: String) {
    SINGLE_CHOICE("single_choice")
}

data class QuestionOption(
    val code: String,
    val enLabel: String,
    val ksLabel: String,
    val keywords: List<String>
) {
    fun label(lang: IntakeLang): String = if (lang == IntakeLang.KS) ksLabel else enLabel
}

data class IntakeQuestion(
    val id: String,
    val fieldKey: String,
    val purpose: String,
    val allowedStage: IntakeStage,
    val askIfRule: String,
    val required: Boolean,
    val enText: String,
    val ksText: String,
    val answerShape: AnswerShape,
    val options: List<QuestionOption>,
    val sensitivity: IntakeSensitivity,
    val nextStepMap: Map<String, String>,
    val validationRule: String,
    val escalationRule: String,
    val decisionOrChecklistOutcome: String,
    val ruleVersion: String,
    val approvedByOfficer: String
) {
    fun prompt(lang: IntakeLang): String = if (lang == IntakeLang.KS) ksText else enText
}

object IntakeQuestionBank {
    const val RULE_VERSION = "SIN-A06-v1.0-phase1-draft"
    const val OFFICER_APPROVAL_STATUS = "Draft for officer review (Phase 1 prototype)"

    const val Q01_ID = "Q01"
    const val Q02_ID = "Q02"
    const val Q03_ID = "Q03"
    const val Q04_ID = "Q04"

    val Q01 = IntakeQuestion(
        id = Q01_ID,
        fieldKey = "business_intent",
        purpose = "Route the interview between starting a new business and expanding an existing business.",
        allowedStage = IntakeStage.WHATSAPP_SINNOGRAM,
        askIfRule = "Ask first unless business_intent is already clearly confirmed.",
        required = true,
        enText = "Starting a new business, or expanding an existing one?",
        ksText = "Je, unaanzisha biashara mpya, au unapanua biashara iliyopo?",
        answerShape = AnswerShape.SINGLE_CHOICE,
        options = listOf(
            QuestionOption(
                code = "new_business",
                enLabel = "Starting a new business",
                ksLabel = "Kuanzisha biashara mpya",
                keywords = listOf("new", "starting", "start", "mpya", "kuanzisha", "naanzisha", "anzisha")
            ),
            QuestionOption(
                code = "expanding_existing",
                enLabel = "Expanding an existing business",
                ksLabel = "Kupanua biashara iliyopo",
                keywords = listOf("expand", "expanding", "existing", "branch", "panua", "kupanua", "iliyopo", "tawi")
            )
        ),
        sensitivity = IntakeSensitivity.PUBLIC_GENERAL,
        nextStepMap = mapOf(
            "new_business" to Q03_ID,
            "expanding_existing" to Q02_ID,
            "ambiguous" to "REPROMPT_ONCE_THEN_OFFICER"
        ),
        validationRule = "Must match one approved business_intent option; mixed or uncertain answers are not guessed.",
        escalationRule = "Re-prompt once with numbered options; if still ambiguous, refer to a Sinnovate Officer.",
        decisionOrChecklistOutcome = "Selects new-business checklist (skips Q02/Q04) vs expansion jurisdiction check (Q02).",
        ruleVersion = RULE_VERSION,
        approvedByOfficer = OFFICER_APPROVAL_STATUS
    )

    val Q02 = IntakeQuestion(
        id = Q02_ID,
        fieldKey = "existing_jurisdiction",
        purpose = "Identify the jurisdiction where the existing business is registered.",
        allowedStage = IntakeStage.WHATSAPP_SINNOGRAM,
        askIfRule = "Ask only when Q01 == expanding_existing and existing_jurisdiction is not already confirmed. Skipped for new_business.",
        required = true,
        enText = "Where is the existing business registered?",
        ksText = "Biashara iliyopo imesajiliwa wapi?",
        answerShape = AnswerShape.SINGLE_CHOICE,
        options = listOf(
            QuestionOption(
                code = "zanzibar",
                enLabel = "Zanzibar",
                ksLabel = "Zanzibar",
                keywords = listOf("zanzibar", "znz", "unguja", "pemba", "bpra")
            ),
            QuestionOption(
                code = "mainland",
                enLabel = "Tanzania Mainland",
                ksLabel = "Tanzania Bara",
                keywords = listOf("mainland", "bara", "tanganyika", "brela", "dar es salaam", "arusha", "mwanza", "dodoma")
            ),
            QuestionOption(
                code = "outside_tanzania",
                enLabel = "Outside Tanzania",
                ksLabel = "Nje ya Tanzania",
                keywords = listOf("outside", "foreign", "abroad", "nje", "kenya", "uganda", "uk", "usa", "international")
            )
        ),
        sensitivity = IntakeSensitivity.PUBLIC_GENERAL,
        nextStepMap = mapOf(
            "zanzibar" to Q03_ID,
            "mainland" to Q03_ID,
            "outside_tanzania" to "OFFICER_REFERRAL",
            "ambiguous" to "REPROMPT_ONCE_THEN_OFFICER"
        ),
        validationRule = "Must match one jurisdiction option; mixed or unclear registrations are escalated.",
        escalationRule = "Outside-Tanzania expansion or repeated ambiguity refers directly to a Sinnovate Officer.",
        decisionOrChecklistOutcome = "Identifies Zanzibar-to-Mainland pilot expansion vs routes requiring officer review.",
        ruleVersion = RULE_VERSION,
        approvedByOfficer = OFFICER_APPROVAL_STATUS
    )

    val Q03 = IntakeQuestion(
        id = Q03_ID,
        fieldKey = "target_location",
        purpose = "Identify the target destination jurisdiction where the client plans to operate.",
        allowedStage = IntakeStage.WHATSAPP_SINNOGRAM,
        askIfRule = "Ask when target_location is unknown and not already confirmed.",
        required = true,
        enText = "Where do you plan to operate?",
        ksText = "Unapanga kuendesha biashara hiyo wapi?",
        answerShape = AnswerShape.SINGLE_CHOICE,
        options = listOf(
            QuestionOption(
                code = "mainland",
                enLabel = "Tanzania Mainland",
                ksLabel = "Tanzania Bara",
                keywords = listOf("mainland", "bara", "dar es salaam", "arusha", "mwanza", "dodoma", "mbeya", "tanga")
            ),
            QuestionOption(
                code = "zanzibar",
                enLabel = "Zanzibar",
                ksLabel = "Zanzibar",
                keywords = listOf("zanzibar", "znz", "unguja", "pemba")
            ),
            QuestionOption(
                code = "both_mainland_zanzibar",
                enLabel = "Both Mainland and Zanzibar",
                ksLabel = "Tanzania Bara na Zanzibar zote",
                keywords = listOf("both", "zote", "mainland and zanzibar", "bara na zanzibar")
            )
        ),
        sensitivity = IntakeSensitivity.PUBLIC_GENERAL,
        nextStepMap = mapOf(
            "mainland" to "SUMMARY_REVIEW",
            "zanzibar" to "OFFICER_REFERRAL",
            "both_mainland_zanzibar" to "OFFICER_REFERRAL",
            "ambiguous" to "REPROMPT_ONCE_THEN_OFFICER"
        ),
        validationRule = "Must match one target operating jurisdiction; unknown or multi-jurisdiction routes escalate.",
        escalationRule = "Re-prompt once on ambiguity; Zanzibar-only or dual-jurisdiction routes refer to a Sinnovate Officer.",
        decisionOrChecklistOutcome = "Confirms pilot Mainland destination or escalates non-pilot destination to officer.",
        ruleVersion = RULE_VERSION,
        approvedByOfficer = OFFICER_APPROVAL_STATUS
    )

    // SIN-A06.02 boundary record: Q04 lives in SVT ERP ONLY.
    // It is NEVER asked, prompted, stored, echoed, or sent to AI inside SINNOGRAM or WhatsApp.
    val Q04_ERP_ONLY = IntakeQuestion(
        id = Q04_ID,
        fieldKey = "mainland_ownership_structure",
        purpose = "Determine ownership structure for Zanzibar-to-Mainland expansion inside SVT ERP only.",
        allowedStage = IntakeStage.SVT_ERP_ONLY,
        askIfRule = "SVT ERP ONLY after verified sign-in when route == zanzibar_to_mainland_expansion. NEVER ask in SINNOGRAM or WhatsApp.",
        required = true,
        enText = "Who should own the Mainland operation: the Zanzibar company itself, the individuals, or are you unsure?",
        ksText = "Nani anapaswa kumiliki shughuli ya Tanzania Bara: kampuni ya Zanzibar yenyewe, watu binafsi, au huna uhakika?",
        answerShape = AnswerShape.SINGLE_CHOICE,
        options = listOf(
            QuestionOption("zanzibar_company", "The Zanzibar company itself", "Kampuni ya Zanzibar yenyewe", emptyList()),
            QuestionOption("individuals", "The individuals", "Watu binafsi", emptyList()),
            QuestionOption("unsure", "Unsure (confirm with officer)", "Sina uhakika (thibitisha na afisa)", emptyList())
        ),
        sensitivity = IntakeSensitivity.ERP_RESTRICTED_OWNERSHIP,
        nextStepMap = mapOf(
            "zanzibar_company" to "ERP_SAME_VS_SEPARATE_ENTITY",
            "individuals" to "ERP_OFFICER_ROUTE_CONFIRM",
            "unsure" to "OFFICER_REFERRAL"
        ),
        validationRule = "Collected only inside authenticated SVT ERP; strictly forbidden in SINNOGRAM/WhatsApp.",
        escalationRule = "Follow with same entity vs separate company if company-owned; confirm route with a Sinnovate Officer.",
        decisionOrChecklistOutcome = "Determines Mainland subsidiary/branch/individual ownership checklist in SVT ERP.",
        ruleVersion = RULE_VERSION,
        approvedByOfficer = OFFICER_APPROVAL_STATUS
    )

    val ALL_SPEC_QUESTIONS: List<IntakeQuestion> = listOf(Q01, Q02, Q03, Q04_ERP_ONLY)

    /** Questions permitted to be asked inside SINNOGRAM/WhatsApp (strictly excludes Q04 / ERP-only). */
    val SINNOGRAM_QUESTIONS: List<IntakeQuestion> = ALL_SPEC_QUESTIONS.filter {
        it.allowedStage == IntakeStage.WHATSAPP_SINNOGRAM && it.sensitivity == IntakeSensitivity.PUBLIC_GENERAL
    }

    fun isAllowedInSinnogram(questionId: String): Boolean =
        SINNOGRAM_QUESTIONS.any { it.id == questionId }

    fun findSinnogramQuestion(questionId: String): IntakeQuestion? =
        SINNOGRAM_QUESTIONS.firstOrNull { it.id == questionId }
}
