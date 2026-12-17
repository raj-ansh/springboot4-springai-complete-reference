# syntax=docker/dockerfile:1
# SupportHub container image (Chapter 24).
# Build the jar first:   mvn -pl supporthub-app -am package
# Then, from supporthub-app/:  docker build -t supporthub-app:1.0.0 .

# Stage 1: split the executable jar into layers that change at different rates.
FROM eclipse-temurin:25-jre-noble AS builder
WORKDIR /builder
ARG JAR_FILE=target/supporthub-app-*.jar
COPY ${JAR_FILE} application.jar
RUN java -Djarmode=tools -jar application.jar extract --layers --destination extracted

# Stage 2: the runtime image.
FROM eclipse-temurin:25-jre-noble
# Fixed numeric IDs: Kubernetes runAsNonRoot can only verify a numeric USER.
RUN groupadd --system --gid 10001 spring \
    && useradd --system --uid 10001 --gid spring --no-create-home spring
WORKDIR /application

# Least-frequently-changing layers first, so a code change rebuilds only the last layer.
COPY --from=builder /builder/extracted/dependencies/ ./
COPY --from=builder /builder/extracted/spring-boot-loader/ ./
COPY --from=builder /builder/extracted/snapshot-dependencies/ ./
COPY --from=builder /builder/extracted/application/ ./

# Everything from here on runs as the unprivileged user, including the training run below.
RUN chown spring:spring /application
USER 10001:10001

# Training run: start the context, stop after refresh, and record an AOT cache (JDK 25)
# that the real start-up then reuses for faster class loading and linking.
# It runs as "spring" with its own temp directory (Boot and the embedded broker write there),
# which is deleted afterwards so no training leftovers ship in the image.
RUN mkdir training-tmp \
    && java -XX:AOTCacheOutput=app.aot -Djava.io.tmpdir=/application/training-tmp \
         -Dspring.context.exit=onRefresh -jar application.jar \
    && rm -rf /application/training-tmp

EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["java", "-XX:AOTCache=app.aot", "-jar", "application.jar"]
