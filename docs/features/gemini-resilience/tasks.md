# Gemini resilience — Tasks

| ID | Description | Complexity | Suggested Model | Status | Notes |
| --- | --- | --- | --- | --- | --- |
| GEMINI-RESILIENCE-01 | Mask card and account numbers in SMS text before it reaches Gemini; add JUnit and `kotlinx-coroutines-test` with the first tests | small | sonnet | done | Q3, Q4. Keep masking a pure function: `AiSMS` uses `android.icu`, which plain JVM tests cannot run |
| GEMINI-RESILIENCE-02 | Change the default model to `gemini-3.5-flash-lite` for extraction and chat | trivial | haiku | pending | After -01. Try one real SMS and one chat message by hand; release together with -03 |
| GEMINI-RESILIENCE-03 | Pause the sync and retry later when Gemini is unavailable; skip only an SMS it cannot process | moderate | opus | pending | After -01. Covers `ExpenseParser` errors and `SyncWorker` retry. No Room schema change |
| GEMINI-RESILIENCE-04 | Read the model name from Firebase Remote Config, falling back to the last fetched name, then the default | moderate | opus | pending | After -02. Q1. Human creates the parameter in the Firebase console; build the model per sync or chat |
| GEMINI-RESILIENCE-05 | Count every retry and chat request against the rate limiter, fix its timestamp, and send chat context as a system instruction | moderate | sonnet | pending | After -03 and -04. Also converts chat errors to `GeminiException` |
