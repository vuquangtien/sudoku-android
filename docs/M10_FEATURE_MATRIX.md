# M10 Feature Matrix

| Area | M10 implementation | Verification status | Limitations |
|---|---|---|---|
| Theme system | Classic Light, Classic Dark, Ocean, Forest, Warm Paper and High Contrast; palette and light/dark mode persist via DataStore | App compiled; expanded DataStore instrumentation scenario compiled | Reopen behavior and contrast not executed on a device |
| Game mode presentation | Distinct compact glyph, selected border and descriptive copy for all six existing modes; UTC reset shown for Daily | App and instrumentation APK compiled | Visual hierarchy not device-reviewed |
| Board feedback | Animated selection/related/match/conflict colors; error mismatch gets both error tint and `?`; values and manual notes crossfade; correct completed units receive a soft tint | App unit tests/build pass | Frame pacing, small displays and increased font scale not verified |
| Progress/timer | Correct-progress bar animates; Time Attack uses error container at <=30 seconds; Survival shows remaining mistake dots and numeric count | Host compile | No mobile responsiveness data |
| Navigation | Short fade and small directional offset, disabled under Reduce Motion | Host compile | Actual route motion not inspected |
| Results | Mode-specific Daily completion, Time Attack expiration and Survival failure labels; personal-best label; bounded one-shot victory particles | Host compile | Screenshots and return-route behavior not executed on device |
| Sound | Eight original generated, short local WAV cues, mapped from one-shot ViewModel gameplay events | Cue mapping JVM test passes; resources packaged in APK | Actual device playback/mix/routing unverified |
| Haptics | Optional platform haptic types for selection, entry, errors, hints and terminal events | Host compile | Actual motor response/settings behavior unverified |
| Accessibility | Existing cell semantics plus text conflict markers; touch controls retain labels; High Contrast and Reduce Motion preferences | Instrumentation APK compiles | TalkBack, contrast ratio and touch ergonomics unverified |
| Resource discipline | No added dependencies; one scoped SoundPool; fixed 18-particle finite effect; no repeating motion loop | APK and lint pass | Memory/frame profiling on hardware not run |
| Training and hints inherited from M09 | Candidate coaching and logical explanations (Naked Single, Hidden Single, Naked Pair) remain integrated | M09 source and test coverage retained | Full staged beginner tutorial/learning objectives remain incomplete; Naked Pair highlights deductions in text but does not visually mark all involved cells |
