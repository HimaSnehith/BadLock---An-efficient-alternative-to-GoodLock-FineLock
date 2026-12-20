SHELL := powershell.exe
.SHELLFLAGS := -NoProfile -ExecutionPolicy Bypass -Command

JAVA_HOME_DIR ?= C:\Program Files\Java\jdk-21.0.12
ADB ?= $(LOCALAPPDATA)\Android\Sdk\platform-tools\adb.exe
PKG := com.dark.badlock
ACTIVITY := $(PKG)/.MainActivity
RELEASE_APK := app\build\outputs\apk\release\app-release.apk
DEBUG_APK := app\build\outputs\apk\debug\app-debug.apk

.PHONY: help clean-apk build release debug install install-debug uninstall launch deploy run logs test verify-apk

help:
	@Write-Host "Badlock Android targets:"
	@Write-Host "  make deploy        - Clean APKs, build R8 release APK, adb install -r, and launch"
	@Write-Host "  make run           - Alias for deploy"
	@Write-Host "  make release       - Build R8-optimized release APK"
	@Write-Host "  make install       - Install $(RELEASE_APK) via adb"
	@Write-Host "  make debug         - Build debug APK, install -r, and launch"
	@Write-Host "  make install-debug - Install $(DEBUG_APK) via adb"
	@Write-Host "  make uninstall     - Uninstall $(PKG) from connected device"
	@Write-Host "  make launch        - Launch $(ACTIVITY) on connected device"
	@Write-Host "  make logs          - Stream Badlock logcat output"
	@Write-Host "  make test          - Run unit tests"
	@Write-Host "  make verify-apk    - Print release APK timestamp, size, and signature"
	@Write-Host "  make clean-apk     - Remove debug and release APK output folders"

clean-apk:
	@if (Test-Path "app\build\outputs\apk\debug") { Remove-Item -Recurse -Force "app\build\outputs\apk\debug" }
	@if (Test-Path "app\build\outputs\apk\release") { Remove-Item -Recurse -Force "app\build\outputs\apk\release" }

build: release

release:
	$$env:JAVA_HOME = '$(JAVA_HOME_DIR)'; .\gradlew.bat :app:assembleRelease --no-daemon; if ($$LASTEXITCODE -ne 0) { exit $$LASTEXITCODE }

install:
	& '$(ADB)' install -r '$(RELEASE_APK)'; if ($$LASTEXITCODE -ne 0) { exit $$LASTEXITCODE }

install-debug:
	& '$(ADB)' install -r '$(DEBUG_APK)'; if ($$LASTEXITCODE -ne 0) { exit $$LASTEXITCODE }

uninstall:
	& '$(ADB)' uninstall '$(PKG)'; exit 0

launch:
	& '$(ADB)' shell am start -n '$(ACTIVITY)'; if ($$LASTEXITCODE -ne 0) { exit $$LASTEXITCODE }

deploy: clean-apk release install launch

run: deploy

debug:
	$$env:JAVA_HOME = '$(JAVA_HOME_DIR)'; .\gradlew.bat :app:assembleDebug --no-daemon; if ($$LASTEXITCODE -ne 0) { exit $$LASTEXITCODE }
	& '$(ADB)' install -r '$(DEBUG_APK)'; if ($$LASTEXITCODE -ne 0) { exit $$LASTEXITCODE }
	& '$(ADB)' shell am start -n '$(ACTIVITY)'; if ($$LASTEXITCODE -ne 0) { exit $$LASTEXITCODE }

logs:
	& '$(ADB)' logcat -s BadlockLoad BadlockFetch BadlockLaunch BadlockCache BadlockUpdate BadlockAutoRefresh AndroidRuntime

test:
	$$env:JAVA_HOME = '$(JAVA_HOME_DIR)'; .\gradlew.bat :app:testDebugUnitTest --no-daemon; if ($$LASTEXITCODE -ne 0) { exit $$LASTEXITCODE }

verify-apk:
	@Get-Item '$(RELEASE_APK)' | ForEach-Object { "$$($$_.LastWriteTime.ToString('yyyy-MM-dd HH:mm:ss')) | $$($$_.Length) bytes | $$($$_.FullName)" }
	$$env:JAVA_HOME = '$(JAVA_HOME_DIR)'; $$apksigner = Get-ChildItem -Recurse -Filter apksigner.bat "$(LOCALAPPDATA)\Android\Sdk\build-tools" | Select-Object -Last 1 -ExpandProperty FullName; & $$apksigner verify --print-certs '$(RELEASE_APK)'
