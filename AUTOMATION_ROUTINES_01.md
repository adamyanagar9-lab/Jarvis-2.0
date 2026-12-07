# Automation Routines 01

- Added a local routine builder accessible from the main screen.
- Users can create, edit, delete and run up to 12 ordered text steps per routine.
- Routine data is stored locally in SharedPreferences; no cloud account or paid API is required.
- Running a routine requires an explicit review/continue action and sends the ordered steps to the existing AgentService. Existing protected-action approval checks remain in the execution path.
- Existing scheduled, notification and charging triggers remain available from the routine screen.
- Android may restrict background execution and agent actions remain subject to permissions and app/device support.
