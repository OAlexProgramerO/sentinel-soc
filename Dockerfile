FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY target/sentinel-soc-0.2.0-SNAPSHOT.jar /app/sentinel-soc.jar

USER 10001:10001

EXPOSE 8080

ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75.0", "-jar", "/app/sentinel-soc.jar"]
