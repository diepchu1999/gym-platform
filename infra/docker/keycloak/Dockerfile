FROM node:22-alpine AS theme-builder
WORKDIR /theme
RUN apk add --no-cache maven openjdk21-jdk
COPY keycloak-theme-admin/package.json keycloak-theme-admin/package-lock.json ./
RUN npm ci
COPY keycloak-theme-admin/ ./
RUN npm run build-keycloak-theme

FROM quay.io/keycloak/keycloak:26.1 AS keycloak-builder
COPY --from=theme-builder /theme/dist_keycloak/gym-admin-keycloak-theme.jar /opt/keycloak/providers/gym-admin-keycloak-theme.jar
RUN /opt/keycloak/bin/kc.sh build

FROM quay.io/keycloak/keycloak:26.1
COPY --from=keycloak-builder /opt/keycloak/ /opt/keycloak/
