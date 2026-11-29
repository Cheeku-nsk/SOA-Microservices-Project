# Multi-stage Dockerfile for React 19 / Vite 8 Frontend
# Stage 1: Build static assets
FROM node:22-alpine AS build
WORKDIR /app

# Install dependencies based on package-lock.json
COPY package*.json ./
RUN npm ci

# Copy project files
COPY . .

# Build argument for API URL, defaulting to /api for reverse-proxy setup
ARG VITE_API_URL=/api
ENV VITE_API_URL=$VITE_API_URL

# Build production assets
RUN npm run build

# Stage 2: Serve via Nginx
FROM nginx:alpine
WORKDIR /usr/share/nginx/html

# Remove default nginx static assets
RUN rm -rf ./*

# Copy built distribution files from build stage
COPY --from=build /app/dist .

# Copy custom Nginx configuration
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
