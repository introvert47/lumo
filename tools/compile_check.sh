#!/bin/bash
# Compile check without Gradle. Needs: apt-get install aapt openjdk-21-jdk-headless, and
# android.jar (API 34): raw.githubusercontent.com/Sable/android-platforms/master/android-34/android.jar
# Usage (from project root): ANDROID_JAR=/path/android.jar tools/compile_check.sh
# Output: /tmp/chk/errors.txt. Compare it before and after a change.
O=/tmp/chk; rm -rf $O; mkdir -p $O/gen $O/cls
aapt2 compile --dir res -o $O/res.zip
sed 's/<manifest/<manifest package="com.android.launcher3"/' AndroidManifest-common.xml > $O/M.xml
aapt2 link -I "$ANDROID_JAR" --manifest $O/M.xml $O/res.zip --java $O/gen -o $O/r.apk --auto-add-overlay
echo 'package com.android.launcher3; public final class BuildConfig{public static final boolean DEBUG=true;public static final String APPLICATION_ID="com.hamza.lumo";public static final String VERSION_NAME="x";public static final int VERSION_CODE=1;public static final String FLAVOR="aosp";}' > $O/BuildConfig.java
javac -nowarn -Xmaxerrs 9999 -proc:none -d $O/cls -cp "$ANDROID_JAR" $(find src src_flags $O/gen -name '*.java') $O/BuildConfig.java 2>&1 | grep 'error:' | sed -E 's/:[0-9]+:/:/; s/\r//' | sort > $O/errors.txt
echo "errors: $(wc -l < $O/errors.txt)"
d=$O/Version; mkdir -p $d; javac -d $d src/com/hamza/lumo/update/Version.java tools/VersionTest.java; java -cp $d VersionTest
for t in SmartSearch AppMatch; do d=$O/$t; mkdir -p $d; javac -d $d src/com/hamza/lumo/home/$t.java tools/${t}Test.java; c=$(cd $d; find . -name ${t}Test.class | sed 's|^\./||;s|\.class$||;s|/|.|g'); java -ea -cp $d $c | tail -1; done
