# AI Digital Twin — Java 21 + Spring Boot 3 + React + AWS

Cloud-native GenAI Digital Twin powered by **Java 21**, **Spring Boot 3**, **React + Vite + TypeScript**, **Amazon Bedrock**, **AWS Lambda**, **API Gateway**, **AWS S3**, **Terraform**, and **GitHub Actions**.

## Project Structure

- `backend/` — Spring Boot 3 REST API (`GET /`, `GET /health`, `POST /chat`, `GET /conversation/{sessionId}`) packaged as an AWS Lambda uber-JAR via `aws-serverless-java-container-springboot3`
- `frontend/` — React 19 + Vite + TypeScript + Tailwind CSS v4 static SPA
- `terraform/` — IaC provisioning S3 (frontend + conversation memory), IAM roles, Java 21 Lambda, and API Gateway HTTP API
- `scripts/deploy.sh` & `.github/workflows/deploy.yml` — Automated build and AWS deployment

## Local Development

### 1. Prerequisites
- Java 21 & Maven (`brew install openjdk@21 maven`)
- Node.js 20+
- AWS CLI configured (`aws configure`) for Bedrock access

### 2. Run Backend (Port 8000)
```bash
cd backend
mvn spring-boot:run
```

### 3. Run Frontend (Port 5173)
```bash
cd frontend
npm install
npm run dev
```

## Deploy to AWS

```bash
chmod +x scripts/deploy.sh
./scripts/deploy.sh dev
```
