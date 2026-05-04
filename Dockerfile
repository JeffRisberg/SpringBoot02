# Copies only :common and :workflow-orchestrator plus Gradle wrapper; uses docker/*.gradle
# as the root settings/build so other repo modules are not required in the image.
#
#   docker build -f workflow-orchestrator/Dockerfile .
#
FROM 380645127026.dkr.ecr.us-west-2.amazonaws.com/jdk-base:21.33.0870df9

# Set the working directory in the container
WORKDIR /app
#print current working directory
RUN pwd

COPY ../ /app
#print contents of the current directory
RUN ls

RUN chmod +x ./gradlew

RUN ./gradlew :workflow-orchestrator:bootJar --no-daemon

RUN rm -rf ~/.gradle/caches/

RUN cp ./workflow-orchestrator/build/libs/workflow-orchestrator-1.0.0.jar ./app.jar

EXPOSE 8080

CMD ["java", "-jar", "app.jar"]
