# JARVIS — Natural-language Routine Integration 01

## What changed
- The agent checks locally saved routines when a task explicitly asks to run, start, execute, launch, or do a routine.
- A saved routine is attached only when its normalized title appears in the request.
- If the user asks to run a routine but does not identify one, JARVIS receives the saved routine names and is instructed to ask which one; it does not guess.
- Routine steps are passed in their saved order with instructions to stop on unclear/failed steps and verify completion.
- Existing permission checks and sensitive-action confirmations remain authoritative.
- The existing Routines screen now explains that routines can also be invoked by name in chat.

## Storage and privacy
Routines continue to use the existing local SharedPreferences store (`jarvis_routines`, key `items`). No new network service or paid API is introduced.

## Limits
This feature provides routine selection and context injection. It does not grant new Android permissions or bypass the agent's existing action capabilities and approval flow. Android compilation and device testing have not been performed as part of this source update.
