# DevConnect API (Lab 01 - Group A)

Spring Boot REST API for the **DevConnect** Developer and Project modules (`com.devconnect.DevConnect`), using request/response DTO boundaries, service-layer mapping, and JPA/JPQL queries backed by PostgreSQL.

## Group & Project Structure

- **Group**: Group A (`DevConnect-2`)
- **Packages**:
  - `controller`: `DeveloperController`, `ProjectController`, `SkillController`, `HealthController`
  - `dto`: `developer`, `project`, `skill`, and `ErrorResponseDTO`
  - `mapper`: `DeveloperMapper`, `ProjectMapper`
  - `service` / `service.Impl`: `DeveloperService`, `ProjectService`, `SkillService`
  - `repository`: `DeveloperRepository`, `ProjectRepository`, `SkillRepository`, `ProjectMemberRepository`
  - `model`: `Developer`, `Project`, `Skill`, `ProjectMember`, `ProjectMemberRole`
  - `exception`: `ResourceNotFoundException`, `DuplicateResourceException`, `BadRequestException`, `GlobalExceptionHandler`
  - `config`: `SkillDataInitializer` (seeds initial skills if `skills` table is empty on startup)

## Setup & Database Configuration

1. **PostgreSQL Setup**:
   Create a PostgreSQL database and user locally (default URL expected: `jdbc:postgresql://localhost:5432/devconnecta`, username: `devconnect_a`):
   ```sql
   CREATE USER devconnect_a WITH PASSWORD 'your_local_password';
   CREATE DATABASE devconnecta OWNER devconnect_a;
   ```
2. **Configure Credentials Locally (Do Not Commit Secrets)**:
   Provide credentials via environment variables or a gitignored `application-local.properties` / `.env` file:
   - Environment variables:
     - `DB_URL` (optional, defaults to `jdbc:postgresql://localhost:5432/devconnecta`)
     - `DB_USERNAME` (optional, defaults to `devconnect_a`)
     - `DB_PASSWORD` (required)
   - Or create `src/main/resources/application-local.properties` (already in `.gitignore`):
     ```properties
     spring.datasource.password=your_local_password
     ```
3. **Run the Application**:
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```
   On startup, `SkillDataInitializer` seeds 6 starter skills (`Java`, `Spring Boot`, `PostgreSQL`, `React`, `Docker`, `Python`) if the `skills` table is empty.

## Endpoints

### Skills (`/api/v1/skills`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `GET` | `/api/v1/skills` | List all skills | `200 OK` |
| `GET` | `/api/v1/skills/{id}` | Retrieve skill by ID | `200 OK`, `404 Not Found` |
| `POST` | `/api/v1/skills` | Create a new skill | `201 Created`, `409 Conflict` |

### Developers (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/developers` | Create developer | `201 Created`, `400 Bad Request`, `404 Not Found` (unknown skillId), `409 Conflict` (duplicate email/phone) |
| `GET` | `/api/v1/developers` | List all developers | `200 OK` |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/developers/search?skill={skill}&name={name}&count={count}` | Skill-based search (`name` optional, `count` defaults to `10`) | `200 OK`, `400 Bad Request` |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |

### Projects (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
|---|---|---|---|
| `POST` | `/api/v1/projects` | Create project | `201 Created`, `400 Bad Request`, `404 Not Found` (unknown owner/skill/member), `409 Conflict` (duplicate title for owner or duplicate member) |
| `GET` | `/api/v1/projects` | List all projects | `200 OK` |
| `GET` | `/api/v1/projects/{id}` | Retrieve project by ID | `200 OK`, `404 Not Found` |
| `GET` | `/api/v1/projects/search?skill={skill}` | Search projects by tech stack skill | `200 OK`, `400 Bad Request` |
| `GET` | `/api/v1/projects/developers/{id}` | List projects owned by or enrolled in by developer `{id}` | `200 OK`, `404 Not Found` (unknown developer ID) |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |

## DTO Contracts & PUT vs. PATCH Behavior

- **Server-Controlled Fields**: `id` (`developerId` / `projectId`), `createdAt`, `updatedAt`, and member `joinedAt` are excluded from request DTOs and managed by the server.
- **Related Records**: Requests accept `ownerId`, `skillIds` / `techStackSkillIds`, and `members` (`developerId` + `role`), which are resolved via JPA repositories before persisting. Responses use flat skill name lists and bounded summary DTOs (`DeveloperSummaryDTO`, `ProjectMemberResponseDTO`) with no recursive entity graphs.
- **Developer DTOs**:
  - `CreateDeveloperRequestDTO` / `UpdateDeveloperRequestDTO` (PUT): `name`, `email`, `phoneNumber`, `bio`, `yearsOfExperience` (required on create), `githubUrl`, `linkedInUrl`, `skillIds`. In PUT, omitted nullable fields (`githubUrl`, `linkedInUrl`, `yearsOfExperience`, `skillIds`) are cleared/reset.
  - `PatchDeveloperRequestDTO` (PATCH): All fields optional. Omitted fields remain unchanged. Explicit `null` clears nullable fields (`githubUrl`, `linkedInUrl`, `yearsOfExperience`, `skillIds` -> empty list) and returns `400 Bad Request` for required non-null fields (`name`, `email`, `phoneNumber`, `bio`).
  - `DeveloperResponseDTO`: `id`, `name`, `email`, `bio`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills`, `activeProjectCount`, `createdAt`, `updatedAt`.
- **Project DTOs**:
  - `CreateProjectRequestDTO` / `UpdateProjectRequestDTO` (PUT): `projectTitle`, `description`, `ownerId`, `githubUrl`, `techStackSkillIds`, `members` (`developerId`, `role` from `OWNER | ADMIN | MENTOR | CONTRIBUTOR`). In PUT, omitted nullable fields/collections (`githubUrl`, `techStackSkillIds`, `members`) are cleared.
  - `PatchProjectRequestDTO` (PATCH): All fields optional. Omitted fields remain unchanged. Explicit `null` clears nullable fields (`githubUrl`, `techStackSkillIds`, `members`) and returns `400 Bad Request` for required fields (`projectTitle`, `description`, `ownerId`).
  - `ProjectResponseDTO`: `id`, `projectTitle`, `description`, `githubUrl`, `owner` (`DeveloperSummaryDTO`), `techStack`, `members` (`List<ProjectMemberResponseDTO>`), `createdAt`.

## Verification & Postman Collection

- Import `postman/DevConnect.postman_collection.json` into Postman to run the full end-to-end checklist (skills, developer CRUD/search/conflict/404, project CRUD/search/by-developer/conflict/404).
- `mvn test` covers the same checklist against an in-memory database (`LabFlowIntegrationTest`): create, list, retrieve, full update, partial update with untouched fields left unchanged, matching and non-matching skill search, projects by developer, unknown IDs (`404`), duplicate email/title (`409`), and a repository read that confirms the patched project is stored.
- Other automated tests: `DeveloperControllerTest`, `ProjectControllerTest`, `DeveloperServiceImplTest`, `ProjectServiceImplTest`, `SkillServiceImplTest`, `DevConnectApplicationTests`.

### Incomplete

Live PostgreSQL restart persistence is not confirmed on this machine. PostgreSQL is installed, but neither `devconnect_a` nor `postgres` accepted the starter password. Put the real password in gitignored `src/main/resources/application-local.properties` (or `DB_PASSWORD`), start the app, run the Postman collection, restart the app, and GET the same developer and project ids. The GitHub submission repository and the course form are also still outstanding: this folder is not a git repository.
# DevConnect
