# Sharing istad-common through Nexus

These Gradle projects publish Maven artifacts under `kh.edu.istad`:
`istad-common-domain`, `istad-common-restapi`, `istad-common-swagger`,
`istad-common-webflux`, and the `istad-platform` BOM.

## Prepare Nexus

From the `istad-common` directory, start Nexus:

```bash
docker compose -f docker-compose.nexus.yml up -d
```

You can also use an existing Nexus server. Configure the `maven-public` Maven group with
these members:

| Repository | Type | Version policy or upstream |
| --- | --- | --- |
| `maven-releases` | Hosted | Release |
| `maven-snapshots` | Hosted | Snapshot |
| `maven-central` | Proxy | `https://repo.maven.apache.org/maven2/` |
| `gradle-plugins` | Proxy | `https://plugins.gradle.org/m2/` |

The `istad-common` build uses `maven-public` for project dependencies and
plugin resolution, including its local build conventions. The read account
needs access to `maven-public`. Give your publishing account upload access to
the hosted repositories.

The default URL for the standalone Compose file is `http://localhost:8081`.
The Nexus instance in `deployment/nexus` uses `http://127.0.0.1:8085`.
Use the server's HTTPS URL when connecting to a shared instance.

## Publish

Gradle reads `NEXUS_*` settings from the repository root's ignored `.env` file
or from `istad-common/.env` when present. Set `NEXUS_BASE_URL` to your server URL,
`NEXUS_READ_USER` and `NEXUS_READ_PASSWORD` for downloads that require
authentication, and `NEXUS_USER` and `NEXUS_PASSWORD` for uploads. Shell
environment variables override the corresponding `.env` values. Personal Gradle
properties are also supported.

Run from the `istad-common` directory with JDK 25:

```bash
./gradlew clean build publish
```

The default version is `1.0.2`. To publish a snapshot to another server:

```bash
./gradlew clean build publish \
  -PcommonVersion=1.0.3-SNAPSHOT \
  -Pnexus.baseUrl=https://nexus.example.com
```

`NEXUS_BASE_URL` also configures the server. Versions ending in `-SNAPSHOT`
go to `maven-snapshots`; other versions go to `maven-releases`. All libraries
and the BOM use the same version. Choose a new version for each release.
Existing `nexus.url` or `NEXUS_URL` settings override the complete upload URL;
remove these overrides to use automatic repository selection.

If an upload is interrupted, check the hosted repository in Nexus before
retrying. For immutable releases, skip the publish tasks for modules whose
POM, Gradle metadata, and JAR (for a library) already exist, or publish a
new version.

Within `istad-common`, `istad-common-swagger` imports the Java Platform and
gets its Springdoc version from the platform constraint.

## Use from another Gradle project

Add the repository to the consumer's dependency repositories (in
`settings.gradle` if the project centralizes repository definitions):

```groovy
repositories {
    maven {
        url = uri('http://YOUR_NEXUS_HOST:8081/repository/maven-public/')
        allowInsecureProtocol = true // omit when using HTTPS
        def readUser = providers.gradleProperty('nexus.readUser').orNull
        if (readUser != null) {
            credentials {
                username = readUser
                password = providers.gradleProperty('nexus.readPassword').orNull
            }
        }
    }
}
```

Then declare the BOM and whichever libraries you need:

```groovy
dependencies {
    implementation platform('kh.edu.istad:istad-platform:1.0.2')
    implementation 'kh.edu.istad:istad-common-domain'
    implementation 'kh.edu.istad:istad-common-webflux'
}
```

For Maven consumers, configure the same repository URL and declare a dependency:

```xml
<dependency>
    <groupId>kh.edu.istad</groupId>
    <artifactId>istad-common-domain</artifactId>
    <version>1.0.2</version>
</dependency>
```

Verify downloads from a separate project without an `includeBuild` pointing to
the local `istad-common` directory; composite builds can substitute local code.
Build that consumer with `--refresh-dependencies` and check that Nexus contains
the JARs, POMs, and BOM for the chosen version.
