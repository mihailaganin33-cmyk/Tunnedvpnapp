# Tunned — Android VPN-клиент (Happ / INCY подписки)

## Получить APK
**Вариант 1 (без Android Studio):** залей папку в GitHub-репозиторий → Actions → "Build APK" → Run workflow → скачай артефакт `Tunned-apk`.
Workflow сам скачивает ядро libv2ray.aar.

**Вариант 2:** Android Studio → Open → положить `libv2ray.aar` (github.com/2dust/AndroidLibXrayLite/releases) в `app/libs/` → Build → Build APK.

## Использование
Вставь ссылку подписки (+ на главной) или открой happ://, incy://, vless://, hysteria2:// ссылку.
Если панель отдаёт ссылки вместо JSON — смени User-Agent в настройках (например INCY/4.0.3).

Код не компилировался в среде автора: возможны мелкие ошибки сборки.
