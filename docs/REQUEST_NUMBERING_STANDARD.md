# Sinnovate request numbering — canonical standard (corrected 18 December 2026)

## Primary reference
Every request uses **SIN** followed by three decimal digits: `SIN001`, `SIN002`, ... `SIN174`, `SIN175`. Continue sequentially; if the sequence exceeds 999, agree on an extension before issuing it.

- Highest previously reported: **SIN174**; the next candidate is **SIN175**, subject to checking that the central register has not already allocated it.
- Subitems append a dot and number: `SIN175.1`, `SIN175.2`, `SIN175.3`.
- Assigned IDs are immutable and **never reused**, even for cancelled, superseded or rejected work.
- A revision keeps the original SIN reference. New independent requests receive the next unallocated SIN number.
- **SIN173** is attributed to **Grok**, not ChatGPT. Preserve the actual developer attribution and audit trail.
- The central SIN register is the authoritative allocation source. Project-specific Google Sheets and GitHub issues/PRs/docs must carry the same SIN ID.
- Master tracker IDs and project codes (SNG, ERM, SVT, etc.) are optional cross-references only, **not** the primary request number.
- Before creating a request, inspect the central sheet for the highest allocated SIN number and any existing request with the same scope; never assign an ID by guessing.
- Record description, project/repository, date, requester, developer/agent, status, priority, source, GitHub issue/PR, cross-reference IDs and history separately.
- General technology opportunities belong in **Sinnovate Tech Brief**; project-related items are also copied/linked to the respective application sheet with the **same SIN ID**.

## For Claude, ChatGPT, Grok, Codex and developers
Do not use the obsolete `XXX-A01` convention to number requests. It was an earlier misunderstanding and is superseded by `SIN###`. Do not relabel existing records without checking their historical identifiers; preserve legacy IDs as cross-references where needed.
