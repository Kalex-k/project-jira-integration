# Testing Guide

Detailed guide for testing Jira integration functionality.

## Testing Preparation

Before starting testing, ensure that:

1. Application is running and accessible at `http://localhost:8082`
2. All dependencies are running (PostgreSQL, RabbitMQ, Redis)
3. Jira is configured and accessible
4. OAuth application is configured (if testing OAuth)

## Testing Task Creation

### Create Task via REST API

```bash
curl -X POST http://localhost:8082/api/projects/1/tasks \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 100" \
  -d '{
    "name": "Test Task from API",
    "description": "This is a test task created via REST API",
    "status": "TODO",
    "performerUserId": 100,
    "reporterUserId": 100
  }'
```

**Expected Result:**
- HTTP 202 (Accepted) - task accepted for processing
- In response: `{"id": 1, "name": "Test Task from API", "jiraIssueKey": null, ...}`

### Verify in Jira

1. Wait 2-3 seconds (asynchronous processing)
2. Open your project in Jira
3. Task should appear with name "Test Task from API"
4. Issue key will have format: `{PROJECT_KEY}-{NUMBER}` (e.g., PROJ-123)

### Verify in Database

```sql
SELECT id, name, jira_issue_key, status FROM task WHERE name = 'Test Task from API';
-- Should have: jira_issue_key filled (e.g., PROJ-123)
```

### Verify in RabbitMQ

1. Open RabbitMQ Management UI: http://localhost:15672 (guest/guest)
2. Go to queue `jira.task.create.queue`
3. Verify that message is processed

### Verify in Logs

```
Task queued for creation: taskId=1, correlationId=...
Processing CREATE task: taskId=1
Task created in Jira: taskId=1, jiraKey=PROJ-123
```

## Testing Task Update

```bash
curl -X PUT http://localhost:8082/api/projects/1/tasks/1 \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 100" \
  -d '{
    "name": "Updated Task Name",
    "description": "Updated description",
    "status": "IN_PROGRESS",
    "performerUserId": 100,
    "reporterUserId": 100
  }'
```

**Verification:**
- Task is updated in database
- Task is updated in Jira (name, description)
- Status changes in Jira (transition "Start Progress" is executed)

## Testing Status Change

```bash
curl -X PUT http://localhost:8082/api/projects/1/tasks/1/status \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 100" \
  -d '{"status": "DONE"}'
```

**Verification:**
- Status is updated in database: `status = 'DONE'`
- Transition "Done" is executed in Jira
- Task status in Jira changes to "Done"

## Testing Project Synchronization

### Manual Synchronization

```bash
curl -X POST http://localhost:8082/api/jira/sync/project/1
```

**Expected Result:**
```json
{
  "totalTasks": 10,
  "createdTasks": 2,
  "updatedTasks": 7,
  "failedTasks": 1
}
```

### Testing Scenario

1. Create a task directly in Jira (via web interface)
2. Remember issue key (e.g., PROJ-124)
3. Run synchronization
4. Check database: new task should appear with `jira_issue_key = "PROJ-124"`

## Testing Caching

### Check Cache Statistics

```bash
curl http://localhost:8082/api/jira/cache/statistics
```

**Expected Result:**
```json
{
  "totalCachedIssues": 15,
  "totalCachedTransitions": 10,
  "cacheEnabled": true
}
```

### Clear Cache

```bash
# Clear all cache
curl -X DELETE http://localhost:8082/api/jira/cache/clear

# Invalidate cache for specific task
curl -X DELETE http://localhost:8082/api/jira/cache/issue/PROJ-123
```

### Verify Cache Operation

1. **First request (cache miss):**
   ```bash
   curl http://localhost:8082/api/projects/1/tasks/1
   ```
   - In logs: `Issue not found in cache: PROJ-123`
   - Data is loaded from Jira and cached

2. **Second request (cache hit):**
   ```bash
   curl http://localhost:8082/api/projects/1/tasks/1
   ```
   - In logs: `Issue retrieved from cache: PROJ-123`
   - Data is retrieved from cache (faster!)

### Verify Cache in Redis

```bash
# Connect to Redis
docker exec -it redis redis-cli

# View all cache keys
KEYS jira:cache:*

# Get value
GET jira:cache:issue:PROJ-123

# Check TTL
TTL jira:cache:issue:PROJ-123
```

## Testing OAuth Flow

### Initiate OAuth Authorization

1. Open in browser:
   ```
   http://localhost:8082/api/jira/oauth/authorize?userId=100
   ```

2. You will be redirected to Jira authorization page
3. Log in to Jira and grant access to the application
4. You will be redirected back to the application
5. Token will be automatically saved to database

### Check OAuth Status

```bash
curl http://localhost:8082/api/jira/oauth/status?userId=100
```

**Expected Result:**
```json
{
  "authorized": true,
  "expiresAt": "2024-01-15T12:00:00"
}
```

### Testing with OAuth Token

After creating OAuth token, operations will be performed on behalf of the user:

```bash
# Create task with OAuth token
curl -X POST http://localhost:8082/api/projects/1/tasks \
  -H "Content-Type: application/json" \
  -H "X-User-Id: 100" \
  -d '{
    "name": "Task with OAuth",
    "description": "Created using OAuth token",
    "status": "TODO",
    "performerUserId": 100,
    "reporterUserId": 100
  }'
```

**Verification in logs:**
```
Task created as user via OAuth: PROJ-123
```

If OAuth token is not available, system automatically uses System Client:
```
OAuth failed for user 100: No token. Falling back to system client.
Task created as system: PROJ-124
```

## Testing Metrics

### View Metrics via Actuator

```bash
# All metrics
curl http://localhost:8082/actuator/metrics

# Jira metrics
curl http://localhost:8082/actuator/prometheus | grep jira
```

### Key Metrics

**Created tasks count:**
```bash
curl http://localhost:8082/actuator/prometheus | grep jira_tasks_created_total
```

**Updated tasks count:**
```bash
curl http://localhost:8082/actuator/prometheus | grep jira_tasks_updated_total
```

**API request execution time:**
```bash
curl http://localhost:8082/actuator/prometheus | grep jira_api_requests_duration
```

**Cache hits/misses:**
```bash
curl http://localhost:8082/actuator/prometheus | grep jira_cache
```

**OAuth fallback:**
```bash
curl http://localhost:8082/actuator/prometheus | grep jira_oauth_fallback
```

## Testing WebSocket

**Note:** WebSocket testing is not mandatory. WebSocket functionality is implemented but has not been thoroughly tested, so there may be issues. WebSocket is not required for core Jira integration functionality.

### Create Test HTML Page

Create file `websocket-test.html`:

```html
<!DOCTYPE html>
<html>
<head>
    <title>Jira WebSocket Test</title>
    <script src="https://cdn.jsdelivr.net/npm/sockjs-client@1/dist/sockjs.min.js"></script>
    <script src="https://cdn.jsdelivr.net/npm/stompjs@2/lib/stomp.min.js"></script>
</head>
<body>
    <h1>Jira WebSocket Test</h1>
    <div id="status">Disconnected</div>
    <div id="messages"></div>
    
    <script>
        const socket = new SockJS('http://localhost:8082/ws/jira');
        const stompClient = Stomp.over(socket);
        
        stompClient.connect({}, function(frame) {
            document.getElementById('status').textContent = 'Connected: ' + frame;
            console.log('Connected: ' + frame);
            
            // Subscribe to task updates
            stompClient.subscribe('/topic/jira/tasks', function(message) {
                const data = JSON.parse(message.body);
                addMessage('Task Update', data);
            });
            
            // Subscribe to status changes
            stompClient.subscribe('/topic/jira/status', function(message) {
                const data = JSON.parse(message.body);
                addMessage('Status Changed', data);
            });
            
            // Subscribe to synchronization
            stompClient.subscribe('/topic/jira/sync', function(message) {
                const data = JSON.parse(message.body);
                addMessage('Sync Update', data);
            });
        });
        
        function addMessage(title, data) {
            const messagesDiv = document.getElementById('messages');
            const messageDiv = document.createElement('div');
            messageDiv.style.border = '1px solid #ccc';
            messageDiv.style.padding = '10px';
            messageDiv.style.margin = '5px';
            messageDiv.innerHTML = `
                <strong>${title}</strong><br>
                <pre>${JSON.stringify(data, null, 2)}</pre>
            `;
            messagesDiv.appendChild(messageDiv);
        }
    </script>
</body>
</html>
```

### Test WebSocket

1. Open `websocket-test.html` in browser
2. Create/update task via REST API
3. WebSocket messages should appear in browser in real-time

## Automated Tests

### Run Unit Tests

```bash
./gradlew test
```

### Run with Coverage

```bash
./gradlew test jacocoTestReport
```

Report will be available at `build/reports/jacoco/test/html/index.html`

### Run Integration Tests

Integration tests use Testcontainers for automatic dependency startup:

```bash
./gradlew test --tests "*IntegrationTest"
```

## Debugging

### View Logs

Set logging level in `application.yaml`:

```yaml
logging:
  level:
    com.jira.integration.integration.jira: DEBUG
    org.springframework.amqp: DEBUG
    org.springframework.web.socket: DEBUG
```

### Check RabbitMQ

1. Open RabbitMQ Management UI: http://localhost:15672 (guest/guest)
2. Check queues:
   - `jira.task.create.queue`
   - `jira.task.update.queue`
   - `jira.task.delete.queue`
   - `jira.task.sync.queue`
3. Check Dead Letter Queues (if there are errors)

### Check Redis

```bash
# Connect to Redis
docker exec -it redis redis-cli

# View cache keys
KEYS jira:cache:*

# View OAuth state keys
KEYS jira:oauth:state:*
```

---

**See also:**
- [Setup Guide](SETUP_GUIDE.md)
- [API Documentation](API_GUIDE.md)
