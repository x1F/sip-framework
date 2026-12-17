# Docker images

You can package an adapter as a Docker image with the
[Jib Maven Plugin](https://github.com/GoogleContainerTools/jib/tree/master/jib-maven-plugin). Jib
builds the image from your Maven project directly, so you do not need a `Dockerfile`.

[TOC]

## Add the Jib plugin

When you generate an adapter with the [SIP archetype](../getting-started/create-an-adapter.md), set
the parameter `useJibPlugin` to `y` (or `Y`). The archetype then adds the Jib plugin to the
generated `pom.xml`:

```xml
<plugin>
    <groupId>com.google.cloud.tools</groupId>
    <artifactId>jib-maven-plugin</artifactId>
    <version>3.5.2</version>
    <configuration>
        <from>
            <image>eclipse-temurin:21-jre</image>
        </from>
        <to>
            <image>demo</image>
        </to>
    </configuration>
    <executions>
        <execution>
            <phase>package</phase>
            <goals>
                <goal>dockerBuild</goal>
            </goals>
        </execution>
    </executions>
</plugin>
```

The image name under `to` is the `artifactId` of your adapter, `demo` in this example. For an
existing adapter, add the same `plugin` element to the `plugins` section of its `pom.xml`.

## Build the image locally

The plugin runs the `dockerBuild` goal in the `package` phase. Build the adapter as usual:

```shell
mvn package
```

The image is created in your local Docker daemon, so a Docker daemon must be running on your
machine.

## Push the image to a registry

To push the image straight to a Docker registry instead, change two things in the plugin
configuration. First, set `to.image` to the full image name in your registry:

```xml
<configuration>
    <to>
        <image>your-docker-registry.io/sip-adapter:latest</image>
    </to>
</configuration>
```

Second, use the `build` goal instead of `dockerBuild`:

```xml
<goals>
    <goal>build</goal>
</goals>
```

Then run `mvn package` again. The `build` goal pushes the image to the registry and does not need
a local Docker daemon. Jib uses the credentials of your Docker configuration or of a credential
helper to log in to the registry.

For all options, see the
[Jib Maven Plugin documentation](https://github.com/GoogleContainerTools/jib/tree/master/jib-maven-plugin).
