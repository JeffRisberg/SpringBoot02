# SpringBoot02

Spring Boot application that manages config-driven Temporal workflows and exposes REST APIs.

## API endpoints

POST /api/workflows - create workflow definition
GET  /api/workflows - list all definitions
GET  /api/workflows/{id} - get one definition
POST /api/workflows/{id}/execute - start execution
POST /api/workflows/sample/load - load built-in sample workflow

## Quick start

./gradlew :workflow-orchestrator:bootRun
