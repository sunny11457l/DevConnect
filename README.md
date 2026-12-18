# DevConnect API — Group C (Lab 01)

- **Student Name:** Ashritha Reddy
- **Roll Number:** 25BCS10407
- **Group:** Group C
- **Official Starter Repository:** https://github.com/ayushsharmasst/DevConnectGroupC

A Spring Boot REST API for **DevConnect** (Group C), providing complete CRUD, full (`PUT`) and partial (`PATCH`) updates, skill-based searches, and developer-to-project relationship queries across both the Developer and Project modules.

## Technology Stack

- **Java:** 17 (`17.0.12`, configured in `pom.xml`)
- **Spring Boot:** 4.1.2 (`spring-boot-starter-webmvc`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`)
- **ORM / Persistence:** Hibernate ORM / Spring Data JPA
- **Database:** PostgreSQL
- **Build Tool:** Apache Maven (Maven Wrapper `./mvnw` included)

## Prerequisites

- JDK 17 or higher
- PostgreSQL 14+ running locally on port `5432`
- `curl` or Postman for testing endpoints

## Database Setup

Create the PostgreSQL role and database expected by Group C's default configuration:

```sql
CREATE ROLE devconnect_c WITH LOGIN PASSWORD 'your_password';
CREATE DATABASE devconnectc OWNER devconnect_c;
```

Credentials are intentionally **not** hardcoded in `src/main/resources/application.properties`. Supply your local PostgreSQL password via either method:

1. **Environment variables (recommended):**
   ```bash
   export DB_URL=jdbc:postgresql://localhost:5432/devconnectc
   export DB_USERNAME=devconnect_c
   export DB_PASSWORD=your_password
   ```
2. **Local properties file (gitignored):**
   Copy `src/main/resources/application-local.properties.example` to `src/main/resources/application-local.properties` and set your local PostgreSQL password.

Hibernate uses `spring.jpa.hibernate.ddl-auto=update`, automatically managing the tables (`developers`, `skills`, `developer_skills`, `projects`, `project_tech_stack`, `project_members`).

## Running the Application

```bash
# Run tests
DB_PASSWORD=your_password ./mvnw test

# Start the application on port 8080 (override with SERVER_PORT if needed)
DB_PASSWORD=your_password ./mvnw spring-boot:run
```

Verify the service is running:
- `GET http://localhost:8080/health`
- `GET http://localhost:8080/api/v1/status`

---

## Entity Relationships

- **Developer ↔ Skill (`@ManyToMany`)**: Joined via `developer_skills(developer_id, skill_id)`. Skills are matched case-insensitively in `skills` or created automatically with category `"General"`.
- **Project → Developer (`@ManyToOne`)**: Each project has a `projectOwner` (`owner_id` foreign key to `developers.id`).
- **Project ↔ Skill (`@ManyToMany`)**: Project `techStack` joined via `project_tech_stack(project_id, skill_id)`.
- **Project ↔ Developer via `ProjectMember` (`@OneToMany` / `@ManyToOne`)**: Stored in `project_members` with a unique constraint on `(developer_id, project_id)` and `ProjectMemberRole` (`ADMIN`, `MENTOR`, `MEMBER`).
- **`GET /api/v1/projects/developer/{developerId}`** retrieves projects where the developer is either `projectOwner` or a `ProjectMember`, using a `DISTINCT` `LEFT JOIN`.

---

## Developer API (`/api/v1/developers`)

| Method | Endpoint | Description | Success Status | Error Statuses |
|---|---|---|---|---|
| `POST` | `/api/v1/developers` | Create a new developer | `201 Created` | `400`, `409 Conflict` |
| `GET` | `/api/v1/developers` | Retrieve all developers | `200 OK` | — |
| `GET` | `/api/v1/developers/{id}` | Retrieve a developer by ID | `200 OK` | `404 Not Found` |
| `PUT` | `/api/v1/developers/{id}` | Full update of a developer | `200 OK` | `400`, `404`, `409` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of a developer | `200 OK` | `400`, `404`, `409` |
| `GET` | `/api/v1/developers/search?skill={skill}` | Search developers by skill (case-insensitive) | `200 OK` | — |

### Developer DTOs

- **Create (`CreateDeveloperRequest`) / Full Update (`UpdateDeveloperRequest`)**:
  - `name` *(String, required)*
  - `email` *(String, required, unique)*
  - `phoneNumber` *(String, required, unique; e.g. `+91-9876543230`)*
  - `bio` *(String, required)*
  - `city` *(String, optional)*
  - `yearsOfExperience` *(Double, optional/recommended)*
  - `githubUrl` *(String, optional)*
  - `linkedInUrl` *(String, optional)*
  - `skills` *(List\<String\>, optional)*
- **Partial Update (`PatchDeveloperRequest`)**:
  - Same editable fields, all optional. Omitted or `null` fields remain unchanged; use `PUT` to clear optional fields or perform a full replacement.
- **Response (`DeveloperResponse`)**:
  - `id`, `name`, `email`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` *(sorted `List<String>`)*, `createdAt`, `updatedAt`.
  - Server-managed fields (`id`, `createdAt`, `updatedAt`) are not writable by clients, and `phoneNumber` and raw entity graphs are not exposed.

### Example Developer Request & Response

**`POST /api/v1/developers`**
```json
{
  "name": "Kabir Joshi",
  "email": "kabir.c@example.com",
  "phoneNumber": "+91-9876543230",
  "bio": "Microservices developer",
  "city": "Mumbai",
  "yearsOfExperience": 3.5,
  "githubUrl": "https://github.com/kabir-c",
  "linkedInUrl": "https://linkedin.com/in/kabir-c",
  "skills": ["Java", "Spring Boot", "PostgreSQL"]
}
```

**Response (`201 Created`)**
```json
{
  "id": 1,
  "name": "Kabir Joshi",
  "email": "kabir.c@example.com",
  "bio": "Microservices developer",
  "city": "Mumbai",
  "yearsOfExperience": 3.5,
  "githubUrl": "https://github.com/kabir-c",
  "linkedinUrl": "https://linkedin.com/in/kabir-c",
  "skills": ["Java", "PostgreSQL", "Spring Boot"],
  "createdAt": "2026-12-16T00:26:31.502",
  "updatedAt": "2026-12-16T00:26:31.502"
}
```

---

## Project API (`/api/v1/projects`)

| Method | Endpoint | Description | Success Status | Error Statuses |
|---|---|---|---|---|
| `POST` | `/api/v1/projects` | Create a new project | `201 Created` | `400`, `404`, `409` |
| `GET` | `/api/v1/projects` | Retrieve all projects | `200 OK` | — |
| `GET` | `/api/v1/projects/{projectId}` | Retrieve a project by ID | `200 OK` | `404 Not Found` |
| `PUT` | `/api/v1/projects/{projectId}` | Full update of a project | `200 OK` | `400`, `404`, `409` |
| `PATCH` | `/api/v1/projects/{projectId}` | Partial update of a project | `200 OK` | `400`, `404`, `409` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Search projects by skill in `techStack` (case-insensitive) | `200 OK` | — |
| `GET` | `/api/v1/projects/developer/{developerId}` | Retrieve projects owned by or involving a developer | `200 OK` | `404 Not Found` |

### Project DTOs

- **Create (`CreateProjectRequest`) / Full Update (`UpdateProjectRequest`)**:
  - `projectTitle` *(String, required; unique per owner)*
  - `projectDescription` *(String, required)*
  - `projectOwnerId` *(Long, required; must reference an existing developer)*
  - `gitHubUrl` *(String, optional; unique when provided)*
  - `techStack` *(List\<String\>, optional)*
  - `memberIds` *(List\<Long\>, optional; each ID must reference an existing developer)*
- **Partial Update (`PatchProjectRequest`)**:
  - All fields optional; omitted or `null` fields remain unchanged.
- **Response (`ProjectResponse`)**:
  - `projectId`, `projectTitle`, `projectDescription`, `gitHubUrl`, `projectOwnerId`, `projectOwnerName`, `techStack` *(sorted `List<String>`)*, `memberIds` *(sorted `List<Long>`)*, `projectCreatedAt`.

### Example Project Request & Response

**`POST /api/v1/projects`**
```json
{
  "projectTitle": "SkillBridge",
  "projectDescription": "Skill-based project matching service",
  "projectOwnerId": 1,
  "gitHubUrl": "https://github.com/skillbridge/api-c",
  "techStack": ["Java", "Spring Boot"],
  "memberIds": [2]
}
```

**Response (`201 Created`)**
```json
{
  "projectId": 1,
  "projectTitle": "SkillBridge",
  "projectDescription": "Skill-based project matching service",
  "gitHubUrl": "https://github.com/skillbridge/api-c",
  "projectOwnerId": 1,
  "projectOwnerName": "Kabir Joshi",
  "techStack": ["Java", "Spring Boot"],
  "memberIds": [2],
  "projectCreatedAt": "2026-12-16T00:26:33.219"
}
```

---

## Skill Search Behavior

- **Developers:** `GET /api/v1/developers/search?skill=docker` executes `SELECT DISTINCT d FROM Developer d JOIN d.skills s WHERE LOWER(s.name) = LOWER(:skill)`.
- **Projects:** `GET /api/v1/projects/search?skill=kafka` executes `SELECT DISTINCT p FROM Project p JOIN p.techStack s WHERE LOWER(s.name) = LOWER(:skill)`.
- Both return `200 OK` with `[]` when no matching records exist.

## Testing & Verification

Import `postman/DevConnect-GroupC.postman_collection.json` into Postman, or test with `curl`.

Verified end-to-end against local PostgreSQL (`devconnectc`):
- Spring Boot context test (`./mvnw test`) passed.
- Full Developer CRUD (`POST`, `GET`, `GET /{id}`, `PUT`, `PATCH`, `GET /search`) verified, including `404` on unknown IDs, `409` on duplicate email/phone, `200 []` on nonmatching skills, and untouched omitted fields on `PATCH`.
- Full Project CRUD (`POST`, `GET`, `GET /{projectId}`, `PUT`, `PATCH`, `GET /search`, `GET /developer/{developerId}`) verified, including `404` on nonexistent project/owner/member IDs and `409` on duplicate title-per-owner and duplicate GitHub URL.
- Application stop/restart persistence and `application-local.properties` override verified directly against PostgreSQL.

## Scope Notes & Limitations

- Following Lab 01 (Lecture 6 DTO scope), authentication, pagination, DELETE endpoints, and a global exception handler are intentionally omitted; errors return clean HTTP statuses via `ResponseStatusException`.
- Auto-created skills default to category `"General"`.
