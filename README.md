# HOOOOP

HOOOOP is an Android fitness companion built with Kotlin and Jetpack Compose.

## Included in the Android app

- First-run profile setup for age, height, weight, body measurements, goals, experience, training location, equipment, weekly frequency, session length, limitations, food preferences and allergies.
- Goal/equipment-aware exercise recommendations with illustrated emoji cards, sets/reps, technique notes and links to exercise video searches.
- Moroccan food ideas, meal logging, and a hydration tracker.
- Workout completion, XP feedback, body-measurement capture and a daily sleep/energy check-in.
- Optional Supabase email/password authentication and private cloud writes.
- Offline-first local profile and counter persistence.

## Supabase

Project: `xgjxnpzrbicbvvgmvpxk` (EU West).

The Android client uses only the project's publishable key. User-owned writes go through Supabase Auth and the existing Row Level Security policies. The app writes profile/body measurements, workout sessions, water logs, meal logs and wellness logs.

**Offline limitation:** entries created while signed out are stored on the device but are not automatically queued for later cloud upload. Sign in before logging if you need cloud sync.

## Build

Run `gradle assembleDebug` with JDK 17 and Android SDK installed, or use GitHub Actions: **Build HOOOOP APK**. The workflow uploads the debug APK as the `HOOOOP-APK` artifact.

## Current scope

This is a functional first app release, not a medical device or a substitute for a qualified coach or clinician. Exercise choices and nutrition ideas are general guidance. The current release does not yet include automatic offline queue reconciliation, progress-photo upload/viewing, a full embedded video player, or a full historical analytics dashboard.
