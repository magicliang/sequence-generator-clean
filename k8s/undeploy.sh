#!/bin/bash

# Sequence Generator K8s Cleanup Script

set -e

echo "🧹 Cleaning up Sequence Generator from Kubernetes..."

# Delete all resources
echo "🗑️ Deleting all resources..."
kubectl delete -f hpa.yaml --ignore-not-found=true
kubectl delete -f ingress.yaml --ignore-not-found=true
kubectl delete -f service.yaml --ignore-not-found=true
kubectl delete -f deployment.yaml --ignore-not-found=true
kubectl delete -f configmap.yaml --ignore-not-found=true

# Delete namespace (this will delete everything in it)
echo "📦 Deleting namespace..."
kubectl delete -f namespace.yaml --ignore-not-found=true

echo "✅ Cleanup completed!"