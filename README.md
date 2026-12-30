# BLACK AI AGENT

Native Android assistant foundation built with Kotlin.

## Included in v0.2
- Animated custom orb UI (visual effect; not a 3D model/avatar).
- Bengali speech recognition via Android speech services (device and network support vary).
- Text-to-speech using installed phone voices (Bengali voice availability varies).
- Local transcript and note memory in app-private storage.
- Local commands for time, camera, settings, and memory.
- Configurable OpenAI-compatible chat-completions endpoint, model, and API key. The user enters their own credentials in the app; no secret is committed to GitHub.
- Screen-capture consent prompt only. Actual screen streaming/analysis is not implemented.
- Shortcut to Android Accessibility settings only. No accessibility service or automatic UI control is included.

## Important limitations
A working cloud AI reply requires a valid provider endpoint, model name, API key, internet access, and provider quota. The app does not include a free API credential. API keys stored in app-private preferences are not committed to this repository, but this is not hardware-backed secret storage.
A full 3D human avatar, live camera/screen understanding, and broad phone automation remain future work and require careful Android permission design and device testing.

## Build
GitHub Actions builds a debug APK with JDK 17 and Gradle 8.11.1. Test on a physical Android device. This is a development build, not a production-ready autonomous agent.
