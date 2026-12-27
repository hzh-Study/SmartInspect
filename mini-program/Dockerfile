FROM node:22-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
ARG VITE_API_BASE_URL=http://localhost:8081
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL
RUN npm run build:mp-weixin
FROM alpine:3.20
WORKDIR /out
COPY --from=build /app/dist/build/mp-weixin ./
