FROM eclipse-temurin:17-jdk AS build

RUN apt-get update && apt-get install -y ant && rm -rf /var/lib/apt/lists/*

WORKDIR /app
COPY . .

RUN ant clean dist

FROM tomcat:10.1-jdk17

RUN rm -rf /usr/local/tomcat/webapps/*

COPY --from=build /app/dist/*.war /usr/local/tomcat/webapps/ROOT.war

ENV PORT=8080
RUN sed -i 's/port="8080"/port="${PORT}"/' /usr/local/tomcat/conf/server.xml

CMD ["catalina.sh", "run"]
