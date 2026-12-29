# Dockerfile — Servidor @vendese (modo headless, JDK 17 Temurin)
# Build:  docker build -t vendese-server:3.97.0 .
#         (requiere build/jar/vendese.jar generado con `ant -f build.xml jar`)

FROM eclipse-temurin:17-jdk AS builder

WORKDIR /opt/vendese

# Copiamos solo el JAR ya compilado (build local previa con Ant)
COPY build/jar/vendese.jar /opt/vendese/vendese.jar
COPY lib /opt/vendese/lib

# Puerto expuesto por la app (configurable vía VENDESE_PORT)
EXPOSE 1099

# Variables de entorno por defecto (sobrescribibles en docker-compose / runtime)
ENV VENDESE_HOME=/opt/vendese
ENV VENDESE_CONFIG=/opt/vendese/vendese.properties
ENV DB_ENGINE=PostgreSQL
ENV DB_URL=jdbc:postgresql://postgres:5432/vendese_test
ENV DB_DRIVER=org.postgresql.Driver
ENV DB_DRIVERLIB=/opt/vendese/lib/postgresql-42.7.7.jar
ENV DB_APPUSER=vendese
ENV DB_PASSWORD=vendese
ENV DB_POOL_MAX=10
ENV DB_POOL_TIMEOUT_MS=30000
ENV DB_CONNECT_TIMEOUT_MS=10000
ENV DB_SOCKET_TIMEOUT_MS=30000
ENV TENANT_ID=
ENV VENDESE_HEADLESS=true

# Puerto RMI para instancia única (loopback solo dentro del contenedor)
EXPOSE 1099

WORKDIR /opt/vendese

# Healthcheck: verifica que el proceso JVM esté responde
HEALTHCHECK --interval=30s --timeout=10s --start-period=40s --retries=3 \
  CMD jcmd 0 ping > /dev/null 2>&1 || exit 1

ENTRYPOINT ["java", "-cp", "vendese.jar:lib/*", "-Djava.net.preferIPv4Stack=true", "com.openbravo.pos.forms.JRootApp"]
