#!/bin/bash

# Defectrix Deployment Script for AWS EC2
# Run this script on your EC2 instance

set -e

echo "🚀 Starting Defectrix Deployment..."

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

# Configuration
APP_DIR="/home/ubuntu/defectrix"
NGINX_SITES_AVAILABLE="/etc/nginx/sites-available"
NGINX_SITES_ENABLED="/etc/nginx/sites-enabled"
WEB_ROOT="/var/www/defectrix"

# Function to print colored output
print_status() {
    echo -e "${GREEN}[INFO]${NC} $1"
}

print_warning() {
    echo -e "${YELLOW}[WARNING]${NC} $1"
}

print_error() {
    echo -e "${RED}[ERROR]${NC} $1"
}

# Check if running as root or with sudo
if [[ $EUID -eq 0 ]]; then
   print_error "This script should not be run as root. Please run as ubuntu user with sudo when needed."
   exit 1
fi

# Update system
print_status "Updating system packages..."
sudo apt update && sudo apt upgrade -y

# Install required packages
print_status "Installing required packages..."
sudo apt install -y openjdk-17-jdk maven nodejs npm mysql-server nginx snapd

# Setup MySQL
print_status "Setting up MySQL..."
sudo mysql_secure_installation << EOF

y
your_mysql_root_password
your_mysql_root_password
y
y
y
y
EOF

# Create database and user
sudo mysql -u root -p"your_mysql_root_password" << EOF
CREATE DATABASE IF NOT EXISTS defecttracker;
CREATE USER IF NOT EXISTS 'defectuser'@'localhost' IDENTIFIED BY 'your_secure_password';
GRANT ALL PRIVILEGES ON defecttracker.* TO 'defectuser'@'localhost';
FLUSH PRIVILEGES;
EOF

# Clone or copy application code
if [ ! -d "$APP_DIR" ]; then
    print_status "Cloning application repository..."
    git clone <your-repo-url> $APP_DIR
else
    print_status "Application directory exists, pulling latest changes..."
    cd $APP_DIR
    git pull origin main
fi

cd $APP_DIR

# Set environment variables
print_status "Setting environment variables..."
export DB_HOST=localhost:3306
export DB_NAME=defecttracker
export DB_USERNAME=defectuser
export DB_PASSWORD=your_secure_password
export JWT_SECRET=your_256_bit_secret_key_here
export SERVER_PORT=8082

# Build backend
print_status "Building backend..."
cd backend
mvn clean package -DskipTests

# Build frontend
print_status "Building frontend..."
cd ../frontend
npm install
npm run build

# Create web root directory
print_status "Setting up web root..."
sudo mkdir -p $WEB_ROOT
sudo cp -r dist/* $WEB_ROOT/
sudo chown -R www-data:www-data $WEB_ROOT

# Create uploads directory
print_status "Setting up uploads directory..."
UPLOADS_DIR="/app/uploads"
sudo mkdir -p $UPLOADS_DIR
sudo chown -R ubuntu:ubuntu $UPLOADS_DIR
export UPLOAD_DIR=$UPLOADS_DIR

# Setup nginx
print_status "Configuring Nginx..."
sudo cp ../nginx.conf $NGINX_SITES_AVAILABLE/defectrix.cyberlynk.in

# Enable site
sudo ln -sf $NGINX_SITES_AVAILABLE/defectrix.cyberlynk.in $NGINX_SITES_ENABLED/

# Remove default nginx site
sudo rm -f $NGINX_SITES_ENABLED/default

# Test nginx configuration
sudo nginx -t

# Restart nginx
sudo systemctl restart nginx
sudo systemctl enable nginx

# Start backend application
print_status "Starting backend application..."
cd ../backend
nohup java -jar target/d-e-f-e-c-t-r-i-x-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod > backend.log 2>&1 &

# Setup SSL with Let's Encrypt
print_status "Setting up SSL certificate..."
sudo snap install core
sudo snap refresh core
sudo snap install --classic certbot
sudo ln -s /snap/bin/certbot /usr/bin/certbot

sudo certbot --nginx -d defectrix.cyberlynk.in --non-interactive --agree-tos --email your-email@example.com

# Setup firewall
print_status "Configuring firewall..."
sudo ufw allow OpenSSH
sudo ufw allow 'Nginx Full'
echo "y" | sudo ufw --force enable

# Setup auto-renewal for SSL
print_status "Setting up SSL auto-renewal..."
(crontab -l ; echo "0 12 * * * /usr/bin/certbot renew --quiet") | crontab -

print_status "Deployment completed successfully!"
print_status "Your application should be available at: https://defectrix.cyberlynk.in"
print_status "Backend API: https://defectrix.cyberlynk.in/api"
print_warning "Please update the following in the script:"
print_warning "- MySQL root password"
print_warning "- Database user password"
print_warning "- JWT secret"
print_warning "- Your email for SSL"
print_warning "- Repository URL"
print_warning "Then run: chmod +x deploy.sh && ./deploy.sh"