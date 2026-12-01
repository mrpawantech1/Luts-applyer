# LUT Apply

Ek simple Android app jo video par `.cube` LUT apply karta hai bina quality loss ke.

## Features
- Video import (gallery se)
- `.cube` LUT import
- 3 Quality Presets: Best / Balanced / Fast
- Advanced mode (custom CRF + preset)
- Visually lossless output (`-crf 10 -preset veryslow`)
- Audio bit-by-bit copy (100% preserved)

## Build (GitHub Actions)
1. Yeh repo GitHub par push karo
2. Actions tab kholo
3. Latest workflow run kholo
4. `LutApply-debug-apk` artifact download karo
5. APK install karo

## How to Use
1. App kholo
2. "Video Select Karo" tap karo → gallery se video chuno
3. "LUT (.cube) Select Karo" tap karo → `.cube` file chuno
4. (Optional) ⚙️ Settings se quality choose karo
5. "LUT Apply Karo" tap karo
6. Output gallery mein save ho jayegi

## Tech Stack
- Kotlin
- FFmpegKit (community maintained fork)
- AndroidX
- Material 3

## License
MIT
