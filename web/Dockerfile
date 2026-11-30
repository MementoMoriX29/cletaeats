# Imagen de producción de la web: compila con Vite y la sirve Caddy (ver docker-compose.prod.yml).
FROM node:22-alpine AS build
WORKDIR /web
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
ARG VITE_DEMO=true
ENV VITE_DEMO=$VITE_DEMO
RUN npm run build

FROM caddy:2-alpine
COPY --from=build /web/dist /srv
