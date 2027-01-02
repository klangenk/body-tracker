# Play Store listing

Limits: title 30 characters, short description 80, full description 4000.

Files: `icon-512.png` (app icon), `feature-graphic.png` (1024×500), `screenshots/en` and
`screenshots/de` (phone, 1080×1920, sample data). Bundle: `app/build/outputs/bundle/release/app-release.aab`.

## English (en-US, default)

**Title**

    Body Tracker

**Short description**

    Weight, body measurements and progress photos. Private, no account.

**Full description**

    Body Tracker keeps a simple record of how your body changes: your weight, your measurements and a photo whenever you want one.

    Everything stays on your phone. There is no account, no cloud of ours, no advertising and no tracking.

    WEIGHT
    • Enter your weight in two taps, with or without a photo
    • See the trend in a clear chart and how far you have come since your first entry

    BODY MEASUREMENTS
    • Chest, upper arm, waist, hips and thigh, with left and right separately if you like
    • Choose which places you measure, and see each one's history and chart
    • Enter values by hand or take them over from a RENPHO smart tape measure via Bluetooth

    PROGRESS PHOTOS
    • A body outline in the camera helps you take the photo the same way every time
    • Photos are stored privately in the app and only leave it in a file you export yourself

    HEALTH CONNECT
    • If you want, your weight is shared with Health Connect, so Google Health and other apps can use it
    • Off by default; photos and measurements are never shared

    ALSO
    • Delete any entry at any time
    • Export everything to a file and import it on a new phone
    • English and German
    • Light and dark theme

    Body Tracker is an independent app. It is not affiliated with or endorsed by RENPHO; the tape measure is supported unofficially and may stop working after a firmware update.

    Body Tracker is not a medical device and gives no medical advice.

## Deutsch (de-DE)

**Titel**

    Body Tracker

**Kurzbeschreibung**

    Gewicht, Körpermaße und Fortschrittsfotos. Privat und ohne Konto.

**Vollständige Beschreibung**

    Body Tracker hält fest, wie sich dein Körper verändert: dein Gewicht, deine Maße und ein Foto, wann immer du eines möchtest.

    Alles bleibt auf deinem Handy. Es gibt kein Konto, keine Cloud von uns, keine Werbung und kein Tracking.

    GEWICHT
    • Gewicht mit zwei Tippern eintragen, mit oder ohne Foto
    • Den Verlauf im Diagramm sehen und wie weit du seit dem ersten Eintrag gekommen bist

    KÖRPERMASSE
    • Brust, Oberarm, Taille, Hüfte und Oberschenkel, auf Wunsch links und rechts getrennt
    • Selbst auswählen, welche Stellen du misst, mit Verlauf und Diagramm für jede
    • Werte von Hand eingeben oder per Bluetooth von einem RENPHO-Maßband übernehmen

    FORTSCHRITTSFOTOS
    • Ein Körperumriss in der Kamera hilft, das Foto jedes Mal gleich aufzunehmen
    • Fotos werden privat in der App gespeichert und verlassen sie nur in einer Datei, die du selbst exportierst

    HEALTH CONNECT
    • Auf Wunsch wird dein Gewicht mit Health Connect geteilt, damit Google Health und andere Apps es nutzen können
    • Standardmäßig aus; Fotos und Maße werden nie geteilt

    AUSSERDEM
    • Jeden Eintrag jederzeit löschen
    • Alles in eine Datei exportieren und auf einem neuen Handy importieren
    • Deutsch und Englisch
    • Helles und dunkles Design

    Body Tracker ist eine unabhängige App. Sie steht in keiner Verbindung zu RENPHO und wird von RENPHO nicht unterstützt; das Maßband wird inoffiziell unterstützt und kann nach einem Firmware-Update nicht mehr funktionieren.

    Body Tracker ist kein Medizinprodukt und gibt keine medizinischen Ratschläge.

## Store settings

| Field | Value |
|---|---|
| App or game | App |
| Category | Health & Fitness |
| Contact email | apps.langenk@gmail.com |
| Privacy policy | https://klangenk.github.io/body-tracker/privacy.html |
| Ads | No |
| App access | All functionality is available without special access |
| Target audience | 18 and over |
| News app, government app, financial features | No |

## Data safety

The developer receives nothing, so:

- **Does your app collect or share any of the required user data types?** No.
  Data that stays on the device is not "collected" in Google's sense. The weight copied to Health
  Connect is an on-device transfer the user starts, an export goes only where the user saves it, and Android's own backup is run by the system.
- **Is all of the user data encrypted in transit?** Not applicable, the app has no network access
  (it does not request the INTERNET permission).
- **Can users request that data be deleted?** Not applicable; entries are deleted in the app and
  everything goes with an uninstall.

## Health apps declaration

- **Health features:** Health and fitness → *Nutrition and weight management*.
- **Health Connect:** yes, permission `WRITE_WEIGHT` only.
  - Why: "The user enters their body weight in the app. If they switch sharing on, each weight is
    written to Health Connect so that other health apps they use, such as Google Health, show the
    same values. The app never reads from Health Connect."
- **Medical device:** No.

## Content rating questionnaire

Category "Utility, Productivity, Communication, or Other". No violence, sexuality, language,
controlled substances, gambling or user-generated content shared with others. Photos are taken by
the user and only leave the app in a file the user exports.

## Decided in the Play Console

- Package name `de.langenk.bodytracker`, free, all countries.
- AI assets declaration: the icon and the feature graphic are labelled as made with AI, the
  screenshots are not.
