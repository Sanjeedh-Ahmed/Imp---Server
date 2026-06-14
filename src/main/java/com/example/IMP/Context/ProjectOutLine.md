# Project: ResortOps - Resort Maintenance & Incident Management Platform

## Objective

Build a web application for managing resort maintenance operations.

The system should allow staff to report issues, managers to assign technicians, technicians to resolve issues, and all incident history to be searchable.

---

## User Roles

### Admin

* Manage users
* Manage assets
* Configure departments

### Manager

* View all incidents
* Assign technicians
* Track progress
* View reports

### Technician

* View assigned incidents
* Update status
* Add resolution notes
* Upload evidence

### Staff

* Create incidents
* View submitted incidents

---

## Core Modules

### 1. Authentication & Authorization

Features:

* Login
* JWT authentication
* Role-based access control

Roles:

* ADMIN
* MANAGER
* TECHNICIAN
* STAFF

---

### 2. Asset Management

Asset fields:

* id
* name
* category
* location
* description
* installationDate
* status

Actions:

* Create asset
* Update asset
* Delete asset
* View asset

Examples:

* AC Unit
* Generator
* Swimming Pool Pump
* Elevator

---

### 3. Incident Management

Incident fields:

* id
* title
* description
* priority
* status
* assetId
* createdBy
* assignedTechnician
* createdAt
* updatedAt

Priorities:

* LOW
* MEDIUM
* HIGH
* CRITICAL

Statuses:

* REPORTED
* ASSIGNED
* IN_PROGRESS
* RESOLVED
* CLOSED

Actions:

* Create incident
* Assign technician
* Update status
* Close incident

---

### 4. Technician Assignment

Features:

* Manager assigns technician
* Technician receives notification
* Assignment history maintained

---

### 5. Real-Time Updates

Features:

* Incident status updates
* Assignment updates
* Dashboard refresh

Use WebSocket.

---

### 6. Notifications

Events:

* Incident created
* Technician assigned
* Incident resolved
* Incident escalated

Channels:

* Email
* In-app notifications

---

### 7. Search

Search across:

* Assets
* Incidents
* Technicians

Examples:

* "AC failure"
* "Pool issues"
* "Open incidents"

Use OpenSearch.

---

### 8. Audit History

Track:

* Incident creation
* Assignment changes
* Status changes
* Resolution updates

Audit fields:

* user
* action
* entityType
* entityId
* timestamp

---

### 9. Dashboard

Manager Dashboard:

* Total incidents
* Open incidents
* Closed incidents
* Critical incidents
* Technician workload

Technician Dashboard:

* Assigned incidents
* Pending incidents
* Resolved incidents

---

## Event Flow

Incident Created
→ Notification Generated
→ Manager Assigns Technician
→ Assignment Notification Sent
→ Technician Updates Status
→ Incident Resolved
→ Reporter Notified
→ Incident Indexed For Search

---

## Suggested Tech Stack

Backend:

* Spring Boot
* Spring Security
* Spring Data JPA
* MySQL

Messaging:

* Kafka

Search:

* OpenSearch

Realtime:

* WebSocket

Notifications:

* Spring Mail

Frontend:

* Vue.js

Infrastructure:

* Docker

---

## Future Enhancements

* Preventive maintenance schedules
* SLA monitoring
* Asset health scoring
* Analytics dashboard
* AI-powered issue categorization
* Multi-resort support
