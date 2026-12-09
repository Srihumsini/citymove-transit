FROM eclipse-temurin:17-jdk
WORKDIR /app
COPY . .
RUN javac Transitserver.java
CMD ["java", "TransitServer"]
