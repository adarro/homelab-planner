#!/usr/bin/env bash
# Stop the application running on localhost:8080 (Spring Boot Actuator)
curl -X POST http://localhost:8080/actuator/shutdown
