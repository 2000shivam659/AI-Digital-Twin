#!/bin/bash
set -e

ENVIRONMENT=${1:-dev}          # dev | test | prod
PROJECT_NAME=${2:-twin-java}

echo "Deploying ${PROJECT_NAME} to ${ENVIRONMENT}..."

cd "$(dirname "$0")/.."

echo "1. Building Java 21 Spring Boot Lambda JAR..."
(cd backend && mvn clean package -DskipTests)

echo "2. Initializing and applying Terraform..."
cd terraform
terraform init -input=false

if ! terraform workspace list | grep -q "$ENVIRONMENT"; then
  terraform workspace new "$ENVIRONMENT"
else
  terraform workspace select "$ENVIRONMENT"
fi

terraform apply -var="project_name=$PROJECT_NAME" -var="environment=$ENVIRONMENT" -auto-approve

API_URL=$(terraform output -raw api_gateway_url)
FRONTEND_BUCKET=$(terraform output -raw s3_frontend_bucket)
FRONTEND_URL=$(terraform output -raw frontend_url)

echo "3. Building and syncing React Vite frontend..."
cd ../frontend
echo "VITE_API_URL=$API_URL" > .env.production
npm install
npm run build
aws s3 sync ./dist "s3://$FRONTEND_BUCKET/" --delete
cd ..

echo ""
echo "Deployment complete!"
echo "Frontend URL : $FRONTEND_URL"
echo "API Gateway  : $API_URL"
