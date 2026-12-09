# Cricket Live (Android)

Native Android rewrite of the Cricket Live broadcast scoreboard, match scoring console, and ball-tracking studio using Kotlin, Jetpack Compose, Material 3, Room, DataStore, and CameraX.

## Features

- **Dashboard**: Quick overview with stadium hero banner, unfinished match resume prompt, live subsystem health (Camera, Ball Tracking, Recording, Stream profiles), and one-tap navigation.
- **Setup Match**: T20 / ODI / 40-over / T10 / Custom formats, toss team swap, 11-player squads for both teams, and player portrait selection via the Android Photo Picker (`PickVisualMedia`).
- **Scoring Console**: Two-step ball staging (`CORRECT` / `INCORRECT` confirmation), bat runs (`0, 1, 2, 3, 4, 6`), Wicket dismissal workflow (Bowled, Caught, LBW, Run Out, Stumped, Hit Wicket, Mankad, Other), extras and combos (`Wd`, `Nb`, `By`, `Lb`, `Wd+By`, `Wd+Lb`, `Nb+By`, `Nb+Lb`), free-hit tracking, strike swap, mid-over bowler/batter replacements, 40-ball undo stack, 2nd innings swap, and manual chase target entry.
- **Live Preview & Ball Tracking**: CameraX rear/front camera feed + HTTP MJPEG network camera streaming, real-time color/motion `BallTrackerAnalyzer` overlay, smooth animated Auto Zoom framing (`Ultra Slow` to `Fast`), Pitch Home reset, MP4 `VideoCapture` recording with audio permission handling, and live broadcast overlay + celebration animations.
- **Overlay & Audio**: Live Score Bar & Batting/Bowling Scorecard toggles, auto-scorecard over popup, auto celebration triggers (Wicket/Six/Four), custom emoji announcements with particle rain, and offline Android `TextToSpeech` ball-by-ball commentary with voice selection.
- **Matches & Recordings**: Local Room match history, full 1st/2nd innings scorecard modal, JSON/CSV/HTML export via `FileProvider`, and recorded MP4 clip playback/sharing/deletion.
- **Camera, RTMP & System Settings**: Camera source & quality configuration, YouTube/Facebook/Custom RTMP profile management, tracking confidence/FPS tuning, real-time memory/battery/IP telemetry, and guarded factory reset.
