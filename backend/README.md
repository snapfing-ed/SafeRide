# SafeRide Backend API

Safety-first motorbike transport platform backend service.

## Overview

SafeRide ensures only licensed and verified riders are discoverable by customers, improving public trust, reducing accidents, and enabling easier monitoring by authorities.

## Technology Stack

- Java 17
- Spring Boot 3.2.5
- PostgreSQL with PostGIS
- Spring Security + JWT
- WebSocket for real-time tracking
- Firebase Cloud Messaging
- Docker

## Project Structure

saferide-backend/
├── src/main/java/com/saferide/
│   ├── config/     # Configuration classes
│   ├── controller/ # REST controllers
│   ├── dto/        # Data Transfer Objects
│   ├── entity/     # JPA entities
│   ├── enums/      # Enumerations
│   ├── exception/  # Custom exceptions
│   ├── repository/ # JPA repositories
│   ├── security/   # Security configuration
│   ├── service/    # Business logic
│   └── util/       # Utility classes
├── src/main/resources/
│   ├── db/migration/    # Flyway migrations
│   └── application.yml  # Configuration
└── docker-compose.yml   # Local development setup