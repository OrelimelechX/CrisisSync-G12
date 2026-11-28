# CrisisSync-G12

Mini-project for the Engineering Methods course - Group 12: emergency-management system **CrisisSync**.
Desktop client–server application in Java (JavaFX, OCSF over TCP/IP, SQL database with an ORM layer).
This repository holds all assignments and the semester project. The engineering artifacts are kept as text files, so their history is tracked in Git.

## Team

| Name | GitHub |
|---|---|
| Or Elimelech | OrElimelechX |
| Eyal Hirsch | 13Eyal |
| Liron Skverchak | Lironskv |

## Repository structure

```
CrisisSync-G12/
├── README.md
├── .gitignore
├── Assignment1/
│   ├── REQUIREMENTS.md        FR / NFR, traceability matrix (RTM), BDD acceptance tests
│   ├── G12_Assignment1.vpp    Use case model – Visual Paradigm 18.1
│   ├── usecase.puml           PlantUML text of the use case diagram
│   └── UC_SPECIFICATIONS.md   Use case specifications (text copy of the model)
└── Assignment2/
    ├── G12_Assignment2.vpp    UML model – Visual Paradigm 18.1 (all six Part A diagrams)
    └── diagrams/
        ├── *.puml             PlantUML text of every diagram
        └── png/               Diagram images exported from Visual Paradigm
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

All diagrams are in `Assignment2/G12_Assignment2.vpp` (Visual Paradigm 18.1). Each one also has a PlantUML file and a PNG image in `Assignment2/diagrams`.

| Diagram (name in VP) | Content |
|---|---|
| `activity_1_reservation` | Activity: reserve a resource bundle, report task completion, and release the resources |
| `activity_2_sla_report` | Activity: generate the monthly SLA report and view it |
| `class_ecb` | ECB Class diagram: boundary / control / entity classes, OCSF, JavaFX, JDBC / DAO, Strategy design pattern |
| `package_layers` | Package diagram: layered packages and `<<import>>` / `<<access>>` dependencies, no cycles |
| `seq_1_reservation` | Sequence: successful reservation with live update, race condition, task cancellation, task completion |
| `seq_2_sla_report` | Sequence: monthly SLA report generation and viewing, including on-demand generation for a past month |

Lifeline, class, operation, and package names are identical across all diagrams and match the Assignment 1 use cases and requirements.

## Working rules

- Every team member commits regularly (at least once a week) from their own GitHub account, on the `main` branch.
- The same repository is used for all assignments; each assignment gets its own folder.
