# AMBIO Music integration

This directory contains the Music launcher Hub, player helpers and regression fixtures layered onto the pinned Echo Music source. The Android build copies the Hub and launcher into the generated checkout.

The 3.0.0 player overlay detects a stalled or terminated embedded video and returns to track artwork while resuming native audio at the latest reported position. The output APK is built and verified locally; this integration does not publish releases.
