# DevConnect API (Lab 01 — Group B)

Spring Boot REST API for the **Developer** and **Project** modules using DTOs at the API boundary, layered service/mapping logic, and Spring Data JPA repositories.

## Group
- **Group**: Group B (`DevConnectGroupB`)

## Setup & Database Instructions
1. Ensure PostgreSQL is running locally on port `5432`.
2. Create the database and user (or point to your local PostgreSQL instance):
   ```sql
   CREATE DATABASE "devconnectB";
   CREATE USER devconnect_b WITH PASSWORD '<your-password>';
   GRANT ALL PRIVILEGES ON DATABASE "devconnectB" TO devconnect_b;
   ```
3. Set environment variables before running (no credentials are committed to `application.properties`):
   - `DB_URL` (optional, defaults to `jdbc:postgresql://localhost:5432/devconnectB`)
   - `DB_USERNAME` (optional, defaults to `devconnect_b`)
   - `DB_PASSWORD` (required for your local PostgreSQL user)
4. Start the application:
   ```bash
   ./mvnw spring-boot:run
   ```

## Endpoints

### Developer Module (`/api/v1/developers`)
| Method | Path | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/developers` | Create a developer | `201 Created`, `409 Conflict`, `404 Not Found` (unknown skill ID) |
| `GET` | `/api/v1/developers` | List all developers | `200 OK`, `204 No Content` |
| `GET` | `/api/v1/developers/{id}` | Retrieve developer by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/developers/{id}` | Full update of developer | `200 OK`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/developers/{id}` | Partial update of developer | `200 OK`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/developers/search?skill=...` | Search developers by skill name (case-insensitive) | `200 OK`, `204 No Content` |
| `GET` | `/api/v1/developers/{id}/projects` | List projects owned by or including developer | `200 OK`, `204 No Content`, `404 Not Found` |

### Project Module (`/api/v1/projects`)
| Method | Path | Description | Status Codes |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/projects` | Create a project | `201 Created`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects` | List all projects | `200 OK`, `204 No Content` |
| `GET` | `/api/v1/projects/{id}` | Retrieve project by ID | `200 OK`, `404 Not Found` |
| `PUT` | `/api/v1/projects/{id}` | Full update of project | `200 OK`, `400 Bad Request`, `404 Not Found`, `409 Conflict` |
| `PATCH` | `/api/v1/projects/{id}` | Partial update of project | `200 OK`, `404 Not Found`, `409 Conflict` |
| `GET` | `/api/v1/projects/search?skill=...` | Search projects by owner/member skill name | `200 OK`, `204 No Content` |
| `GET` | `/api/v1/projects/developer/{developerId}` | List projects for a developer ID | `200 OK`, `204 No Content`, `404 Not Found` |

## Request & Response DTO Contracts
- **Developer Request DTOs** (`CreateDeveloperRequestDTO`, `UpdateDeveloperRequestDTO`, `PatchDeveloperRequestDTO`):
  - Fields: `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `gitHubUrl`, `linkedInUrl`, `skillIds` (`List<Long>`).
  - Server-managed fields (`developerId`, `createdAt`, `updatedAt`) are excluded.
- **Developer Response DTO** (`DeveloperResponseDTO`):
  - Fields: `id`, `name`, `email`, `phoneNumber`, `bio`, `city`, `yearsOfExperience`, `githubUrl`, `linkedinUrl`, `skills` (`List<String>`), `createdAt`, `updatedAt`.
- **Project Request DTOs** (`CreateProjectRequestDTO`, `UpdateProjectRequestDTO`, `PatchProjectRequestDTO`):
  - Fields: `title`, `description`, `status` (`OPEN`, `IN_PROGRESS`, `COMPLETED`, `CANCELLED`), `ownerId` (`Long`), `members` (`List<ProjectMemberRequestDTO>` with `developerId` and `memberRole`: `OWNER`, `ADMIN`, `MENTOR`, `CONTRIBUTOR`).
  - Server-managed fields (`projectId`, `createdAt`, `updatedAt`) are excluded.
- **Project Response DTO** (`ProjectResponseDTO`):
  - Fields: `id`, `title`, `description`, `status`, `ownerId`, `ownerName`, `members` (`List<ProjectMemberSummaryDTO>` with `developerId`, `developerName`, `memberRole`, `joinedAt`), `createdAt`, `updatedAt`.
- **PATCH Null/Omitted Handling**:
  - For both `PATCH /api/v1/developers/{id}` and `PATCH /api/v1/projects/{id}`, omitted fields and explicit `null` values leave the existing stored field unchanged. Non-null fields overwrite the existing value.

## Verification & Checks
- Unit tests (`DeveloperServiceImplTest`, `ProjectServiceImplTest`) cover creation, duplicate conflict handling, `PUT` vs `PATCH` field preservation, and missing-entity behavior.
- See `postman_collection.json` for the API request checklist covering create, retrieve, list, `PUT`, `PATCH`, skill search (matching/non-matching), projects-by-developer, unknown IDs, and duplicate conflicts.
- **Note**: Live PostgreSQL + Postman end-to-end checks should be executed locally once your PostgreSQL instance is running with `DB_PASSWORD` configured.
