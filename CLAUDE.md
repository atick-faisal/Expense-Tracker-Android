# Working in ExpenseWise

## Verification

**After implementing anything, run `just verify`.** It is the single entrypoint
that runs every check CI runs.

Do not report work as done until `just verify` exits zero. If a check fails for
a reason unrelated to your change, say so explicitly rather than removing the
check.

Run `just` with no arguments to see every recipe. The ones you will need most:

| Command | Purpose |
| --- | --- |
| `just verify` | Full verification. The entrypoint. |
| `just format` | Fix formatting and add missing license headers |
| `just spotless` | Formatting and license header check only |
| `just build` | Compile, Android lint, unit tests |

## Things that will trip you up

- Spotless is applied only by `gradle/init.gradle.kts`. Plain
  `./gradlew spotlessApply`, as some docs show, will not find the task. Use
  `just format`.
- Plain `./gradlew build` and `assembleRelease` upload a mapping file to
  Firebase Crashlytics. Use `just build`.
- Room databases use `fallbackToDestructiveMigration` with `exportSchema = false`.
  Bumping a version without writing a migration silently deletes user data.
- `auth/`, `billing/` and `bluetooth/` are not in `settings.gradle.kts`. They are
  never compiled or checked.
- The README's `GEMINI_API_KEY` step is out of date. Gemini is called through
  Firebase AI, configured by `app/google-services.json`.
- Most of `docs/` describes the Jetpack-Compose-Starter template this app came
  from, not this app.
- There are no tests yet, so `just verify` does not prove behaviour.

## Planning

Work here is planned before it is built.

- `docs/goal.md` is the north star: Problem, Success Criteria, Non-Goals,
  Constraints. Read it first. It is immutable — changing it is a conversation,
  not a routine edit.
- `docs/features/` holds one directory per feature, named for its slug:
  `plan.md` (whose `## Resolved` section is settled law), `tasks.md` (the
  checklist and its task IDs), `decisions.md` (ADRs), and `pitfalls.md`
  (footguns hit along the way). These are agent state, not published docs.
- `/feature-plan` starts a new feature. `/implement` builds one task from an
  existing one. `/task-plan`, `/write-adr`, `/log-pitfall` and
  `/resolve-pitfall` are on-demand. None of them run on their own — a human
  types them.
- Every commit names its task in the subject, e.g.
  `✨ feat(api): add refresh endpoint (AUTH-ROTATION-04)`. A commit that
  genuinely belongs to no task says `[no-task]` instead.
