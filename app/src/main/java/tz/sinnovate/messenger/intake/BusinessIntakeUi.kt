/*
 * File: BusinessIntakeUi.kt
 * Purpose: SIN-A06 Phase 1 (SIN-ASG-A06-001) – Interactive preview/sandbox UI for
 *          Business Registration Intake (fictional data only, mock handoff disabled).
 * What it does: Renders the language toggle (EN / KS), fictional scenario presets,
 *               one-question-at-a-time interview, pause/resume controls, summary correction
 *               and confirmation, officer referral view, and mocked SVT ERP handoff card
 *               with safe status simulation (dedup + out-of-order test buttons).
 */
package tz.sinnovate.messenger

import android.app.Activity
import android.widget.LinearLayout
import android.widget.Toast

object BusinessIntakeUi {

    class Controller(private val act: Activity) {
        private val store = IntakeCaseStore()
        private var sessionSeq = 1
        private var state: InterviewState = IntakeInterview.start("MOCK-SESSION-1", IntakeLang.EN)
        private var activeCase: IntakeCaseRecord? = null
        private var lastEventNote: String? = null
        private var host: LinearLayout? = null

        fun mount(container: LinearLayout) {
            host = container
            render()
        }

        private fun resetSession(lang: IntakeLang = state.lang) {
            sessionSeq += 1
            activeCase = null
            lastEventNote = null
            state = IntakeInterview.start("MOCK-SESSION-$sessionSeq", lang)
            render()
        }

        private fun runPresetNewMainland() {
            sessionSeq += 1
            activeCase = null
            lastEventNote = null
            var s = IntakeInterview.start("MOCK-MAINLAND-$sessionSeq", state.lang)
            s = IntakeInterview.submitAnswer(s, "new_business")
            s = IntakeInterview.submitAnswer(s, "mainland")
            state = s
            render()
        }

        private fun runPresetZanzibarToMainland() {
            sessionSeq += 1
            activeCase = null
            lastEventNote = null
            var s = IntakeInterview.start("MOCK-ZNZ-ML-$sessionSeq", state.lang)
            s = IntakeInterview.submitAnswer(s, "expanding_existing")
            s = IntakeInterview.submitAnswer(s, "zanzibar")
            s = IntakeInterview.submitAnswer(s, "mainland")
            state = s
            render()
        }

        private fun runPresetAmbiguous() {
            sessionSeq += 1
            activeCase = null
            lastEventNote = null
            var s = IntakeInterview.start("MOCK-AMBIG-$sessionSeq", state.lang)
            s = IntakeInterview.submitAnswer(s, "maybe new or expanding, not sure")
            s = IntakeInterview.submitAnswer(s, "still unsure")
            state = s
            render()
        }

        private fun runPresetSensitive() {
            sessionSeq += 1
            activeCase = null
            lastEventNote = null
            var s = IntakeInterview.start("MOCK-SENS-$sessionSeq", state.lang)
            s = IntakeInterview.submitAnswer(s, "My NIDA is 19900101-12345-12345-12 and here is shareholder list")
            state = s
            render()
        }

        private fun render() {
            val root = host ?: return
            root.removeAllViews()
            val lang = state.lang

            // 1. Guardrail banner
            val banner = UiKit.card(act, if (lang == IntakeLang.KS) "Awamu ya 1 — Mfano Pekee (SIN-A06)" else "Phase 1 Preview — Fictional Data Only (SIN-A06)", "🧪")
            banner.addView(UiKit.label(
                act,
                if (lang == IntakeLang.KS)
                    "Hakuna data halisi ya mteja, hakuna ujumbe wa WhatsApp unaotumwa, na kiungo cha SVT ERP kimezimwa (A30 inasubiriwa). Vitambulisho, umiliki (Q04), na nyaraka hazihifadhiwi hapa."
                else
                    "Fictional data only. No live WhatsApp messages are sent and SVT ERP handoff is disabled (A30 pending). IDs, ownership (Q04), and documents are never collected or stored in SINNOGRAM.",
                0.85f, false, UiKit.MUTED
            ))
            val langRow = LinearLayout(act).apply { orientation = LinearLayout.HORIZONTAL }
            val enBtn = UiKit.button(act, "English", primary = lang == IntakeLang.EN) {
                state = IntakeInterview.switchLanguage(state, IntakeLang.EN); render()
            }
            val ksBtn = UiKit.button(act, "Kiswahili", primary = lang == IntakeLang.KS) {
                state = IntakeInterview.switchLanguage(state, IntakeLang.KS); render()
            }
            langRow.addView(enBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = UiKit.dp(act, 6) })
            langRow.addView(ksBtn, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
            banner.addView(langRow)
            root.addView(banner)

            // 2. Fictional scenario presets
            val presets = UiKit.card(act, if (lang == IntakeLang.KS) "Majaribio ya Haraka (Data ya Mfano)" else "Fictional Test Scenarios", "⚡")
            presets.addView(UiKit.button(act, if (lang == IntakeLang.KS) "1. Biashara mpya Bara (ruka Q02/Q04)" else "1. New Mainland business (skips Q02/Q04)", primary = false) { runPresetNewMainland() })
            presets.addView(UiKit.button(act, if (lang == IntakeLang.KS) "2. Kampuni ya Zanzibar → Bara (Q04 ndani ya ERP)" else "2. Zanzibar company → Mainland (Q04 in ERP only)", primary = false) { runPresetZanzibarToMainland() })
            presets.addView(UiKit.button(act, if (lang == IntakeLang.KS) "3. Jibu lisilo wazi → Rufaa kwa Afisa" else "3. Ambiguous answer → Officer referral", primary = false) { runPresetAmbiguous() })
            presets.addView(UiKit.button(act, if (lang == IntakeLang.KS) "4. Jaribu kinga ya taarifa nyeti (NIDA/hisa)" else "4. Test sensitive-input guard (mock NIDA/ownership)", primary = false) { runPresetSensitive() })
            presets.addView(UiKit.button(act, if (lang == IntakeLang.KS) "↺ Anza mahojiano mapya" else "↺ Start fresh interview", primary = false) { resetSession() })
            root.addView(presets)

            // 3. Notice banner (redirects, reprompts, edit confirmations)
            state.lastNotice?.let { notice ->
                val noticeCard = UiKit.card(act, if (lang == IntakeLang.KS) "Taarifa" else "Notice", "ℹ")
                noticeCard.addView(UiKit.label(act, notice, 0.9f, false, UiKit.INK))
                root.addView(noticeCard)
            }

            // 4. Main stage card
            when (state.stage) {
                InterviewStage.IN_PROGRESS -> renderQuestionCard(root)
                InterviewStage.SUMMARY_REVIEW -> renderSummaryCard(root, editable = true)
                InterviewStage.CONFIRMED -> {
                    renderSummaryCard(root, editable = false)
                    renderHandoffCard(root)
                }
                InterviewStage.OFFICER_REFERRAL -> renderOfficerReferralCard(root)
            }

            // 5. Question Bank audit summary
            val bankCard = UiKit.card(act, if (lang == IntakeLang.KS) "Benki ya Maswali (SIN-A06.01)" else "Question Bank Metadata (SIN-A06.01)", "📋")
            bankCard.addView(UiKit.label(act, "Rule version: ${IntakeQuestionBank.RULE_VERSION} · ${IntakeQuestionBank.OFFICER_APPROVAL_STATUS}", 0.8f, false, UiKit.MUTED))
            for (q in IntakeQuestionBank.ALL_SPEC_QUESTIONS) {
                val stageTag = if (q.allowedStage == IntakeStage.SVT_ERP_ONLY) "[SVT ERP ONLY — BLOCKED IN SINNOGRAM]" else "[SINNOGRAM]"
                bankCard.addView(UiKit.label(act, "${q.id} $stageTag: ${q.prompt(lang)}", 0.85f, true))
                bankCard.addView(UiKit.label(act, "Purpose: ${q.purpose}\nAsk-if: ${q.askIfRule}", 0.8f, false, UiKit.MUTED))
            }
            root.addView(bankCard)
        }

        private fun renderQuestionCard(root: LinearLayout) {
            val lang = state.lang
            val q = IntakeInterview.nextQuestion(state) ?: return
            val card = UiKit.card(act, if (lang == IntakeLang.KS) "Mahojiano (${q.id})" else "Client Interview (${q.id})", "💬")
            if (state.interrupted) {
                card.addView(UiKit.label(act, if (lang == IntakeLang.KS) "⏸ Imesimamishwa kwenye ${q.id}." else "⏸ Paused at ${q.id}.", 0.9f, true, UiKit.MUTED))
                card.addView(UiKit.button(act, if (lang == IntakeLang.KS) "▶ Endelea pale tulipoishia" else "▶ Resume interview", primary = true) {
                    state = IntakeInterview.resume(state); render()
                })
                root.addView(card)
                return
            }

            card.addView(UiKit.label(act, q.prompt(lang), 1.05f, true))
            card.addView(UiKit.label(act, q.purpose, 0.8f, false, UiKit.MUTED))
            for (opt in q.options) {
                card.addView(UiKit.button(act, opt.label(lang), primary = true) {
                    state = IntakeInterview.submitAnswer(state, opt.code)
                    render()
                })
            }

            val freeInput = UiKit.input(
                act,
                if (lang == IntakeLang.KS) "Au andika jibu la jaribio (mf. jibu lisilo wazi au NIDA ya mfano)…" else "Or type a test reply (e.g. ambiguous text or mock NIDA)…",
                ""
            )
            card.addView(freeInput)
            card.addView(UiKit.button(act, if (lang == IntakeLang.KS) "Tuma jibu la jaribio" else "Submit typed reply", primary = false) {
                val txt = freeInput.text.toString()
                state = IntakeInterview.submitAnswer(state, txt)
                render()
            })
            card.addView(UiKit.button(act, if (lang == IntakeLang.KS) "⏸ Simamisha kwa muda" else "⏸ Pause (test interruption/resume)", primary = false) {
                state = IntakeInterview.pause(state)
                render()
            })
            root.addView(card)
        }

        private fun renderSummaryCard(root: LinearLayout, editable: Boolean) {
            val lang = state.lang
            val card = UiKit.card(act, if (lang == IntakeLang.KS) "Muhtasari wa Mteja" else "Client Summary", "✅")
            for (line in IntakeInterview.buildSummaryLines(state)) {
                card.addView(UiKit.label(act, "• $line", 0.9f, false))
            }
            if (editable) {
                card.addView(UiKit.divider(act))
                card.addView(UiKit.label(act, if (lang == IntakeLang.KS) "Rekebisha jibu lolote:" else "Correct any answer (recalculates route):", 0.85f, true, UiKit.MUTED))
                for (q in IntakeQuestionBank.SINNOGRAM_QUESTIONS) {
                    if (state.answers[q.id] == null) continue
                    for (opt in q.options) {
                        if (opt.code == state.answers[q.id]) continue
                        card.addView(UiKit.button(act, "${if (lang == IntakeLang.KS) "Badili" else "Change"} ${q.id} → ${opt.label(lang)}", primary = false) {
                            state = IntakeInterview.correctAnswer(state, q.id, opt.code)
                            render()
                        })
                    }
                }
                card.addView(UiKit.divider(act))
                card.addView(UiKit.label(act, if (lang == IntakeLang.KS) "Je, muhtasari huu ni sahihi? (Ndiyo / Hapana)" else "Is this summary correct? (Yes / No)", 0.85f, true, UiKit.MUTED))
                val summaryReply = UiKit.input(act, if (lang == IntakeLang.KS) "Andika Ndiyo au Hapana (Hapana = rekebisha)…" else "Type Yes or No (No = correct answers)…", "")
                card.addView(summaryReply)
                card.addView(UiKit.button(act, if (lang == IntakeLang.KS) "Tuma jibu la muhtasari" else "Submit summary reply", primary = false) {
                    val (nextState, rec) = IntakeInterview.respondToSummary(state, summaryReply.text.toString(), store)
                    state = nextState
                    if (rec != null) activeCase = rec
                    render()
                })
                card.addView(UiKit.button(act, if (lang == IntakeLang.KS) "Thibitisha muhtasari (Mfano)" else "Confirm summary (Mock handoff)", primary = true) {
                    val (nextState, rec) = IntakeInterview.confirmSummary(state, store)
                    state = nextState
                    activeCase = rec
                    render()
                })
            }
            root.addView(card)
        }

        private fun renderOfficerReferralCard(root: LinearLayout) {
            val lang = state.lang
            val card = UiKit.card(act, if (lang == IntakeLang.KS) "Rufaa kwa Afisa wa Sinnovate" else "Sinnovate Officer Referral", "🧑‍💼")
            card.addView(UiKit.label(act, state.officerReferralReason ?: "", 0.9f, true))
            card.addView(UiKit.label(
                act,
                if (lang == IntakeLang.KS)
                    "Hakuna ubashiri uliofanywa. Afisa wa Sinnovate atakagua maelezo haya kabla ya kutoa mwongozo."
                else
                    "No guess was made. A Sinnovate Officer will review this case before advising next steps.",
                0.85f, false, UiKit.MUTED
            ))
            card.addView(UiKit.button(act, if (lang == IntakeLang.KS) "↺ Anza upya" else "↺ Start over", primary = false) { resetSession() })
            root.addView(card)
        }

        private fun renderHandoffCard(root: LinearLayout) {
            val rec = activeCase ?: return
            val lang = state.lang
            val mock = IntakeHandoff.buildMockCard(rec, lang)
            val card = UiKit.card(act, if (lang == IntakeLang.KS) "Uhamisho wa Kesi (Mfano)" else "Case Handoff (Mock)", "🔒")
            card.addView(UiKit.label(act, "case_ref: ${mock.caseRef}", 1.0f, true))
            card.addView(UiKit.label(act, "${if (lang == IntakeLang.KS) "Hali" else "Status"}: ${mock.statusLabel}", 0.95f, true, UiKit.GREEN_DARK))
            card.addView(UiKit.label(act, "${if (lang == IntakeLang.KS) "Toleo la ERP (mfano)" else "ERP revision (mock)"}: ${rec.revision}", 0.82f, false, UiKit.MUTED))
            card.addView(UiKit.label(act, mock.fallbackNotice, 0.82f, false, UiKit.MUTED))

            // Mock "Continue securely" button — explicitly disabled while LIVE_HANDOFF_ENABLED == false
            val continueBtn = UiKit.button(act, mock.buttonLabel, primary = false) {
                Toast.makeText(
                    act,
                    if (lang == IntakeLang.KS) "Imezuiliwa: SVT ERP (A30) bado haijaunganishwa."
                    else "Disabled: live SVT ERP handoff (A30) is not enabled.",
                    Toast.LENGTH_SHORT
                ).show()
            }.apply {
                isEnabled = mock.buttonEnabled
                alpha = if (mock.buttonEnabled) 1f else 0.5f
            }
            card.addView(continueBtn)

            // Safe allowlisted payload preview
            card.addView(UiKit.divider(act))
            card.addView(UiKit.label(act, "Allowlisted handoff payload (zero sensitive fields):", 0.82f, true, UiKit.MUTED))
            val payloadText = mock.safePayload.entries.joinToString("\n") { "  ${it.key}: ${it.value}" }
            card.addView(UiKit.label(act, payloadText, 0.8f, false, UiKit.INK))

            // Sandbox status event tester (monotonic + dedup)
            card.addView(UiKit.divider(act))
            card.addView(UiKit.label(act, "Simulate safe status events (dedup & out-of-order test, revision ${rec.revision}):", 0.82f, true, UiKit.MUTED))
            lastEventNote?.let { card.addView(UiKit.label(act, it, 0.8f, false, UiKit.GREEN_DARK)) }
            for (st in listOf(SafeCaseStatus.FORM_SUBMITTED, SafeCaseStatus.UNDER_REVIEW, SafeCaseStatus.ACTION_NEEDED, SafeCaseStatus.LINK_READY)) {
                card.addView(UiKit.button(act, "Event → ${st.code}", primary = false) {
                    // Event ids are unique per revision so a corrected re-submission is not a duplicate.
                    val res = store.applyStatusEvent(rec.caseRef, "evt-r${rec.revision}-${st.code}", st.code, revision = rec.revision)
                    activeCase = res.record ?: rec
                    lastEventNote = "applyStatusEvent(${st.code}): applied=${res.applied}, reason=${res.reason}"
                    render()
                })
            }
            // SIN-A06.05: after correction, a newer ERP revision returns action_needed -> form_submitted (same case_ref).
            card.addView(UiKit.button(act, "Corrected re-submission (newer ERP revision ${rec.revision + 1} → form_submitted)", primary = false) {
                val res = store.applyStatusEvent(rec.caseRef, "evt-r${rec.revision + 1}-corrected-form_submitted", SafeCaseStatus.FORM_SUBMITTED.code, revision = rec.revision + 1)
                activeCase = res.record ?: rec
                lastEventNote = "applyStatusEvent(form_submitted, revision=${rec.revision + 1}): applied=${res.applied}, reason=${res.reason}, case_ref=${(res.record ?: rec).caseRef}"
                render()
            })
            card.addView(UiKit.button(act, "Stale event from older revision ${maxOf(rec.revision - 1, 0)} (must be ignored)", primary = false) {
                val oldRev = rec.revision - 1
                val res = store.applyStatusEvent(rec.caseRef, "evt-stale-r$oldRev-${rec.processedEventIds.size}", SafeCaseStatus.UNDER_REVIEW.code, revision = oldRev)
                activeCase = res.record ?: rec
                lastEventNote = "applyStatusEvent(under_review, revision=$oldRev): applied=${res.applied}, reason=${res.reason}"
                render()
            })
            card.addView(UiKit.button(act, "Repeat Confirm (test dedup)", primary = false) {
                val (nextState, sameRec) = IntakeInterview.confirmSummary(state, store)
                state = nextState
                activeCase = sameRec ?: rec
                lastEventNote = "Deduplicated: same case_ref=${sameRec?.caseRef}, total cases=${store.count()}"
                render()
            })
            root.addView(card)
        }
    }
}
