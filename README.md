# SpeakEz – AI Verbal Communication Coach

An AI-powered communication coaching app built with modern Android development practices.

## 🏗️ Architecture

- **Pattern:** Clean Architecture + MVVM
- **UI:** Jetpack Compose + Material 3
- **DI:** Hilt (Dagger)
- **Backend:** Firebase (Auth, Firestore, Cloud Functions)
- **AI:** Gemini 2.0 Flash via Cloud Functions
- **Language:** Kotlin 2.1

## 📱 Features

- 🎤 **Speech Recording** — Real-time transcription with filler word highlighting
- 🤖 **AI Analysis** — Scores across 5 dimensions (clarity, confidence, fluency, vocabulary, structure)
- 💼 **Interview Simulator** — AI-generated questions with follow-ups and feedback
- 📊 **Progress Tracking** — Charts, streaks, skill breakdowns, insights
- 🎨 **Material 3 UI** — Dynamic theming, animations, dark mode

## 📦 Module Structure

```
app/              → Main application, DI, navigation
core/domain/      → Domain models, repository interfaces, use cases
core/data/        → Firebase repositories, speech preprocessing
core/ui/          → Theme, design system, reusable components
feature/auth/     → Google Sign-In
feature/home/     → Dashboard
feature/recording/→ Speech recording & transcription
feature/analysis/ → AI feedback results
feature/interview/→ Interview simulator
feature/progress/ → Analytics & charts
feature/settings/ → Profile & preferences
backend/functions/→ Firebase Cloud Functions (Gemini AI)
```

## 🚀 Getting Started

1. Create a Firebase project at [console.firebase.google.com](https://console.firebase.google.com)
2. Enable **Authentication** → Google Sign-In
3. Create **Firestore** database
4. Download `google-services.json` → place in `app/`
5. Get a Gemini API key from [ai.google.dev](https://ai.google.dev)
6. Deploy Cloud Functions:
   ```bash
   cd backend/functions
   npm install
   firebase deploy --only functions
   ```
7. Set the Gemini API key:
   ```bash
   firebase functions:config:set gemini.api_key="YOUR_KEY"
   ```
8. Build and run the Android app

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.1 |
| UI | Jetpack Compose + Material 3 |
| Architecture | Clean Architecture + MVVM |
| DI | Hilt |
| Auth | Firebase Auth |
| Database | Cloud Firestore |
| Backend | Firebase Cloud Functions |
| AI | Gemini 2.0 Flash |
| Charts | Vico |
| Async | Coroutines + Flow |
