# Dariokisumo Android Patches

Custom Morphe patches for Android apps, maintained by Dariokisumo.

## ❓ About

This repository contains independent patches for apps I use. The current project adds a **Recent** entry to the Material Files 1.7.5 navigation drawer, with a list of recently modified files.

### How to use these patches

Click the button below, or manually add this repo url to Morphe Manager: https://github.com/Dariokisumo/morphe-patches-template

<a href="https://morphe.software/add-source?github=Dariokisumo/morphe-patches-template">
  <img src=".github/assets/add-to-morphe.svg" alt="Add to Morphe" height="48">
</a>

## 🩹 Patches list

<!-- PATCHES_START -->
> **[v1.0.0-dev.13](https://github.com/Dariokisumo/morphe-patches-template/releases/tag/v1.0.0-dev.13)**&nbsp;&nbsp;&middot;&nbsp;&nbsp;`dev`&nbsp;&nbsp;&middot;&nbsp;&nbsp;**4 patches** across **2 apps**&nbsp;&nbsp;&middot;&nbsp;&nbsp;[Full details](PATCHES.md)

| # | App | Patches | Version | Package |
|---|---|---|---|---|
| 1 | [**Just ಕನ್ನಡ**](PATCHES.md#just-ಕನನಡ-comsriandroidjustkannada) | 3 | `6.1.4078` | [`com.sriandroid.justkannada`](https://play.google.com/store/apps/details?id=com.sriandroid.justkannada) |
| 2 | [**Material Files**](PATCHES.md#material-files-mezhanghaiandroidfiles) | 1 | `1.7.5` | [`me.zhanghai.android.files`](https://play.google.com/store/apps/details?id=me.zhanghai.android.files) |
<!-- PATCHES_END -->

### 🛠️ Building locally

- Run `./gradlew buildAndroid`
- The built patches .mpp file is found in `patches/build/libs/patches-*.mpp`
- Patch the mpp file using [Morphe-Desktop](https://github.com/MorpheApp/morphe-desktop)
  like any other patch bundle.

See the [Morphe documentation](https://github.com/MorpheApp/morphe-documentation) for more information.

## 📜 License

Dariokisumo Android Patches are licensed under the [GNU General Public License v3.0](LICENSE)
