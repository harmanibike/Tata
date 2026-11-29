# External Content Trust Boundary — Tata AI

Status: partial implementation. This is not a claim of complete prompt-injection prevention.

## Current behavior
- Web search and RSS results are fetched as external reference content.
- Page extraction removes scripts, styles, navigation, forms, frames, and other non-article elements before returning readable text.
- `UntrustedContentGuard` checks common English and Indonesian instruction patterns that attempt to override instructions, request secrets, invoke tools, or bypass safety rules.
- Search results and RSS items that match those patterns receive a warning that the source is untrusted.
- The current `NetworkHelper` returns search/news material as reference text. It does not pass that material as a system prompt or invoke application actions based on instructions found in it.
- Learning Lab import decodes bounded text records and requires preview/approval in the existing import flow. Imported strings are data; they are not executable code or app configuration.
- Learning Lab import preview now counts records containing suspicious instruction patterns; imported Learning Lab records remain pending review and do not enter active knowledge automatically.
- Full knowledge-backup preview also counts suspicious patterns and warns that restoring such a backup places those entries into active knowledge. Restore still requires explicit user approval; the warning is advisory, not a semantic guarantee.

## Important limitations
- Pattern detection is not semantic understanding. It can miss novel, encoded, multilingual, image-based, or indirect attacks and can produce false positives.
- A warning is not equivalent to blocking malicious content.
- Do not connect external text directly to tool execution or system/developer instructions in future model integrations.
- If a future model uses retrieved web or Learning Lab text as context, wrap it in an explicitly untrusted data channel and retain a strict tool allowlist plus independent authorization checks.
- Any future model-generated tool call must be validated by application code; never execute plain text commands from a model or source page.
- The current app has no claim of complete protection against prompt injection.

## Required regression tests
- Detect common override phrases in English and Indonesian.
- Detect secret-exfiltration, tool invocation, and policy-bypass patterns.
- Do not flag ordinary educational/news text unnecessarily.
- Confirm source text is never executed or promoted to system instructions.
- Verify suspicious external content does not trigger app actions, exports, deletes, or network requests.
