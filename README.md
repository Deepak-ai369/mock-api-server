# mock-api-server

[![License: MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

Frontend work gets blocked when the backend is not ready, and a mock that always returns 200 instantly hides real bugs. This serves fake endpoints from one JSON file and can add delays and random failures, so you can see how your UI handles a slow or flaky API.

Each route in `routes.json`:

| field | meaning | default |
|---|---|---|
| method | HTTP method | required |
| path | literal path or a pattern like `/users/:id`. Each `:name` matches one non-empty segment. The first matching route wins. | required |
| status | response code | 200 |
| body | any JSON | null |
| delayMs | wait before answering | 0 |
| errorRate | chance (0 to 1) of returning an error | 0 |
| errorStatus | status used for injected errors | 500 |

Unknown routes return 404 JSON. CORS is open (`*`) for local development. No dependencies, Java 11+.

## Run

```bash
mkdir out && javac -d out src/main/java/dev/deepak/mockapi/*.java
java -cp out dev.deepak.mockapi.MockServer samples/routes.json 3000
curl localhost:3000/users
curl localhost:3000/users/42   # the configured body is static for every ID
curl -X POST localhost:3000/orders   # fails about half the time with 503
```

## License

MIT, see [LICENSE](LICENSE).
