# syntax=docker/dockerfile:1
# ============================================================
#  Imej produksi MyApp (Spring Boot 4.2, Java 21).
#  Bina:  docker build -t myapp:0.0.4 .
#  Jalan: docker run --rm -p 8084:8084 --env-file .env myapp:0.0.4
#  Rahsia (DB_URL, JWT_SECRET, MAIL_*) datang daripada --env-file, bukan imej.
# ============================================================

# ---------- Peringkat 1: bina JAR ----------
FROM maven:3.9-eclipse-temurin-21 AS bina
WORKDIR /bina

# Salin pom dahulu. Lapisan muat turun kebergantungan kekal dalam cache
# selagi pom tidak berubah, jadi bina semula selepas ubah kod jadi lebih laju.
COPY pom.xml ./
# go-offline kadang-kadang gagal pada plugin; "package" akan muat turun sisanya.
RUN mvn -B -q -DskipTests dependency:go-offline || true

COPY src ./src
RUN mvn -B -DskipTests package \
    && cp target/myapp-*.jar /bina/app.jar

# ---------- Peringkat 2: imej masa jalan ----------
# Alpine: imej lebih kecil. JRE sahaja, bukan JDK.
FROM eclipse-temurin:21-jre-alpine

# Pengguna dahulu, supaya COPY boleh terus menetapkan pemilik.
# Jangan chown -R /app selepas COPY: app.jar akan disalin ke lapisan baharu
# dan imej jadi dua kali ganda besar.
RUN addgroup -S myapp && adduser -S -G myapp myapp \
    && mkdir -p /app/uploads \
    && chown myapp:myapp /app/uploads

WORKDIR /app
COPY --from=bina --chown=myapp:myapp /bina/app.jar /app/app.jar

USER myapp

# C.UTF-8: label dan teks Melayu kekal betul. Java 18+ sudah guna UTF-8,
# tetapan ini untuk alat lain dalam imej.
ENV LANG=C.UTF-8 \
    TZ=Asia/Kuala_Lumpur \
    SPRING_PROFILES_ACTIVE=prod \
    APP_UPLOAD_DIR=/app/uploads \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -XX:+ExitOnOutOfMemoryError"

EXPOSE 8084
VOLUME ["/app/uploads"]

# Health check guna endpoint awam /actuator/health (tanpa butiran).
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
    CMD wget -qO- http://127.0.0.1:8084/actuator/health | grep -q '"status":"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
