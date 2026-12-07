# Voice Routine Management 01

Adds local natural-language management for saved routines.

## Supported commands
- `List routines` / `Show saved routines`: lists locally stored routine names.
- `Create routine NAME: step one; step two`: creates a routine locally with 1–12 ordered steps. `then` and new lines can also separate steps. Duplicate names are not overwritten.
- `Delete routine NAME`: asks for a separate confirmation and does not delete anything.
- `Confirm delete routine NAME`: deletes only the exact matching routine after the explicit confirmation command.
- Existing `Run my NAME routine` behavior remains available.

Routine management is performed against the existing `jarvis_routines` SharedPreferences store. Listing and creation do not need to send the routine contents to the AI provider. Deletion requires a separate confirmation utterance. The routine runner and its existing action approval safeguards are unchanged.

## Validation
Source-level checks and ZIP integrity checks were run. Android compilation and on-device voice testing have not been performed.
