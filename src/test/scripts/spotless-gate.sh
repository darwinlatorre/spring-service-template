#!/bin/sh
set -eu

scratch=$(mktemp -d)
trap 'rm -rf -- "$scratch"' EXIT
cp -R .mvn mvnw pom.xml src "$scratch/"
cd "$scratch"

./mvnw -o -B validate >validate.log 2>&1
grep -F 'check (check-java-format)' validate.log

imports=src/test/java/ImportOrderProbe.java
cat >"$imports" <<'EOF'
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.springframework.http.HttpStatus;
import lombok.Getter;
import jakarta.validation.Valid;
import javax.crypto.Cipher;
import java.util.UUID;
import com.example.servicetemplate.products.application.port.in.CreateProductUseCase;

class ImportOrderProbe {
}
EOF

./mvnw -o -B spotless:apply '-DspotlessFiles=.*ImportOrderProbe\.java' >imports.log 2>&1
sed -n '/^import /,/^class /p' "$imports" | sed '$d' >imports.actual
cat >imports.expected <<'EOF'
import java.util.UUID;

import javax.crypto.Cipher;
import jakarta.validation.Valid;

import com.example.servicetemplate.products.application.port.in.CreateProductUseCase;
import lombok.Getter;

import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertTrue;

EOF
diff -u imports.expected imports.actual

fixture=src/main/java/GateProbe.java
printf '%s\n' 'record GateProbe(String first,String second) {}' >"$fixture"
cp "$fixture" fixture.before

if ./mvnw -o -B compile >compile.log 2>&1; then
    printf '%s\n' 'Expected Spotless to reject the unformatted record.' >&2
    exit 1
else
    test "$?" -eq 1
fi
grep -F 'The following files had format violations:' compile.log
grep -F "$fixture" compile.log
if grep -E -- '--- [^ ]+:compile ' compile.log; then
    printf '%s\n' 'Compilation started before the format check failed.' >&2
    exit 1
fi
cmp "$fixture" fixture.before
