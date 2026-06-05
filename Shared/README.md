# Shared static assets

Browser test UI for the Leave Management System (Auth + Employee APIs via API Gateway).

| File | URL (gateway) |
|------|----------------|
| `static/index.html` | `http://localhost:8080/index.html` |
| `static/callback.html` | `http://localhost:8080/callback.html` |

**Source of truth:** edit files here only. They are copied into classpath `static/` at build time for:

- `Infrastructure/ApiGateway`
- `Services/AuthService` (OAuth redirects and direct port 8081 access)
