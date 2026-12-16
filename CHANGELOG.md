## [1.2.0-dev.11](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.10...v1.2.0-dev.11) (2026-12-16)

### ✨ New Features

* remove telemetry from the Wear OS Clock ([3f1a76e](https://github.com/senatorhaa/morphe-patches/commit/3f1a76e870fc8ee5dc9c38394d71664a6d651e82))

### 🐛 Bug Fixes

* build the watch APK with Remove telemetry ([231335e](https://github.com/senatorhaa/morphe-patches/commit/231335eb85d01ac5e7bae35b43545d11e99a8e6b))

## [1.2.0-dev.10](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.9...v1.2.0-dev.10) (2026-12-16)

### ✨ New Features

* add an OpenWeatherMap weather source to the extension ([25af60d](https://github.com/senatorhaa/morphe-patches/commit/25af60d2cac472e3fe961be2b22dfd03884e85d1))
* add an openWeatherMapKey option to the weather patch ([fc9298e](https://github.com/senatorhaa/morphe-patches/commit/fc9298eb4a700ba4978511fd0f76319fa5deaf79))
* add the Remove telemetry patch for the phone Clock ([d3cd743](https://github.com/senatorhaa/morphe-patches/commit/d3cd743006e1ab37ff137a797c4939639f930a99))

### 🐛 Bug Fixes

* fail on ambiguous telemetry hook lookups instead of guessing ([37f7959](https://github.com/senatorhaa/morphe-patches/commit/37f79597d19c1cf2f0037c6e83689994b8cffdf6))

## [1.2.0-dev.9](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.8...v1.2.0-dev.9) (2026-12-16)

### ✨ New Features

* add a package name option to Change package name ([acb58a0](https://github.com/senatorhaa/morphe-patches/commit/acb58a0a3d0369cac00104862073b8c96b920aaa))

## [1.2.0-dev.8](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.7...v1.2.0-dev.8) (2026-12-16)

### ✨ New Features

* name the patched apps Clock and Clock (Wear OS) by default ([71f6aba](https://github.com/senatorhaa/morphe-patches/commit/71f6aba70c6141e882e72e37932474462a002f4a))

## [1.2.0-dev.7](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.6...v1.2.0-dev.7) (2026-12-16)

### ✨ New Features

* add the clock extension module with WMO condition mapping ([c9fc6e3](https://github.com/senatorhaa/morphe-patches/commit/c9fc6e3b31fa2b967c7bb622014f6af4f18fd085))
* add the location permission and an in-app weather switch ([4838340](https://github.com/senatorhaa/morphe-patches/commit/4838340f21aba768e6f02243b11a57295e90816e))
* add the Open-Meteo weather patch that merges the extension ([d97ea91](https://github.com/senatorhaa/morphe-patches/commit/d97ea91bc43ae5fc44cca67b9c83a6e60681ae90))
* ask for the location from the weather opt-in tap ([5e96354](https://github.com/senatorhaa/morphe-patches/commit/5e963544e4474d15269d0b7ce938d4691ac77b75))
* fetch and cache Open-Meteo forecasts in the clock extension ([96cefc7](https://github.com/senatorhaa/morphe-patches/commit/96cefc77745d6d5566415f9fe215538686f7f6af))
* generate the weather bridge from the Clock's model classes ([00c2c22](https://github.com/senatorhaa/morphe-patches/commit/00c2c225bb1a87a8aab5f8eae7b81e0be58ae824))
* keep Clock weather enabled without Google Weather ([f926abd](https://github.com/senatorhaa/morphe-patches/commit/f926abd5b1544110ac318d53e7bac2759478d998))
* load Clock weather from Open-Meteo ([00b05da](https://github.com/senatorhaa/morphe-patches/commit/00b05da921b119d144d31655cd5198470588b96f))

### 🐛 Bug Fixes

* do not log coordinates ([1c4d461](https://github.com/senatorhaa/morphe-patches/commit/1c4d4613b4ae0d5a3a56b587acaa1d7310dc7cf0))
* finish the location request cleanly ([ab9cbec](https://github.com/senatorhaa/morphe-patches/commit/ab9cbec29e01e3f74378ff5b756d93e090874046))
* keep the previous local weather when no location is known ([1aee511](https://github.com/senatorhaa/morphe-patches/commit/1aee5112ab3db62b1a6f38a25de9d103b94a043b))
* let lint accept the last-known-location call ([1eba9e7](https://github.com/senatorhaa/morphe-patches/commit/1eba9e787878d0f517ff5a84c32a272c753ab994))
* pass a missing sunrise or sunset as null ([2a7973d](https://github.com/senatorhaa/morphe-patches/commit/2a7973d56f877a733c1d7d92d517a51ffac9bc93))
* read the Clock switch from device protected storage only ([69041e7](https://github.com/senatorhaa/morphe-patches/commit/69041e7631aa5d830749f89949b43694a0bb4896))
* send a generic User-Agent and describe what the app sends ([db5c6e3](https://github.com/senatorhaa/morphe-patches/commit/db5c6e3fa1dfd3ba48b1868e06c7bc2df937e1e1))

## [1.2.0-dev.6](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.5...v1.2.0-dev.6) (2026-12-16)

### ✨ New Features

* rename the patched Clock package to dev.senatorhaa.unclock ([ef04913](https://github.com/senatorhaa/morphe-patches/commit/ef04913caf76af5dbca3f86cf820c09fec2389a0))

## [1.2.0-dev.5](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.4...v1.2.0-dev.5) (2026-12-15)

### ✨ New Features

* fix online city search in the renamed Clock ([cf5c8da](https://github.com/senatorhaa/morphe-patches/commit/cf5c8da77a19337f17f6bb41cebf5cb7d39c4c55))

### 🐛 Bug Fixes

* keep the Wear listener caller check on Play services ([4b22a63](https://github.com/senatorhaa/morphe-patches/commit/4b22a63f9e9ccc4ca0f6d0075a63341f031788b9))

## [1.2.0-dev.4](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.3...v1.2.0-dev.4) (2026-12-15)

### ✨ New Features

* name the patched watch Clock unClock (Wear OS) ([ab0dd27](https://github.com/senatorhaa/morphe-patches/commit/ab0dd27baf470be630d8c5e0980dcc11989b3bff))

## [1.2.0-dev.3](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.2...v1.2.0-dev.3) (2026-12-15)

### ✨ New Features

* keep the watch connection on Play services with microG-RE ([11411cd](https://github.com/senatorhaa/morphe-patches/commit/11411cd583610bb9c4641a0b2b4d18bc6bbda8d1))

## [1.2.0-dev.2](https://github.com/senatorhaa/morphe-patches/compare/v1.2.0-dev.1...v1.2.0-dev.2) (2026-12-15)

### ✨ New Features

* make the patched Clock app name an option ([f91b13f](https://github.com/senatorhaa/morphe-patches/commit/f91b13fe0c1a1b42b5f5de377eff79e06ef52933))

### 🐛 Bug Fixes

* bypass Play services signature check for microG-RE ([3e255fb](https://github.com/senatorhaa/morphe-patches/commit/3e255fb81a51f259db5bdefd67b5377064219849))

## [1.2.0-dev.1](https://github.com/senatorhaa/morphe-patches/compare/v1.1.0...v1.2.0-dev.1) (2026-12-15)

### ✨ New Features

* add microG-RE support patch for phone Clock ([3a93beb](https://github.com/senatorhaa/morphe-patches/commit/3a93beb43dfee43fde547e894bcf3b8313f8ac2f))

## [1.1.0](https://github.com/senatorhaa/morphe-patches/compare/v1.0.0...v1.1.0) (2026-12-15)

### ✨ New Features

* name the patched phone Clock unClock ([ce59ec9](https://github.com/senatorhaa/morphe-patches/commit/ce59ec9f5bb8b567ae3087c0202200283e5aec14))

## 1.0.0 (2026-12-15)

### ✨ New Features

* add Wear OS build script with update check ([4ec4e59](https://github.com/senatorhaa/morphe-patches/commit/4ec4e59327fab9540af3746ee900e035340b5e54))
* allow Clock on non-Pixel Wear OS watches ([d74c8b2](https://github.com/senatorhaa/morphe-patches/commit/d74c8b2c77d67b9fb67b4e6aa909047bc9ab775d))
* change Clock package name for alarm sync ([95df611](https://github.com/senatorhaa/morphe-patches/commit/95df611743945e6c6e6dc9a3030b5282e74c49f0))
* rename the patched Clock app to Clock Sync ([1c984fa](https://github.com/senatorhaa/morphe-patches/commit/1c984fa839a5aae2ece57c8c2745119aa12603e7))
