#!/bin/bash

# Sequence Generator K8s Deployment Script

set -e

echo "🚀 Deploying Sequence Generator to Kubernetes..."

# Create namespace
echo "📦 Creating namespace..."
kubectl apply -f namespace.yaml

# Apply ConfigMap
echo "⚙️ Applying ConfigMap..."
kubectl apply -f configmap.yaml

# Deploy application
echo "🏗️ Deploying application..."
kubectl apply -f deployment.yaml

# Create services
echo "🌐 Creating services..."
kubectl apply -f service.yaml

# Create ingress
echo "🔗 Creating ingress..."
kubectl apply -f ingress.yaml

# Create HPA
echo "📈 Creating HPA..."
kubectl apply -f hpa.yaml

echo "✅ Deployment completed!"

# Wait for pods to be ready
echo "⏳ Waiting for pods to be ready..."
kubectl wait --for=condition=ready pod -l app=sequence-generator -n sequence-generator --timeout=300s

# Show deployment status
echo "📊 Deployment Status:"
kubectl get all -n sequence-generator

echo ""
echo "🎉 Sequence Generator is now running!"
echo "📍 Access via NodePort: http://localhost:30080"
echo "📍 Access via Ingress: http://sequence-generator.local (add to /etc/hosts)"
echo ""
echo "🔍 Useful commands:"
echo "  kubectl get pods -n sequence-generator"
echo "  kubectl logs -f deployment/sequence-generator -n sequence-generator"
echo "  kubectl port-forward svc/sequence-generator-service 8080:80 -n sequence-generator"