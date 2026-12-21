#!/bin/sh
# Renames the template to your project: Maven coordinates, Java package, and every reference to them.
# Usage: ./rename.sh <groupId> <artifactId>    Example: ./rename.sh com.acme orders-service
set -eu

if [ $# -ne 2 ]; then
    echo "Usage: ./rename.sh <groupId> <artifactId>    Example: ./rename.sh com.acme orders-service" >&2
    exit 2
fi
new_group=$1
new_artifact=$2

if ! echo "$new_group" | grep -Eq '^[a-z][a-z0-9_]*(\.[a-z][a-z0-9_]*)*$'; then
    echo "Invalid groupId '$new_group': use lowercase segments separated by dots, such as com.acme." >&2
    exit 2
fi
if ! echo "$new_artifact" | grep -Eq '^[a-z][a-z0-9]*(-[a-z0-9]+)*$'; then
    echo "Invalid artifactId '$new_artifact': use lowercase letters, digits, and hyphens, such as orders-service." >&2
    exit 2
fi

cd "$(dirname "$0")"
if [ -n "$(git status --porcelain)" ]; then
    echo "Commit or stash your changes before renaming." >&2
    exit 1
fi

project_value() {
    awk -v tag="$1" '
        /<\/parent>/ { after_parent = 1; next }
        after_parent && index($0, "<" tag ">") {
            sub(".*<" tag ">", ""); sub("</" tag ">.*", ""); print; exit
        }' pom.xml
}

old_group=$(project_value groupId)
old_artifact=$(project_value artifactId)
old_segment=$(echo "$old_artifact" | sed 's/-//g')
new_segment=$(echo "$new_artifact" | sed 's/-//g')
old_package="$old_group.$old_segment"
new_package="$new_group.$new_segment"
old_path=$(echo "$old_package" | tr . /)
new_path=$(echo "$new_package" | tr . /)

if [ "$old_package" = "$new_package" ] && [ "$old_artifact" = "$new_artifact" ]; then
    echo "The project is already $new_group:$new_artifact." >&2
    exit 1
fi

echo "Renaming $old_group:$old_artifact ($old_package) to $new_group:$new_artifact ($new_package)"

for root in src/main/java src/test/java; do
    if [ "$old_path" != "$new_path" ] && [ -d "$root/$old_path" ]; then
        git mv "$root/$old_path" "$root/.rename-tmp"
        mkdir -p "$root/$(dirname "$new_path")"
        git mv "$root/.rename-tmp" "$root/$new_path"
        find "$root" -type d -empty -delete
    fi
done

git ls-files -z -- . ':!:mvnw' ':!:mvnw.cmd' ':!:.mvn/wrapper' ':!:rename.sh' \
    | xargs -0 grep -lI --null -e "$old_segment" -e "$old_artifact" \
    | OLD_PACKAGE=$old_package NEW_PACKAGE=$new_package \
        OLD_PATH=$old_path NEW_PATH=$new_path \
        OLD_ARTIFACT=$old_artifact NEW_ARTIFACT=$new_artifact \
        OLD_SEGMENT=$old_segment NEW_SEGMENT=$new_segment \
        OLD_GROUP=$old_group NEW_GROUP=$new_group \
        xargs -0 perl -pi -e '
            s/\Q$ENV{OLD_PACKAGE}\E/$ENV{NEW_PACKAGE}/g;
            s/\Q$ENV{OLD_PATH}\E/$ENV{NEW_PATH}/g;
            s{<groupId>\Q$ENV{OLD_GROUP}\E</groupId>}{<groupId>$ENV{NEW_GROUP}</groupId>}g if $ARGV eq "pom.xml";
            s/\Q$ENV{OLD_ARTIFACT}\E/$ENV{NEW_ARTIFACT}/g;
            s/\Q$ENV{OLD_SEGMENT}\E/$ENV{NEW_SEGMENT}/g;
        '

if ./mvnw -q spotless:apply; then
    echo "Done. Review the changes with 'git status', run './mvnw verify', then delete rename.sh."
else
    echo "Renamed, but formatting failed: run './mvnw spotless:apply' before './mvnw verify'." >&2
fi
