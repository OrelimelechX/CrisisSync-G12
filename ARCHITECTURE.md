# CrisisSync - Architecture and Design (Group G12)

Course 61756, Engineering Methods for Software Systems Development, ORT Braude College, 2026-2027.
Assignment 2: UML 2.5 design in the ECB pattern, a distributed prototype (1 server + 3 clients), and Scrum.

- **Group:** G12
- **Repository:** https://github.com/OrelimelechX/CrisisSync-G12
- **Visual Paradigm model (18.1):** [`Assignment2/G12_Assignment2.vpp`](Assignment2/G12_Assignment2.vpp)
- **Sprint plan:** [`SPRINT_BACKLOG.md`](SPRINT_BACKLOG.md)

---

## 1. Team and Areas of Responsibility

| Name | Email | Scrum role | Areas of responsibility |
|------|-------|------------|-------------------------|
| Or Elimelech | Or.Elimelech@e.braude.ac.il | Product Owner, Developer | Architecture and UML model, DAO layer, client controllers and the client side of the live update, documentation |
| Eyal Hirsch | Eyal.Hirsch@e.braude.ac.il | Developer (technical lead) | OCSF server, MySQL and concurrency (Race Condition), the broadcast to all clients, server monitor screen, server JAR |
| Liron Skverchak | Liron.Skverchak@e.braude.ac.il | Scrum Master, Developer | JavaFX client screens, client JAR, SQL script, test checklist |

We are a team of three, so the four areas of the assignment are split between us: the server side of the
broadcast belongs to Eyal, the client side (receiving the update and refreshing the screen) belongs to Or,
and all three of us test the prototype together in the full rehearsal. ID numbers appear only in the
submission ZIP, because this repository is public.

---

## 2. Architecture Overview

CrisisSync is a client-server system. The design follows the **ECB (Entity-Control-Boundary)** pattern on
both sides:

| Layer | Packages | Responsibility |
|-------|----------|----------------|
| `<<boundary>>` | `client.boundary`, `server.boundary`, `server.integration` | JavaFX screens and the external clearing system. A boundary class talks only to control classes. |
| `<<control>>` | `client.control`, `server.control` | Use case logic. One focused controller per area, on the client and on the server, not one large controller. |
| `<<entity>>` | `common.entity` | Business data (equipment, tasks, events, reports) and the enumerations for statuses and roles. |
| Protocol | `common.protocol` | The OCSF messages between client and server: `Request`, `Response`, `UpdateMessage`. |
| Data access | `server.dao` | All SQL, through `PreparedStatement`. `TransactionManager` runs every request as one JDBC transaction. |

Main rules of the architecture:

- **Only the server uses MySQL.** The clients send OCSF messages to the server and never hold database
  details. The database address, user and password are typed in the server screen, not written in the code.
- **No localhost in the client.** The login screen asks for the server IP and port, so clients on other
  computers in the lab can connect.
- **No cycles between packages.** The client never depends on the server, `server.control` never depends on
  `server.boundary`, and only `server.dao` uses JDBC.
- **Shared look.** The JavaFX parts used by both screens (palette, buttons, tiles, sidebar) are in the module
  `common-ui`, so the client and the server monitor look the same.

The prototype is a Maven project with five modules: `ocsf`, `common`, `common-ui`, `server` and `client`.
It builds two runnable files, `G12_Prototype_Server.jar` and `G12_Prototype_Client.jar`. The client JAR
holds no MySQL driver. The prototype classes keep the names of the classes in the class diagram, so the
model and the code can be compared class by class. Section 6 lists where they differ on purpose.

---

## 3. UML Diagrams

All diagrams are in the Visual Paradigm project above. Each diagram also has a PlantUML source in
[`Assignment2/diagrams`](Assignment2/diagrams).

### 3.1 Activity Diagram 1 - Reserve a Resource Bundle for a Task

Checks availability, locks the resources, reports the end of the task and releases the resources.
Swimlanes separate the actors from the system controllers.
Source: [`activity_1_reservation.puml`](Assignment2/diagrams/activity_1_reservation.puml)

![Activity Diagram 1 - Reserve a Resource Bundle](Assignment2/diagrams/png/activity_1_reservation.png)

### 3.2 Activity Diagram 2 - Generate and View the SLA Report

Calculates the time-compliance measures, produces the report and shows it to an authorized user.
The monthly job and the administrator's request are two separate flows. `ReportScheduler` only identifies
the month, starts the job and publishes the reports; `ReportController` generates and stores both reports.
Source: [`activity_2_sla_report.puml`](Assignment2/diagrams/activity_2_sla_report.puml)

![Activity Diagram 2 - SLA Report](Assignment2/diagrams/png/activity_2_sla_report.png)

### 3.3 ECB Class Diagram

The full static structure: boundary, control and entity classes, the OCSF base classes
(`AbstractServer`, `AbstractClient`) with the classes that inherit from them, the JavaFX screens, the DAO
layer with JDBC, and the Strategy design pattern with its note. Only generalization has an arrow head.
Every class shows its ECB symbol (boundary, control or entity) at the top left of its header, together
with its stereotype and its color.
Source: [`class_ecb.puml`](Assignment2/diagrams/class_ecb.puml)

![ECB Class Diagram](Assignment2/diagrams/png/class_ecb.png)

### 3.4 Sequence Diagram 1 - Reserve a Resource Bundle, Race Condition, Cancel Task, Report Completion

Four `alt` scenarios: (a) a successful reservation and a live update to all clients (`sendToAllClients`),
(b) the Race Condition: two dispatchers ask for the same resource at the same time, one wins the lock and
the other gets a conflict and a rollback, (c) cancel a task, (d) report the end of a task and release the
resources. Every lifeline is a class of the class diagram, and every message is one of its operations.
Each request has its own `TransactionManager` and connection (`txA` and `txB` in (b)), so the row lock of
request A blocks request B until A commits. The audit record is written inside the transaction, before
the commit.
The lifelines use the colors of the class diagram: blue boundary, yellow control, green entity.
Source: [`seq_1_reservation.puml`](Assignment2/diagrams/seq_1_reservation.puml)

![Sequence Diagram 1 - Reservation and Race Condition](Assignment2/diagrams/png/seq_1_reservation.png)

### 3.5 Sequence Diagram 2 - Generate and View SLA Reports

Produces and shows reports for different months, including a report on demand for a past month.
Source: [`seq_2_sla_report.puml`](Assignment2/diagrams/seq_2_sla_report.puml)

![Sequence Diagram 2 - SLA Reports](Assignment2/diagrams/png/seq_2_sla_report.png)

### 3.6 Package Diagram

The layers and the dependencies between them. As in UML 2.5, `<<import>>` is a public package import
(the names of the supplier package are visible in this package and in packages that import it), and
`<<access>>` is a private package import (the names are visible only inside this package). We use
`<<import>>` for structural use (inheritance, association, attribute type) and `<<access>>` when the
types appear only as parameters or return types. Gray packages are external libraries (JavaFX, OCSF,
JDBC).
Source: [`package_layers.puml`](Assignment2/diagrams/package_layers.puml)

![Package Diagram](Assignment2/diagrams/png/package_layers.png)

---

## 4. Design Pattern: Strategy

**Where:** `server.control`, in the class diagram.

| Role in the pattern | Class |
|---------------------|-------|
| Context | `ReservationController` |
| Strategy (abstract) | `AllocationStrategy`: `selectBundle(task, candidates)`, `selectAlternative(requirement, candidates)` |
| Concrete strategies | `NearestResourcesStrategy` (by distance to the event), `LeastUsedResourcesStrategy` (by usage hours) |

**Which requirement it serves:** when a dispatcher allocates resources to a task, the dispatcher chooses the
allocation criterion (FR-RES-11, UC-18 / UC-18a, UC-25). The strategy ranks the candidate resources and
picks a bundle, or picks an alternative when a resource was already taken. `ReservationController` does not
know how the ranking works: it only calls the strategy that was chosen, and then validates and reserves
the bundle in one SQL transaction (UC-17).

**Why Strategy:** the project story expects more allocation criteria in the future. With Strategy, a new
criterion is one new subclass of `AllocationStrategy`, with no change to `ReservationController` (the
Open/Closed principle). The pattern and the requirement it serves are also written in a note on the class
diagram.

The prototype covers the equipment table only, so the Strategy classes are part of the design model and
not of the prototype code.

---

## 5. Race Condition Prevention in the Prototype

### 5.1 The problem

Three clients see item 101 as `Available` and press "Update" at the same moment, each with a different
station. Without control, all three updates would succeed one after the other, each overwriting the
previous one, and every client would believe that it reserved the item. Only one of them may win.

### 5.2 The mechanism: row lock plus version check

The server combines the two options of the assignment. The row lock (pessimistic) makes the clients wait
in line, and the `version` column (optimistic) tells each one whether the item is still what it saw.

The OCSF server handles each client on its own thread (`ConnectionToClient`), so requests really run at the
same time. `handleMessageFromClient` is **not** `synchronized` on purpose: MySQL decides who wins, not
Java.

For every update request, `ResourceController.updateEquipmentStatus` does these steps:

1. **The client sends the version it saw.** When the user chooses a row, the client keeps that row's
   `version`, and sends it with the new status and station in the `UpdateEquipmentStatus` request.
2. **A new transaction.** `TransactionManager.begin()` opens a new connection for this request,
   calls `setAutoCommit(false)` and sets `innodb_lock_wait_timeout` to 5 seconds. Every request has its
   own connection, so the MySQL row locks work between the clients.
3. **Lock the row.** `ResourceDAO.lockResources` runs
   `SELECT * FROM Equipment WHERE equipment_id = ? FOR UPDATE`.
   The first client gets the lock. The other clients wait on this line until the first transaction ends.
   When there are several rows, they are locked in ascending ID order, so two clients can never wait for
   each other forever (no deadlock).
4. **Compare versions.** If the version in the table is not the version the client sent, another client
   changed the item first. This client lost the race: the server rolls back and returns a **Conflict**.
5. **Check the rules.** Only if the version matches, the server checks the business rules (for example,
   only an `Available` item can be reserved). A forbidden change is **rejected** with a clear message.
   It is not reported as a lost race, because nobody raced for the item.
6. **Save with a second guard.** The update itself checks the version again and raises it by one:

   ```sql
   UPDATE Equipment
   SET status = ?, current_station_id = ?, last_status_update = NOW(), version = version + 1
   WHERE equipment_id = ? AND version = ?
   ```

   `executeUpdate()` must return 1. If it returns 0, the server rolls back and returns a Conflict.
7. **Commit, then broadcast.** Only after `commit()` the server calls `sendToAllClients` with an
   `UpdateMessage` that lists the changed item. Every client asks for the list again (with its current
   filter) and marks the changed row, so all three screens show what is really saved in MySQL.
8. **Always release.** A `finally` block rolls back any transaction that did not end, and closes the
   connection, so a lock is never left behind after an error.

In short: the version catches the race, and the status check is only for rejecting a change the rules
forbid.

### 5.3 What each client gets

| Result | When | Client | Server log |
|--------|------|--------|------------|
| Won | Got the lock and the version matched | Green "Saved" message; the table refreshes | `LOCK`, `WON`, `BROADCAST` |
| Blocked (version) | Got the lock after the winner committed, so its version is old | Conflict alert: "Your change was not saved", with what the item is now; the table refreshes to the saved state | `LOCK`, `BLOCKED` |
| Blocked (timeout) | Waited more than 5 seconds for the lock | Conflict alert: "Item ... is busy. Try again." | `BLOCKED` |
| Rejected | The version matched, but the rules forbid the change | Error message that names the item and its status | `REJECTED` |

The server monitor shows every request in its log (`REQUEST`, `READ`, `LOCK`, `WON`, `BLOCKED`,
`REJECTED`, `BROADCAST`), and groups the clients that raced for the same version of the same item into one
conflict card with the winner and the blocked clients (`LockAttempt`, `AttemptResult`).

### 5.4 The demo

The clicks of three people are never exactly at the same millisecond. To make the waiting visible in the
defense, the server screen has a **lock hold** setting (0 to 4 seconds): the winner keeps the row lock for
that time before it saves. The other clients wait on `SELECT ... FOR UPDATE`, and the log shows them
waiting. The limit of 4 seconds is below the 5-second lock timeout, so in the demo the other clients are
blocked by the version, not by the timeout.

Before each demo, item 101 is returned to `Available` with the reset line in
[`crisissync_proto.sql`](Assignment2/prototype/sql/crisissync_proto.sql). That line also raises the
version, so a client that still shows the old version gets a Conflict, as with any other change.

---

## 6. Model and Prototype

The prototype covers the `Equipment` table only, so most of the model is not in the code yet. Where the
model and the prototype meet, they use the same class names. These differences are on purpose:

- **Quick-action buttons instead of a status `ComboBox`.** The assignment suggests choosing the new status
  from a closed list. The details panel offers the same closed list of statuses (`Available`, `Reserved`,
  `OutOfService`) as buttons, and only the changes that the current status allows: for an `Available`
  item, Reserve or Out of service. A change that the story forbids is a locked button with the reason
  (for example, a reserved item cannot be put out of service: UC-10 2a). The new station is typed in the
  field under the buttons, and the server checks the same rules for every request, so a forbidden change
  is rejected even if it is sent.
- **The conflict alert is a red message in the details panel, not a pop-up window.** It does not block
  the screen, so the table keeps receiving live updates while the user reads it, and the message says
  what the item is now. A successful change shows a green "Saved" message in the same place.
- **`ServerEvents` is not in the class diagram.** It is an interface in `server.control` that
  `ServerMonitorScreen` implements (the Observer pattern): the server controllers report the log lines,
  the connected clients and the lock attempts through it, so `server.control` never depends on
  `server.boundary`. The class diagram shows only generalization arrows, so this detail of the prototype
  stays in the code.
- **Client controllers reach the screens through callbacks.** In the sequence diagrams a client
  controller sends a message to a screen (for example `showConflictAlert`). At run time the message
  reaches the screen object, but in the code the controller calls a callback that the screen registered
  (for example `setOnConflict`), so `client.control` does not depend on `client.boundary`, and the
  package diagram has no cycle.
- **No `transferEquipment` request in the prototype.** In the model, moving an item to another station is
  its own operation of `ResourceClientController`. In the prototype, Move sends the same update request
  with the current status and the new station, so the server and the protocol stay as they are.
- **The station of an item is a relationship in the model and a number in the prototype.** In the class
  diagram an item belongs to a `Station` through an aggregation. In the prototype the same link is the
  column `current_station_id` of the `Equipment` table and the field `currentStationId`. The prototype
  has no stations table, so a station is any whole number above 0.
