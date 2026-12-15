# syntax=docker/dockerfile:1
FROM jpsonic/jpsonic:115.2.0 AS original

FROM eclipse-temurin:27-jdk-alpine AS compiler

COPY --from=original /jpsonic/app/WEB-INF/classes /deps/classes
COPY --from=original /jpsonic/app/WEB-INF/lib /deps/lib

# コンパイル時に必要なServlet APIを追加
RUN apk add --no-cache curl && \
    curl -fSL --retry 3 \
      https://repo.maven.apache.org/maven2/jakarta/servlet/jakarta.servlet-api/6.1.0/jakarta.servlet-api-6.1.0.jar \
      -o /deps/jakarta-servlet.jar

COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/feature/security/ApiSecurityConfig.java /src/ApiSecurityConfig.java
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/feature/auth/rest/RESTRequestParameterProcessingFilter.java /src/
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/service/StatusService.java /src/StatusService.java
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/service/scrobbler/ListenBrainzScrobbler.java /src/ListenBrainzScrobbler.java
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/infrastructure/scanner/PodcastServiceImpl.java /src/PodcastServiceImpl.java
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/controller/PodcastChannelController.java /src/
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/controller/PodcastChannelsController.java /src/
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/controller/SubsonicRESTController.java /src/
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/controller/JAXBWriter.java /src/
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/controller/OpenSubsonicResponse.java /src/
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/controller/LrcLyrics.java /src/
COPY jpsonic-main/src/main/java/com/tesshu/jpsonic/persistence/api/entity/MediaFile.java /src/

RUN mkdir -p /patch && \
    javac --release 21 \
      -cp "/deps/classes:/deps/lib/*:/deps/jakarta-servlet.jar" \
      -d /patch \
      /src/ApiSecurityConfig.java \
      /src/RESTRequestParameterProcessingFilter.java \
      /src/StatusService.java \
      /src/ListenBrainzScrobbler.java \
      /src/PodcastServiceImpl.java \
      /src/PodcastChannelController.java \
      /src/PodcastChannelsController.java \
      /src/SubsonicRESTController.java \
      /src/JAXBWriter.java \
      /src/OpenSubsonicResponse.java \
      /src/LrcLyrics.java \
      /src/MediaFile.java

COPY install/docker/local-115.2.0/PatchMediaFile.java install/docker/local-115.2.0/TestMediaFile.java /tools/
RUN java -cp /deps/lib/jpsonic-domain-1.0.39.jar /tools/PatchMediaFile.java /deps/lib/jpsonic-domain-1.0.39.jar /domain-patch && \
    java -ea -cp "/domain-patch:/deps/classes:/deps/lib/*" /tools/TestMediaFile.java

FROM python:3.13-alpine AS dwr-patch
COPY --from=original /jpsonic/app/WEB-INF/lib/dwr-JakartaEE-4.0.0-SNAPSHOT.jar /input/dwr.jar

RUN python3 - <<'PY'
import re
from zipfile import ZipFile

entry = "org/directwebremoting/engine.js"
output = "/tmp/dwr.jar"
pattern = (
    rb'(\bvar\s+idbatch\s*=\s*\{[^;]*?'
    rb'["\']generateId["\'][^;]*?\bheaders\s*:\s*)\{\s*\}'
)

with ZipFile("/input/dwr.jar") as source:
    if source.namelist().count(entry) != 1:
        raise SystemExit("Expected exactly one DWR engine.js resource")

    original = source.read(entry)
    patched, count = re.subn(
        pattern, rb"\g<1>Object.assign({}, batch.headers)", original
    )
    if count != 1:
        raise SystemExit(f"Expected one generateId header patch, got {count}")

    with ZipFile(output, "w") as target:
        target.comment = source.comment
        for info in source.infolist():
            data = patched if info.filename == entry else source.read(info)
            target.writestr(info, data)

with ZipFile(output) as target:
    if target.testzip() is not None or target.read(entry) != patched:
        raise SystemExit("Patched DWR JAR failed verification")

print("DWR generateId header patch applied and verified")
PY


FROM original
COPY --from=compiler /patch/ /jpsonic/app/WEB-INF/classes/
COPY --from=compiler /domain-patch/ /jpsonic/app/WEB-INF/classes/
COPY jpsonic-main/src/main/webapp/WEB-INF/jsp/albumMain.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/artistMain.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/changeCoverArt.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/coverArt.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/dwr.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/editTags.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/lyrics.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/more.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/playQueue.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/playlist.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/starred.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/top.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/uploadEntry.jsp jpsonic-main/src/main/webapp/WEB-INF/jsp/videoPlayer.jsp /jpsonic/app/WEB-INF/jsp/
COPY --from=dwr-patch --chmod=0644 /tmp/dwr.jar \
    /jpsonic/app/WEB-INF/lib/dwr-JakartaEE-4.0.0-SNAPSHOT.jar
ENV JAVA_OPTS="-Xms512m -Xmx512m -Xshare:off"
