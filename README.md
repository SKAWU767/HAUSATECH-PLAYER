# HausaTech Player

A lightweight Android media player application for local audio and video playback, built with Kotlin, Jetpack Compose, Material Design 3, and Jetpack Media3 ExoPlayer.

## Overview

HausaTech Player provides a focused, zero-clutter studio experience for opening, playing, and managing local audio tracks and video files on Android phones, foldables, and tablets.

## Features

- **Local Audio Playback**: Load local audio files with real metadata extraction (title, artist, album, format, duration, file size, and embedded album artwork) and a live acoustic visualizer stage.
- **Local Video Playback**: Compose-native Jetpack Media3 video viewport (`ContentFrame`) with tap-to-toggle overlay controls, aspect ratio switching (Fit, Fill/Crop, Stretch), immersive fullscreen mode, and optional keep-screen-awake support.
- **Complete Playback Controls**: Play, Pause, Stop (resets to start), interactive timeline seek slider, -10s/+10s quick skip, Previous/Next track navigation, in-app volume slider and mute toggle, playback speed (0.5x–2.0x), Shuffle, and Repeat modes (Off, All, One).
- **Zero-Permission File Loading**: Uses Android's Storage Access Framework (`OpenMultipleDocuments`) and Android Photo Picker (`PickVisualMedia`) without requesting broad storage permissions, plus `ACTION_VIEW` intent support for opening local audio/video files directly from file managers.
- **Playback Queue & Library**: Filter loaded media by All, Audio, or Video, switch tracks, remove items, or clear the queue, with persisted preferences and accessible queue URIs stored via Jetpack DataStore.
- **Adaptive Layout**: Responsive Material 3 navigation switching from bottom `NavigationBar` on phones to side `NavigationRail` and a side-by-side Player + Queue two-pane layout on large screens.

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose + Material Design 3
- **Media Engine**: AndroidX Media3 (`media3-exoplayer`, `media3-ui-compose`)
- **Navigation**: Navigation Compose with type-safe `@Serializable` routes
- **Persistence**: Jetpack DataStore Preferences
- **Build System**: Gradle Kotlin DSL (AGP 9.1.1, Android SDK 36, minSdk 26)

## Building

Run the debug APK build with Gradle:

```bash
gradle :app:assembleDebug
```
