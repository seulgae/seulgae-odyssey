FROM node:26.13.0-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
ARG VITE_RESEARCH_ENABLED=false
RUN npm run build

FROM nginxinc/nginx-unprivileged:stable-alpine AS runtime
COPY nginx.conf /etc/nginx/conf.d/default.conf

FROM runtime AS prebuilt
COPY --from=compiled / /usr/share/nginx/html

FROM runtime
COPY --from=build /build/dist /usr/share/nginx/html
