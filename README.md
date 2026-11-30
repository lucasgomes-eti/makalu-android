<h1 align="center">Makalu · Android</h1>

<p align="center">
  <b>A native food delivery app built with modern Android: Kotlin, Jetpack Compose and Material 3 Expressive.</b>
</p>

<p align="center">
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203%20Expressive-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="Min SDK" src="https://img.shields.io/badge/minSdk-29-3DDC84?logo=android&logoColor=white">
  <img alt="Target SDK" src="https://img.shields.io/badge/targetSdk-37-3DDC84?logo=android&logoColor=white">
  <img alt="AGP" src="https://img.shields.io/badge/AGP-9-02303A?logo=gradle&logoColor=white">
  <img alt="CI" src="https://github.com/lucasgomes-eti/makalu-android/actions/workflows/ci.yml/badge.svg">
  <img alt="Quality gate status" src="https://sonarqube-lucasgomes-eti.up.railway.app/api/project_badges/measure?project=makalu-android&metric=alert_status&token=sqb_066e2363f6ab15da313b08df8382255b7aad4ecd">
  <img alt="Coverage" src="https://sonarqube-lucasgomes-eti.up.railway.app/api/project_badges/measure?project=makalu-android&metric=coverage&token=sqb_066e2363f6ab15da313b08df8382255b7aad4ecd">
  <img alt="Duplicated Lines (%)" src="https://sonarqube-lucasgomes-eti.up.railway.app/api/project_badges/measure?project=makalu-android&metric=duplicated_lines_density&token=sqb_066e2363f6ab15da313b08df8382255b7aad4ecd">
  <img alt="Lines of Code" src="https://sonarqube-lucasgomes-eti.up.railway.app/api/project_badges/measure?project=makalu-android&metric=ncloc&token=sqb_066e2363f6ab15da313b08df8382255b7aad4ecd">
</p>

<p align="center"><img src="docs/media/hero.png" width="320" /></p>

---

## Overview

Makalu is a food delivery platform made of three projects that I designed and built end to end.
This repository is the **customer app**, the one people use to find nearby stores, build an
order and follow it until it reaches their door.

| Project                                                    | Role                             | Stack                                                |
|------------------------------------------------------------|----------------------------------|------------------------------------------------------|
| **makalu-android** _(this repo)_                           | Customer app                     | Kotlin, Jetpack Compose, Ktor, Koin, Coroutines/Flow |
| [makalu-api](https://github.com/lucasgomes-eti/makalu-api) | REST API, single source of truth | Kotlin, Spring Boot 4, PostgreSQL + PostGIS, Flyway  |
| [makalu-web](https://github.com/lucasgomes-eti/makalu-web) | Back office for store owners     | Next.js 16, React 19, TypeScript, MUI 7              |

```mermaid
flowchart LR
    A["📱 makalu-android<br/>customer"] -- REST + JWT --> API["⚙️ makalu-api<br/>Spring Boot"]
    W["🖥️ makalu-web<br/>store owner"] -- REST + JWT --> API
    API --> DB[("PostgreSQL<br/>+ PostGIS")]
    API -- publishes order events --> MQ["📡 MQTT broker<br/>(self-hosted Emitter)"]
    MQ -- live status --> A
    MQ -- live orders --> W
```

The store owner sets up menus in the web back office. The customer orders from the app.
Every change to the order's status reaches both sides in real time.

---

## Tech stack

| Area                     | Technologies                                                                                                               |
|--------------------------|----------------------------------------------------------------------------------------------------------------------------|
| **Language**             | Kotlin 2.4 on JVM 21, with a small custom DSL for UI state and networking                                                  |
| **Asynchrony**           | Kotlin Coroutines, `StateFlow`, `SharedFlow`, `Channel`                                                                    |
| **UI**                   | Jetpack Compose, Material 3 Expressive (`MaterialExpressiveTheme`, expressive motion, loading indicators, pull-to-refresh) |
| **App start**            | AndroidX SplashScreen API with an animated vector icon                                                                     |
| **Navigation**           | Navigation Compose with type-safe `@Serializable` routes behind a custom `Navigator` abstraction                           |
| **Dependency injection** | Koin (one module per feature)                                                                                              |
| **Networking**           | Ktor Client (Auth, ContentNegotiation, Logging) + Kotlinx Serialization                                                    |
| **Realtime**             | MQTT 3.1.1 over secure WebSockets (HiveMQ client) inside a foreground service                                              |
| **Persistence**          | Jetpack DataStore with a custom serializer                                                                                 |
| **Images**               | Coil 3, plus an in-app camera/gallery picker with image cropping                                                           |
| **Maps & location**      | Google Maps Compose, Fused Location Provider, Geocoding API                                                                |
| **Testing**              | JUnit 4, MockK, kotlinx-coroutines-test, Ktor `MockEngine`, Robolectric, Espresso                                          |
| **Code quality**         | ktlint, JaCoCo (aggregated coverage), SonarQube                                                                            |
| **Build & delivery**     | Gradle Kotlin DSL, version catalog, type-safe project accessors, R8, GitHub Actions                                        |

---

## Architecture

### Feature-based multi-module project

The app is split into Gradle modules by feature. Each feature compiles on its own, so Gradle
only rebuilds what changed and builds modules in parallel. The boundaries are also enforced by
the build itself: **a feature can never depend on another feature**. Several developers or
teams could work on separate features without stepping on each other.

```mermaid
flowchart TD
    app[":app<br/>Application, MainActivity, Scaffold, NavGraph"]
    subgraph features [":features"]
        auth[auth]
        home[home]
        store[store]
        menuItem[menuItem]
        cart[cart]
        orders[orders]
        address[address]
        profile[profile]
    end
    components[":components<br/>shared Compose UI + DSL"]
    shared[":shared<br/>pure Kotlin/JVM: network, navigation, settings"]
    testing[":testing<br/>test fixtures"]
    app --> features
    features --> components
    features --> shared
    components --> shared
    testing -. testImplementation .-> features
```

| Module        | Responsibility                                                                                                                                                         |
|---------------|------------------------------------------------------------------------------------------------------------------------------------------------------------------------|
| `:app`        | Starts Koin, hosts the single `NavHost`, owns the app `Scaffold` (top bar, bottom bar, FAB) and the theme.                                                             |
| `:shared`     | **Pure Kotlin/JVM library, no Android dependency.** The Ktor `HttpClientManager`, the `Resource`/error model, navigation contracts, DataStore settings and API models. |
| `:components` | Reusable Compose UI: `ScreenContainer`, expressive buttons, banners, app bar and FAB controllers, the image cropper, and the UI DSL.                                   |
| `:features:*` | One Android library per feature. Everything is `internal` except the screen's entry point.                                                                             |
| `:testing`    | Shared test helpers: `MainDispatcherRule` and a mocked `HttpClientManager` backed by Ktor's `MockEngine`.                                                              |

Keeping `:shared` free of Android dependencies means its logic is tested on the plain JVM, with
no emulator and no Robolectric. Platform services (logger, DataStore, location client, OS
navigation) are provided by `:app` through Koin.

### Unidirectional data flow (MVI)

Every screen follows the same shape, so any screen in the codebase reads like any other:

```
XxxEntry      → gets the ViewModel from Koin, collects state with collectAsStateWithLifecycle
XxxScreen     → stateless composable (uiState, onAction), with previews
XxxUiState    → immutable data class exposed as StateFlow
XxxAction     → sealed interface of user intents, sent to a single onAction() dispatcher
XxxViewModel  → reduces actions into new state with _uiState.update { it.copy(...) }
XxxClient     → feature API client returning Resource<T>
```

ViewModels never touch the `NavController`. They call a `Navigator` interface that emits
navigation actions on a channel, and `:app` translates them into `NavHostController` calls.
This includes **navigating for a result**, for example opening the image cropper from the profile
screen and receiving the cropped image back through `SavedStateHandle`. Navigation becomes plain
Kotlin that can be unit tested.

### A small custom DSL

A handful of building blocks keep feature code short and consistent:

- **`withApiResource { … }`** wraps any Ktor call and turns it into a typed
  `Resource.Success` / `Resource.Error`. HTTP errors, malformed bodies and network exceptions
  all become one `MakaluError`, and coroutine cancellation is still propagated.
- **`Resource` operators** (`onSuccess`, `onError`, `map`) let a ViewModel read as a pipeline
  instead of nested `try/catch` blocks.
- **`UiText`** keeps strings out of the ViewModel: state holds a string resource or plain text,
  and Compose resolves it.
- **`TextFieldState` + `TextFieldErrorsAssignable`** map the API's field-level validation errors
  straight onto the matching input fields.
- **`ConfigureTopBar` / `ConfigureFab`** let a screen declare its top bar and FAB, while the
  single app `Scaffold` renders them through `CompositionLocal` controllers.

```kotlin
// Client
suspend fun getStores(categories: List<Long>): Resource<List<StoreResponse>> =
    httpClientManager.withApiResource {
        get("/stores") { parameter("categories", categories.joinToString(",")) }
    }

// ViewModel
homeClient.getStores(selected)
    .map { stores -> stores.map(StoreResponse::toUiState) }
    .onSuccess { stores -> _uiState.update { it.copy(stores = stores) } }
    .onError { error -> _uiState.update { it.copy(error = UiText.PlainText(error.message)) } }

// UI state: server validation errors land on the right field
override fun assignFieldErrors(fieldErrors: List<MakaluError.FieldError>) =
    fieldErrors.withFieldErrorsAsMap {
        copy(
            email = email.copy(error = getOrElse(::email.name) { UiText.Empty }),
            password = password.copy(error = getOrElse(::password.name) { UiText.Empty })
        )
    }
```

---

## Features

### 🚀 Animated splash screen while the app loads

The app uses the native **AndroidX SplashScreen API** with an animated vector logo. Instead of
hiding the splash as soon as the first frame is ready, it stays on screen through
`setKeepOnScreenCondition` until two things are true: the initial data is loaded (the session
is read from DataStore to decide between the login flow and the home screen) **and** the logo
intro has finished. A fast load never cuts the animation halfway, and on a slow load the
animation keeps looping. The splash then fades out with a custom exit animation, and it is
skipped on configuration changes such as rotation.

`SplashScreen API` · `Animated Vector Drawable` · `DataStore` · `Coroutines`

<p align="center"><video controls width="300"><source src="docs/media/splash.mp4" type="video/mp4"></video></p>

[splash.mp4](docs/media/splash.mp4)

[![splash.mp4]()](docs/media/splash.mp4)

[![splash.mp4]](docs/media/splash.mp4)



---

### 🎨 Dynamic color with light and dark themes

The app is built on **`MaterialExpressiveTheme`** and adapts to the user's device. On Android 12
and later it uses **Material You dynamic color**: the color scheme comes from the user's
wallpaper, so the app blends in with the rest of the system. On Android 10 and 11, where
dynamic color isn't available, it falls back to its own static light and dark schemes.

The theme follows the **system dark mode** and switches as soon as the setting changes. The
splash screen has its own light and dark variants too, with a separate background color and logo
drawable for each mode, so the app looks right from the first frame. The theme also sets the
**expressive motion scheme**, which gives components the springier Material 3 Expressive
animations.

`Material 3 Expressive` · `Dynamic color (Material You)` · `Dark theme` · `Night resource qualifiers`

<p align="center"><video controls width="300"><source src="docs/media/theme.mp4" type="video/mp4"></video></p>

---

### 🔐 JWT authentication with silent token refresh

Login and registration return an access/refresh token pair, which is persisted in **Jetpack
DataStore**. The **Ktor Auth plugin** attaches the bearer token to every request to the API.
When the access token expires and the API answers `401`, the client calls `auth/refresh`
behind the scenes, saves the new pair and **replays the original request**. The user never
notices. If the refresh token is also rejected, a `LogoutUseCase` clears the session and sends
the user back to the login graph.

Registration also has a profile picture step: pick from the gallery or take a photo with the
camera, crop it in-app and upload it.

`Ktor Client Auth` · `JWT` · `DataStore` · `Kotlinx Serialization` · `Coil`

<p align="center"><video controls width="300"><source src="docs/media/auth.mp4" type="video/mp4"></video></p>

---

### 📍 Delivery address with GPS, Google Maps and reverse geocoding

The address screen asks for the location permission, checks that the device's location
services are turned on (and offers the system dialog to enable them if not), then reads a
high-accuracy fix from the **Fused Location Provider**. The position is shown on a **Google Maps
Compose** map, and the latitude/longitude pair is **reverse geocoded** through the Google
Geocoding API. Zip code, street and number are filled in automatically, and the user only
reviews them. The coordinates are saved with the address, which is what makes the store search
below possible.

`Maps Compose` · `Fused Location Provider` · `Geocoding API` · `Runtime permissions`

<p align="center"><video controls width="300"><source src="docs/media/address.mp4" type="video/mp4"></video></p>

---

### 🗺️ Stores within a 10 km radius

The home screen lists the stores that can deliver to the user, meaning those within **10 km of
the saved address**, with optional category filters. The heavy lifting happens in the
[API](https://github.com/lucasgomes-eti/makalu-api): store and address locations are stored with
the **PostGIS** extension of PostgreSQL. The search uses
`ST_DWithin` on the `geography` type, which measures real distances in meters on the Earth's
surface instead of flat coordinate math. The query stays accurate and can use spatial indexes.

`PostGIS geography` · `ST_DWithin` · `Ktor` · `Material 3 Expressive pull-to-refresh`

<p align="center"><video controls width="300"><source src="docs/media/stores.mp4" type="video/mp4"></video></p>

---

### 🍔 Ordering an item with dynamic options

Menu items are not hard-coded in the app. Store owners create them in the
[web back office](https://github.com/lucasgomes-eti/makalu-web), together with their
**configurations**: single choice (pick a size), multiple choice (pick toppings) or quantity (add 2×
extra cheese), each option with its own extra price. The app reads the configuration
schema from the API and **renders the right controls at runtime**. It validates the choices and
recalculates the price as the user picks options. Notes can be added to each item ("no
onions").

`Ktor` · `Kotlinx Serialization` · `Server-driven UI` · `BigDecimal money formatting`

<p align="center"><video controls width="300"><source src="docs/media/menu-item.mp4" type="video/mp4"></video></p>

---

### 🛒 Checkout with per-store carts and immutable orders

Each user has **one cart per store**, persisted on the server, so a half-built order survives
app restarts and device changes. Carts from different stores never mix. When the order is
placed, the API takes a **snapshot** of everything it depends on: store name, item names,
prices, chosen options, delivery fee and delivery address. These values are copied into the
order itself, so if the store later renames an item or changes a price, past orders still show
exactly what the customer paid for.

Each order also gets a **unique 6-digit order number** that is easy to read out loud at the
counter. It is generated with **FF3 format-preserving encryption**: the result is always six
digits, and it does not expose sequential database IDs.

`Ktor` · `Server-side snapshots` · `FF3 format-preserving encryption`

<p align="center"><video controls width="300"><source src="docs/media/checkout.mp4" type="video/mp4"></video></p>

---

### 📡 Real-time order tracking

As soon as an order is placed, the app starts a **foreground service** that keeps an **MQTT**
connection open to a self-hosted broker. Each time the store moves the order forward in the web
back office (accepted → preparing → on its way → delivered), the API publishes an event. The
phone updates an **ongoing system notification** with the store name, order number, status and a
progress indicator, and plays an alert. When the order is delivered or cancelled, the service
stops by itself and the notification becomes a normal one that the user can dismiss.

How it is built:

- **REST stays the source of truth.** MQTT messages are treated as hints: on every (re)connection,
  network change or unknown event, the tracker refetches from the API, so a
  missed message never leaves the UI out of date.
- **A pure reducer** (`OrderTrackingReducer`) turns snapshots and events into new state plus
  effects (_status changed_, _finished_, _refetch_). It ignores stale or out-of-order events by
  comparing timestamps, and it is fully unit tested without Android.
- **Scoped, short-lived credentials.** The app subscribes with read-only channel keys that the
  API issues per order. Keys are renewed before they expire, and a refused subscription
  triggers a fresh key request.
- **Resilience.** The client reconnects automatically with backoff, a network callback forces
  a resync when connectivity returns, and a one-minute safety poll covers orders that have no
  live subscription.
- **No Firebase.** Updates go through an open-source broker that I host myself, so no order data
  passes through a third-party push service.
- **Shared with the web.** The same events drive the store owner's live order board in
  `makalu-web`.

`MQTT 3.1.1 over WSS` · `Foreground Service (specialUse)` · `Notifications` ·
`StateFlow / SharedFlow` · `Koin`

<p align="center"><video controls width="300"><source src="docs/media/tracking.mp4" type="video/mp4"></video></p>

---

## Quality & delivery

- **600+ JVM unit tests** covering every module: ViewModels, API clients against a Ktor
  `MockEngine`, reducers, navigation and DataStore serialization. Robolectric is used only where
  a real Android class is needed.
- **JaCoCo** aggregates coverage from every module into a single report, and Compose previews are
  excluded so they don't skew the numbers.
- **SonarQube** (self-hosted) receives coverage and ktlint reports for static analysis.
- **ktlint** enforces one code style across all Kotlin and Gradle Kotlin DSL files.
- **GitHub Actions** builds, tests and analyses every pull request. The version is calculated
  automatically and releases are signed in CI.
- **R8** shrinks, optimizes and obfuscates release builds. Each library module contributes its
  own keep rules.
- **Modern Gradle setup**: AGP 9 with built-in Kotlin, a single version catalog with bundles, and
  type-safe project accessors (`implementation(projects.features.orders)`).

---

## License

See [LICENSE.md](LICENSE.md).
