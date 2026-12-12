FROM amazonlinux:2023@sha256:0b8460a39462f1efd41152593a6aa68e48b6a203fe45784196656c0792bba11f

RUN yum update && yum install -y postgresql16 awscli jq

COPY backup.sh /backup.sh

CMD ["/backup.sh"]
