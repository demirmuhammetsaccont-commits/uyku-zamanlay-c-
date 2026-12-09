# Uyku Zamanlayıcı (Havit PJ235 Pro için)

Projektörde çalışan, kumandayla kullanılan basit bir Android uygulaması.
Süre dolunca erişilebilirlik hizmeti ile güç menüsünden "Kapat"a basar
(bulamazsa ekranı kilitler).

## 1) APK'yı derleme

**Seçenek A – GitHub (Android Studio gerekmez):**
1. Bu klasörü yeni bir GitHub deposuna yükleyin (`.github` klasörü dahil).
2. Depoda *Actions* sekmesi → "APK derle" iş akışının bitmesini bekleyin.
3. Çalışmanın altındaki *Artifacts* bölümünden `uyku-zamanlayici-apk` dosyasını indirin (içinde `app-debug.apk` var).

**Seçenek B – Android Studio:** klasörü açın, *Build > Build APK(s)*.
Çıktı: `app/build/outputs/apk/debug/app-debug.apk`

## 2) Projektöre kurma
- USB bellekle: APK'yı belleğe kopyalayın, projektörün dosya yöneticisinden açıp kurun ("bilinmeyen kaynaklara izin ver" gerekebilir), veya
- ADB ile: `adb connect PROJEKTOR_IP:5555` ardından `adb install app-debug.apk`

## 3) Erişilebilirlik hizmetini açma (zorunlu)
Uygulamadaki "Erişilebilirlik ayarlarını aç" düğmesine basın, "Uyku Zamanlayıcı"yı açın.
Menü yoksa ADB ile:
```
adb shell settings put secure enabled_accessibility_services com.example.uykuzamanlayici/com.example.uykuzamanlayici.SleepAccessibilityService
adb shell settings put secure accessibility_enabled 1
```
Uygulamayı ADB ile açmak için: `adb shell am start -n com.example.uykuzamanlayici/.MainActivity`

## 4) Kullanım
Süreyi seçin → *Başlat*. Önce "1 dk (test)" ile deneyin.
Kapanmazsa "Eylem" düğmesiyle diğer moda geçin.
