# MacChanger Material

**Material 3 rebuild of the legacy MacChanger 3.8, with an integrated LSPosed MAC lock — no separate add-on, no Quick Settings tile.**

إعادة بناء حديثة بتصميم Material 3 لتطبيق MacChanger 3.8، مع وحدة LSPosed مدمجة لتثبيت عنوان MAC — من غير إضافة منفصلة ومن غير بلاطة في شريط الإشعارات.

[⬇️ Download APK v4.4](apk/MacChanger-v4.4.apk) · [العربية](#العربية) · [English](#english)

---

## العربية

### المزايا
- تغيير عنوان MAC لواجهة Wi‑Fi عبر Root (`ip link set dev wlan0 address ...`) بدون إسقاط الواجهة.
- خيارات: عنوان عشوائي، العنوان الأصلي، أو عنوان من قائمة شركات التصنيع (OUI — أكثر من 20 ألف بادئة).
- حفظ العناوين، مسح شبكات Wi‑Fi، وتطبيق عنوان محفوظ عند الإقلاع.
- واجهة Material 3 بالكامل مع عربي/إنجليزي ودعم RTL وMaterial You.
- وحدة LSPosed مدمجة تمنع أندرويد من الكتابة فوق العنوان بعد إعادة اتصال Wi‑Fi.

### لقطات شاشة (العربية)
| الرئيسية | المحفوظة | المسح |
|:---:|:---:|:---:|
| ![الرئيسية](docs/screenshots/01-home-ar.png) | ![المحفوظة](docs/screenshots/02-saved-ar.png) | ![المسح](docs/screenshots/03-scan-ar.png) |

| الإعدادات | حول التطبيق |
|:---:|:---:|
| ![الإعدادات](docs/screenshots/04-settings-ar.png) | ![حول](docs/screenshots/05-about-ar.png) |

### المتطلبات
- جهاز عليه Root (Magisk / KernelSU). على Magisk الحديث غالباً يكون `su` في `/vendor/bin/su` — التطبيق يجرّب كل المسارات.
- Zygisk + LSPosed (أو Vector على أندرويد 15+) مع تفعيل الوحدة على نطاق **إطار النظام / System Framework**.
- kernel يقبل تغيير عنوان MAC عبر `ip link`.
- يعمل على Samsung OneUI وAOSP وGSI. على AOSP النقي الأمور غالباً أسهل.

### نطاق الأنظمة
| | الإصدار |
|---|---|
| التطبيق نفسه | أندرويد 7.0 (API 24) → 14 (API 34) |
| ثبات الماك عبر LSPosed | أندرويد 8.1 → 14 |
| أندرويد 15+ | استخدم Vector (غير مُختبر هنا) |
| تم الاختبار فعلياً على | Samsung A21s / أندرويد 12 |

### التثبيت والتفعيل
1. ثبّت `apk/MacChanger-v4.4.apk` ومنح صلاحية Root (أو اضغط «اطلب صلاحية الـ Root»).
2. افتح LSPosed ← الوحدات (Modules) ← **مُغيّر MAC** ← فعّل، واختر نطاق **إطار النظام** فقط.
3. أعد التشغيل **مرة واحدة**.
4. ارجع للتطبيق، اضغط **تطبيق** وأعد اتصال Wi‑Fi — العنوان هيفضل ثابت.

> الإضافة القديمة `MACsposed` كانت محتاجة تفعيل بلاطتها في شريط الإشعارات (`hookActive`). الوحدة المدمجة هنا **ما تحتاج أي بلاطة**.

### البناء من المصدر
يتطلب Android SDK وJDK 17:

```bash
./gradlew assembleDebug
```

الناتج: `app/build/outputs/apk/debug/app-debug.apk`. مكتبة Xposed API موجودة في `app/libs/` للترجمة فقط ولا تُضمّن داخل الـ APK.

### كيف يشتغل؟
- الـ Root بيستخدم `ip link set dev wlan0 address <mac>` (مع `ifconfig` كبديل)، من غير `ip link set ... down/up` لأن ده يعطّل Wi‑Fi على بعض رومات Samsung.
- وحدة LSPosed تشخد `SystemServiceManager.loadClassFromLoader(String, ClassLoader)` عشان توصل لـ `com.android.server.wifi.WifiVendorHal`، ثم تعترض `setStaMacAddress` و`setApMacAddress` وترجّع `true` — تماماً زي سلوك الإضافة القديمة.

---

## English

### Features
- Change the Wi‑Fi MAC address with root (`ip link set dev wlan0 address ...`) without bringing the interface down.
- Random MAC, real/original MAC, or a manufacturer prefix from a 20,000+ entry OUI database.
- Saved MACs, Wi‑Fi scanning, and apply-on-boot.
- Full Material 3 UI with English/Arabic, RTL and Material You support.
- Integrated LSPosed module stops Android from overwriting the MAC after Wi‑Fi reconnects.

### Screenshots (English)
| Home | Saved | Scan |
|:---:|:---:|:---:|
| ![Home](docs/screenshots/01-home-en.png) | ![Saved](docs/screenshots/02-saved-en.png) | ![Scan](docs/screenshots/03-scan-en.png) |

| Settings | About |
|:---:|:---:|
| ![Settings](docs/screenshots/04-settings-en.png) | ![About](docs/screenshots/05-about-en.png) |

### Requirements
- A rooted device (Magisk / KernelSU). Modern Magisk often uses `/vendor/bin/su`; all known paths are tried.
- Zygisk + LSPosed (or Vector on Android 15+) with this module enabled for **System Framework**.
- A kernel that accepts MAC changes via `ip link`.
- Works on Samsung OneUI, AOSP and GSI ROMs. Stock AOSP is usually simpler.

### Compatibility
| | Version |
|---|---|
| App | Android 7.0 (API 24) → 14 (API 34) |
| LSPosed MAC lock | Android 8.1 → 14 |
| Android 15+ | Use Vector (untested here) |
| Tested on | Samsung A21s / Android 12 |

### Install & enable
1. Install `apk/MacChanger-v4.4.apk` and grant root (or tap **Request root access** in the app).
2. In LSPosed: Modules → **MacChanger** → enable, scope **System Framework** only.
3. Reboot **once**.
4. Back in the app, tap **Apply** and cycle Wi‑Fi — the address stays.

> The old `MACsposed` add-on required its Quick Settings tile (`hookActive`) to be switched on. This integrated module needs **no tile**.

### Build from source
Requires Android SDK and JDK 17:

```bash
./gradlew assembleDebug
```

Output: `app/build/outputs/apk/debug/app-debug.apk`. The Xposed API jar in `app/libs/` is compile-only and is never packaged into the APK.

### How it works
- Root apply uses `ip link set dev wlan0 address <mac>` (with an `ifconfig` fallback) and deliberately avoids `down`/`up`, which disables Wi‑Fi on some Samsung builds.
- The Xposed hook intercepts `SystemServiceManager.loadClassFromLoader(String, ClassLoader)`, captures the `WifiService` `PathClassLoader`, then hooks `WifiVendorHal.setStaMacAddress` / `setApMacAddress` and returns `true` — matching the original add-on exactly.

### Disclaimer
Use this tool only on networks you own or are authorized to test. Changing a MAC address may violate network policies or local regulations.

## License
MIT — see [LICENSE](LICENSE).
