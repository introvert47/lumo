# Building from the command line (Windows)

One-time setup
1. Copy `gradlew`, `gradlew.bat` and `gradle/wrapper/gradle-wrapper.jar` from your Ori project's `android` folder into this folder (the wrapper properties file is already here, it asks for Gradle 8.9).
2. Create `local.properties` here with: `sdk.dir=C\:\\Users\\YOU\\AppData\\Local\\Android\\Sdk`
3. Use JDK 17 (the one bundled with Android Studio is fine): `set JAVA_HOME=C:\Program Files\Android\Android Studio\jbr`
4. Install SDK Platform 34 from the SDK Manager.

Build
    gradlew assembleAospDebug      -> build\outputs\apk\aosp\debug\
    gradlew assembleAospRelease    -> build\outputs\apk\aosp\release\

If the build fails, copy the first error block and send it over.
