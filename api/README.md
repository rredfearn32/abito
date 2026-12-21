# Intro

Abito helps people to meet their goals and build good habits. It does this by recording streaks of a person either
persistently following good habits, or refraining from bad habits they want to break.

## Overview

This project is the main backend API for the project. This API currently serves an Android Kotlin application, and soon
a web application.

This API lives in the [Abito monorepo](../README.md); see the root README for local setup and `just` commands.

## Deployment

The API is deployed on Vercel with Root Directory `api`. Vercel's **Ignored Build Step** is set to
`git diff --quiet HEAD^ HEAD -- .`, so a deploy is skipped when nothing under `api/` changed.

**Caveat:** this check compares only the **latest commit** with the one before it. If a push or branch has several
commits and only earlier ones touch `api/`, Vercel skips the build, and the API silently stays on the old version.

- Merge commits and squash merges are safe, because the latest commit's parent is `main` from before the merge.
- Rebase merges, and pushing several commits straight to `main`, are **not** safe when the last commit doesn't touch
  `api/`. The same goes for PR previews whose last commit doesn't touch `api/`.

To avoid this, merge PRs that change `api/` with a merge commit or a squash. If a deploy was skipped, trigger it
manually from the Vercel dashboard (**Redeploy**) or push a commit that touches `api/`.
