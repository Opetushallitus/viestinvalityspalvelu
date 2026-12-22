FROM amazoncorretto:21-al2023@sha256:8f4c6f07eb3e83f9969f04b686411b31b645c07c4bc15fa420b3e10996cad45b AS build

SHELL ["/bin/bash", "-o", "pipefail", "-c"]

RUN dnf install -y git tar gzip \
    && dnf clean all

ENV NVM_DIR=/opt/nvm

WORKDIR /app

COPY .nvmrc ./
COPY scripts/lib/nvm.sh ${NVM_DIR}/nvm.sh

RUN source "$NVM_DIR/nvm.sh" --no-use \
  && nvm install


COPY viestinvalitys-ui/pnpm-workspace.yaml ./viestinvalitys-ui/pnpm-workspace.yaml
COPY . .

WORKDIR /app/viestinvalitys-ui
RUN source "$NVM_DIR/nvm.sh" --no-use \
    && nvm use \
    && corepack enable pnpm \
    && pnpm ci \
    && npm run build

WORKDIR /app
RUN ./mvnw --batch-mode -f viestinvalitys-service/pom.xml clean package -s ./codebuild-mvn-settings.xml -DskipTests

FROM amazoncorretto:21-al2023@sha256:8f4c6f07eb3e83f9969f04b686411b31b645c07c4bc15fa420b3e10996cad45b
WORKDIR /app

COPY --from=build /app/viestinvalitys-service/target/viestinvalitys-service-1.0.0.jar application.jar

COPY --chmod=755 <<"EOF" /app/entrypoint.sh
#!/usr/bin/env bash
set -o errexit -o nounset -o pipefail
exec java -Dspring.config.additional-location="classpath:/config/${ENV}.properties" -jar application.jar
EOF

ENTRYPOINT [ "/app/entrypoint.sh" ]
