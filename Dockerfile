FROM eclipse-temurin:25-jre

WORKDIR /app

RUN mkdir -p /app/data

COPY build/libs/birthminder.jar /app/birthminder.jar

ENV TZ=Asia/Seoul
ENV BIRTHMINDER_DATABASE_URL=r2dbc:h2:file:////app/data/db

ENTRYPOINT ["java", "-jar", "/app/birthminder.jar"]
