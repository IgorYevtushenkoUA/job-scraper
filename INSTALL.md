# Install

## Docker (recommended)

```bash
docker compose up --build
```

| URL | |
|---|---|
| API | http://localhost:8080/api/v1/jobs |
| Swagger | http://localhost:8080/swagger-ui.html |
| Health | http://localhost:8080/actuator/health |

```bash
docker compose down      # stop
docker compose down -v   # stop + delete DB data
```
