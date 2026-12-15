# CrisisSync - Sprint Backlog (Group G12)

Course 61756, Assignment 2. This file is kept in the repository and updated at the end of every sprint,
so its Git history shows how the plan changed over time.

## Team

| Name | Email | Scrum role | Main areas |
|------|-------|------------|------------|
| Or Elimelech | Or.Elimelech@e.braude.ac.il | Product Owner, Developer | Architecture and UML model, DAO layer, client controllers, documentation |
| Eyal Hirsch | Eyal.Hirsch@e.braude.ac.il | Developer (technical lead) | Server, MySQL and concurrency (Race Condition), server monitor, server JAR |
| Liron Skverchak | Liron.Skverchak@e.braude.ac.il | Scrum Master, Developer | JavaFX client screens, client JAR, SQL script, testing |

ID numbers appear only in the copy of this file inside the submission ZIP. The repository is public,
so we keep them out of GitHub.

### How we chose the roles

We took the roles from the team agreement we wrote in Assignment 1 together with our lecturer,
not from who volunteered first:

- **Liron - Scrum Master.** In our agreement Liron is the team coordinator: sets the meetings,
  sends the agenda, follows up on deadlines and runs the "what is not working for us?" round.
  Keeping the process running and clearing blockers, without managing anyone, is what a Scrum
  Master does.
- **Or - Product Owner.** Our agreement gives Or the final review of every deliverable, the check of
  every idea against the requirements, and the contact with the course staff. So Or owns the Product
  Backlog, decides when a task really meets the requirements of Assignment 1, and speaks for the
  customer.
- **Eyal - technical lead.** Eyal brings options and plans, and is the "critical voice" who says out
  loud when something does not work. In practice he leads the server side.

All three of us are also developers. In a team of three this is normal, but it means the Product
Owner and the Scrum Master also write code.

**A team of three, not four.** The assignment lists four areas: server/DB/concurrency, OCSF/broadcast,
JavaFX client, and architecture/UML/testing. We split them this way: Eyal owns the server side of
OCSF (sending the update to all clients), Or owns the client side (receiving it and refreshing), and
testing is shared by everyone in the full rehearsal.

**Backups** (from our agreement): Liron backs up Eyal, Or backs up Liron, Eyal backs up Or.

## How we work

- **Sprints:** one week, Monday to Sunday, so that every sprint starts with our Monday meeting. We
  received Assignment 2 on Tuesday 24.11, so Sprint 1 is a short first week (24.11 to 29.11). The last
  sprint is short too, because it ends with the submission on 17.12 at 08:30. The defense is on
  23.12 (our slot in the defense schedule), after the last sprint. The sprint dates in the assignment are only a suggestion, and we fitted them to our week.
- **Meetings:** Monday and Friday mornings on Discord, two hours each. The Monday meeting is sprint
  planning, the Friday meeting is a mid-sprint check, and the next Monday starts with the review of
  the sprint that ended. In the week before a submission we meet in person at the college.
- **Capacity:** 8-10 hours per person per week (up to 12 in submission weeks), so about 24-30 team
  hours per sprint, and up to 36 in a submission week. We add 20% to every estimate, as agreed.
- **Estimates:** in hours. A task owned by **Everyone** is estimated per person, so it costs three
  times its estimate in team hours. Each sprint shows its planned team hours next to the capacity.
- **Status:** **To do** and **In progress** while a sprint is running. At the end of a sprint every task
  is **Done** or **Carried over**.
- **Git:** one branch per task (`<name>/<task>`), a pull request for every branch, and a review by
  another team member before merging into `main`. Everyone commits from their own account.
- **Definition of Done:** the code compiles, it was tested the way the task describes, another team
  member reviewed the pull request, it is merged into `main`, and the UML model still matches it.

## Product Backlog

All development tasks until the final submission (Assignment 3). Each item comes from the use cases
and requirements of Assignment 1 (`Assignment1/REQUIREMENTS.md`). Estimates are in hours and already
include our 20% buffer. Priority: **M** = must, **S** = should, **C** = could.

### Assignment 2 - design and prototype

| ID | Item | Source | Priority | Estimate |
|----|------|--------|----------|----------|
| PB-01 | Activity diagrams: reservation and completion, SLA report | UC-16, UC-17, UC-26, UC-27, UC-06, UC-08 | M | 10 |
| PB-02 | ECB Class diagram with a design pattern (Strategy) | UC-16 to UC-30, FR-RES-11 | M | 14 |
| PB-03 | Package diagram | Architecture | M | 4 |
| PB-04 | Sequence diagrams: reservation (incl. race condition), SLA report | UC-16, UC-16a, UC-20, UC-26, UC-05, UC-08 | M | 12 |
| PB-05 | Development environment and the `crisissync_proto` database | Assignment 2 | M | 3 |
| PB-06 | Maven project with four modules | Assignment 2 | M | 2 |
| PB-07 | Shared entities and protocol messages | Class diagram | M | 4 |
| PB-08 | DAO layer: JDBC, row locks, version check | FR-RES-05, NFR-REL-01, NFR-REL-02 | M | 6 |
| PB-09 | OCSF server and race condition handling | FR-RES-05, FR-RES-07, NFR-REL-01 | M | 8 |
| PB-10 | Server monitor screen | Assignment 2 | M | 6 |
| PB-11 | Client controllers and live updates | NFR-PERF-02, FR-RES-07 | M | 6 |
| PB-12 | Client JavaFX screens | NFR-USA-01 | M | 8 |
| PB-13 | SQL script in the repository | Assignment 2 | M | 1 |
| PB-14 | Server JAR (`G12_Prototype_Server.jar`) | Assignment 2 | M | 2 |
| PB-15 | Full rehearsal of the four test scenarios on separate computers | Assignment 2 | M | 4 |
| PB-16 | Update the UML model to match the code | Assignment 2 | M | 4 |
| PB-17 | `ARCHITECTURE.md` | Assignment 2 | M | 5 |
| PB-18 | `SPRINT_BACKLOG.md` | Assignment 2 | M | 4 |
| PB-19 | Client JAR (`G12_Prototype_Client.jar`) without the MySQL driver | Assignment 2 | M | 2 |

### Assignment 3 - full system

| ID | Item | Source | Priority | Estimate |
|----|------|--------|----------|----------|
| PB-20 | Log in, sessions and role-based authorization | UC-01, NFR-SEC-01 | M | 10 |
| PB-21 | Manage user accounts and permissions | UC-02 | S | 8 |
| PB-22 | Load initial data | UC-03 | S | 6 |
| PB-23 | Open an event, create tasks, edit task dependencies | UC-13, UC-14, UC-15 | M | 14 |
| PB-24 | Event status screen with live push and reconnect | UC-19, NFR-PERF-02, NFR-REL-04, NFR-USA-02 | M | 12 |
| PB-25 | Manual bundle reservation with full validation | UC-16, UC-16a, UC-17, FR-RES-01 to FR-RES-07, NFR-USA-01 | M | 16 |
| PB-26 | Automatic allocation (Strategy) with up to two alternatives | UC-18, UC-18a, FR-RES-11 | S | 12 |
| PB-27 | Task completion: release resources and promote dependent tasks | UC-26, UC-27, FR-RES-08, FR-RES-09 | M | 12 |
| PB-28 | Replacement or waiver of a missing resource | UC-25, FR-RES-12, FR-RES-14 | S | 8 |
| PB-29 | Field crew: assigned tasks, shift start, malfunction report | UC-28, UC-29, UC-30, FR-RES-13 | S | 10 |
| PB-30 | Logistics: maintenance status, transfer, crew availability | UC-10, UC-11, UC-12 | S | 8 |
| PB-31 | Cancel a task (with dependents) and cancel an event | UC-20, UC-20a, UC-21 | S | 8 |
| PB-32 | Close an event: operating costs and settlement | UC-22, UC-22a, UC-23, UC-24 | C | 10 |
| PB-33 | Audit log for reservations and completions | FR-RES-10 | M | 5 |
| PB-34 | Monthly report job and recovery at startup | UC-06, FR-RPT-01, FR-RPT-06 | M | 8 |
| PB-35 | SLA report: calculation, on demand, viewing | UC-05, UC-08, FR-RPT-02 to FR-RPT-05, FR-RPT-07, FR-RPT-08, NFR-PERF-03, NFR-USA-03 | M | 14 |
| PB-36 | Resource utilization report | UC-07 | C | 8 |
| PB-37 | Event history | UC-04 | C | 6 |
| PB-38 | TLS for client-server messages | NFR-SEC-02 | S | 6 |
| PB-39 | Crash recovery tests | NFR-REL-03 | S | 5 |
| PB-40 | Load tests: 20 dispatchers, 100 concurrent requests | NFR-PERF-01, NFR-REL-01 | S | 6 |

## Sprints

Team hours count an **Everyone** task three times (see "Estimates" above).

### Sprint 1 - 24.11 to 29.11

**Goal:** the full UML model of Part A, and the foundations of the prototype: environment, database,
project structure, shared classes and the DAO layer.

**Planned:** 61 team hours. **Capacity:** about 24-30.

| Task | Item | Owner | Estimate | Status |
|------|------|-------|----------|--------|
| Activity diagram 1: reservation, completion and release | PB-01 | Or | 5 | Done |
| Activity diagram 2: SLA report | PB-01 | Or | 5 | Done |
| ECB Class diagram with Strategy | PB-02 | Eyal | 14 | Done |
| Package diagram | PB-03 | Or | 4 | Done |
| Sequence diagrams 1 and 2, VP project file | PB-04 | Liron | 12 | Done |
| Export PNG images, upload Part A (PR #1) | PB-01 to PB-04 | Everyone | 2 | Done |
| Environment and database | PB-05 | Or, Eyal | 2 | Done |
| Environment and database | PB-05 | Liron | 1 | Carried over |
| Maven skeleton | PB-06 | Eyal | 2 | Done |
| Shared entities and protocol messages (PR #2) | PB-07 | Or | 4 | Done |
| DAO layer with row locks and version check (PR #3) | PB-08 | Or | 6 | Done |

**Review:** we planned about twice our normal capacity on purpose. Part A is half of the grade, and
we wanted it finished early to leave the coming weeks for the prototype, so we treated this week like
a submission week and worked through the weekend. Part A was done with two days to spare, and we used
them to start the prototype. Because the Class and Sequence diagrams already named every class and
method, the shared classes and the DAO layer took less than estimated. Liron was not available at the
end of the week, so Liron's environment setup moved to Sprint 2.

### Sprint 2 - 30.11 to 6.12

**Goal:** the server, the race condition handling and the client side, so that the whole prototype
runs in IntelliJ. This file was written in the planning meeting on 30.11.

**Planned:** 47 team hours. **Capacity:** about 24-30.

| Task | Item | Owner | Estimate | Status |
|------|------|-------|----------|--------|
| OCSF server and race condition handling (PR #4) | PB-09 | Eyal | 8 | Done |
| Client controllers, tested against the server (PR #5) | PB-11 | Or | 6 | Done |
| Server monitor screen (PR #6) | PB-10 | Eyal | 6 | Done |
| First version of this file (PR #7) | PB-18 | Or | 2 | Done |
| Environment and database (carried over) | PB-05 | Liron | 1 | Done |
| Client JavaFX screens: login, equipment table, update, filter, conflict alert | PB-12 | Liron | 8 | Carried over |
| SQL script in the repository (PR #8) | PB-13 | Liron | 1 | Done |
| Server JAR | PB-14 | Eyal | 2 | Carried over |
| Update the UML model to match the code | PB-16 | Or | 4 | Carried over |
| `ARCHITECTURE.md`: design pattern and race condition sections | PB-17 | Or | 3 | Carried over |
| Review every pull request of the sprint | - | Everyone | 2 | Done |

**Note (30.11):** the plan is above our capacity because of the first three tasks (20 hours of
estimates). We wrote those estimates before Sprint 1, when we did not yet know how much the model
would speed us up. In practice the server, the monitor screen and the client controllers were
finished and tested together on the first day of the sprint, in one long joint session. The rest of
the sprint is 27 team hours, which fits our capacity. As agreed, Or (Liron's backup) covers the
coordination until Liron is available again.

**Review (7.12):** Liron was back in the middle of the sprint, set up the environment and added the
SQL script, which Eyal reviewed. The client screens were almost finished and moved to Sprint 3 (they
were merged on its second day). Four tasks were carried over on purpose, not for lack of time:
- **UML model and `ARCHITECTURE.md`:** we decided to update the model once, after the client screens
  are final, instead of twice.
- **Server JAR:** we moved it next to the client JAR, so both are built and checked together.

Every pull request of the sprint was reviewed and approved by another team member before the merge.

### Sprint 3 - 7.12 to 13.12

**Goal:** a finished prototype: client screens, a review of the whole prototype and the
improvements it found, both JAR files, and the full rehearsal.

**Planned:** 62 team hours (26 from the original plan, 17 carried over from Sprint 2, 19 added during
the sprint). **Capacity:** about 36, as a submission-preparation week.

| Task | Item | Owner | Estimate | Status |
|------|------|-------|----------|--------|
| Client JavaFX screens (carried over, PR #9) | PB-12 | Liron | 8 | Done |
| Full reset in the SQL script, after review (PR #10) | PB-13 | Liron | 1 | Done |
| Keep the status filter on refresh, report the changed items (O-1, O-2, PR #11) | PB-11 | Or | 2 | Done |
| Shared UI kit module `common-ui` for both screens (K-1, PR #12) | PB-10, PB-12 | Eyal | 5 | Done |
| Server rules: a forbidden change is rejected, not a lost race; UC-10 2a; status names; monitor redesign (S-1 to S-4, PR #12) | PB-09, PB-10 | Eyal | 6 | Done |
| Review of PR #12 (after the merge) | - | Or | 1 | Done |
| Client screens on the shared UI kit, highlight of changed rows (L-1 to L-13, PR #13) | PB-12 | Liron | 4 | Done |
| Server JAR (carried over, PR #14) | PB-14 | Eyal | 2 | Done |
| Update the UML model to match the code (carried over, PR #19) | PB-16 | Or | 4 | Done |
| `ARCHITECTURE.md`: design pattern and race condition sections (carried over, PR #21) | PB-17 | Or | 3 | Done |
| Client JAR, and a check that it contains no MySQL driver (PR #16) | PB-19 | Liron | 2 | Done |
| Test checklist for the four scenarios (connect/disconnect, READ, WRITE, race condition) | PB-15 | Or | 2 | Done |
| Full rehearsal on separate computers, led by the checklist | PB-15 | Everyone | 4 | Carried over |
| Network and firewall setup on the server computer | PB-15 | Eyal | 1 | Carried over |
| Fixes found in the rehearsal | - | Everyone | 3 | Carried over |
| Fix: a quick action can take a new station, as the race scenario needs (PR #22) | PB-12 | Or | 1 | Done |

**Note (11.12):** once the whole prototype ran for the first time (8.12), we reviewed it together and
found improvements worth doing before the rehearsal: the client lost its status filter after every
refresh, a change the rules forbid looked like a lost race, and the two screens looked different.
The Product Owner approved adding them (14 hours, all done by 11.12), and on the same day the client
screens moved to the shared UI kit (PR #13). Because of these and of the work carried over from
Sprint 2, the plan is far above our capacity. 27 hours are already done. What is not finished by
13.12 moves to Sprint 4 at the sprint review. The final version of `ARCHITECTURE.md` and the
README already moved to Sprint 4, so they are written after the rehearsal.

**Note (12.12):** both JARs are built from `main` with `mvn package`. The shade setup is written once
in the root `pom.xml`, so the server and the client only set the JAR name and the main class. The
client JAR holds no MySQL classes. A first run from the JARs on one computer (the server and two
clients) passed: connect, live update, the race condition with a 2-second lock hold, and the locked
button with its explanation. This first run already brought two fixes: the MySQL driver moved to
26.10.0 because IntelliJ reported security issues in 9.5.0 (PR #15), and the server monitor got a
sidebar like the client, a log whose height can be dragged, and readable tooltips (PR #17). The
rehearsal on separate computers is still ahead.

**Note (12.12, evening):** the UML model now matches the code (PR #19), and `ARCHITECTURE.md` is
finished with all the diagram images (PR #21), so its Sprint 4 task is already done. Or wrote the
test checklist, because Liron was busy with the client JAR. A full run of the four scenarios from the
JARs, with the server, MySQL and three clients on one computer, found one bug: a quick action ignored
the station typed in the field, so in the race scenario the clients could not reserve item 101 for
different stations. The fix (PR #22, reviewed by Liron) lets a quick action take a new station, and
clears the field after a conflict. After the fix, all four scenarios passed. The rehearsal on separate
computers is planned for 14.12 at the college, with all three of us on one network.

**Review (14.12):** the goal was met except for the rehearsal itself. The prototype is finished, both
JARs are built from `main`, the UML model and `ARCHITECTURE.md` match the code, and the checklist is
ready. We did 41 of the 63 planned team hours (62, plus the station fix added on 12.12). The work
above our capacity came from the work carried over from Sprint 2 and from the improvements added on
11.12. Three tasks were carried over to Sprint 4: the rehearsal on separate computers, the network
setup and the fixes it might find. They need all three of us in one room, and we planned them for
Monday 14.12 at the college. What we learned: a full run on one computer before the rehearsal is worth
doing, because it found the station bug (PR #22) while there was still time to fix it calmly.

### Sprint 4 - 14.12 to 17.12 (short final sprint)

**Goal:** a rehearsal on separate computers, then submit on time and prepare for the defense on 23.12.

**Planned:** 51 team hours (20 from the original plan, 22 carried over from Sprint 3, 9 added during
the sprint). **Capacity:** about 20 for four days of a submission week, so we meet in person on 14.12
for the rehearsal and keep the rest of the week for the submission.

| Task | Item | Owner | Estimate | Status |
|------|------|-------|----------|--------|
| `ARCHITECTURE.md`: final version with all diagram images (moved from Sprint 3, done early in PR #21) | PB-17 | Or | 2 | Done |
| Update `README.md` (moved from Sprint 3, done early in PR #24) | - | Eyal | 1 | Done |
| Full rehearsal on separate computers, led by the checklist (carried over) | PB-15 | Everyone | 4 | Done |
| Network setup on the server computer (carried over; done by Or, whose computer ran the server) | PB-15 | Or | 1 | Done |
| Fixes found in the rehearsal (carried over): none were needed, so 0 hours were used | - | Everyone | 3 | Done |
| Class diagram: a verb and reading direction on every association, 3 missing associations; package diagram: 2 `<<access>>` dependencies (PR #25) | PB-16 | Or | 3 | Done |
| Fixes from a full review of the submission: diagrams, `ARCHITECTURE.md`, server log and client status (PR #27) | PB-16, PB-17 | Or | 6 | Done |
| Final update of this file | PB-18 | Liron | 2 | Done |
| Last check before the defense: reset the database, run both JARs (moved to 22.12, the day before the defense) | PB-15 | Liron | 1 | Carried over |
| Add the ID numbers to the copy of this file in the ZIP (not to GitHub) | PB-18 | Or | 1 | Done |
| Build the ZIP and submit on Moodle with the GitHub link | - | Or | 1 | Done |
| Defense preparation: every member explains and changes their own code (continues until 23.12) | - | Everyone | 4 | Carried over |

**Note (14.12):** the rehearsal on separate computers passed on the first try. We met at the college
and connected three laptops through a phone hotspot. The server and MySQL ran on Or's computer (port 5555), and each of us ran the client
JAR on their own laptop. All four scenarios of the checklist passed:
1. **Connect and disconnect:** Eyal disconnected and connected again, and the server monitor showed
   it each time, ending with 3 of 3 clients connected.
2. **READ:** Liron filtered the equipment by the status Available and got the 3 matching items.
3. **WRITE:** Or reserved item 102 for station 3. The version went from 1 to 2, all three clients
   received the update, and MySQL Workbench showed the same row.
4. **Race condition:** all three of us reserved item 101 for different stations at the same moment.
   Eyal won (station 3, version 2). Or and Liron were blocked by the version check (they had read
   version 1) after waiting about 2 seconds for the row lock. Workbench showed a single
   reservation.

The rehearsal found nothing to fix. On the same day, we checked the diagrams against the lectures: every association now has a verb with its reading direction, three associations that the
code has were added, and the package diagram got two `<<access>>` dependencies that the code imports
(PR #25, reviewed by Eyal).

**Note (15.12):** before submitting, we reviewed the whole submission against the assignment and the
lectures. The review found that the class diagram showed the ECB stereotypes only as text and color,
and that the race scenario in Sequence 1 sent both requests through one `TransactionManager`, although
in the code every request has its own transaction and connection. It also found smaller points:
the audit record was written after the commit, `ReportScheduler` generated one report itself, and the
sequence lifelines did not use the ECB colors of the class diagram.
Everything was fixed in PR #27 (6 hours, reviewed and merged by Eyal). The PR covers the model, the
PNG images, the PlantUML files and `ARCHITECTURE.md` (a new section on where the model and the
prototype differ). The server now logs every update request, also an invalid one, and the clients
table shows CONNECTED or DISCONNECTED. A run of both JARs on 15.12 passed: one client reserved and
released item 104, and the server showed each step and the disconnection.

**Review (17.12):** the goal was met. The rehearsal on separate computers passed, the review fixes are
merged, and the ZIP was submitted on time. We did 29 of the 51 planned team hours: the 9 hours kept for
rehearsal fixes were not needed, and 13 hours move to the week of the defense (the last check on
22.12 and the defense preparation until 23.12). What we learned about planning: in every sprint we
planned 1.6 to 2.5 times our capacity (Sprint 4: 51 hours against about 20), and each time the extra
work was carried over or not needed. In Sprint 3 we did 41 hours, which is our real pace in a
submission week. For Assignment 3 we will plan up to our capacity, keep the 20% buffer inside it, and
add a task during a sprint only if the Product Owner removes one of the same size.
