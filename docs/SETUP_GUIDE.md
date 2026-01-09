# Jira Integration Setup Guide

This guide will help you set up the integration with Atlassian Jira from scratch.

## Environment Preparation

### 1. Start Dependencies

Make sure you have the following services running:

- **PostgreSQL** (for database)
- **RabbitMQ** (for message queues)
- **Redis** (for caching and OAuth state)

#### Start via Docker

**Windows PowerShell:**
```powershell
docker start postgres
docker start rabbitmq
docker start redis
```

**Linux/Mac:**
```bash
docker start postgres
docker start rabbitmq
docker start redis
```

If containers don't exist, create them:

```bash
# PostgreSQL
docker run -d --name postgres \
  -e POSTGRES_PASSWORD=password \
  -e POSTGRES_USER=user \
  -p 5432:5432 \
  postgres:14

# RabbitMQ
docker run -d --name rabbitmq \
  -p 5672:5672 \
  -p 15672:15672 \
  rabbitmq:3.12-management

# Redis
docker run -d --name redis \
  -p 6379:6379 \
  redis:6-alpine
```

#### Service Verification

**RabbitMQ:**
- Open in browser: http://localhost:15672 (login: guest, password: guest)
- Or check container: `docker ps --filter "name=rabbitmq"`

**PostgreSQL:**
```bash
docker exec -it postgres psql -U user -d postgres -c "SELECT version();"
```

**Redis:**
```bash
docker exec -it redis redis-cli ping
# Should return: PONG
```

## Jira Configuration

### Step 1: Get API Token (for System Client)

1. Go to Jira: **Account Settings → Security → API tokens**
   - URL: https://id.atlassian.com/manage-profile/security/api-tokens
2. Click **Create API token**
3. Give the token a name (e.g., "Jira Integration Service")
4. Copy the token (shown only once!)

**Important:** Save the token in a secure place. It's used for System Client (fallback and system operations).

### Step 2: Get Project Key

1. Open your project in Jira
2. Project Key is usually visible in URL: `https://your-instance.atlassian.net/browse/PROJ-123`
   - In this case Project Key = `PROJ`
3. Or in project settings: **Project Settings → Details → Key**

**Important:** Project Key determines which Jira project tasks will be created in.

### Step 3: Configure OAuth App (optional, for user operations)

1. Go to Atlassian Developer Console: https://developer.atlassian.com/console/myapps/
2. Click **Create** → **New app**
3. Select **OAuth 2.0 (3LO)** → **Next**
4. Fill in information:
   - **App name**: Jira Integration Service
   - **App logo**: (optional)
   - **App description**: Integration with Jira for task synchronization
5. Click **Create**
6. Go to **Authorization**:
   - **Callback URL**: `http://localhost:8082/api/jira/oauth/callback`
   - **Scopes**: 
     - `read:jira-work`
     - `write:jira-work`
     - `offline_access` (for refresh tokens)
7. Save changes
8. Copy **Client ID** and **Client Secret**

**Important:** 
- For production, change Callback URL to your production URL
- OAuth allows performing operations on behalf of users
- If OAuth is disabled, all operations are performed via System Client

### Step 4: Configure application.yaml

Open `src/main/resources/application.yaml` and configure:

```yaml
jira:
  system:
    base-url: https://your-instance.atlassian.net  # Your Jira URL
    username: your-email@example.com              # Email for System Client
    api-token: YOUR_API_TOKEN_HERE                 # API Token from step 1
  project-key: PROJ                                # Project Key from step 2
  issue-type: Task                                 # Task type in Jira
  
  # OAuth Configuration (optional)
  oauth:
    enable: true                                   # Enable OAuth
    client-id: YOUR_CLIENT_ID                     # Client ID from step 3
    client-secret: YOUR_CLIENT_SECRET             # Client Secret from step 3
    redirect-uri: http://localhost:8082/api/jira/oauth/callback
  
  # Cache Configuration
  cache:
    enabled: true
    issue-ttl-minutes: 30
    transitions-ttl-minutes: 15
    projects-ttl-hours: 24
    users-ttl-hours: 24
```

### Alternative via Environment Variables

```bash
export JIRA_BASE_URL=https://your-instance.atlassian.net
export JIRA_USERNAME=your-email@example.com
export JIRA_API_TOKEN=YOUR_API_TOKEN
export JIRA_PROJECT_KEY=PROJ
export JIRA_CLIENT_ID=YOUR_CLIENT_ID
export JIRA_CLIENT_SECRET=YOUR_CLIENT_SECRET
export JIRA_REDIRECT_URI=http://localhost:8082/api/jira/oauth/callback
```

## Application Startup

### Build Project

```bash
# Build project
./gradlew build

# Run application
./gradlew bootRun

# Or via IDE: run JiraIntegrationApplication
```

Application will start at `http://localhost:8082`

### Startup Verification

```bash
# Health check
curl http://localhost:8082/actuator/health

# Swagger UI
# Open in browser: http://localhost:8082/swagger-ui.html
```

## Create OAuth Token for User

### Method 1: Via Browser (recommended)

1. Open in browser:
   ```
   http://localhost:8082/api/jira/oauth/authorize?userId=100
   ```
   Where `100` is the user ID in the system.

2. You will be redirected to Jira authorization page
3. Log in to Jira and grant access to the application
4. You will be redirected back to the application
5. Token will be automatically saved to database

### Verify Token

```bash
# OAuth status for user
curl http://localhost:8082/api/jira/oauth/status?userId=100

# Or via database
docker exec -it postgres psql -U user -d postgres -c "SELECT user_id, expires_at FROM user_jira_oauth_tokens WHERE user_id = 100;"
```

## Next Steps

After setup, you can:

1. Test task creation - see [TESTING_GUIDE.md](TESTING_GUIDE.md)
2. Configure monitoring - see [MONITORING_GUIDE.md](MONITORING_GUIDE.md)
3. Explore API - see [API_GUIDE.md](API_GUIDE.md)

## Troubleshooting

### Issue: Cannot connect to Jira

**Solution:**
- Check `base-url` correctness in configuration
- Ensure API Token is valid
- Check Jira availability from your network

### Issue: OAuth callback not working

**Solution:**
- Ensure Callback URL in Atlassian Developer Console matches `redirect-uri` in configuration
- Check that application is running and accessible at the specified URL

### Issue: RabbitMQ unavailable

**Solution:**
- Check container is running: `docker ps --filter "name=rabbitmq"`
- Check ports: `netstat -an | grep 5672`
- Check logs: `docker logs rabbitmq`

### Issue: Redis unavailable

**Solution:**
- Check container is running: `docker ps --filter "name=redis"`
- Check connection: `docker exec -it redis redis-cli ping`

---

**Next step:** [Testing Guide](TESTING_GUIDE.md)
