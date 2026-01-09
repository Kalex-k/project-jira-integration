# Monitoring Guide

Detailed guide for setting up and using monitoring for Jira integration.

## Overview

The monitoring system includes:

- **Prometheus** - metrics collection
- **Grafana** - metrics visualization
- **Micrometer** - metrics export from application
- **Spring Actuator** - health checks and metrics

## Prometheus Setup

### Step 1: Start Prometheus

```bash
docker run -d --name prometheus \
  -p 9090:9090 \
  -v $(pwd)/config/metrics/prometheus.yml:/etc/prometheus/prometheus.yml \
  prom/prometheus
```

**Windows PowerShell:**
```powershell
docker run -d --name prometheus `
  -p 9090:9090 `
  -v ${PWD}/config/metrics/prometheus.yml:/etc/prometheus/prometheus.yml `
  prom/prometheus
```

### Step 2: Verify Prometheus

Open in browser: http://localhost:9090

You should see Prometheus interface. Go to **Status → Targets** and ensure `jira-integration` is in "UP" status.

### Step 3: prometheus.yml Configuration

File `config/metrics/prometheus.yml` is already configured for collecting metrics from the application:

```yaml
scrape_configs:
  - job_name: 'jira-integration'
    metrics_path: '/actuator/prometheus'
    static_configs:
      - targets: ['localhost:8082']
```

## Grafana Setup

### Step 1: Start Grafana

```bash
docker run -d --name grafana \
  -p 3000:3000 \
  grafana/grafana
```

### Step 2: Configure Grafana

1. Open Grafana: http://localhost:3000 (admin/admin)
2. Change password on first login (or skip)

### Step 3: Add Prometheus as Data Source

1. Go to **Settings → Data Sources**
2. Click **Add data source**
3. Select **Prometheus**
4. Fill in:
   - **URL**: `http://host.docker.internal:9090` (for Docker) or `http://localhost:9090`
   - **Access**: Server (default)
5. Click **Save & Test**

### Step 4: Import Dashboard

1. Go to **Dashboards → Import**
2. Click **Upload JSON file**
3. Select file `config/metrics/grafana-dashboard.json`
4. Select Prometheus as data source
5. Click **Import**

### Step 5: View Metrics

Open imported dashboard "Jira Integration - Jira Integration Service" and view metrics in real-time.

## Available Metrics

### Task Metrics

- `jira_tasks_created_total` - total number of created tasks
- `jira_tasks_updated_total` - total number of updated tasks
- `jira_tasks_deleted_total` - total number of deleted tasks
- `jira_tasks_synced_total` - total number of synced tasks

### API Metrics

- `jira_api_requests_duration_seconds` - API request execution time
- `jira_api_errors_total` - number of API errors

### Cache Metrics

- `jira_cache_hits_total` - number of cache hits
- `jira_cache_misses_total` - number of cache misses

### OAuth Metrics

- `jira_oauth_fallback_total` - number of fallbacks to System Client
- `jira_oauth_tokens_active` - number of active OAuth tokens

### Synchronization Metrics

- `jira_unsynced_tasks` - number of unsynced tasks

## PromQL Query Examples

### Created Tasks per Minute

```promql
sum(rate(jira_tasks_created_total[1m]))
```

### Created Tasks by Client Type

```promql
sum(rate(jira_tasks_created_total[5m])) by (client_type)
```

### P95 API Request Execution Time

```promql
histogram_quantile(0.95, sum(rate(jira_api_requests_duration_seconds_bucket[5m])) by (le, operation))
```

### Cache Hit Rate

```promql
sum(rate(jira_cache_hits_total[5m])) / (sum(rate(jira_cache_hits_total[5m])) + sum(rate(jira_cache_misses_total[5m])))
```

### OAuth Fallback Count

```promql
sum(rate(jira_oauth_fallback_total[5m]))
```

### Active OAuth Tokens Count

```promql
jira_oauth_tokens_active
```

### Unsynced Tasks Count

```promql
jira_unsynced_tasks
```

## Health Checks

### Actuator Health Endpoint

```bash
curl http://localhost:8082/actuator/health
```

**Response:**
```json
{
  "status": "UP",
  "components": {
    "db": {"status": "UP"},
    "rabbitmq": {"status": "UP"},
    "redis": {"status": "UP"}
  }
}
```

### Jira Health Check

```bash
curl http://localhost:8082/api/jira/sync/health
```

**Response:**
```json
{
  "healthy": true,
  "message": "Jira is available",
  "jiraAvailable": true,
  "systemClientAvailable": true
}
```

### Integration Status

```bash
curl http://localhost:8082/api/jira/sync/status
```

**Response:**
```json
{
  "systemClientAvailable": true,
  "activeOAuthTokens": 5,
  "unsyncedTasks": 0
}
```

## View Metrics via Actuator

### All Metrics

```bash
curl http://localhost:8082/actuator/metrics
```

### Specific Metric

```bash
curl http://localhost:8082/actuator/metrics/jira.tasks.created.total
```

### Prometheus Format

```bash
curl http://localhost:8082/actuator/prometheus
```

## Alerts (Optional)

### Configure Alerts in Prometheus

Create file `config/metrics/alerts.yml`:

```yaml
groups:
  - name: jira_integration
    rules:
      - alert: HighErrorRate
        expr: rate(jira_api_errors_total[5m]) > 0.1
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "High error rate in Jira API"
      
      - alert: HighOAuthFallback
        expr: rate(jira_oauth_fallback_total[5m]) > 1
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "High OAuth fallback rate"
      
      - alert: ManyUnsyncedTasks
        expr: jira_unsynced_tasks > 100
        for: 10m
        labels:
          severity: critical
        annotations:
          summary: "Too many unsynced tasks"
```

Add to `prometheus.yml`:

```yaml
rule_files:
  - /etc/prometheus/alerts.yml
```

## Logging

### Set Logging Level

In `application.yaml`:

```yaml
logging:
  level:
    com.jira.integration.integration.jira: DEBUG
    org.springframework.amqp: DEBUG
    org.springframework.web.socket: DEBUG
```

### Structured Logging

For production, it's recommended to use structured logging (JSON format) for integration with log monitoring systems (ELK, Loki, etc.).

## Performance Monitoring

### API Response Time

Monitor `jira_api_requests_duration_seconds` metric to track Jira API request performance.

### Cache Usage

Monitor `jira_cache_hits_total` and `jira_cache_misses_total` to evaluate caching effectiveness.

### RabbitMQ Queues

Monitor queue length in RabbitMQ Management UI to identify bottlenecks.

## Recommendations

1. **Configure alerts** for critical metrics
2. **Monitor cache hit rate** - low rate may indicate issues
3. **Track OAuth fallbacks** - high rate may indicate token issues
4. **Monitor unsynced task count** - may indicate synchronization problems
5. **Configure dashboards** for visualizing key metrics

---

**See also:**
- [Setup Guide](SETUP_GUIDE.md)
- [Architecture](ARCHITECTURE.md)
