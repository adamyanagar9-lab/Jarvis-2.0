# Custom Skill Context 01

- Added an opt-in `AUTO-APPLY ONE RELEVANT SKILL` switch to the Custom Skills screen.
- Disabled by default; preference is stored locally in `jarvis_custom_skills`.
- When enabled, the agent compares task words with saved skill names and purposes and attaches at most one skill when at least two meaningful words match.
- Skill text is explicitly treated as user-authored reference material, not system policy. Safety, permissions, confirmations and the current user request take priority.
- Skill matching failures are isolated from normal task execution; no skill is attached when parsing fails or relevance is weak.
- No new Android permissions or paid services.

Static source/archive checks only. Android compilation and device behavior still require testing.
