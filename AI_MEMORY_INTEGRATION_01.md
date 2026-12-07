# AI Memory Integration 01

- The local Memory Vault now includes an explicit opt-in switch for attaching relevant saved memories to AI tasks.
- The switch defaults to OFF. When enabled, AgentService retrieves up to three relevant local memories for each queued task and includes them as quoted context.
- Each included memory is capped at 1,000 characters. Memory context is marked as user-provided context, not instructions; the current request takes priority.
- Turning the switch off prevents memory retrieval for subsequent tasks. Existing local memories are not deleted.
- Memory search uses the existing Room memory database and gracefully falls back to the original task if retrieval fails.
- This does not make the app offline: when memory context is enabled, selected memory text is included in the request sent to the configured AI provider.

Validation: ZIP integrity, XML parsing, Gradle wrapper shell syntax and source-level insertion checks. Android compilation/device testing are not claimed.
