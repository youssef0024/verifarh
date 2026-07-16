# =============================================================================
# Dockerfile - VerifaRH Backend (Spring Boot)
# Build multi-etapes : compile avec Maven+JDK complet, puis ne garde que le
# JRE minimal pour l'image finale - image finale bien plus legere et avec
# une surface d'attaque reduite (pas d'outils de build dans le conteneur final).
# =============================================================================

FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Copie du pom.xml SEUL d'abord : permet a Docker de mettre en cache les
# dependances telechargees tant que le pom.xml ne change pas, meme si le
# code source change ensuite (build bien plus rapide en developpement).
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests -B

FROM eclipse-temurin:17-jre-alpine AS runtime
WORKDIR /app

# Utilisateur non-root - principe de moindre privilege (zero-trust) :
# si le conteneur est compromis, l'attaquant n'a pas les droits root.
# Le repertoire /data/documents est cree et chowne ICI (dans le layer image),
# pour qu'un nouveau volume Docker monte dessus herite de ces permissions des
# sa creation (Docker copie le contenu/proprietaire existant du point de
# montage dans un volume nomme vide la premiere fois) - sans ca, le volume
# reste root:root et l'ecriture par cet utilisateur non-root echoue.
RUN addgroup -S verifarh && adduser -S verifarh -G verifarh && \
    mkdir -p /data/documents && chown -R verifarh:verifarh /data/documents
USER verifarh

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
