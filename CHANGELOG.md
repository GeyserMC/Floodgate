# Changelog

## [0.16.3](https://github.com/minekube/connect-java/compare/0.16.2...0.16.3) (2026-12-30)


### Bug Fixes

* **core:** make local backend channel close diagnostic race-free ([#200](https://github.com/minekube/connect-java/issues/200)) ([c4e0217](https://github.com/minekube/connect-java/commit/c4e02174555d9542567b7753115329826217c5bb))

## [0.16.2](https://github.com/minekube/connect-java/compare/0.16.1...0.16.2) (2026-12-30)


### Bug Fixes

* **core:** log local backend channel close at INFO with tunnel-stream ordering ([#198](https://github.com/minekube/connect-java/issues/198)) ([12ff758](https://github.com/minekube/connect-java/commit/12ff75863ba722521301368bd397314f80c7279c))

## [0.16.1](https://github.com/minekube/connect-java/compare/0.16.0...0.16.1) (2026-12-24)


### Bug Fixes

* **spigot:** support Paper 26.4+ login listener rename and SpigotConfig removal ([#196](https://github.com/minekube/connect-java/issues/196)) ([385a9ef](https://github.com/minekube/connect-java/commit/385a9ef13277578ffb33787684ef66bbc7dfe015))

## [0.16.0](https://github.com/minekube/connect-java/compare/0.15.20...0.16.0) (2026-11-30)


### Features

* **core:** fetch Bedrock principal v2 verifier keys from the metadata document ([#186](https://github.com/minekube/connect-java/issues/186)) ([20ef015](https://github.com/minekube/connect-java/commit/20ef01561640010a2cf5cd34ba4776e64cf9b7b4))

## [0.15.20](https://github.com/minekube/connect-java/compare/0.15.19...0.15.20) (2026-11-24)


### Bug Fixes

* **core:** stop dialling a session the tunnel service abandoned ([#182](https://github.com/minekube/connect-java/issues/182)) ([b7c236c](https://github.com/minekube/connect-java/commit/b7c236c6ac82c69693e55fd654609b6c2c1be811))

## [0.15.19](https://github.com/minekube/connect-java/compare/0.15.18...0.15.19) (2026-11-24)


### Bug Fixes

* **spigot:** keep handling LOGIN_START after stripping a handshake marker ([#183](https://github.com/minekube/connect-java/issues/183)) ([43f852f](https://github.com/minekube/connect-java/commit/43f852f73f5178dc3daf818185a2bdd276713632))

## [0.15.18](https://github.com/minekube/connect-java/compare/0.15.17...0.15.18) (2026-10-28)


### Bug Fixes

* **core:** record both debug directions when the platform renames its encoder ([7e3183d](https://github.com/minekube/connect-java/commit/7e3183de79c736e5785c3d08ab7acc0903ff9f92))
* honour Paper's login-phase refusal in the fake login cycle; record both debug directions ([3d2e5c3](https://github.com/minekube/connect-java/commit/3d2e5c3fcb4702cfd71fc82ed6452b91cb9dd81f))
* **spigot:** stop driving Paper's verification after a login-phase refusal ([40f47a2](https://github.com/minekube/connect-java/commit/40f47a2e4cc0281299abd665691fe4af53957bd1))

## [0.15.17](https://github.com/minekube/connect-java/compare/0.15.16...0.15.17) (2026-10-21)


### Bug Fixes

* **config:** warn when restore-full-profile cannot run while login-reassert is disabled ([#178](https://github.com/minekube/connect-java/issues/178)) ([9e619f2](https://github.com/minekube/connect-java/commit/9e619f286ac74e215664a9660580d6702fe1ecda))

## [0.15.16](https://github.com/minekube/connect-java/compare/0.15.15...0.15.16) (2026-09-28)


### Bug Fixes

* **spigot:** attribute a tunneled login whose LOGIN_START a packet plugin consumed ([#175](https://github.com/minekube/connect-java/issues/175)) ([c031768](https://github.com/minekube/connect-java/commit/c031768b9da12085a1ad5c609284d1951f94be4d))

## [0.15.15](https://github.com/minekube/connect-java/compare/0.15.14...0.15.15) (2026-09-27)


### Bug Fixes

* **spigot:** resolve the chat packet constructor from the runtime signature type (26.3 drift) ([#170](https://github.com/minekube/connect-java/issues/170)) ([36697da](https://github.com/minekube/connect-java/commit/36697daecebaab4018a6e631bbfb5cb94b97f6c8))

## [0.15.14](https://github.com/minekube/connect-java/compare/0.15.13...0.15.14) (2026-09-27)


### Bug Fixes

* **release:** don't let a merged commit's apostrophe stall the release-please auto-merge step ([#166](https://github.com/minekube/connect-java/issues/166)) ([b265ea3](https://github.com/minekube/connect-java/commit/b265ea3a493a7bc80069d6e58407d4da39d02359))

## [0.15.13](https://github.com/minekube/connect-java/compare/0.15.12...0.15.13) (2026-09-14)


### Bug Fixes

* **release:** retry the Modrinth read-back instead of reding a released tag ([#164](https://github.com/minekube/connect-java/issues/164)) ([cb9cb85](https://github.com/minekube/connect-java/commit/cb9cb85d28d4fa2690ab31eceb91d80d0c8ecb1a))

## [0.15.12](https://github.com/minekube/connect-java/compare/0.15.11...0.15.12) (2026-09-13)


### Bug Fixes

* **connect:** report token mismatch, not org switching, for org-owned endpoint auth failures ([#162](https://github.com/minekube/connect-java/issues/162)) ([bfffb20](https://github.com/minekube/connect-java/commit/bfffb20e31c3f2c11119b18bdcc43ae7d9306cbd))

## [0.15.11](https://github.com/minekube/connect-java/compare/0.15.10...0.15.11) (2026-09-03)


### Bug Fixes

* **config:** use SnakeYAML default ctor (2.x compatible) for existing-config load ([#159](https://github.com/minekube/connect-java/issues/159)) ([c0f7840](https://github.com/minekube/connect-java/commit/c0f7840ed4f768ad0cb805a186f6753c2ead85bd))

## [0.15.10](https://github.com/minekube/connect-java/compare/0.15.9...0.15.10) (2026-09-02)


### Bug Fixes

* **config:** default legacy bedrock identity safely ([#157](https://github.com/minekube/connect-java/issues/157)) ([4932eb4](https://github.com/minekube/connect-java/commit/4932eb4931f38683b45fd6fdcafb68912fa15243))

## [0.15.9](https://github.com/minekube/connect-java/compare/0.15.8...0.15.9) (2026-08-24)


### Bug Fixes

* **bedrock:** interim default gen-0/warn until v2 producer ships ([#153](https://github.com/minekube/connect-java/issues/153)) ([7dcf9c7](https://github.com/minekube/connect-java/commit/7dcf9c767714d01a1e69f1c8e13fdeb58d4deefe))

## [0.15.8](https://github.com/minekube/connect-java/compare/0.15.7...0.15.8) (2026-08-22)


### Bug Fixes

* **core:** share Bedrock admission coordinator across injectors ([#151](https://github.com/minekube/connect-java/issues/151)) ([9cccb94](https://github.com/minekube/connect-java/commit/9cccb94c96c814e9846b0af53d6a262797d21e46))

## [0.15.7](https://github.com/minekube/connect-java/compare/0.15.6...0.15.7) (2026-08-21)


### Bug Fixes

* **connect:** log exception message when rejecting session proposals ([#148](https://github.com/minekube/connect-java/issues/148)) ([8e52409](https://github.com/minekube/connect-java/commit/8e52409de12de34d9e9039a51f1cd6857fdac51d))
* **core:** admit org-less endpoints under Bedrock identity enforcement ([#145](https://github.com/minekube/connect-java/issues/145)) ([493aa1c](https://github.com/minekube/connect-java/commit/493aa1caee9a6158f5917141090809bb455fd004))

## [0.15.6](https://github.com/minekube/connect-java/compare/0.15.5...0.15.6) (2026-08-19)


### Bug Fixes

* **connect:** recover closed admission coordinator on plugin reload ([#146](https://github.com/minekube/connect-java/issues/146)) ([18cc70d](https://github.com/minekube/connect-java/commit/18cc70d22ab0c315238bc264a0166247cc2e63dd))

## [0.15.5](https://github.com/minekube/connect-java/compare/0.15.4...0.15.5) (2026-08-09)


### Bug Fixes

* **connect:** preserve tunnel delivery and late wrappers ([#142](https://github.com/minekube/connect-java/issues/142)) ([b539e53](https://github.com/minekube/connect-java/commit/b539e53dd9e65691e19884d9f455879ce76dfa28))

## [0.15.4](https://github.com/minekube/connect-java/compare/0.15.3...0.15.4) (2026-08-09)


### Bug Fixes

* **core:** scope Bedrock principal admission to Bedrock ([#138](https://github.com/minekube/connect-java/issues/138)) ([890ec18](https://github.com/minekube/connect-java/commit/890ec181d06814418a54a483a8d38de510f3a6f2))

## [0.15.3](https://github.com/minekube/connect-java/compare/0.15.2...0.15.3) (2026-08-08)


### Bug Fixes

* **build:** stabilize tagged build identity ([#136](https://github.com/minekube/connect-java/issues/136)) ([55bdaf3](https://github.com/minekube/connect-java/commit/55bdaf3b376eb34dbb7b01e2e355ea9430e24810))

## [0.15.2](https://github.com/minekube/connect-java/compare/0.15.1...0.15.2) (2026-08-08)


### Bug Fixes

* **build:** make release publishing repeatable ([#134](https://github.com/minekube/connect-java/issues/134)) ([a4b6934](https://github.com/minekube/connect-java/commit/a4b69341535963169a9378381158ea73c699dfa9))

## [0.15.1](https://github.com/minekube/connect-java/compare/0.15.0...0.15.1) (2026-08-08)


### Bug Fixes

* **core:** isolate stale proposals from WatchService ([#131](https://github.com/minekube/connect-java/issues/131)) ([a4cb39d](https://github.com/minekube/connect-java/commit/a4cb39dbe6ed2cb00ff3691b4e8a18fcb1c190c2))

## [0.15.0](https://github.com/minekube/connect-java/compare/0.14.0...0.15.0) (2026-08-03)


### Features

* **bedrock:** consume signed principal v2 ([#129](https://github.com/minekube/connect-java/issues/129)) ([b4dfbb7](https://github.com/minekube/connect-java/commit/b4dfbb770b2753d5571d3c27c18301f36da2ac5c))

## [0.14.0](https://github.com/minekube/connect-java/compare/0.13.3...0.14.0) (2026-07-30)


### Features

* **core:** enable zero-config Bedrock identity defaults ([#90](https://github.com/minekube/connect-java/issues/90)) ([d381f42](https://github.com/minekube/connect-java/commit/d381f429d8a9f211f8eac46edddfb09b2bb313cf))

## [0.13.3](https://github.com/minekube/connect-java/compare/0.13.2...0.13.3) (2026-07-30)


### Bug Fixes

* **ci:** publish large Hangar releases by URL ([#86](https://github.com/minekube/connect-java/issues/86)) ([4b7ef5f](https://github.com/minekube/connect-java/commit/4b7ef5f39a865130aafb32227d6f840c94fa012e))

## [0.13.2](https://github.com/minekube/connect-java/compare/0.13.1...0.13.2) (2026-07-30)


### Bug Fixes

* **ci:** load Hangar page during old-tag backfills ([#84](https://github.com/minekube/connect-java/issues/84)) ([f3844cf](https://github.com/minekube/connect-java/commit/f3844cfa82421b57a42551189cf8f99d3f3bf0e8))

## [0.13.1](https://github.com/minekube/connect-java/compare/0.13.0...0.13.1) (2026-07-28)


### Bug Fixes

* **proxy:** re-assert Connect's login decision after other plugins ([#77](https://github.com/minekube/connect-java/issues/77)) ([90296bb](https://github.com/minekube/connect-java/commit/90296bb481ef92bf2ded3eaabdf2ad6ee6f2d0ba))

## [0.13.0](https://github.com/minekube/connect-java/compare/0.12.7...0.13.0) (2026-07-28)


### Features

* **api:** publish stable connect-player channel attribute ([#75](https://github.com/minekube/connect-java/issues/75)) ([974fa05](https://github.com/minekube/connect-java/commit/974fa057248140197afd771a660bbe9504e8dacf))

## [0.12.7](https://github.com/minekube/connect-java/compare/0.12.6...0.12.7) (2026-07-28)


### Bug Fixes

* **spigot:** improve diagnostics for NMS mapping drift ([#73](https://github.com/minekube/connect-java/issues/73)) ([a98e723](https://github.com/minekube/connect-java/commit/a98e723f579570b2b640333811032b03fd2fd214))

## [0.12.6](https://github.com/minekube/connect-java/compare/0.12.5...0.12.6) (2026-07-27)


### Bug Fixes

* **core:** isolate release repair from tagged build code ([#71](https://github.com/minekube/connect-java/issues/71)) ([f45f163](https://github.com/minekube/connect-java/commit/f45f16317964b04a6f5c9b10d1e7b50828de2ae9))

## [0.12.5](https://github.com/minekube/connect-java/compare/0.12.4...0.12.5) (2026-07-27)


### Bug Fixes

* fail releases without published build artifacts ([#69](https://github.com/minekube/connect-java/issues/69)) ([8f0a274](https://github.com/minekube/connect-java/commit/8f0a27472f096074e58182493a416f54ef4e89dd))

## [0.12.4](https://github.com/minekube/connect-java/compare/0.12.3...0.12.4) (2026-07-26)


### Bug Fixes

* **spigot:** support ViaVersion 5.x legacy initializer unwrapping ([#67](https://github.com/minekube/connect-java/issues/67)) ([0b44a3e](https://github.com/minekube/connect-java/commit/0b44a3e533eaeff3f8de3326dcf2171753af9a46))

## [0.12.3](https://github.com/minekube/connect-java/compare/0.12.2...0.12.3) (2026-07-24)


### Bug Fixes

* **core:** support Velocity 4 Guice injection ([#64](https://github.com/minekube/connect-java/issues/64)) ([b4bec7d](https://github.com/minekube/connect-java/commit/b4bec7d8ed850a12fbd6ee1f768f888d122ff1d2))

## [0.12.2](https://github.com/minekube/connect-java/compare/0.12.1...0.12.2) (2026-07-24)


### Bug Fixes

* **core:** align libp2p endpoint runtime constructor ([#62](https://github.com/minekube/connect-java/issues/62)) ([b617725](https://github.com/minekube/connect-java/commit/b6177259eeb050a60537665dbd9ed7790ef78e24))

## [0.12.1](https://github.com/minekube/connect-java/compare/0.12.0...0.12.1) (2026-07-22)


### Bug Fixes

* **core:** prevent Paper startup config binding collision ([#59](https://github.com/minekube/connect-java/issues/59)) ([3cab908](https://github.com/minekube/connect-java/commit/3cab908b759f440026526efbb314a88956715ccb))

## [0.12.0](https://github.com/minekube/connect-java/compare/0.11.0...0.12.0) (2026-07-15)


### Features

* **core:** support trusted Bedrock identity sessions ([#57](https://github.com/minekube/connect-java/issues/57)) ([dd34043](https://github.com/minekube/connect-java/commit/dd3404390b52f28be74386a1933906b219981951))

## [0.11.0](https://github.com/minekube/connect-java/compare/0.10.0...0.11.0) (2026-07-12)


### Features

* **core:** expose watcher health endpoint ([#29](https://github.com/minekube/connect-java/issues/29)) ([0a3ec0c](https://github.com/minekube/connect-java/commit/0a3ec0c84f4f1d2126f070497b8f6ac81d6b207b))

## [0.10.0](https://github.com/minekube/connect-java/compare/0.9.0...0.10.0) (2026-07-06)


### Features

* load bedrock identity verifier metadata ([8a95e28](https://github.com/minekube/connect-java/commit/8a95e28109a92ccada7ee9b105d55aefd062426f))

## [0.9.0](https://github.com/minekube/connect-java/compare/0.8.0...0.9.0) (2026-07-06)


### Features

* configure Bedrock identity enforcement ([664db94](https://github.com/minekube/connect-java/commit/664db945f0bc54f72ab686c59d14106d7b63c460))
* enforce Bedrock identity envelopes ([5f42659](https://github.com/minekube/connect-java/commit/5f4265905ee083155433d011db98f357a22b7131))
* enforce Bedrock identity envelopes ([63fbedb](https://github.com/minekube/connect-java/commit/63fbedb9d2b2b78e7ac4dc48b3717e0d337763de))
* reject invalid Bedrock identity sessions ([b8e4c4c](https://github.com/minekube/connect-java/commit/b8e4c4c9f56ab69b82b9e930fe3ab99c94f68ede))

## [0.8.0](https://github.com/minekube/connect-java/compare/0.7.11...0.8.0) (2026-07-05)


### Features

* add Bedrock identity verifier API ([9f059d6](https://github.com/minekube/connect-java/commit/9f059d61a6092f45c0b220bdf924417144b204b6))
* add Bedrock identity verifier API ([25d95ae](https://github.com/minekube/connect-java/commit/25d95ae1d9158aee62e3f50ba0373636f9635ff9))

## [0.7.11](https://github.com/minekube/connect-java/compare/0.7.10...0.7.11) (2026-07-04)


### Bug Fixes

* point watch token guidance at token file ([#47](https://github.com/minekube/connect-java/issues/47)) ([5783c72](https://github.com/minekube/connect-java/commit/5783c7210fb5286b545a03f6f6164fe07a88e05b))

## [0.7.10](https://github.com/minekube/connect-java/compare/0.7.9...0.7.10) (2026-07-02)


### Bug Fixes

* explain watch auth 401 failures ([#44](https://github.com/minekube/connect-java/issues/44)) ([b3afb3e](https://github.com/minekube/connect-java/commit/b3afb3eb282d062e64f636a490c7f9e9d69e1a2b))
