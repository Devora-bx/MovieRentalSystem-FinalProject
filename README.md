#  Movie Rental System

A professional full-stack web application for managing and renting movies, built with **Jakarta Faces (JSF)**, powered by **Apache Tomcat**, and utilizing an **H2 embedded database**. This project demonstrates real-time inventory management, multi-user synchronization, and secure role-based access.

---

## Prerequisites

Before running the project, ensure you have the following installed:

* **Java Development Kit (JDK):** Version 17 or higher.
* **Apache Maven:** Version 3.8 or higher.
* **IDE:** Eclipse IDE for Enterprise Java Developers (recommended).
* **Servlet Container:** Apache Tomcat 10.1 or higher (required for Jakarta EE 10 support).

---

## Key Features

* **Role-Based Access Control:** Distinct interfaces for Administrators and regular Users.
* **Real-Time Synchronization:** AJAX-based auto-refresh (5-second interval) keeps inventory and rental status consistent across all active sessions.
* **Concurrency Handling:** Atomic SQL updates prevent race conditions during simultaneous rentals.
* **Data Integrity:** Protection logic prevents deletion of movies with active rentals.
* **Smart Movie Management:** Upsert logic — adding an existing movie automatically updates its stock instead of creating a duplicate.
* **Enhanced UX:** Auto-disappearing toast notifications, live search filters, and an interactive shopping cart.

---

##  Tech Stack

| Layer | Technology |
|-------|-----------|
| **Backend** | Java 17, Jakarta EE 10 (Faces 4.0, CDI 4.0) |
| **Frontend** | XHTML, CSS3, JavaScript (AJAX) |
| **Database** | H2 Database Engine (File-based Embedded) |
| **Build Tool** | Apache Maven |
| **Server** | Apache Tomcat 10.1+ |

---

##  Installation & Setup

1. Clone the repository to your local machine.
2. Open Eclipse and select **File → Import → Existing Maven Projects**.
3. Right-click the project → **Maven → Update Project** (check "Force Update").
4. Ensure Tomcat 10.1 is configured in the **Servers** view.
5. Right-click the project → **Run As → Run on Server**.
6. The application will be available at `http://localhost:8080/MovieRentalSystem/`

---

## Default Credentials

| Role | Username | Password |
|:-----|:---------|:---------|
| **Administrator** | `admin` | `admin123` |
| **User** | `israel` | `1234` |
| **User** | `dana` | `1234` |
| **User** | `yossi` | `1234` |

---

##  Project Structure

```
MovieRentalSystem/
├── src/main/java/com/movies/
│   ├── beans/
│   │   ├── MovieBean.java          # Core business logic (rentals, inventory, cart)
│   │   ├── loginBean.java          # Authentication & registration
│   │   └── Movie.java              # Movie entity model
│   └── listeners/
│       └── DatabaseSetupListener.java  # Auto DB initialization on startup
│
├── src/main/webapp/
│   ├── login.xhtml                 # Login & authentication page
│   ├── register.xhtml              # User registration page
│   ├── catalog.xhtml               # Movie catalog with search & cart
│   ├── personal_area.xhtml         # User's rental history & returns
│   ├── admin_dashboard.xhtml       # Admin panel (inventory & rentals)
│   ├── successRent.xhtml           # Rental confirmation page
│   ├── init-db.sql                 # Database schema & seed data
│   └── WEB-INF/
│       ├── web.xml                 # Servlet configuration
│       ├── beans.xml               # CDI configuration
│       └── faces-config.xml        # JSF configuration
│
└── pom.xml                         # Maven dependencies & build config
```

---

##  Database

The application uses an **H2 embedded database** that initializes automatically on server startup — no manual setup required.

* **Connection URL:** `jdbc:h2:~/moviesrentaldb;AUTO_SERVER=TRUE`
* **Tables:** `Users`, `Movies`, `Rentals`
* **Initialization:** `DatabaseSetupListener` reads and executes `init-db.sql` on deploy
* **Seed Data:** Uses `MERGE INTO` (upsert) to avoid duplicates on restart





