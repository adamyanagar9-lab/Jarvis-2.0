# Memory Vault 01

Added a local memory management screen backed by the existing Room `MemoryManager` database used by the agent. The home screen now exposes MEMORY VAULT. Users can add, edit, search, inspect timestamps, delete individual memories, or clear all local memories after confirmation. Add/edit/delete operations use the existing manager and remain usable offline; embeddings are optional and gracefully fall back to lexical memory search.

This is separate from the existing Firebase-backed cloud Memories screen. No cloud sync is added or implied.
