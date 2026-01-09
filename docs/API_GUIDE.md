# API Documentation

Complete description of all REST API endpoints for working with Jira integration.

## Base URL

All API endpoints are available at: `http://localhost:8082`

## Authentication

Most operations require the `X-User-Id` header with user ID:

```http
X-User-Id: 100
```

## Task Operations Endpoints

### Create Task

Creates a new task in the system and automatically creates it in Jira.

**Endpoint:** `POST /api/projects/{projectId}/tasks`

**Headers:**
- `Content-Type: application/json`
- `X-User-Id: {userId}`

**Request Body:**
```json
{
  "name": "Test Task from API",
  "description": "This is a test task created via REST API",
  "status": "TODO",
  "performerUserId": 100,
  "reporterUserId": 100
}
```

**Response:** `202 Accepted`
```json
{
  "id": 1,
  "name": "Test Task from API",
  "description": "This is a test task created via REST API",
  "status": "TODO",
  "jiraIssueKey": null,
  "performerUserId": 100,
  "reporterUserId": 100
}
```

**Note:** Task is created asynchronously. `jiraIssueKey` will be filled after processing the message from RabbitMQ (usually within 2-3 seconds).

### Get Task List

**Endpoint:** `GET /api/projects/{projectId}/tasks`

**Query Parameters:**
- `status` (optional) - filter by status (TODO, IN_PROGRESS, REVIEW, TESTING, DONE, CANCELLED)
- `performerUserId` (optional) - filter by performer

**Example:**
```bash
curl http://localhost:8082/api/projects/1/tasks?status=IN_PROGRESS&performerUserId=100
```

**Response:** `200 OK`
```json
[
  {
    "id": 1,
    "name": "Task 1",
    "status": "IN_PROGRESS",
    "jiraIssueKey": "PROJ-123"
  }
]
```

### Get Task by ID

**Endpoint:** `GET /api/projects/{projectId}/tasks/{taskId}`

**Response:** `200 OK`
```json
{
  "id": 1,
  "name": "Test Task",
  "description": "Description",
  "status": "TODO",
  "jiraIssueKey": "PROJ-123",
  "jiraIssueId": "123"
}
```

### Update Task

Updates task in the system and synchronizes changes with Jira.

**Endpoint:** `PUT /api/projects/{projectId}/tasks/{taskId}`

**Headers:**
- `Content-Type: application/json`
- `X-User-Id: {userId}`

**Request Body:**
```json
{
  "name": "Updated Task Name",
  "description": "Updated description",
  "status": "IN_PROGRESS",
  "performerUserId": 100,
  "reporterUserId": 100
}
```

**Response:** `200 OK`
```json
{
  "id": 1,
  "name": "Updated Task Name",
  "status": "IN_PROGRESS",
  "jiraIssueKey": "PROJ-123"
}
```

### Delete Task

Deletes task from the system and from Jira.

**Endpoint:** `DELETE /api/projects/{projectId}/tasks/{taskId}`

**Headers:**
- `X-User-Id: {userId}`

**Response:** `204 No Content`

### Change Task Status

Changes task status and executes corresponding transition in Jira.

**Endpoint:** `PUT /api/projects/{projectId}/tasks/{taskId}/status`

**Headers:**
- `Content-Type: application/json`
- `X-User-Id: {userId}`

**Request Body:**
```json
{
  "status": "DONE"
}
```

**Response:** `200 OK`
```json
{
  "id": 1,
  "status": "DONE",
  "jiraIssueKey": "PROJ-123"
}
```

## Synchronization Endpoints

### Sync Project

Synchronizes tasks from Jira to the system (Jira → System).

**Endpoint:** `POST /api/jira/sync/project/{projectId}`

**Response:** `200 OK`
```json
{
  "totalTasks": 10,
  "createdTasks": 2,
  "updatedTasks": 7,
  "failedTasks": 1
}
```

**Note:** Synchronization is performed asynchronously. Result is returned after completion.

### Integration Status

Gets general information about integration state.

**Endpoint:** `GET /api/jira/sync/status`

**Response:** `200 OK`
```json
{
  "systemClientAvailable": true,
  "activeOAuthTokens": 5,
  "unsyncedTasks": 0
}
```

### Jira Health Check

Checks Jira availability and System Client.

**Endpoint:** `GET /api/jira/sync/health`

**Response:** `200 OK`
```json
{
  "healthy": true,
  "message": "Jira is available",
  "jiraAvailable": true,
  "systemClientAvailable": true
}
```

## Cache Management Endpoints

### Cache Statistics

Gets cache usage statistics.

**Endpoint:** `GET /api/jira/cache/statistics`

**Response:** `200 OK`
```json
{
  "totalCachedIssues": 15,
  "totalCachedTransitions": 10,
  "cacheEnabled": true
}
```

### Clear All Cache

Clears all Jira data cache.

**Endpoint:** `DELETE /api/jira/cache/clear`

**Response:** `200 OK`
```json
{
  "message": "Cache cleared successfully"
}
```

### Invalidate Task Cache

Removes specific task from cache.

**Endpoint:** `DELETE /api/jira/cache/issue/{issueKey}`

**Example:**
```bash
curl -X DELETE http://localhost:8082/api/jira/cache/issue/PROJ-123
```

**Response:** `200 OK`
```json
{
  "message": "Cache invalidated for issue PROJ-123"
}
```

## OAuth Endpoints

### Initiate OAuth Authorization

Starts OAuth authorization process for a user.

**Endpoint:** `GET /api/jira/oauth/authorize?userId={userId}`

**Example:**
```
http://localhost:8082/api/jira/oauth/authorize?userId=100
```

**Response:** `302 Redirect` - redirect to Jira authorization page

**Note:** After successful authorization, user will be redirected back to callback URL, and token will be automatically saved.

### OAuth Status for User

Checks OAuth authorization status for a user.

**Endpoint:** `GET /api/jira/oauth/status?userId={userId}`

**Response:** `200 OK`
```json
{
  "authorized": true,
  "expiresAt": "2024-01-15T12:00:00"
}
```

Or if user is not authorized:
```json
{
  "authorized": false,
  "expiresAt": null
}
```

### Disconnect OAuth

Disconnects OAuth authorization for a user (removes token).

**Endpoint:** `DELETE /api/jira/oauth/disconnect?userId={userId}`

**Response:** `200 OK`
```json
{
  "message": "OAuth disconnected successfully"
}
```

## Response Codes

- `200 OK` - Successful request
- `202 Accepted` - Request accepted for processing (asynchronous operation)
- `204 No Content` - Successful deletion
- `302 Found` - Redirect (OAuth)
- `400 Bad Request` - Invalid request
- `401 Unauthorized` - Authorization required
- `404 Not Found` - Resource not found
- `500 Internal Server Error` - Internal server error

## Swagger UI

Interactive API documentation is available via Swagger UI:

```
http://localhost:8082/swagger-ui.html
```

## Usage Examples

### Complete Task Lifecycle

```bash
# 1. Create task
curl -X POST http://localhost:8082/api/projects/1/tasks \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 100" \
  -d '{
    "name": "New Task",
    "description": "Description",
    "status": "TODO",
    "performerUserId": 100,
    "reporterUserId": 100
  }'

# 2. Get task (after processing)
curl http://localhost:8082/api/projects/1/tasks/1

# 3. Update task
curl -X PUT http://localhost:8082/api/projects/1/tasks/1 \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 100" \
  -d '{
    "name": "Updated Task",
    "status": "IN_PROGRESS"
  }'

# 4. Change status
curl -X PUT http://localhost:8082/api/projects/1/tasks/1/status \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 100" \
  -d '{"status": "DONE"}'

# 5. Delete task
curl -X DELETE http://localhost:8082/api/projects/1/tasks/1 \
  -H "X-User-Id: 100"
```

---

**See also:**
- [Setup Guide](SETUP_GUIDE.md)
- [Testing Guide](TESTING_GUIDE.md)
