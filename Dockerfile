# One Dockerfile for both services. Pick the module with --build-arg:
#   docker build --build-arg MODULE=log-producer -t log-producer .
#   docker build --build-arg MODULE=log-consumer -t log-consumer .
ARG MODULE=log-producer

FROM maven:3.9-eclipse-temurin-21 AS build
ARG MODULE
WORKDIR /src
# Resolve dependencies first so they are cached between code changes
COPY pom.xml .
COPY log-producer/pom.xml log-producer/
COPY log-consumer/pom.xml log-consumer/
RUN mvn -B -ntp -q dependency:go-offline -pl ${MODULE} -am || true
COPY . .
RUN mvn -B -ntp -DskipTests package -pl ${MODULE} -am \
 && cp ${MODULE}/target/${MODULE}-*.jar /app.jar

FROM eclipse-temurin:21-jre
RUN useradd --system --uid 10001 app
USER app
WORKDIR /app
COPY --from=build /app.jar app.jar
ENV JAVA_OPTS=""
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
