# Permission-Controlled Actions and One-Time Confirmation

This update adds a fail-closed safety gate to the agent action executor.

## Accessibility permission gate

Actions that tap, long-press, type into a focused field, scroll, or invoke Back/Home/app switching are rejected unless `ScreenInteractionService` is enabled in Android Accessibility settings.

## One-time approval

Typing text, submitting typed text, writing/appending private workspace files, and launching registered external intents now open a JARVIS approval screen. The action proceeds only after the user taps **Approve once**. Denial, closing the screen, failure to open it, or a 60-second timeout cancels the action.

Approvals are per action and are not remembered as blanket permission. The approval screen is internal (`exported=false`).

## Platform limitation

Android may restrict launching an Activity from the background on some OS versions/device builds. This implementation fails closed if the approval screen cannot be opened; it does not silently execute the protected action. Device testing is required to confirm the approval screen can be presented reliably from the active agent session.
