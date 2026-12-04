# Project handoff

The project's memory: what exists, why it is built this way, how work is done,
and what comes next. A new session (human or Claude) should be able to continue
from this file, `CLAUDE.md` (rules and architecture) and the two READMEs
(`README.md` for the Python server, `flutter_app/README.md` for the Android app)
without any other context.

**Keep it current.** At the end of every work session, update "Current state",
"Next steps" and the history table, and record any new decision with its reason.

Last updated: 2026-12-04.

---

## 1. What this is

An attendance tool for Arabic-speaking university classes. The instructor hosts
a small web server. Students scan a QR code, type their 4-part Arabic name and
student ID, and the browser sends their GPS position. The instructor gets a live
dashboard and three CSVs:

- **Raw**: every submission.
- **Final**: one row per student.
- **Audited**: Final plus distance and flags.

There are no accounts, no database and no paid service. Students reach the
server through free Cloudflare Quick Tunnels, which need HTTPS because browsers
only give location to HTTPS pages.

There are two hosts with one behaviour:

| Host | Code | Runs on |
|---|---|---|
| Python server | `app.py`, `state.py`, `main.py`, `run.py`, `static/` | PC or Termux on Android |
| Android host app | `flutter_app/` (server ported to Dart in `lib/server/`, plus cloudflared, foreground service, native dashboard) | The instructor's Android phone |

`tests/scenarios.py` is the shared HTTP spec. `tests/parity.sh` runs it against
both servers and diffs their CSVs.

## 2. Current state (2026-12-04)

**The project is feature-complete and waiting for real-world testing.** No work
is in progress. The next session should start from the user's classroom test
results (§3).

- **One branch: `master`.** It has everything: all features up to manual
  add/remove plus the new signing setup. On 2026-12-04 the feature branch
  `claude/open-items-review-2j4j0b` and the old `termux-lean-install` were
  fully contained in `master` (nothing to lose); both are deleted.
- **Git history was rewritten on 2026-12-04 by the user** to purge the old
  committed dev keystore and some device details. Older commit hashes from
  before that date (in old notes) no longer exist.
- **The GitHub repo was re-created on 2026-12-04.** GitHub's read-only
  `refs/pull/*` kept the old history reachable, so the user deleted the repo
  and it was re-created from the clean local clone (`master` only, checked for
  personal data). PRs #1–#5, all old releases and the old `app-build-*` tags
  are gone. Run numbers restarted at 1, so the workflow adds `BUILD_OFFSET`
  (17; runs 1–2 were cancelled) to keep the versionCode above builds
  already installed. Old local `app-build-12..19` tags were deleted too.
- **Signing**: one release key, kept out of git.
  - CI reads it from the repo secrets `ANDROID_KEYSTORE_BASE64`,
    `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` and `ANDROID_KEY_PASSWORD`.
  - Local builds read `flutter_app/android/key.properties` (git-ignored).
  - The CI build step fails on purpose if the secrets are missing.
  - The workflow runs only on `push` and `workflow_dispatch`, so fork PRs are
    not affected.
  - **The user must uninstall any APK from before 2026-12-04 once**, because
    the signature changed.
- **Commit messages**: on 2026-12-04 the `Co-Authored-By: Claude …` lines were
  stripped from every commit (git-filter-repo on a mirror, then force-pushed,
  with the user's OK). All hashes changed again, so hashes in older notes
  (e.g. `9efec44`, `cd74102`) no longer exist. A backup bundle of the history
  before that is in `..\_backups\` on the user's PC.
- **Releases**:
  - `app-build-17` (old repo) was built from the signing-only commit. It is signed with
    the new key but **lacks location accuracy, pin hall, the open-admin button
    and manual add/remove**.
  - `app-build-18` (old repo) had everything and the new key.
  - **`app-build-20`** (first build of the re-created repo) is the
    one to install and the only release on GitHub, published as a full
    release (Latest); CI green. Same key as 17+ (checked: the release
    certificate is in the APK's v2 signing block), so it installs over them.
  - User-tested builds (old repo):
    - `app-build-10`: Phases 0–3;
    - `app-build-14`: location accuracy;
    - `app-build-16`: manual add/remove.
- **Tests**:
  - Python scenarios pass in all three modes (password, nopassword, roster).
  - CI runs `flutter analyze`, `flutter test` and `tests/parity.sh` on every
    push.
  - The last CI run was green (`app-build-20`).

## 2a. First steps on a new machine or in a new session

1. Clone the repo and stay on `master`. Read `CLAUDE.md`, then this file.
2. Install Python deps in a venv (`pip install -r requirements.txt`) and the
   Flutter SDK at the version in the workflow's `FLUTTER_VERSION` (3.47.6 on
   2026-12-04).
3. Run the full checks once:

   ```bash
   PYTHON=python3 DART=dart tests/parity.sh
   cd flutter_app && flutter analyze && flutter test
   ```

   Expected: parity OK, 0 scenario failures, all Flutter tests pass. On
   2026-12-04 the Python scenarios passed locally and CI passed on
   `app-build-20`. The full parity/Flutter run had not been done outside CI.
4. For local APK builds, create `flutter_app/android/key.properties`
   (git-ignored) pointing at the release keystore (kept by the user, never in
   git). Otherwise the build uses the debug key and won't install over CI
   builds.

## 3. Next steps

1. The user installs `app-build-20` (over 17+ directly; older builds must be
   uninstalled first).
2. **Phase 4: the real classroom test.** Ask the user for:
   - the session's `_Raw.csv` (and `_Audited.csv`);
   - the app's Debug → **Copy all** report;
   - any student complaints.

   Fix what they show. In the next export, check the Maps links of any
   precise-looking fixes 2–3 km away (see §6).
3. Test class-list (roster) import on a phone. It hasn't been tried yet, because
   the user had no list.
4. After a good classroom test, optionally name a release `v1.0.0`.

## 4. How work is done here

### The user

- Tests everything on their own Android phone, then reports "all done", "it
  worked fine", or pastes a Debug report or CSVs.
- Prefers short, plain answers and small, focused commits.
- Asks before big design changes; rejected ideas stay rejected (§5).
- Privacy matters to them. Never put device models, serial-like details, emails
  or other personal data in the repo, commits or tests. Use neutral wording such
  as "a test phone".
- Student-facing pages must never reveal location accuracy, distance or in/out
  status. Those would teach cheaters what to fake.

### Branch and commit rules

- **One branch only: `master`.** The user wants no side branches. Commit and
  push to `master` (fast-forward). If a push is rejected because origin has
  commits you lack, fetch and merge; never force-push (the one exception was
  the 2026-12-04 message rewrite, done with the user's OK).
- If a tool or session setup insists on a feature branch, fast-forward `master`
  to it and delete the side branch once pushed.
- Commit messages are plain English, imperative, with a short body explaining
  why.
- Never put a model name in a commit, PR or code.

### Builds (Android)

- Only CI can build the APK: this cloud environment can't reach
  `dl.google.com`.
- Workflow: `.github/workflows/android-apk.yml`. It runs on pushes touching
  `flutter_app/`, `static/`, `app.py`, `state.py`, `requirements.txt`, `tests/`
  or the workflow itself.
- Steps:
  1. builds cloudflared for android/arm64 (cached);
  2. runs `flutter test`;
  3. runs the parity tests;
  4. builds the signed APK;
  5. publishes pre-release `app-build-<run number + BUILD_OFFSET>`, keeping the
     latest 5 pre-releases. Full releases (like `app-build-20`) are never
     pruned: to keep a build for good, mark it as a full release
     (`gh release edit <tag> --prerelease=false --latest`).

### Local checks (cloud container)

- Python, quick, needs only `pip install -r requirements.txt` in a venv:

  ```bash
  python tests/serve_python.py --port 8765 --export-dir /tmp/x &   # add --no-password, or --roster tests/roster_fixture.csv
  python tests/scenarios.py --base http://127.0.0.1:8765 --mode password   # or nopassword / roster
  ```

- Flutter/Dart:
  - Download the SDK version pinned in the workflow (`FLUTTER_VERSION`) from
    `https://storage.googleapis.com/flutter_infra_release/releases/stable/linux/flutter_linux_<ver>-stable.tar.xz`
    into the scratchpad.
  - Then run `flutter analyze`, `flutter test` and
    `PYTHON=... DART=<sdk>/bin/dart tests/parity.sh`.
  - The download is about 1.5 GB and extracting it takes a while. Run it in the
    background. If it gets interrupted, rely on CI instead.

### GitHub from a cloud session

- The GitHub MCP tools are gone, and `gh` porcelain (GraphQL) fails. Use
  `gh api` REST:
  - CI for a commit:
    `gh api repos/MazenGomaa/attendance-system/commits/<sha>/check-runs --jq '.check_runs[]|"\(.name) \(.conclusion)"'`
  - Runs: `gh api "repos/MazenGomaa/attendance-system/actions/runs?branch=master&per_page=3"`
  - Releases: `gh api repos/MazenGomaa/attendance-system/releases --jq '.[].tag_name'`

### Docs

Keep these four in step with the code:

- `CLAUDE.md`: rules, architecture, short status;
- `README.md`: Python server, user-facing;
- `flutter_app/README.md`: app build, phases, reliability design;
- this file: history, decisions, workflow.

## 5. Decisions and why

| Decision | Why |
|---|---|
| Identity = device ID / cookie, else same student ID **and** same name (`name_key` folds Arabic spelling variants) | Earlier IP/GPS matching silently overwrote classmates: CGNAT students share an IP, and indoor GPS clusters. A taken ID with a different name is refused and logged. |
| Shared IP and GPS proximity are flags only | Same reason; see `SameIP_IDs` and "duplicate location" (which needs the same IP **and** ≤ 8 m). |
| Starlette, not FastAPI | No pydantic, so Termux installs need no Rust compiler. |
| `workers=1`, no `await` in the submit critical section | In-memory state, and atomicity through the single event loop. |
| Location: watch ≤ 10 s for the best fresh fix | Indoors the first fix is often a coarse cell/Wi-Fi guess (±100 m to ±2 km) or a stale cached one. |
| Out of bounds only if distance − accuracy > radius; else "Low accuracy (±N m)" | The 2026-10-05 class export had many false out-of-bounds from ±100 m / ±2000 m centroids. |
| Hall = pinned location (`/admin/set-hall`; app menu "Pin hall to this phone"), else median of fixes ≤ 100 m | Robust to a minority of remote cheaters and to coarse fixes. |
| No location numbers or hints on the student page | Would teach cheaters what to fake. |
| Manual add / remove by the instructor | Students with no phone or a dead battery; fake or mistaken entries. Raw keeps everything. |
| Android app keeps one cached Flutter engine plus a foreground service | Survives swipe-away; only **Stop session** ends it. Every state change is journaled, so a killed app can resume. |
| Release key in CI secrets (2026-12-04) | The old dev key had been committed to a repo. |
| **Rejected:** class code | The user declined it. |
| **Rejected:** local Wi-Fi/hotspot mode | Browsers block location on plain-HTTP pages; it was built and then removed. |
| **Rejected:** device fingerprinting, rotating QR | Not useful enough for the cost. |
| **Not built:** attendance time window | Deferred. |

## 6. Known open questions

- In the 2026-10-05 export, 9 precise-looking fixes were 1.7–3.5 km away and are
  unexplained. They might be stale cached fixes. Check their Maps links in the
  next real export.
- Roster import is untested on a phone.
- Cloud sessions can push to branches, but they can't delete them, through
  either git or the GitHub API. The user deletes branches by hand.
- Amr's fork `amr0khaled/attendance-system` still holds the old pre-rewrite
  history; deleting it is up to him.

## 7. History

| Date | What | Where |
|---|---|---|
| 2026-07-08 | Initial Python release (security hardening, run.py bootstrap, cloudflared auto-download) | master |
| 2026-10-05/06 | Termux support (no-Rust install, pypng QR, pkg cloudflared), Starlette switch, no silent overwrites, full Raw history, End session | PR #1 |
| 2026-10-06/07 | Android host app Phases 0–2: tunnels in-app, Dart server port with parity tests, native dashboard, class-list import; local-network mode added then removed | PR #2 |
| 2026-10-07 | Phase 3: link-change alerts, tunnel health/restart, DoH checks, outage recovery, pre-class check | PR #3 (tested `app-build-10`) |
| 2026-10-07 | Location accuracy: best-fix capture, accuracy-aware audit, pinned hall, no student hints, open-admin button | feature branch (tested `app-build-14`) |
| 2026-10-08 | Manual add / remove student | feature branch (tested `app-build-16`) |
| 2026-12-04 | User: history rewrite to purge the keystore and device details; signing from secrets (`app-build-17`) | master |
| 2026-12-04 | Merged master into the feature branch; verified (Python scenarios all modes; CI); wrote this handoff; fast-forwarded `master` (`app-build-18`) | master |
| 2026-12-04 | GitHub repo deleted and re-created from the clean clone (no `refs/pull/*`); build numbers offset by 17; first release `app-build-20`; model-name trailers stripped from all commits; only pre-releases pruned by CI | master |
