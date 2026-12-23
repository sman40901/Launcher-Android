# Snow Jasmine

Snow Jasmine is a free, open-source home app for Android, without ads.

It is based on [Lawnchair](https://github.com/LawnchairLauncher/lawnchair) and on Launcher3, the home app of the Android Open Source Project. It is a separate project: it is not affiliated with, or endorsed by, Lawnchair or Google. Please do not report problems with Snow Jasmine to the Lawnchair team.

## Features

- **Layout:** grid size, half-step placement, icon size and labels, for the home screen, the dock and the app drawer.
- **Icon packs:** use the icon packs that are on the phone, and change single icons.
- **Theming:** Material You colours, light and dark theme, also by sunrise and sunset.
- **Home strip:** the date, the battery level and the music that is playing, at the top of the home screen.
- **Gestures:** choose what taps and swipes on the home screen do.
- **Search:** apps, contacts, files and web results.
- **Backups:** save the layout and the settings to a file and restore them. Backups made by Lawnchair can be restored too, and layouts can be read from a Nova Launcher backup.

## Build

The app is written in Kotlin and Java. The Launcher3 base is mostly Java, and the parts added by Lawnchair and Snow Jasmine are mostly Kotlin. Both need the JDK to build.

You need JDK 21 and the Android SDK. Clone the repository with its submodules, then run:

```
./gradlew assembleLawnWithQuickstepGithubDebug
```

On Windows, use `gradlew.bat`. The APK is written to `build/outputs/apk/lawnWithQuickstepGithub/debug/`.

The app ID `app.snowjasmine.launcher` is provisional until the first release. The packages in the code keep the names they have in Lawnchair and Launcher3.

## Licence

The app as a whole is under the GNU General Public License, version 3: see [COPYING](COPYING). Most files are under the Apache License 2.0, see [LICENSE.txt](LICENSE.txt), and keep that licence. [NOTICE](NOTICE) says which part is under which licence, and that this version was modified in 2026.

"Lawnchair" is used here only to say where the code comes from. Nova Launcher is a product of its own maker and has no connection with this project.
