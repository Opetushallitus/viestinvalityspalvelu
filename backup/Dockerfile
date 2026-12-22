FROM amazonlinux:2023@sha256:386e13524bda53c8d004bb94298afa46ed683b5af2ffbda75f73912de14d6fb9

RUN yum update && yum install -y postgresql16 awscli jq

COPY backup.sh /backup.sh

CMD ["/backup.sh"]
