# LockedIn

Black-and-white glass study app for Class 10 students. Free, no Pro tier, no account, no ads.
Developed by Thandapanda.

## Get the APK from GitHub (no Android Studio needed)

1. Create a new GitHub repository (any name).
2. Upload **everything inside this folder** (including the hidden `.github` folder).
3. Open the repo, then **Actions**, then **Build APK**, then **Run workflow**.
4. After about 5 minutes open the finished run and download **LockedIn-apk** (bottom of the page). Unzip it to get `app-debug.apk`.
5. Copy the APK to your phone or tablet and install it (allow "Install unknown apps").

If the build fails, open the failed run, copy the red error lines and send them to Claude. This project has not been compiled by its author, so one round of fixes is possible.

## First-time setup on the phone

1. Open LockedIn, enter your name, allow notifications.
2. Android 13 and above: long-press the app icon, App info, three dots (top right), **Allow restricted settings**.
3. Settings, Accessibility, **LockedIn**, turn ON (this is the blocker).
4. Settings, Usage access, **LockedIn**, turn ON (screen time and daily limits).
5. Plan tab: type your exam dates from the official date sheet (YYYY-MM-DD).
6. Optional: More, Settings, **Uninstall protection**.
7. On Xiaomi, Oppo, Vivo, Realme, OnePlus and Samsung: set LockedIn battery to **Unrestricted** and enable Autostart, or the blocker may be stopped in the background.

## Features

- **Focus:** Pomodoro (25/5/15, 50/10/20, 90/15/30), countdown, stopwatch, Study or Rest mode, subject tag, focus sounds (rain, white, brown, space, binaural) generated on the phone.
- **Rest mode:** blocks every app and reminds you every 5, 10 or 15 minutes with your pending goals.
- **Strict mode:** stopping needs a 2-minute wait, emergency pause needs 1 minute, Settings app is blocked during focus, block lists are locked until the session ends.
- **Block:** allowed study apps, daily app limits, YouTube Shorts / Instagram Reels / Snapchat Spotlight / Facebook Reels blocker, YouTube study channels, website blocker, adult-site blocker, browser study mode.
- **Plan:** board / pre-board / PET countdown, daily goals, chapter tracker with weak chapters, suggested chapters per day, weekly auto-start study schedule.
- **Insights:** screen time, study vs distracting time, focus score, 7-day charts, best focus hour, today's replay.
- **Time wallet:** daily budget for distracting apps.
- **Garden and boss battles, XP and levels, streaks.**
- **Future self:** messages that unlock after 7, 30 or 90 days.
- **AI notes with diagram and AI coach (Pando):** paste your Anthropic API key in More, AI notes and coach. Notes are saved for offline reading.
- **Daily motivation notifications.**
- **Uninstall protection** through Android device admin.

## Honest limits

- Reels/Shorts, YouTube channel and website blocking read on-screen view names and text. They are best effort and can stop working when YouTube, Instagram or a browser updates its app.
- Apps cannot truly be "paused". LockedIn closes them instantly and shows a lock screen, which works the same in practice.
- Uninstall protection is Android's standard device-admin lock. It can be turned off from LockedIn when no strict session is running.
- Quote notifications arrive about twice a day. Android picks the exact minute.
- The chapter list is a CBSE-style starter list. Edit it in the Plan tab to match your board.
- Not included: friends and study rooms, leaderboards, wallpapers/themes, light mode, widgets, PIN lock, cloud backup, PDF reports.

## Privacy

Everything is stored on the phone. The blocker reads which app, website or YouTube/Reels page is open only to apply your rules. It never saves or uploads your screen. The API key is sent only to Anthropic when you ask for notes or coach.

## What's new in 3.0
- Fully redesigned animated glass UI: aurora background, springy buttons, staggered card entrances, count-up numbers, animated rings, growing plant, sliding nav, slide-to-start button.
- Own custom icon set drawn in code (no emoji anywhere).
- Parent/friend PIN: set a PIN in More > Settings; stopping or pausing a session then needs that PIN.
- Spaced revision: finished chapters come back after 1, 3, 7, 15 and 30 days in Plan and Home.
- Marks tracker (More): log test scores, see subject averages, weakest first.
- Bedtime detox schedule: locks the phone at night with no rest reminders.
- Session summary after every focus session, pulsing lock screen.

Note: the code could not be compiled where it was written. If the GitHub build fails, open the failed run, copy the red error lines and send them over to be fixed.
