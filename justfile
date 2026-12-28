default:
    @just --list --unsorted

# Run every check. THE entrypoint after implementing a feature.
verify: spotless build

# Check formatting and license headers
spotless:
    ./gradlew spotlessCheck --init-script gradle/init.gradle.kts --no-configuration-cache

# `build` also uploads the release mapping file to Firebase Crashlytics.
# That is a side effect, not a check, so it is excluded here.
#
# Compile debug and release, run Android lint and any unit tests
build:
    ./gradlew build -x :app:uploadCrashlyticsMappingFileRelease

# Fix formatting and add missing license headers
format:
    ./gradlew spotlessApply --init-script gradle/init.gradle.kts --no-configuration-cache
