#!/bin/sh
set -eu

scratch=$(mktemp -d)
trap 'rm -rf -- "$scratch"' EXIT
cp -R .mvn mvnw pom.xml "$scratch/"
cd "$scratch"

mkdir -p src/test/java
fixture=src/test/java/AnnotationWrapProbe.java
cat >"$fixture" <<'EOF'
@Response(status = "201", description = "An intentionally long description that forces the annotation arguments to wrap.", header = @Header(name = "Location", description = "The absolute URL of the new product with all original query parameters removed."))
@Short("unchanged")
class AnnotationWrapProbe {
}
EOF

./mvnw -o -B spotless:apply '-DspotlessFiles=.*AnnotationWrapProbe\.java' >format.log 2>&1
cat >annotation.expected <<'EOF'
@Response(
        status = "201",
        description = "An intentionally long description that forces the annotation arguments to wrap.",
        header = @Header(
                name = "Location",
                description = "The absolute URL of the new product with all original query parameters removed."
        )
)
@Short("unchanged")
class AnnotationWrapProbe {
}
EOF
diff -u annotation.expected "$fixture"
