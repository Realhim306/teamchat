# teamchat

Real-time team chat and WebRTC video/audio conferencing application built with Spring Boot and MySQL.

## Features
- Multi-user video and audio rooms (e.g. `#tui12`)
- In-call messaging and signaling over WebSocket
- HTTPS support (`8443`) for browser media permissions

## Run Locally
1. Configure database and TLS settings locally (do not commit secrets).
2. Start the Spring Boot app (`./mvnw spring-boot:run` or `mvnw.cmd spring-boot:run`).
3. Open the app over HTTPS (or via `cloudflared` tunnel) for mobile/laptop testing.
4.Join a room (e.g. #tui12) and test audio/video
