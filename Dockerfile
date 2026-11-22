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
# Production Tomcat settings (no application change):
#  - RemoteIpValve: behind a TLS-terminating proxy (Render, a load balancer) requests report https and the client IP;
#  - no stack traces or server version on Tomcat's own error pages (the app has its own error page);
#  - shutdown port disabled (the container is stopped with a signal);
#  - HTTP port taken from the PORT environment variable (Render, Heroku-style hosts), default 8080 (see CMD).
RUN sed -i \
      -e 's|<Server port="8005" shutdown="SHUTDOWN">|<Server port="-1" shutdown="SHUTDOWN">|' \
      -e 's|<Connector port="8080" protocol="HTTP/1.1"|<Connector port="${sheshbazar.http.port}" protocol="HTTP/1.1"|' \
      -e 's|\(<Valve className="org.apache.catalina.valves.AccessLogValve"\)|<Valve className="org.apache.catalina.valves.RemoteIpValve" remoteIpHeader="x-forwarded-for" protocolHeader="x-forwarded-proto" />\n        <Valve className="org.apache.catalina.valves.ErrorReportValve" showReport="false" showServerInfo="false" />\n        \1|' \
      /usr/local/tomcat/conf/server.xml \
    && grep -q 'RemoteIpValve' /usr/local/tomcat/conf/server.xml \
    && grep -q '<Server port="-1"' /usr/local/tomcat/conf/server.xml \
    && grep -q 'port="${sheshbazar.http.port}"' /usr/local/tomcat/conf/server.xml
COPY --from=build /build/target/sheshbazar.war /usr/local/tomcat/webapps/ROOT.war
# Memory is sized relative to the container limit, so the same image fits a 512 MB free instance and bigger hosts.
# Override with JAVA_OPTS at run time if needed.
ENV JAVA_OPTS="-XX:MaxRAMPercentage=50 -XX:MaxMetaspaceSize=160m -XX:ReservedCodeCacheSize=48m -XX:TieredStopAtLevel=1 -Xss512k -XX:+UseSerialGC -XX:+ExitOnOutOfMemoryError -Djava.awt.headless=true -Duser.timezone=UTC"
EXPOSE 8080
HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
    CMD curl -fs "http://localhost:${PORT:-8080}/assets/img/favicon.svg" > /dev/null || exit 1
# Tomcat listens on $PORT when the host sets it, otherwise on 8080.
CMD ["sh", "-c", "export CATALINA_OPTS=\"$CATALINA_OPTS -Dsheshbazar.http.port=${PORT:-8080}\" && exec catalina.sh run"]
