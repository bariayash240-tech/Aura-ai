# AURA AI

An Android-first personal AI assistant designed for local-first operation.

## Vision

AURA is intended to be a friendly, natural-voice personal assistant with:
- On-device conversation using a small open-weight language model where the phone can run it.
- Local memory stored on the device with user control.
- Offline speech and text-to-speech where supported by installed Android language packs.
- Explicitly permissioned Android actions.
- An optional self-hosted server later, without requiring Gemini or ChatGPT APIs.

## Important constraints

The initial target device is a Realme 8i (Helio G96, 6 GB physical RAM, 128 GB storage; approximately 42 GB free at project start). Large language models may be slow or exceed available memory. Start with a small quantized model and benchmark before selecting a default.

A truly independent assistant does not mean training a frontier-scale model from scratch on a phone. The first version will use an openly licensed local model and AURA-owned app logic, memory, and tools. Model licensing and offline availability must be checked before bundling any model.

## Development principles

1. Local-first; no external AI API is required for core offline chat.
2. Never store API keys, passwords, signing keys, or private personal data in this repository.
3. Ask for Android permissions and user confirmation before sensitive actions.
4. Keep model, memory, voice, and Android-control layers modular.
5. Build and test one small milestone at a time.

## Planned milestones

- [ ] Android app shell and AURA identity
- [ ] Local conversation interface
- [ ] Local model runtime evaluation on the target phone
- [ ] On-device conversation memory
- [ ] Natural female-voice text-to-speech and speech input
- [ ] Permissioned Android actions
- [ ] Optional self-hosted server connection
- [ ] Performance, privacy, and security testing

## Current status

Project foundation only. No working APK has been built yet.
