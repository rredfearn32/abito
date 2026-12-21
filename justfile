default:
    @just --list

# Postgres (docker) + API in watch mode
dev:
    cd api && npm run start:dev

# Run any npm script in api/, e.g. `just api test`
api *args:
    cd api && npm run {{args}}

# Re-export api/openapi.json from the Nest app
openapi:
    cd api && npm run export:openapi

android-build:
    cd android && ./gradlew assembleDebug

android-test:
    cd android && ./gradlew test

# Install the preview build (production API) on a connected phone
android-install-preview:
    cd android && ./gradlew installPreview
