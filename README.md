# Low-Resource Android Calendar Widget

A Kotlin Android home-screen widget I built for fun around a practical constraint: keep it useful on a low-end phone without keeping work running in the background.

## What it does

- Shows a monthly calendar in two styles: a digital layout and a mechanical clock-style layout.
- Highlights the current date and marks Sundays and the second Saturday.
- Lets you choose an installed app to open when you tap the calendar side.
- Opens the system clock when you tap the clock side.
- Refreshes at midnight and after device boot.

## Keeping background work small

The widget uses Android `AppWidgetProvider` and `RemoteViews`. It does not run a continuous service or make network requests. Calendar updates are scheduled daily rather than refreshed frequently.

The project was designed with a low-end device in mind, but I have not measured its battery use, CPU time, or memory use yet. I’m treating “lightweight” as a design goal, not a benchmark result.

## Build and try it

1. Open this project in Android Studio and let Gradle sync.
2. Build and install it on an Android 12 or newer device (minimum SDK 31).
3. Add either calendar widget from the home-screen widget picker.
4. Choose an installed app during setup, then tap the calendar or clock area to use its shortcut.

## Built with

Kotlin · Android App Widgets · `RemoteViews` · `AlarmManager`
