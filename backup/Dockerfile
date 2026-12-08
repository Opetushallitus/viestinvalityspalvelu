FROM amazonlinux:2023@sha256:3d8551cc614021b91b8079a8924cc32b8e95c556da686740db2ac38dec438987

RUN yum update && yum install -y postgresql16 awscli jq

COPY backup.sh /backup.sh

CMD ["/backup.sh"]
