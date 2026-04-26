# DeAddictMe

DeAddictMe is a personal "self-defense" Android application designed to help users disengage from addictive apps (social media, short-video platforms, infinite-scroll feeds) by quietly making them **feel broken** rather than locked.

## 🚀 The Vision

Unlike most digital-wellbeing apps that use a "hard wall" approach, DeAddictMe focuses on degrading the experience. By inducing random, short connectivity drops on selected apps, scrolling feels sluggish, videos buffer, and comments fail to post. This approach aims to kill the dopamine loop quietly, leading the user to put the phone down out of boredom rather than rebellion.

## 🛠️ How it Works

DeAddictMe uses a local **`android.net.VpnService`** to selectively interfere with the network traffic of specific package names.

- **Non-Root**: Works on stock Android without requiring root or device-owner privileges.
- **Selective Interference**: Captures traffic only for user-selected apps.
- **Intermittent Disruptions**: Instead of a permanent block, it toggles a tunnel up and down on a randomized schedule (e.g., 60s drop every 90s), simulating a flaky connection.
- **Privacy Focused**: All traffic processing happens locally on the device.

## ✨ Features (MVP)

- **App Picker**: Select which apps you want to "de-addict" from.
- **Focus Sessions**: Start sessions with customizable durations (25, 50, 90 minutes).
- **Graduated Friction**: To stop a session early, a 10-second countdown confirmation is required to prevent impulsive bypassing.
- **Foreground Service**: Ensures the session remains active even when the app is closed.

## 📱 Tech Stack

- **Platform**: Android 7.0+ (API 24+)
- **Language**: Kotlin
- **UI**: Jetpack Compose (Material 3)
- **Dependency Injection**: Hilt
- **Asynchronous Programming**: Coroutines & Flow
- **Data Storage**: DataStore (Preferences)

## 🏗️ Architecture

The project follows a clean, single-module architecture (for MVP) with the following layers:

- `ui`: Jetpack Compose screens and ViewModels.
- `service`: VPN implementation and session management logic.
- `domain`: Core business models and state definitions.
- `data`: Repository implementations for preferences and app listing.

## 🤝 Anti-Bypass Philosophy

DeAddictMe is built to help, not to be a prison. It uses **graduated friction** rather than hard locks. The goal is to provide enough resistance to break the habit loop while keeping the user in ultimate control.

---

*Developed by Tech Heroes*
