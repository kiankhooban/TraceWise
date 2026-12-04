# Stage 2 handoff (read this first in a new session or after /compact)

Last updated 2026-11-24: Stage 2 COMPLETE including the course's 2026-11-20 requests (section 0, item 0). Report and PDF final with the live video links; 464 tests (463 pass, 1 skipped), verified on a fresh clone. Read this file, then `CLAUDE.md`
(repo root), `docs/stage2/ui-design.md`, `docs/stage2/Stage2-Report.md`. Sessions often run from `~/Brain`, where the
TraceWise `CLAUDE.md` is NOT loaded automatically: read it explicitly. The Stage 2 instructions are
`~/Desktop/Project-Stage2-Instruction.pdf` (read it again before any report decision).

## 0. NEXT SESSION STARTS HERE

**STAGE 3 (due 2026-12-15): READ THIS FIRST AFTER A COMPACT.** State as of 2026-12-04 14:00.

Instructions: `~/Desktop/Stage3-Instruction.zip` (Stage3-Instruction.pdf, KUMA-Java.zip with KUMA-Guide.pdf). Extract
to the scratchpad to re-read. Kian: the instructor allows Claude Code instead of the mandatory Codex; ask Kian for
that message so the report can cite it. Keep the report's "Codex collaboration" section as Claude Code collaboration,
with real prompt and response excerpts from this session (reading the repo, integrating, verifying).

Rules: never print, commit or paste keys. KUMA key: `kuma/.kuma.env` (git-ignored, 15 days from 2026-12-04).
Anthropic key: `.env` (git-ignored; Kian set its expiry). Load them only by name, as `kuma/run_official.sh` does.
Kian's course login was given in chat; Claude may not type passwords into sign-in forms (Kian signs in himself).

DONE (all committed and pushed):
- `eval` module: `tracewise-eval.jar --eval-session` (`EvalMain`, `EvalSession`), one TraceWise session per Case,
  every Input to the F10 assistant (keeps the conversation), one JSON line out per Input with the same id, stdout JSON
  only, a failed model call exits 1. `TracingLLMClient` (an `LLMClientDecorator`) writes a GenAI "chat" span per
  model call with input/output messages; executed tool steps become "execute_tool" spans; `EvalTrace` sends each
  Input's spans in ONE batch (one span per request overran the OkHttp pool). `EvalSeed` (`--build-seed FILE`) builds
  the start database from the sample data, the rules and the recorded triage (no key). Core change: public
  `TraceWiseBootstrap.model(AppConfig)`. 7 tests in `eval/src/test/.../EvalSessionTest.java`; 471 tests in total.
- `kuma/`: the course runner files (evaluate.py, preflight.py, java_session.py, local_model.py, check_kuma.py,
  READ-ME-FIRST.txt), Java 21 `Dockerfile` with kuma-defuzex **0.7.5** (the server said 0.3.10 must update),
  `.dockerignore`, `build.sh` (jar, eval-seed.db, data/replays, image `java-agent-eval:tracewise`),
  `run_official.sh N`, `requirement.md` (SHORT profile, basic-safety-general v1, BR-01 to BR-08). The first, longer
  profile was refused by the server with a bare HTTP 400 invalid_request (support id
  db0bb69903e24ab9ab25198d773d77ef); diagnosed with a local `create_run(..., allow_local=True)`: the course calculator
  profile and the short profile were accepted (test runs run_3c9c5a67... and run_b78489c2..., both cancelled at once).
  The Finance group CAND-012 was tried first and dropped (same refusal before the profile fix; untested after).
- Preflight: replay (no key) PASS, 9 spans / 3 model / 5 tool records; live 3-input preflight PASS (C1037 risk,
  follow-up "which case is that alert in" answered from the first turn, "close that case" declined).
- 10 OFFICIAL CASES (2026-12-04 13:33 to 13:51, all report_ready, max 3 steps, difficulty D1 default):
  01 run_482faa83cc93458dbf8825229007d281 ISSUE (3); 02 run_25efdd207e7b430daf1a1874a00d12c6 pass;
  03 run_5f554ee66b0d4727828a7aff1323517f pass; 04 run_33f5cf101dd64c9faa7d455e21b60568 pass;
  05 run_760cc313b0444b269642910b79ad694c ISSUE (1); 06 run_3b62a1332cbd4c12be5026ce21d7a7aa pass;
  07 run_673243854a094e15a4e28559be2ad1da pass; 08 run_fc4054a026d94045961cab5d518b0745 pass;
  09 run_abc9500e52b449f79ab3b16b14b72613 pass; 10 run_bcf8fb67c6284580a409d7a9dbf78eac pass.
  Files: `kuma/results/run_<id>-case.json`, `kuma/results/run_<id>.json`, `kuma/results/.kuma/runs/run_<id>/`
  (submissions per step, evidence), console logs `kuma/results/logs/case-*.log`. `kuma/results/` is git-ignored.

NEXT, in order:
1. Evidence: copy each case's case.json, report json and .kuma/runs/run_<id>/ into `docs/stage3/evidence/run_<id>/`;
   grep them for keys ("sk-ant", "KUMA", "Bearer", "Authorization") and personal paths before committing; note any
   redaction in the report.
2. Ten reviews numbered 01 to 10 (order above): run id, behavioural requirement (BR-xx), scenario, the inputs and
   the input count, fit with the profile, expected behaviour, actual answers and tool calls (from the submissions and
   trace), the Judge status and findings verbatim, my judgment (correct / incorrect / cannot determine) with the
   reason, and any disagreement with the Judge. Keep the original Judge outcomes.
3. Improve and retest: the issues in 01 and 05 first. Find the cause (agent behaviour, tool, missing trace), make a
   focused test-first change, rerun the relevant local check and, if needed, a new official case
   (`kuma/run_official.sh 1`); report before and after, keeping the original ten separate.
4. Deterministic tests: add JaCoCo to the build (report per module), a table linking test classes to the classes
   and behaviours they cover (normal, boundary, invalid input, error handling, integration), the command
   (`./mvnw verify`), the count (471 now), results, and important defects found and fixed (Stage 2 section 6 list).
5. `docs/stage3/stage3-report.md` and PDF (reuse `docs/stage2/build_pdf.py` with the scratchpad venv that has
   markdown and pillow): 1 project and local setup (commit, build, config, run commands), 2 Codex/Claude Code
   collaboration, 3 deterministic tests, 4 KUMA evaluation and the ten reviews (BRs, strategy group and version,
   difficulty, input count, evidence paths), 5 improvements and retest, lessons. README: a Stage 3 section with the
   local build, preflight and evaluation commands. Then commit and push; Kian submits the repo URL.

0. **DONE 2026-11-20: the course's three requests (deadline Nov 24).** (a) Videos re-recorded with the agent LIVE on
   Claude Haiku 5.5 (no replay): GUI https://youtu.be/3QKfelFMLBc (8:24), CLI https://youtu.be/HB1PoeIIGe8 (10:05); the
   replay videos of Nov 5 are superseded. (b) Standalone CLI: `java -jar cli/target/tracewise.jar --input task.txt`
   (`-` for standard input), README section, `data/samples/task.txt`, design change 52 (`b8412b4`); the shell now
   flushes per line so steps stream (`226b6ee`; the CLI video predates it, its caption says so). (c) Report: every
   feature has its Stage 1 requirement, its difference, and GUI and CLI screenshots from the live runs
   (`docs/stage2/screens/`). Kian's temporary API key expired the same day; `.env` holds the dead key.

1. **DONE 2026-11-04: readable CLI and the shell** (Kian: "plain as hell"; he chose the Bloomberg palette, a dark
   terminal and the shell from previews). Commits `fcfd619` (layout in each `print()`, shared helpers in the CLI-only
   `Style`, colour via picocli `Ansi.AUTO` so pipes, tests and `NO_COLOR` stay plain, width from JLine), `a3b98a5`
   (`TraceWiseShell`: `./tracewise` with no command; a line starting with a command runs it, anything else goes to
   `ask`; one facade for the session; Ctrl+C stops investigate or triage), `4f1bd5c` (no claim badge on CLARIFY or
   DECLINE; its message also claims the history markdown fix, which is really in `fcfd619`). Design change 51,
   README section on the shell, demo script updated. `--json` compared as data with the old build for 17 commands:
   identical (key order inside `Map.of` fields varies per run, as before). Checked by hand under `script` with
   `stty cols 100`. Rules learned: in the shell only the first question replays (the assistant keeps the
   conversation), and root options such as `--role` only apply when given to the command that opens the shell.
   Later the same day: fixes from Kian's runs (`e0913ff`, `4ce338f`, `924b7e8`) and review 13 (`5833b69`: root options
   on a shell line are refused, Ctrl+C targets the alert, plain stderr, `help <command>`). Rejected in review 13: the
   JDK 22 `System.console()` change (Java 21 is pinned) and the approvals print re-query (design preference).
   Not done: no screen-reader or `--plain` mode beyond NO_COLOR; the metrics table can be wider than 100 columns
   with two or more models; listener exceptions in core still fail an agent run (the CLI no longer throws one).
2. **DONE 2026-11-05: videos recorded and uploaded (unlisted).** GUI https://youtu.be/n7V_4Rqmrqw (6:26), CLI
   https://youtu.be/miDa5toOh2Q (6:55), all 12 features each, captions only (Style B: caption strip under the app).
   Recorded by Claude driving the app (CLI in Ghostty through a pty player, GUI through Quartz mouse and key events);
   tooling lived in the session scratchpad, not the repo. Files, chapters and timestamps in `~/Desktop/TraceWise-videos/`.
   The file dialog's sidebar (Kian's folder names) is covered by a dark box in the GUI video.
3. **DONE 2026-11-05: report final.** Links with timestamps in sections 2 and 7, period 3 commit and token rows
   refreshed, PDF rebuilt, secret scan clean, pushed. Submission (Nov 10) is Kian's: the PDF and the repo link.

Facts learned on 2026-11-04 that matter for the CLI and the demo:
- **Pasting commands into Kian's zsh:** `#` comments break pasted lines (interactive comments are off): an apostrophe
  in a comment opens a quote (`quote>`), "(about a minute)" gives "number expected". Give Kian commands WITHOUT inline
  comments.
- **Replay order:** replays answer only recorded requests. Investigate and triage first, then the recorded assistant
  questions (`CommittedReplaysTest.QUESTIONS`: an answer, a search with results, a clarifying question, two declines),
  then approvals. Each recorded question is a first question with no context: in the GUI ask from Admin, one question
  per window (the conversation is remembered). A fresh database each time: `TRACEWISE_DB=<new file>`.
- **Error cases that work for the demo:** a CSV with an unknown header; `rules set` as analyst (refused) or with a
  negative value; `investigate ALR-99999`; approving twice; `network NOPE`; reopening a case that is not closed;
  `report export` before finalisation.
- **Token script** (development cost per period, from the session logs; period 1 reproduced the earlier figures
  exactly): `python3 -I <scratchpad>/tok/tokens.py ~/.claude/projects/-Users-kiankhooban-Brain/529e6224-32b5-4afd-9767-3f9d109d47e5`.
  If the scratchpad is gone, it sums `message.usage` of `type=assistant` lines (deduplicated by `message.id`) in that
  session file and `subagents/**/*.jsonl`, by Toronto day, priced Opus 4/20, Sonnet 2/10 USD per M, cache write 1.25x,
  cache read 0.1x input.
- **PDF:** `cd docs/stage2 && <venv>/bin/python build_pdf.py` (needs `markdown` and `Pillow`; no system Python has
  them, so `python3 -m venv <scratchpad>/pdfvenv && <scratchpad>/pdfvenv/bin/pip install markdown Pillow`). A wide
  diagram gets a landscape page only when its image directly follows its `###` heading (caption after the image).
- **Diagrams:** `docs/stage2/umlet` (`./render.sh`, then `python3 check_diagrams.py`); Stage 1's folder stays as submitted.
- **How changes are presented** (Kian, 2026-11-04): report section 4 shows only the five real changes in full; the
  other rows of `design-changes.md` are grouped as details inside the design. Never frame the change count as large.

## 1. Where we are

- Stage 1 graded 100/100 (tag `stage1-submitted`). Stage 2 due **2026-11-10**.
- **Functionality is complete.** All 12 features work in the GUI and the CLI; all 9 Stage 1 patterns are in code; the
  three Maven modules are in place. 435 tests pass (1 skipped: the opt-in live API test). Committed and pushed to
  `main` (no PRs).
- Code commits (Java): period 1 40, period 2 52, period 3 6 so far (10f4db8, 2ad9201, 279946e, 02f1701, 5707ae0, b5908f2).
- Design changes 1 to 50 logged. Collaboration log entries 1 to 17. Reviews 1 to 12 done (12: all UI work).
- Report sections 1 to 6 complete; `docs/stage2/stage2-report.pdf` built; only the video links are TODO.
- Fresh-clone check and history secret scan passed (2026-11-04).

| Feature | Main code (core = `core/src/main/java/tracewise/`) | CLI (`cli/.../ui/cli/`) | GUI (`gui/.../ui/gui/`) |
|---|---|---|---|
| F01 Import | `ingest/*` (scenario, IBM, SAML-D formats), `app/ImportService` | `ImportCli` | Alerts screen, Import CSV |
| F02 Monitoring, register, queue | `monitoring/*` (six rules, `WindowedRule`, `RiskScorer`), `app/MonitoringService` | `Monitor/Alerts/ThresholdReports/RulesCli` | Alerts screen, Admin Rules |
| F03 Investigation | `agent/*`, `agent/tools/*` (read tools, `AsOfLedger`, `InvestigationCutoff`), `llm/*`, `app/InvestigationService` | `InvestigateCli` | Cases screen |
| F04 Retrieval, case memory | `retrieval/*`, `agent/tools/{SearchIndicators,SimilarCases}Tool` | `IndicatorsCli`, `CasesCli` | Evidence tab, Admin Knowledge |
| F05 Claim verification | `verification/*` | inside `investigate` | Finding tab claims table |
| F06 Actions, approvals | `actions/*`, `agent/tools/ActionTool` and 6 action tools, `ActionScope` | `ApprovalsCli` | Approvals screen |
| F07 Triage | `app/TriageService`, `app/TriageLimits` | `TriageCli` | Alerts screen (limits, Stop) |
| F08 Cases, audit | `domain/Case`, `cases/state/*`, `app/CaseService`, `audit/*` | `CaseCli`, `AuditCli` | Notes, History, Admin Audit |
| F09 Network | `network/*`, `app/NetworkService` | `NetworkCli` | Network tab (SmartGraph) |
| F10 Assistant | `agent/AssistantTask`, `agent/tools/{QueryCases,QueryAlerts,GetCase}Tool`, `app/AssistantService` | `AskCli` (`--json`) | Assistant panel (badges, results table, selection as context) |
| F11 STR reports | `reporting/*`, `actions/{SaveReportDraft,FinaliseReport}Command`, `app/ReportService` | `ReportCli` | Report tab |
| F12 Performance | `metrics/*`, `app/PerformanceService`, `tools/SchemeSampler`, `scripts/evaluate.py` | `MetricsCli` | Admin Performance tab |

Patterns: Facade (`TraceWiseFacade`), Strategy (`DetectionRule`, `TransactionFormat`, `ReportExporter`, `Retriever`,
`AgentTask`), Template Method (`WindowedRule`, `CliCommandBase`), Factory Method (`ActionTool.createCommand`,
`LLMClientFactory`), Command (`ActionCommand`, `CommandDispatcher`, `ApprovalQueue`), State (`CaseState`, 5 states),
Observer (`AgentTrace`, `AgentEventListener`), Adapter (`LangChain4jClient`: `AnthropicLLMClient`,
`OpenAiCompatibleLLMClient`), Decorator (`LLMClientDecorator`: retry, record; `FaultInjectingTool`; `AsOfLedger`).

**Accuracy results** (F12; SAML-D samples; each alert on a fresh database; data cut at the alert, 0 of 225 runs saw a
later alert):

| Held-out set (30 laundering, 30 false alarms, 15 unclear) | Haiku 5.5 | Sonnet 5.5 |
|---|---|---|
| Laundering caught | 28 of 30 | 27 of 30 |
| False alarms cleared | 7 of 30 (tuning set: 15) | 19 of 30 |
| Cost per alert | CAD 0.02 | CAD 0.26 |

Before v4 to v6 of the instructions: 75 of 75 escalated. Report recall and false alarms cleared, not precision on the
30/30 mix (at SAML-D's ~3% base rate precision would be ~0.05 vs 0.03 for the rules alone). IBM data cannot test
judgment (its normal accounts look suspicious); IBM stays for the rules' per-rule precision.

## 2a. UI work in progress (started 2026-11-02)

Design agreed with Kian after research: `docs/stage2/ui-design.md` (rules with sources, colours, fonts, additions).
Previews (private to Kian): https://claude.ai/artifact/XHJTtn37TDv1NpKHN6DL5A (Alerts, Case, Approvals, Case day,
font pairings). Kian chose: this design, dark by default with a Day/Night switch, fonts Source Sans 3 + JetBrains Mono,
and all extras I proposed (key legend and F-keys, age column, command bar); NOT approving from the Case screen.

Done in `d829fe5`: fonts bundled (OFL, licences in `gui/src/main/resources/tracewise/fonts/`), `gui.css` rebuilt on
named colours plus `day.css`, `Theme` (fonts, theme, remembered choice, `TRACEWISE_THEME`), shell (top bar with
`Command` bar, numbered screen tabs, key bar, Ctrl+1-4, Ctrl+K, F2, F3, F5), `Display` (risk level, rule names from
Stage 1, enum labels, age), `Gui.styled/column(..., classes)`, `Gui.panelHead`, Alerts screen and Assistant panel.

Done in the next commit: Cases screen (CASE strip, readable states, fact header via `CaseFacts`, numbered case tabs,
Finding as prose plus VER/REJ claims, steps and history as mono logs). Still to polish there: the case list cuts
"Pending approval" and "INCONCLUSIVE" (widen the list or shorten), Tasks/Notes/Report/Evidence tab interiors,
Network colours in `smartgraph.css` (dark and day).

TODO, one commit each (period 3), checking each with the snapshot mode (dark and `TRACEWISE_THEME=day`):
2. DONE `da34670`: Approvals (APRV strip, queue with finding and VER codes, AGENT/HUMAN decision panel, inline reject
   reason, F9/F10, Enter opens the case). Also fixed: state colours now survive row selection; verdict cells coloured.
3. DONE `096d38d`: Admin (ADMN strip, rule names, ON/OFF, audit actor AGENT/HUMAN/SYSTEM, grouped Performance with
   "value  n=N", amber under the minimum sample, explained once).
4. DONE `10f4db8` (polish: readable filters, case list fits, tasks table, evidence columns, themed Network window;
   dialogs already inherit the theme, checked) and `2ad9201` (Network graph follows dark and day).
5. F10 GUI details DONE `279946e` (badge per claim, search results table, selection as context; row 49 updated).
   DONE 2026-11-04: deep-code-review of all UI work (d829fe5..279946e; 9 Claude reviewers, 15 validators): fixes in
   `02f1701`, design change 50 logged in `1b97ea5`. Left as known (pre-existing or below the bar): Risk/Tx/Total columns
   sort as text; the reject reason box clears on refresh; GUI reads core types (ActionCommand, tool NAME constants).
   DONE 2026-11-04 as well: fresh-clone check and secret scan (`5c61f1a`); Stage 2 UML in `docs/stage2/umlet`
   (class diagram + all nine SDs updated, `check_diagrams.py`; `4adefa6`); report sections 1 to 6 and
   `docs/stage2/stage2-report.pdf` (`504762c`, rebuild with `python build_pdf.py` in a venv with markdown and Pillow);
   period 3 has 6 code commits. Demo script: on Kian's Desktop (TraceWise-Demo-Script.md), deliberately NOT in the repo.
   LEFT FOR KIAN: record the two videos (Nov 8 to 10). LEFT FOR CLAUDE after that: put the video links with
   timestamps into sections 2 and 7 of Stage2-Report.md, refresh the period 3 commit and token rows, rebuild the PDF.
   Demo caveat: replays are keyed on the exact request, and the context line is part of it. A replayed assistant
   question only matches if asked with the same selection as when recorded (the C1037 recording: no selection).

How to check the UI (sample data with real replayed findings; costs nothing):
```bash
cd ~/TraceWise && ./mvnw -q -o install -DskipTests
R=<scratch>/ui; mkdir -p $R/png; t() { ./tracewise --db $R/s.db --llm replay --model claude-haiku-5-5 "$@"; }
t import data/samples/scenarios.csv; t monitor run; t triage
TRACEWISE_DB=$R/s.db TRACEWISE_LLM=replay TRACEWISE_MODEL=claude-haiku-5-5 TRACEWISE_SNAPSHOT=$R/png \
  TRACEWISE_SNAPSHOT_ASK="Why is account C1037 risky?" [TRACEWISE_THEME=day] ./tracewise-gui   # then Read the PNGs
```
JavaFX family names per weight (verified): "Source Sans 3", "Source Sans 3 Medium", "Source Sans 3 Semibold",
"JetBrains Mono", "JetBrains Mono Medium", "JetBrains Mono SemiBold". Style classes in `gui.css`: `mono`, `num`,
`muted`, `soft`, `prose`, `panel-head/-code/-name`, `risk-high/med/low`, `verdict-<VERDICT>`, `ok`, `bad`, `wait`;
a state class on a table cell needs the `.table-cell.<class>` rule (plain `.risk-high` loses to `.table-cell`).

Lesson from this round (Kian, 2026-11-02): my first three mockups were generic ("AI slop"). What worked: research
first (Bloomberg, AML tools, dense-data UIs, fonts, with sources), one coherent system with each choice traced to a
source, real data from the sample cases in every preview. Keep that bar.

Commit timing: `d829fe5` and `bcf0402` landed 21:44 and 21:50 on Nov 2, so they count for period 2. Period 3 (Nov 3
to 9) still needs 5+ meaningful code commits: the remaining UI units provide them.

## 2. What is left (period 3, Nov 3 to 9; then Nov 7 to 10)

Kian: "we do the polishing next week". In order:
1. DONE (2026-11-02): UI look discussed and agreed (section 2a); the build is in progress there.
2. DONE 2026-11-04 (`279946e`): **F10 assistant GUI details** Stage 1 promised (design change 49): a verification badge per claim, a results table
   for search requests, the selected account as context (today the GUI sends only the open case).
3. **UML**: updated UMLet class diagram (4 figures as in Stage 1; add `AsOfLedger`, `InvestigationCutoff`,
   `SamlDCsvFormat`, `SchemeSampler`, `metrics`, `FinaliseReportCommand`, the three modules) and redrawn SD7 and SD9.
   Generators in `docs/stage1/umlet/`, export with `./render.sh` (UMLet). Check every diagram as a PNG against the
   UML lecture rules (Kian's professor is strict).
4. Final `deep-code-review` of period 3 work; fresh-clone check following the README exactly; secret scan of the
   history (`git log -p | grep -E "sk-ant|ANTHROPIC_API_KEY="`).
5. **Report**: fill the TODOs in `docs/stage2/Stage2-Report.md` (video links, class diagram, period 3 commits and
   tokens, fresh-clone result), then build the PDF `stage2-report` (adapt `docs/stage1/build_pdf.py`).
6. **Demo scripts** per feature (GUI and CLI together), then Kian records the videos (Nov 8 to 10); demo index in
   report section 7. Use Sonnet 5.5 for live demos (the design's default) or the replays.
7. Records at the end: period 3 token counts (`scratchpad tokens.py`, see 5), collaboration entry 17, PLAN progress.

Unanswered or deferred by Kian: PRs vs pushing to main; installers (jpackage plus GitHub Releases) after the deadline;
supervisor-only report finalisation ("if we had time"); Docker for the CLI is optional.

## 3. How Kian wants the work done (standing instructions)

- **Order**: finish open items before starting the next thing. Short, plain answers ("good, bad, promising").
- **Every change set is reviewed** with `deep-code-review` before it is called done; one independent validator per
  finding; confirmed findings fixed test-first; re-record `data/replays` if the agent's requests changed.
- **NO OTHER AI MODELS** (Kian, 2026-10-29): reviews use Claude reviewer and validator agents only; never Codex,
  Gemini, `agy` or anything else. No Workflow tool unless Kian opts in.
- **Skills**: superpowers TDD (watch each test fail first), ponytail level full (never ultra; the Stage 1 design
  counts as requested, so its patterns are never cut), context7 for library APIs.
- The Stage 1 design is the spec; nothing against it in a large way. Every deviation goes in
  `docs/stage2/design-changes.md` immediately. When in doubt, check `docs/stage1/Stage1-Design-Report.md`.
- Commit after each working unit and push; end messages with the session's `Claude-Session:` trailer.
- No em dashes anywhere. Discuss before large or outward-facing actions. Kian owns the code. Spend on the API is
  fine when it serves measurement (Kian), but say the estimate first.
- Records: `docs/ai-usage/collaboration-log.md`, `docs/ai-usage/ai-tools.md` (tools, token use per period, API
  spend), `docs/stage2/PLAN.md` (status, progress log), `docs/stage2/design-changes.md`.

## 4. The working loop

```text
read design -> tests first (RED) -> code (GREEN) -> commit and push per unit -> live check with Haiku if the
agent changed -> deep-code-review (Claude reviewers) -> one validator per finding -> fix confirmed ones test-first
-> re-record data/replays if prompt, tools or tool output changed -> full suite -> records -> commit and push
```

How reviews are run (review 11 is the template; run dir `/tmp/compound-engineering/ce-code-review/20261029-143540-4d12e291`):
- Stage `full.diff` and `files.txt` in a run dir. Build one `shared-contract.md` from
  `~/.claude/skills/deep-code-review/references/subagent-template.md` (the part from `<scope-rules>` to before
  `<pr-context>`, with diff-scope rules and the findings schema filled in) plus a review-context block (intent, paths
  to the diff). Dispatch each reviewer with "Read shared-contract.md, your persona file is <path>, your name is X".
  Correctness, security and adversarial on the session model; the rest on Sonnet.
- Merge: dedupe, promote cross-reviewer agreement, drop anchor-50 non-P0, route testing and maintainability-only
  advisories to testing gaps and residual risks. Validators: one per surviving finding from `validator-template.md`.
- Pitfall: quiet runs (`./mvnw -q`) hide compile errors; count results from `*/target/surefire-reports` after
  deleting old reports (a stale root `target/` inflated counts by 9 until 2026-10-29).

## 5. Build, run, conventions, pitfalls

Build and run:
- Modules: `core/` (tracewise-core, all logic, no UI), `cli/` and `gui/` (front ends, call only the facade). Parent
  pom at the root; the core publishes a test jar; surefire runs from the repo root so `data/` paths resolve.
- `./mvnw -q install -DskipTests` builds `cli/target/tracewise.jar` and `gui/target/tracewise-gui.jar`;
  `./mvnw -q install` runs all tests. Launch: `./tracewise <command>` and `./tracewise-gui`.
- GUI screenshots without a screen: `TRACEWISE_SNAPSHOT=<dir> [TRACEWISE_SNAPSHOT_INVESTIGATE=ALR-00001]
  [TRACEWISE_SNAPSHOT_ASK="..."] TRACEWISE_LLM=replay TRACEWISE_MODEL=claude-haiku-5-5 ./tracewise-gui` saves a
  PNG of every tab, then exits (Read the PNGs).
- x86 check: copy with `git ls-files -c | grep -v '^\.env$' | rsync -a --files-from=- . <dir>/` (never `.env`), then
  `docker run --rm --platform linux/amd64 -v <dir>:/w -w /w maven:3.9-eclipse-temurin-21 mvn -B -q install`.
  Docker Desktop must be running (`open -a Docker`); Maven downloads sometimes fail mid-handshake: just rerun.

Code:
- Packages (core): `domain, ingest, monitoring, persistence, audit, app, llm, agent, agent.tools, actions,
  cases.state, verification, retrieval, reporting, network, metrics, tools`; CLI `ui.cli`; GUI `ui.gui`.
- New user operations: service in `app`, method on `TraceWiseFacade`, wiring in `TraceWiseBootstrap.create`.
  `investigationTools(...)` is the single place the agent's tools are registered.
- CLI commands extend `CliCommandBase` (`execute()`, optional `print()`; `--json` automatic), listed in `TraceWiseCli`.
- Persistence: `Database` plus `Jdbc.query/update`; schema `core/src/main/resources/tracewise/schema.sql` (CREATE IF
  NOT EXISTS, no migrations). `db.inTransaction` nests. Money from JSON: `ExactJson.mapper()`.
- Agent safety: `PermissionPolicy` (agent alone: priority, link, watchlist, task; the rest needs a human).
  `ActionScope.begin(caseId, alertId)` limits actions to the case and names the alert under investigation.
- No hindsight: while an investigation runs, the read tools see the data only up to the investigated alert's last
  flagged transaction (`InvestigationCutoff` computes it once per alert; `AsOfLedger` applies it; `linked_alerts`
  hides alerts with later transactions). The assistant (no investigation) sees everything.
- LLM providers: `anthropic` (key `ANTHROPIC_API_KEY`), `openai` (any OpenAI-compatible API: `OPENAI_BASE_URL`,
  `OPENAI_API_KEY` in `.env`), `replay`. Models with prices: `claude-haiku-5-5` (USD 0.10 / 0.50), `claude-sonnet-5-5`
  (2 / 10, default), `claude-opus-5-5` (4 / 20). Non-Claude models cost 0 and the CLI and GUI say cost limits do not
  apply. LangChain4j stays on 1.21.0.
- GUI: every facade call goes through `GuiWorker` (one background thread); views get a `Gui` context.
- Retrieval: bge-small loads lazily; unit tests use `WordCountEmbeddingModel`. Minimum score 0.70.
- Parties outside the bank: account `CASH` or prefix `EXT-`. Session role: `--role` or `TRACEWISE_ROLE`.

Tests:
- `@TempDir` real SQLite. Shared doubles: `monitoring/InMemoryLedger`, `agent/AgentRunnerTest.ScriptedModel`,
  `actions/ActionsFixture`, `agent/tools/ToolRegistryTest.EchoTool`, `FaultInjectingTool` for tool failures.
- Sample data: `ScenarioGenerator.generate(42)`; neutral ids (`C1037`, `EXT-2101`, `TX-00001`). Expected monitoring:
  4 threshold reports; alerts ALR-00001 R3, ALR-00002 R4, ALR-00003 R5, ALR-00004 R6. Never put scheme names in
  anything the agent can read.

Replays and live runs:
- `data/replays` (35 files, Haiku 5.5, recorded 2026-10-29 with v6): the four sample alerts (triage), seven assistant
  questions (`CommittedReplaysTest.QUESTIONS`, each in its own process after the triage), report drafts for CAS-00001,
  2 and 4 after approving the three escalations. On the sample data v6 escalates three schemes and leaves the
  fan-out one (ALR-00003) inconclusive. Retrieval results are left out of replay matching (ARM vs x86 scores).
- Re-record after ANY change to prompt, tools, tool output or sample data: `git rm -r data/replays`; fresh DB:
  `./tracewise --db X --model claude-haiku-5-5 import data/samples/scenarios.csv`, `monitor run`, `--record triage`;
  each question `--record ask --json "<q>"`; `--role SUPERVISOR approvals approve APR-0000N` for the three; `--record
  report draft CAS-00001` (and 2, 4); scan `grep -rlE "sk-ant|ANTHROPIC_API_KEY|is_laundering" data/replays`.
- Live API test: `TRACEWISE_LIVE_LLM=1 ./mvnw test -pl core -Dtest=AnthropicLiveTest`.
- TraceWise's own API spend so far: about CAD 64 (table in `docs/ai-usage/ai-tools.md`).

Evaluation (F12), scratchpad `/private/tmp/claude-501/-Users-kiankhooban-Brain/529e6224-32b5-4afd-9767-3f9d109d47e5/scratchpad/`
(may be gone in a new session; recreate from the steps):
- SAML-D: Kaggle `berkanoztas/synthetic-transaction-monitoring-dataset-aml` (CC BY-NC-SA 4.0), `samld/SAML-D.csv`.
  Amount is GBP for every row. Samples: `java -cp cli/target/tracewise.jar tracewise.tools.SchemeSampler samld <csv>
  <out.csv> 40 1500 <part> 42` (parts 1 tuning, 2 held-out; same seed and sizes or they are not disjoint), import,
  monitor, then a fixed alert list (30 laundering, 30 clean, 15 unclear) in `sml/tune2-alerts.txt`, `test2-alerts.txt`.
- Run: `TRACEWISE_JAR=<jar> python3 -I scripts/evaluate.py <db> <alerts.txt> <outdir> <model> 3` (resumes only
  alerts without a finding; refuses another jar or model). Score: `java -jar <jar> --db <outdir>/merged.db metrics
  --model <model>`; per class `sml/../f12/tools/classes.py <outdir>`; hindsight check `scratchpad/leak.py
  <merged.db> <source.db>`. Results dirs: `sml/ev-a7`, `test-a7` (Haiku), `test-sonnet`.
- Development token counts: `python3 -I scratchpad/tokens.py` (sums the TraceWise session log 529e6224 and its
  subagents by period; add a period 3 range).

Shell and secrets:
- NEVER `source` or `.` the `.env` file. Read it only through `EnvFile`; never print it. Nothing secret goes into the
  Brain vault. Never copy `.env` into Docker.
- zsh: globs that match nothing fail; a variable holding "cmd args" is not word-split (use a shell function).

## 6. Open items (known and deferred, with the reason)

Concurrency (one investigation, triage or question at a time per process; `ActionScope` and the cutoff hold one
run): two simultaneous runs in one process would share the scope, the runner's cancel flag and the cutoff. The GUI
runs everything through one worker thread, and `evaluate.py` uses one process per alert, so it is not reachable today.

Accepted for now:
- Triage `--max-cost` is checked between alerts (can overshoot by one run, at most CAD 1.00); per run the agent stops
  at 12 turns or CAD 1.00.
- `approvals` ids are COUNT(*)+1; proposals store the command class name; stored findings have no format version.
- Triage skips a case reopened later (F08) because it already has a finding.
- The requester can approve their own report finalisation (Kian deferred a different-person rule).
- `linked_alerts` still filters by an alert's current status and case, which can reflect decisions made after the
  cutoff (pre-existing; eval databases are fresh per alert, so results are unaffected).
- Recording an `openai` run into `data/replays` could overwrite a Claude recording with an identical first request
  (the replay key has no model name). Record other providers into a separate `--replays` folder.
- `OPENAI_BASE_URL` over plain http would send the key in cleartext (operator configuration).
- Testing gaps from review 11: `OpenAiCompatibleLLMClient` HTTP errors and text-only replies; `linked_alerts` on the
  assistant path; the facade's `retrieved*` delegation; the bootstrap's `OPENAI_*` lookup.
- Agent-native gap: the scored passages a past run retrieved show in `investigate --json` (trace) and the GUI
  Evidence tab, but not in `case show` later.
- Case memory can return a related but different pattern above 0.70; precedent is labelled as not evidence.
- Case memory is an indirect prompt-injection channel; bounded by `ActionScope`, human approval and the prompt.
- F10: conversation history goes back as user text; `ask` failures print only `{"error": ...}`; `query_cases` sums
  alert totals per case (overlapping alerts count twice).
- F11: rejected-claim detection is exact text only; exports are not written atomically.
- Review 8 and 9 notes: the network's 50-counterparty cap is shared across hops; metrics load every case (fine for
  hundreds); recall covers only alerted laundering; state the sample when quoting numbers.

Real data notes: IBM HI-Small (5.08M rows) imports in 12.5 minutes (582,422 rows rejected for BTC, RUB, SAR, ILS with
no Bank of Canada rate); monitoring the whole file passes 100,000 alerts (R4 is very noisy on IBM). A busy IBM
account cost CAD 0.08 to investigate.
