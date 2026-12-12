# CrisisSync-G12

Mini-project for the Engineering Methods course - Group 12: emergency-management system **CrisisSync**.
Desktop client–server application in Java: JavaFX screens, OCSF messages over TCP/IP, and a MySQL database that only the server reaches, through JDBC.
This repository holds all assignments and the semester project. The engineering artifacts are kept as text files, so their history is tracked in Git.

## Team

| Name | GitHub |
|---|---|
| Or Elimelech | OrElimelechX |
| Eyal Hirsch | 13Eyal |
| Liron Skverchak | Lironskv |

Scrum roles and areas of responsibility: [`SPRINT_BACKLOG.md`](SPRINT_BACKLOG.md).

## Repository structure

```
CrisisSync-G12/
├── README.md
├── ARCHITECTURE.md            Assignment 2: architecture, all diagrams, design pattern, race condition
├── SPRINT_BACKLOG.md          Assignment 2: roles, product backlog and sprints
├── .gitignore
├── Assignment1/
│   ├── REQUIREMENTS.md        FR / NFR, traceability matrix (RTM), BDD acceptance tests
│   ├── G12_Assignment1.vpp    Use case model – Visual Paradigm 18.1
│   ├── usecase.puml           PlantUML text of the use case diagram
│   └── UC_SPECIFICATIONS.md   Use case specifications (text copy of the model)
└── Assignment2/
    ├── G12_Assignment2.vpp    UML model – Visual Paradigm 18.1 (all six Part A diagrams)
    ├── diagrams/
    │   ├── *.puml             PlantUML text of every diagram
    │   └── png/               Diagram images exported from Visual Paradigm
    └── prototype/             Part B: Maven project of the distributed prototype
        ├── pom.xml            Parent project; also builds the two runnable JARs
        ├── ocsf/              OCSF framework from the course (AbstractServer, AbstractClient), unchanged
        ├── common/            Shared by both sides: entities (common.entity) and OCSF messages (common.protocol)
        ├── common-ui/         Shared JavaFX look of both screens (common.ui)
        ├── server/            Server: monitor screen, OCSF server, controllers, DAO (JDBC)
        ├── client/            Client: login and equipment screens, controllers
        └── sql/
            └── crisissync_proto.sql   Creates the database and the Equipment table (run in MySQL Workbench)
```

## Assignment 1 – Use Case Model and Requirements

| File | Content |
|---|---|
| `Assignment1/G12_Assignment1.vpp` | Use case diagram and specifications. Open in Visual Paradigm 18.1; specifications are in *Use Case Details* (Details, Flow of Events). |
| `Assignment1/usecase.puml` | The same diagram as PlantUML: 8 actors, 33 use cases, 28 associations, 5 generalizations, 8 `<<include>>` and 4 `<<extend>>` relationships. |
| `Assignment1/UC_SPECIFICATIONS.md` | Preconditions, postconditions, main flow and extensions of every use case, plus extension points and conditions. |
| `Assignment1/REQUIREMENTS.md` | Requirements, RTM and Given-When-Then acceptance tests for (1) resource bundle reservation including task completion and (2) the SLA report. |

Use case IDs (`UC-xx`), requirement IDs (`FR-…`, `NFR-…`) and test IDs (`AT-…`) are identical across all files.

## Assignment 2 – Part A: UML 2.5 Design Model (ECB)

All diagrams are in `Assignment2/G12_Assignment2.vpp` (Visual Paradigm 18.1). Each one also has a PlantUML file and a PNG image in `Assignment2/diagrams`. [`ARCHITECTURE.md`](ARCHITECTURE.md) shows all six images with an explanation.

| Diagram (name in VP) | Content |
|---|---|
| `activity_1_reservation` | Activity: reserve a resource bundle, report task completion, and release the resources |
| `activity_2_sla_report` | Activity: generate the monthly SLA report and view it |
| `class_ecb` | ECB Class diagram: boundary / control / entity classes, OCSF, JavaFX, JDBC / DAO, Strategy design pattern |
| `package_layers` | Package diagram: layered packages and `<<import>>` / `<<access>>` dependencies, no cycles |
| `seq_1_reservation` | Sequence: successful reservation with live update, race condition, task cancellation, task completion |
| `seq_2_sla_report` | Sequence: monthly SLA report generation and viewing, including on-demand generation for a past month |

Lifeline, class, operation, and package names are identical across all diagrams and match the Assignment 1 use cases and requirements.

## Assignment 2 – Part B: Distributed Prototype (1 server + 3 clients)

One server computer runs the server and MySQL. Three other computers run the client and connect to the server's IP address. Clients update the equipment table at the same time: the server prevents a race condition with a MySQL row lock and a `version` check, and sends every saved change to all clients. How it works: [`ARCHITECTURE.md`](ARCHITECTURE.md), section 5.

**Requirements:** BellSoft Liberica **Full** JDK 25 (it includes JavaFX, which is not packed into the JARs), and MySQL on the server computer only.

**1. Database (server computer).** Run `Assignment2/prototype/sql/crisissync_proto.sql` in MySQL Workbench. It creates the `crisissync_proto` database with the `Equipment` table and five items. Running it again is a full reset. The commented line at its end returns item 101 to `Available` before a race condition demo.

**2. Build.** From `Assignment2/prototype`:

```
mvn package
```

This builds the two runnable JARs:

| File | Main class | Contents |
|---|---|---|
| `server/target/G12_Prototype_Server.jar` | `server.boundary.ServerMonitorScreen` | Server, OCSF, MySQL Connector/J |
| `client/target/G12_Prototype_Client.jar` | `client.boundary.CrisisSyncClientApp` | Client and OCSF, **no** MySQL driver |

**3. Run the server.** On the server computer:

```
java -jar G12_Prototype_Server.jar
```

Type the port (default 5555) and the MySQL host, user and password, then press the power button. The sidebar shows the address the clients connect to. The port must be open in the firewall for incoming connections.

**4. Run a client.** On each client computer:

```
java -jar G12_Prototype_Client.jar
```

Type the server IP and port shown on the server screen, then press Connect. If `java` on the PATH is an older version, use the full path to the Liberica 25 `java.exe`.

**In IntelliJ:** open the repository folder, load `Assignment2/prototype/pom.xml` as a Maven project, set Liberica Full 25 as the project SDK, and run `ServerMonitorScreen` and `CrisisSyncClientApp`.

## Assignment 2 – Part C: Scrum and Documentation

| File | Content |
|---|---|
| [`SPRINT_BACKLOG.md`](SPRINT_BACKLOG.md) | Team roles (Product Owner, Scrum Master), product backlog until Assignment 3, and the four sprints with goals, estimates, owners and status |
| [`ARCHITECTURE.md`](ARCHITECTURE.md) | Team and areas of responsibility, architecture overview, all UML diagrams, the Strategy design pattern, and the race condition mechanism of the prototype |

## Working rules

- Every team member commits regularly from their own GitHub account.
- One branch per task (`<name>/<task>`), and a pull request for every branch. Another team member reviews the pull request before it is merged into `main`.
- The same repository is used for all assignments; each assignment gets its own folder.
