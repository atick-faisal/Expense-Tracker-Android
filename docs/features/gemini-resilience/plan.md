---
slug: gemini-resilience
title: Gemini resilience
status: in-progress
created: 2026-12-27
---

# Gemini resilience

## Summary

The app turns bank SMS into expenses with Gemini, and it breaks in two ways:

1. **Google retires the model.** The model name is hardcoded, so every retirement needs an app
   release, and people on older builds stay broken.
2. **The free quota runs out.** When that happens, the sync skips messages instead of waiting.

This feature lets the developer change the model without a release, and makes the sync pause and
resume when Gemini is unavailable instead of losing messages. The app stays on Gemini through
Firebase AI, as `docs/goal.md` requires.

**The current model already appears to be gone.** Google's deprecation page lists
`gemini-3.1-flash-lite-preview` with a shutdown date of 25 May 2026. The failure is silent:

- A retired model returns a 404, which the Firebase SDK reports as a `ServerException`.
- `ExpensesRepositoryImpl.processSms` treats that as retryable, tries three times, then moves on
  without saving anything.
- `SyncWorker` still reports success.

Messages missed this way are probably recoverable. The next sync starts from the newest saved
expense, so if nothing has been saved since the shutdown, those messages are still in range. The
limit is the 365-day sync window.

## Tech Stack / Approach

**Masking** (`gemini` module, lands first — Q3)

- Mask card and account numbers in `AiSMS.getTextSMS`, the one place SMS text becomes a prompt.
  Amounts, dates and merchant names must come through unchanged.

**Model choice** (`gemini` module)

- Change the built-in default to `gemini-3.5-flash-lite`, a stable model released on 21 July 2026
  with no shutdown date announced. Firebase says most stable models last 12 months from release;
  preview models can go within weeks of their stable version arriving.
- Read the model name through one small interface. SMS extraction and chat share one name, as they
  do today. The name comes from Firebase Remote Config (Q1).
- `gemini/src/main/kotlin/dev/atick/gemini/di/GeminiModule.kt` builds both models once, as
  singletons, so a changed name would be ignored until the app restarts. Build the model when a
  sync or chat starts instead. The schema, safety settings and generation config stay as they are.
- If the remote name cannot be fetched, use the last fetched name, then the built-in default. A
  failed fetch must never block a sync.

**Sync behaviour** (`app` module)

`ExpensesRepositoryImpl.processSms` and `SyncWorker.doWork` change to handle three kinds of failure:

| Failure | Today | After |
| --- | --- | --- |
| Gemini unavailable: quota, server error, timeout, retired model | Skips the SMS after 3 tries | Stops the sync; WorkManager retries later |
| One SMS that Gemini cannot process: blocked prompt, bad JSON, stopped response | Bad JSON and blocked prompts abort the whole sync; stopped responses are skipped | Skips that SMS, logs the error type, continues |
| Setup problem: invalid API key, unsupported location | Aborts the sync | Unchanged |

- Messages are processed oldest first, so stopping at the failed one leaves the resume point
  correct. No Room schema change is needed, which matters because this database deletes user data
  on an unmigrated version bump.
- `ExpenseParser` errors must become a `GeminiException` so they reach this handling.
- While a retry is pending, `ExistingWorkPolicy.KEEP` ignores new sync requests. New messages are
  picked up when the retry runs.

**Quota use**

- Count every attempt against `GeminiRateLimiterImpl`, including retries and chat. Today only the
  first attempt for each SMS is counted.
- Fix the limiter's timestamp: after waiting, it records the time from before the wait.
- Opening chat currently spends a full request just to send context
  (`GeminiDataSourceImpl.initializeChat`). Send that context as the model's system instruction
  instead, which costs no request.
- Convert chat errors to `GeminiException`, as extraction already does.

**Tests** (Q4)

- Add JUnit and `kotlinx-coroutines-test` through `gradle/libs.versions.toml`, with hand-written
  fakes. Cover masking, the three failure kinds, the rate limiter and the model name fallback. Each
  test lands with the change it covers.

**Known limits**

- Gemini quota belongs to the Firebase project, so **all users of the app share one free quota**.
  This feature uses it more carefully but cannot raise it. If the user base grows, the free plan
  will eventually be too small.
- The documentation does not list the free daily limit for Flash-Lite. Read it from the rate limit
  dashboard in AI Studio, and check that 15 requests per minute still fits.

**Sources**

- https://firebase.google.com/docs/ai-logic/models
- https://aistudio.google.com/docs/deprecations
- https://firebase.google.com/docs/ai-logic/quotas
- https://firebase.google.com/docs/ai-logic/change-model-name-remotely

## Open Questions

## Resolved

### Q1: Where does the model name come from?

- [x] Firebase Remote Config (recommended) — what Firebase recommends for this. A retirement becomes
  an edit in the Firebase console, roughly once a year on stable models. The free plan allows
  100,000 fetches a day. Costs one new dependency, and phones can take up to 12 hours to pick up a
  change.
- [ ] Google's auto-updating `-latest` alias, hardcoded — no dependency and no yearly edit. Google
  can swap the model underneath the app at any time, so extraction quality could change without
  warning. Firebase supports these aliases but advises against them.
- [ ] Firebase server prompt templates — moves the model name and the prompt to the server. Still in
  Preview with no SLA or deprecation policy, which is the instability this feature is meant to
  remove.

### Q2: How should a large backlog fit into the free quota?

- [x] Keep the 365-day window and resume across days (recommended) — recovers messages missed since
  May and needs no extra code beyond the pause and resume above. The oldest messages fill in first,
  so recent expenses may take days to appear.
- [ ] Shorten the window to 30 days, as the code comment says — new users see recent expenses
  quickly and use far less quota. Anything older is never imported, including most of the backlog
  since May.
- [ ] Send several SMS in each request — the largest quota saving. Needs a new response schema and a
  higher output limit, and one bad response affects the whole batch. Accuracy would need checking,
  and there is no accuracy target yet.

### Q3: Should masking card and account numbers be part of this feature?

`docs/goal.md` allows SMS text to reach a cloud model only after these numbers are masked. No
masking code exists: `AiSMS.getTextSMS` sends the full message body.

- [x] Yes, and land it before the model fix (recommended) — the model fix starts successful
  processing again and may send months of messages at once. Masking first means that backlog goes out
  clean. It is a small change in one place.
- [ ] Separate feature, done later — keeps this one smaller, but knowingly sends the backlog
  unmasked.

### Q4: Should this feature add the project's first unit tests?

- [x] Yes, with JUnit and `kotlinx-coroutines-test` (recommended) — retry, skip and masking rules are
  easy to get subtly wrong, and `just verify` proves no behaviour today. Adds two test-only
  dependencies and uses hand-written fakes instead of a mocking library.
- [ ] No, check by hand — no new dependencies. Quota and retired-model failures are hard to trigger
  by hand, so regressions would probably go unnoticed.

## Out of Scope

- Other AI providers, fallback providers and on-device models. `docs/goal.md` specifies Gemini
  through Firebase AI.
- A model picker for app users.
- Moving the Firebase project to a paid plan.
- Improving extraction accuracy, or setting the accuracy target still marked TODO in
  `docs/goal.md`.
- Recovering messages that were skipped before a later message was saved. The sync has already
  moved past them.
- Raising the 256-token output limit on chat replies.
