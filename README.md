# BLACK AI AGENT

Native Android assistant foundation built with Kotlin.

## Working in this version
- Bengali speech recognition through the Android speech service (device/network support varies).
- Text-to-speech using voices installed on the phone (Bengali voice availability varies).
- Chat transcript saved locally on the device.
- One local note stored in app-private preferences.
- Basic local commands for time, camera, settings, and memory.
- Camera launch through Android's camera app.
- Android screen-capture consent prompt. Screen analysis is not implemented yet.

## Not yet implemented
- A connected generative AI brain. This requires selecting a provider and securely configuring a key or a self-hosted endpoint; never put a private API key in the public repository.
- Real-time camera understanding and screen understanding.
- Accessibility-based UI automation. This must be explicitly enabled by the user and will be limited to transparent, user-directed tasks.
- A real 3D animated avatar.

## Build
GitHub Actions builds a debug APK with JDK 17 and Gradle 8.11.1. Test on a physical Android device. This is an early development build, not a production-ready agent.
