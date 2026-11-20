# ---------- Build stage: compile, test and package the WAR ----------
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Unit tests run here; the JDBC test skips itself because no database is reachable during the build.
RUN mvn -B -q package

# ---------- Runtime stage: Tomcat 10.1 on Java 21 ----------
FROM tomcat:10.1-jre21-temurin
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && rm -rf /usr/local/tomcat/webapps/*
COPY --from=build /build/target/sheshbazar.war /usr/local/tomcat/webapps/ROOT.war
ENV JAVA_OPTS="-Xmx512m -XX:+UseSerialGC -Duser.timezone=UTC"
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=40s --retries=5 \
    CMD curl -fs http://localhost:8080/ > /dev/null || exit 1
CMD ["catalina.sh", "run"]
