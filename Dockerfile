FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY . .
RUN mv Transitserver.java TransitServer.java
RUN javac TransitServer.java
CMD ["java", "TransitServer"]
