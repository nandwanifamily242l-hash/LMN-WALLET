#!/usr/bin/env bash
# Deploy HomeKeep Web App to Firebase Hosting
set -e

echo "=========================================="
echo " Deploying HomeKeep Web to Firebase Hosting"
echo "=========================================="

# Check if firebase is installed
if ! command -v firebase &> /dev/null; then
    echo "Installing Firebase CLI tools..."
    npm install -g firebase-tools
fi

echo "Deploying hosting target (/web)..."
firebase deploy --only hosting

echo "=========================================="
echo " Deployment Complete!"
echo "=========================================="
