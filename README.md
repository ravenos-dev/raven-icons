# raven-icons

Build-time generation of Android vector drawables + a Compose `RavenIcons` object for all Raven OS apps,
from the SVG path data in [weaver-icons](https://github.com/maxmaster55/weaver-icons)
(shared lib, git submodule pinned at `libs/weaver-icons`).

- `generator/` – Rust bin (`raven-icons-gen`), depends on weaver-icons via cargo path dep. Re-emits each path through
  weaver's parser (relative commands and arcs become absolute `M/L/C/Z`, so Android's path parser never sees SVG-only syntax).
- `icons/` – Android library module `dev.ravenos.icons`. Gradle task `generateIcons` runs the generator before every build;
  generated output (`res/drawable/*.xml`, `RavenIcons.kt`, licence assets) is **not committed**.

## Conversion

| Set | Drawable | Notes |
|---|---|---|
| Lucide (`ic_lucide_*`) | `strokeColor` `#FF000000`, `strokeWidth=2`, `strokeLineCap=round`, `strokeLineJoin=round`, no fill | outline icons stay outlines |
| Material (`ic_material_*`) | `fillColor` `#FF000000` | filled |

Colour is black; tint at the call site (`Icon(tint = ...)`).

## Usage

```kotlin
Icon(RavenIcons.Lucide.House, contentDescription = "Home")
Icon(RavenIcons.Material.Home, contentDescription = "Home")
val id = RavenIcons.Lucide.Res.House        // @DrawableRes Int
```

## Build

```sh
git clone --recurse-submodules git@github.com:ravenos-dev/raven-icons.git
./gradlew build            # needs Rust (cargo) + JDK 17+ + Android SDK
```

`./gradlew :sheet:test` (part of `build`) also rasterises the generated XML (java.awt) to
`sheet/build/reports/contact-sheet.png` and fails if any Lucide icon is not stroked/round or renders as a filled blob.
Bump the library with `git -C libs/weaver-icons checkout <commit>` and commit the new pin.

## Support

| | |
|---|---|
| minSdk | 26 |
| ABIs | none at runtime (generator is a host Rust binary) |
| Toolchain | JDK 17+, Android SDK; Rust (`cargo`), the Android NDK (r27c tested) and `cargo install cargo-ndk` for the native part |
| Maven artifact | none: consume as a git submodule (below) |
| Status | pre-1.0, API may change |

## Install (git submodule + includeBuild)

There is no Maven publishing. Pin the library as a submodule:

```bash
git submodule add https://github.com/ravenos-dev/raven-icons libs/raven-icons
git submodule update --init --recursive
```

```kotlin
// settings.gradle.kts
includeBuild("libs/raven-icons") {
    dependencySubstitution {
        substitute(module("dev.ravenos.icons:icons")).using(project(":icons"))
    }
}

// module build.gradle.kts
dependencies { implementation("dev.ravenos.icons:icons") }
```

The app must use the same AGP and Kotlin versions as this build (Gradle refuses two AGP versions in one composite).
Alternatively `include()` the module directory under your own plugins; its build script applies plugins without versions.
The Gradle build runs `cargo ndk` for you, so `ANDROID_NDK_HOME` and cargo must be set up first.

## Third-party licences

| Component | Source | Licence |
|---|---|---|
| `libs/weaver-icons` (submodule) | https://github.com/maxmaster55/weaver-icons | MIT OR Apache-2.0; icon data Lucide (ISC), Material Icons (Apache-2.0) |

## Contributing and security

See [CONTRIBUTING.md](CONTRIBUTING.md) and [SECURITY.md](SECURITY.md). Licensed under Apache-2.0; see [LICENSE](LICENSE) and [NOTICE](NOTICE.md).

## Licences

Generator: Apache-2.0. Icon data: **Lucide – ISC**, **Material Icons – Apache-2.0**; full notices in [NOTICE.md](NOTICE.md)
and packaged in the AAR (`assets/licenses/`). Apps embedding these icons must ship those notices.

## CI

`ci/github-actions-ci.yml` is the workflow (checkout with `submodules: recursive`). Move it to `.github/workflows/ci.yml` once a token with the `workflow` scope is available (`gh auth refresh -s workflow`).
