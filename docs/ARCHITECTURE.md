# Jira Integration Architecture

Detailed description of the Jira integration system architecture.

## Overall Architecture

```
┌─────────────────────────────────────────────────────────┐
│              Internal System (Jira Integration)          │
│                                                          │
│  ┌──────────────┐      ┌──────────────┐                │
│  │  REST API    │─────▶│  Task Entity │                │
│  │  (Controller)│      │   (Database)  │                │
│  └──────┬───────┘      └──────┬───────┘                │
│         │                     │                          │
│         ▼                     ▼                          │
│  ┌──────────────┐      ┌──────────────┐                │
│  │ RabbitMQ     │      │   Redis      │                │
│  │ Queue        │      │   Cache      │                │
│  └──────┬───────┘      └──────┬───────┘                │
│         │                     │                          │
│         ▼                     ▼                          │
│  ┌──────────────┐      ┌──────────────┐                │
│  │ Consumer     │      │ Jira         │                │
│  │              │      │ Integration  │                │
│  └──────┬───────┘      │ Service      │                │
│         │              └──────┬───────┘                │
│         │                     │                          │
│         └──────────┬──────────┘                          │
│                    ▼                                      │
│         ┌─────────────────────┐                          │
│         │  Jira API Clients   │                          │
│         │  - OAuth Client     │                          │
│         │  - System Client    │                          │
│         └──────────┬──────────┘                          │
└────────────────────┼────────────────────────────────────┘
                     │
                     ▼
         ┌─────────────────────┐
         │   Jira Cloud/Server  │
         │   (External API)    │
         └─────────────────────┘
```

## System Components

### 1. REST API Layer (Controllers)

**Purpose:** Handle HTTP requests from clients

**Components:**
- `TaskController` - task operations
- `JiraOAuthController` - OAuth authorization
- `JiraCacheController` - cache management
- `JiraSyncController` - synchronization

**Features:**
- Asynchronous processing via RabbitMQ
- Input data validation
- Error handling

### 2. Message Queue (RabbitMQ)

**Purpose:** Asynchronous processing of Jira operations

**Queues:**
- `jira.task.create.queue` - task creation
- `jira.task.update.queue` - task updates
- `jira.task.delete.queue` - task deletion
- `jira.task.sync.queue` - project synchronization

**Features:**
- Dead Letter Queue (DLQ) for error handling
- Retry mechanism (up to 3 attempts)
- Message TTL (1 hour)
- Priority messages for bulk operations

### 3. Consumer (JiraTaskConsumer)

**Purpose:** Process messages from queues

**Functions:**
- Receive messages from queues
- Call JiraIntegrationService
- Error handling and retry logic
- Event publishing

### 4. Integration Service (JiraIntegrationService)

**Purpose:** Facade for working with Jira

**Functions:**
- Create, update, delete tasks
- Project synchronization
- OAuth token management
- Fallback to System Client

**Patterns:**
- Facade Pattern - simplifies usage
- Strategy Pattern - choose between OAuth and System Client

### 5. Jira Clients

#### OAuth Client (JiraOAuthClient)

**Purpose:** Work with Jira API via user OAuth tokens

**Technologies:**
- Spring WebClient (reactive)
- OAuth 2.0 authorization

**Operations:**
- createIssue
- updateIssue
- deleteIssue
- executeTransition
- linkIssues

#### System Client (JiraSystemClient)

**Purpose:** Work with Jira API via system API Token

**Technologies:**
- Jira REST Java Client (JRJC)
- Basic Authentication

**Operations:**
- createIssue
- updateIssue
- deleteIssue
- searchIssues
- getIssue

**Usage:**
- Fallback when OAuth token is unavailable
- System operations
- Project synchronization

### 6. Cache Layer (Redis)

**Purpose:** Cache Jira data for performance optimization

**Cached Data:**
- Issues (TTL: 30 minutes)
- Transitions (TTL: 15 minutes)
- Projects (TTL: 24 hours)
- Users (TTL: 24 hours)

**Features:**
- Automatic invalidation on updates
- Cache hits/misses metrics
- REST API for cache management

### 7. OAuth Management

**Components:**
- `JiraOAuthService` - OAuth flow
- `JiraOAuthTokenManager` - token management
- `OAuthStateManager` - state management in Redis

**Features:**
- Stateless OAuth flow (works behind Load Balancer)
- Automatic token refresh
- CSRF protection via state

### 8. Event System

**Purpose:** Publish events for other components

**Events:**
- `TaskCreatedEvent`
- `TaskUpdatedEvent`
- `TaskDeletedEvent`
- `TaskStatusChangedEvent`
- `JiraProjectSyncedEvent`

**Listeners:**
- `JiraEventListener` - event handling
- `JiraWebSocketEventListener` - send via WebSocket

### 9. WebSocket

**Purpose:** Real-time updates for clients

**Topics:**
- `/topic/jira/tasks` - task updates
- `/topic/jira/status` - status changes
- `/topic/jira/sync` - synchronization
- `/topic/jira/errors` - errors

**Technologies:**
- STOMP protocol
- SockJS for browsers without WebSocket

### 10. Scheduled Tasks

**Purpose:** Periodic tasks

**Tasks:**
- Project synchronization (scheduled)
- OAuth token refresh
- Unsynced task processing
- Expired token cleanup

## Operation Flows

### Task Creation

```
1. Client → REST API (POST /api/projects/{id}/tasks)
2. Controller → TaskService (save to DB)
3. Controller → JiraTaskQueue (send to RabbitMQ)
4. Consumer → JiraIntegrationService
5. JiraIntegrationService → JiraOAuthClient (or System Client)
6. JiraOAuthClient → Jira API
7. Jira API → Response (issue key)
8. JiraIntegrationService → TaskRepository (update jiraIssueKey)
9. JiraIntegrationService → EventPublisher
10. EventPublisher → WebSocket (notify clients)
```

### Task Update

```
1. Client → REST API (PUT /api/projects/{id}/tasks/{id})
2. Controller → TaskService (update in DB)
3. Controller → JiraTaskQueue (send to RabbitMQ)
4. Consumer → JiraIntegrationService
5. JiraIntegrationService → JiraCacheService (invalidate cache)
6. JiraIntegrationService → JiraOAuthClient (update in Jira)
7. JiraOAuthClient → Jira API
8. JiraIntegrationService → EventPublisher
9. EventPublisher → WebSocket
```

### Project Synchronization

```
1. Client → REST API (POST /api/jira/sync/project/{id})
2. Controller → JiraIntegrationService
3. JiraIntegrationService → JiraSystemClient (search tasks in Jira)
4. JiraSystemClient → Jira API (JQL query)
5. Jira API → Response (list of issues)
6. JiraIntegrationService → TaskRepository (compare with DB)
7. JiraIntegrationService → TaskRepository (create/update tasks)
8. JiraIntegrationService → EventPublisher
9. EventPublisher → WebSocket
```

## Architectural Patterns

### 1. Facade Pattern

`JiraIntegrationService` provides a simplified interface for working with Jira, hiding the complexity of client selection and error handling.

### 2. Strategy Pattern

Choice between OAuth Client and System Client depending on user token availability.

### 3. Event-Driven Architecture

Asynchronous event processing via Spring Events and WebSocket for real-time updates.

### 4. Message Queue Pattern

Use of RabbitMQ for reliable asynchronous operation processing.

### 5. Repository Pattern

Data access abstraction through Spring Data JPA repositories.

### 6. Cache-Aside Pattern

Caching data in Redis with explicit invalidation on updates.

## Scalability

### Horizontal Scaling

- **Stateless application** - can work behind Load Balancer
- **RabbitMQ** - distributed message processing
- **Redis** - shared cache for all instances

### Vertical Scaling

- **Asynchronous processing** - doesn't block HTTP threads
- **Caching** - reduces load on Jira API
- **Connection pooling** - efficient connection usage

## Security

### OAuth 2.0

- Secure user authorization
- Refresh tokens for automatic updates
- State for CSRF protection

### API Token

- Used only for System Client
- Stored in configuration (not in code)
- Minimal access rights

### Data

- Tokens stored encrypted in database
- OAuth state stored in Redis with TTL
- Logging without sensitive data

## Monitoring

### Metrics

- Operation counts (create, update, delete)
- API request execution time
- Cache hits/misses
- OAuth fallbacks
- Active token count
- Unsynced task count

### Health Checks

- Jira availability check
- System Client check
- RabbitMQ and Redis connection checks

---

**See also:**
- [Setup Guide](SETUP_GUIDE.md)
- [Monitoring Guide](MONITORING_GUIDE.md)
