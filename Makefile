.DEFAULT_GOAL := help

GRADLE_ARGS := --no-daemon --console=plain

ifeq ($(OS),Windows_NT)
GRADLEW := gradlew.bat
else
GRADLEW := ./gradlew
endif

.PHONY: help test instrumented-test apk install check clean

help:
	@echo Available commands:
	@echo   make test     Run unit tests.
	@echo   make instrumented-test  Run Android instrumentation tests on a connected device.
	@echo   make apk      Build the debug APK.
	@echo   make install  Build and install the debug app on a connected device.
	@echo   make check    Run tests and build the debug app on a connected device.
	@echo   make clean    Remove Gradle build outputs.

test:
	$(GRADLEW) :app:testDebugUnitTest $(GRADLE_ARGS)

instrumented-test:
	$(GRADLEW) :app:connectedDebugAndroidTest $(GRADLE_ARGS)

apk:
	$(GRADLEW) :app:assembleDebug $(GRADLE_ARGS)

install:
	$(GRADLEW) :app:installDebug $(GRADLE_ARGS)

check:
	$(GRADLEW) :app:testDebugUnitTest :app:installDebug $(GRADLE_ARGS)

clean:
	$(GRADLEW) clean $(GRADLE_ARGS)
