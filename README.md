# BloodLink
**Connecting Donors, Saving Lives**

BloodLink is a Java-based educational platform for coordinating voluntary blood donations through hospitals and blood banks. It addresses fragmented donor discovery and request tracking with a shared, privacy-conscious demonstration workspace.

## Getting started

Install Java 21 and Maven, then run

```bash
mvn clean install
mvn spring-boot:run
```

Open http://localhost:8080. To run the packaged application

```bash
mvn clean package
java -jar target/bloodlink.jar
```

The application generates fictional data in `data/bloodlink.json` on first launch. Set `BLOODLINK_DATA` to change the storage directory. Stop the application before manually replacing the file. The admin workspace also provides a destructive demo reset.

## Demo accounts

| Role | Email | Password |
|---|---|---|
| Administrator | admin@bloodlink.demo | Admin@123 |
| Donor | donor@bloodlink.demo | Donor@123 |
| Recipient | recipient@bloodlink.demo | Recipient@123 |
| Hospital | hospital@bloodlink.demo | Hospital@123 |

Quick login is available on the login page. The hospital account represents the first fictional facility. New accounts can participate as both donors and recipients.

## Architecture

Spring Boot MVC serves Thymeleaf pages and authenticated JSON endpoints. Java services own workflow validation, donor ranking, security checks, notifications, simulation and persistence. Jackson writes an atomic JSON snapshot under a synchronized service lock. No external database or API is required. Bootstrap data uses a fixed random seed and dates relative to startup.

```mermaid
flowchart LR
 Browser --> MVC[Spring MVC / Security]
 MVC --> Services[Java services]
 Services --> Store[In-memory collections]
 Store --> JSON[Jackson JSON file]
 Scheduler --> Services
 Services --> Charts[Workspace / Chart.js]
```

## Use cases

```mermaid
flowchart LR
 Donor --> Profile
 Donor --> PublishOffer
 Donor --> Respond
 Recipient --> CreateRequest
 Recipient --> FindDonors
 Recipient --> AcceptOffer
 Hospital --> ConfirmDonation
 Hospital --> Inventory
 Admin --> ManageAccounts
 Admin --> Simulation
```

## Data model

```mermaid
classDiagram
 User <|-- Donor
 User <|-- Recipient
 User --> DonationOffer
 User --> BloodRequest
 BloodRequest --> DonationOffer
 DonationOffer --> Appointment
 Appointment --> DonationRecord
 Hospital --> Appointment
 User --> Notification
 Conversation --> Message
```

## Donation coordination

```mermaid
sequenceDiagram
 participant R as Recipient
 participant B as BloodLink
 participant D as Donor
 participant H as Hospital
 R->>B: Create request and request offer
 B->>D: Notify
 D->>B: Accept
 R->>B: Schedule appointment
 B->>H: Show appointment
 H->>B: Confirm completed donation
 B->>B: Update confirmed units
 B->>R: Notify progress
```

A donor can also respond to a request first. The recipient accepts the response before scheduling. Only the participating hospital can confirm a donation. Request fulfillment counts confirmed units, and appointment conflicts are checked under the same lock as scheduling.

## Data flow

```mermaid
flowchart TD
 Form --> Validation
 Validation --> Authorization
 Authorization --> Workflow
 Workflow --> Collections
 Collections --> Snapshot
 Workflow --> Notifications
 Collections --> Analytics
```

## Features and implementation

- Java 21, Spring Boot, Spring MVC, Spring Security, BCrypt, Thymeleaf, HTML, CSS, JavaScript, Chart.js and PDFBox.
- Role-aware workspaces, donor discovery, blood requests, offers, appointments, private coordination messages, notifications, simulated inventory and demo certificates.
- Administrative account controls, activity logs and simulation controls.
- Java collections and streams support matching and analytics. User subclasses illustrate inheritance, while services encapsulate coordination rules and JSON file handling.
- Spring scheduling supplies background demonstration activity. Writes and conflicting appointment checks are synchronized.
- Donor matching filters available donors by the requested group and excludes appointments on the requested date. It ranks city, date and facility preferences. Relevance is a coordination score and has no clinical meaning.
- The educational blood-group reference covers simplified red-cell compatibility. Other components require separate assessment.

## Testing

```bash
mvn test
```

Tests cover registration, both coordination paths, persistence, conflicts, matching, reference mapping, notifications, login, CSRF and role authorization.

## Screenshots

![BloodLink landing page](screenshots/landing.png)

Sign in with a demo account to explore the role workspaces.

## Advantages and limitations

The application runs locally without paid services and provides reproducible fictional data. It is an academic demonstration, with simulated identity and notifications. It has no clinical certification, external verification, emergency dispatch or production healthcare safeguards. Never enter real patient records. Qualified professionals must determine eligibility and perform laboratory testing and crossmatching. Contact healthcare facilities or emergency services directly in critical situations.

## Future enhancements

Production deployment would require independently reviewed security, identity verification, protected storage, audit retention, accessibility testing and clinical governance.
