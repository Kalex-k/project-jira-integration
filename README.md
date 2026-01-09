# Jira Integration Service

Comprehensive integration with Atlassian Jira for automatic task synchronization between internal project management system and Jira.

## Key Features

**Bidirectional Task Synchronization**
- Automatic creation, update, and deletion of tasks in Jira when changes occur in the internal system
- Synchronization from Jira to System (Jira → System)

**Asynchronous Processing (RabbitMQ)**
- All Jira operations are executed asynchronously through message queues
- Retry mechanism and protection against temporary external API failures

**OAuth 2.0 + System Fallback**
- OAuth 2.0 (3LO) for user-scoped operations
- Automatic fallback to System Client when user token is unavailable

**Caching (Redis)**
- Caching of Jira Issues and transitions to reduce load and latency

**Real-time Notifications**
- WebSocket notifications for synchronization events (optional)

**Observability**
- Metrics through Micrometer, Prometheus, and ready-to-use Grafana dashboard

## Requirements

- Java 17+
- PostgreSQL 14+
- RabbitMQ 3.12+
- Redis 6+
- Gradle 7+

## Quick Start

### 1. Clone and Build

```bash
git clone <repository-url>
cd project-jira-integration
./gradlew build
```

### 2. Start Dependencies

```bash
# PostgreSQL
docker run -d --name postgres -e POSTGRES_PASSWORD=password -e POSTGRES_USER=user -p 5432:5432 postgres:14

# RabbitMQ
docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3.12-management

# Redis
docker run -d --name redis -p 6379:6379 redis:6-alpine
```

### 3. Configuration

Copy `src/main/resources/application.yaml` and configure Jira parameters:

```yaml
jira:
  system:
    base-url: https://your-instance.atlassian.net
    username: your-email@example.com
    api-token: YOUR_API_TOKEN
  project-key: PROJ
```

For detailed setup instructions, see [SETUP_GUIDE.md](docs/SETUP_GUIDE.md).

### 4. Run Application

```bash
./gradlew bootRun
```

The application will be available at `http://localhost:8082`

## Documentation

- [Setup Guide](docs/SETUP_GUIDE.md) - Detailed instructions for configuring Jira and OAuth
- [API Documentation](docs/API_GUIDE.md) - Description of all REST API endpoints
- [Architecture](docs/ARCHITECTURE.md) - Architecture and data flow description
- [Testing Guide](docs/TESTING_GUIDE.md) - Functional testing guide
- [Monitoring Guide](docs/MONITORING_GUIDE.md) - Prometheus and Grafana setup

## API Endpoints

### Task Operations

- `POST /api/projects/{projectId}/tasks` - Create task
- `GET /api/projects/{projectId}/tasks` - Get task list
- `PUT /api/projects/{projectId}/tasks/{taskId}` - Update task
- `DELETE /api/projects/{projectId}/tasks/{taskId}` - Delete task

### Synchronization

- `POST /api/jira/sync/project/{projectId}` - Sync project
- `GET /api/jira/sync/status` - Integration status
- `GET /api/jira/sync/health` - Health check

### OAuth

- `GET /api/jira/oauth/authorize?userId={userId}` - Initiate OAuth
- `GET /api/jira/oauth/status?userId={userId}` - OAuth status

### Cache

- `GET /api/jira/cache/statistics` - Cache statistics
- `DELETE /api/jira/cache/clear` - Clear cache

Full API documentation is available via Swagger UI: `http://localhost:8082/swagger-ui.html`

## Architecture

```
┌─────────────────────────────────────────┐
│      Internal System                    │
│                                         │
│  REST API → RabbitMQ → Consumer        │
│      ↓           ↓           ↓          │
│   Database    Redis      Jira Clients  │
│                  ↓                      │
│              Jira API                  │
└─────────────────────────────────────────┘
```

For detailed architecture description, see [ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Testing

```bash
# Run all tests
./gradlew test

# Run with coverage
./gradlew test jacocoTestReport
```

## Monitoring

- **Prometheus**: `http://localhost:9090`
- **Grafana**: `http://localhost:3000` (admin/admin)
- **Actuator**: `http://localhost:8082/actuator/prometheus`

Detailed monitoring setup instructions in [MONITORING_GUIDE.md](docs/MONITORING_GUIDE.md).

## Configuration

Main configuration parameters in `application.yaml`:

- `jira.system.*` - System Client settings
- `jira.oauth.*` - OAuth settings
- `jira.cache.*` - Caching settings
- `spring.rabbitmq.*` - RabbitMQ settings
- `spring.data.redis.*` - Redis settings

## License

This project is created for demonstration of Jira integration.

## Authors

- Kateryna - Main development

---

For more information, see [full documentation](docs/).
