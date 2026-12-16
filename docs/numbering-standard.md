<!--
  File: docs/numbering-standard.md
  Purpose: DOC-01.01–DOC-01.07 (SIN-CR-20261216-001, A087) – the permanent reference numbering and sub-numbering
           standard for every SINNOGRAM feature, recommendation, improvement, report and bug fix.
  What it does: Developer mirror of the standard recorded in the Master Implementation Tracker (rows DOC-01.01 …
                DOC-01.07). The tracker is the master; change it there first (docs/sync.md). Mirror taken 2026-12-16.
  Created: 2026-12-16 (A087)
-->
# Reference numbering standard (DOC-01)

Mirror of the Master Implementation Tracker, taken 2026-12-16. The tracker is authoritative.

| ID | Rule |
|----|------|
| DOC-01.01 | **Format.** A parent requirement is `PREFIX-NN` (two digits, e.g. `AI-11`). A sub-requirement is `PREFIX-NN.NN` (e.g. `AI-11.03`). A third level, if ever needed, is `PREFIX-NN.NN.NN`. Prefixes: PR (product), AI (AI behaviour), INT (integrations), SOC (social), QA (quality), KB (knowledge), LRN (learning / instructions), COR (corrections), NTF (notifications), AUD (audit / inspection), RPT (reports), DOC (documentation / governance), APP (application, e.g. `APP-01` SINNOGRAM app, `APP-02` Cloud API bot). Reports are sub-numbers of RPT-01 (e.g. `RPT-01.01`). A new prefix is added to this list before it is used. |
| DOC-01.02 | **Permanence.** An issued number is never reused, renumbered or deleted. A dropped or replaced item keeps its row with status *Retired* / *Superseded by …*. The same applies to instruction IDs (`INS-NNNN`) and supervision findings (`SUP-yyyyMMdd-HHmm-NN`). |
| DOC-01.03 | **Coverage.** Every feature, recommendation, improvement, report and bug fix gets an ID **before** work starts. The tracker row says its kind in the Requirement text: `[Feature]`, `[Recommendation]`, `[Improvement]`, `[Report]` or `[Bug fix]`. A bug fix in an existing feature is a sub-number of that feature (e.g. `AI-09.05`). |
| DOC-01.04 | **Change requests.** An owner instruction that adds or changes several requirements is a change request `SIN-CR-YYYYMMDD-NNN` (date it was given, 3-digit sequence that day). Every row it creates or changes names the CR in Evidence / next action, and the Revisions tab gets one row per CR. |
| DOC-01.05 | **Traceability.** Commit messages, RELEASE_NOTES.md, file headers, code comments for the change and test file names quote the ID(s) (e.g. `A087: AI-11.03 …`, `tools/test_answer_first_a087.py`). The tracker row gets the commit, release and test evidence. |
| DOC-01.06 | **Reconciliation.** Before an ID is issued: read the tracker and the latest GitHub release; if the proposed number already exists, the new item takes the next free number and the reason is noted. Overlaps with an existing requirement are recorded as cross-references, not duplicates. |
| DOC-01.07 | **Validation.** `tools/test_reference_ids_a087.py` checks the format of every requirement ID quoted in the newest release-notes entry and in this standard; the build (GitHub Actions) runs it on every push, and the developer runs all `tools/test_*.py` before pushing. |

Status words, colours and verification rules are unchanged (CLAUDE.md, Governance).
