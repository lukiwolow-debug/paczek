# Gotowa checklista publikacji w Google Play — Pączek Jump

## 1. Teksty do karty sklepu (Store Listing)
- **Nazwa aplikacji (max 30 znaków):** `Pączek Jump`
- **Krótki opis (max 80 znaków):** `Skacz lukrowanym pączkiem po chmurkach, zbieraj monety i odblokuj skiny!`
- **Pełny opis:**
  > Wskocz w słodką podniebną przygodę w **Pączek Jump**!
  >
  > Steruj uroczym lukrowanym pączkiem, skacz po miękkich, ruchomych i sprężystych chmurkach, omijaj burzowe przeszkody i kolce oraz wskakuj na marudne rogaliki, aby zdobywać dodatkowe monety!
  >
  > **Co czeka na Ciebie w grze:**
  > - **5 zróżnicowanych poziomów przygody** z metą przy tęczowej fladze i oceną do 3 gwiazdek
  > - **Tryb Nieskończony** do bicia własnych rekordów dystansu i punktów
  > - **8 wyjątkowych skinów pączusia** (m.in. Truskawkowy, Czekoladowy Król, Matcha Zen, Złoty Mistrz)
  > - **5 ulepszeń mocy**: wyższy skok, podwójny skok w powietrzu, magnes na monety, dodatkowe serduszka i mnożnik monet
  > - **Bloki z niespodziankami `?`** skrywające monety oraz czasowe tarcze i magnesy
  > - **Globalny Ranking Graczy i zapis w chmurze Firebase** po zalogowaniu kontem Google
  > - **Konfigurowalne sterowanie**: zamiana stron (lewa/prawa) oraz tryb skoku dotknięciem ekranu
  > - Płynna rozgrywka w 60 FPS z automatycznym zapisem lokalnie i w chmurze

## 2. Bezpieczeństwo danych (Data Safety) i Polityka Prywatności
- **Polityka prywatności:** W ustawieniach repozytorium na GitHubie włącz **Settings → Pages → Branch: `main` / Folder: `/docs`**. Link będzie miał postać:
  `https://TWOJ_LOGIN.github.io/NAZWA_REPO/privacy-policy.html`
- **Formularz Data Safety (Google Play):** Ponieważ gra korzysta z logowania Google i rankingu w Firebase Firestore, zaznacz:
  - Zbierane dane: **Informacje osobiste (Nazwa/Nick, User ID)** oraz **Aktywność w aplikacji / Dane gry (wyniki, postępy)**.
  - Dane są szyfrowane w tranzycie (`HTTPS/TLS`), służą wyłącznie do funkcji aplikacji (zapis w chmurze, ranking) i nie są sprzedawane ani używane do reklam.
  - Pamiętaj też, aby po skonfigurowaniu podpisywania Release / Play App Signing dodać odciski **SHA-1 / SHA-256** klucza Play App Signing w konsoli Firebase (Project Settings → Android app), aby logowanie Google działało również w wersji pobranej ze sklepu Google Play!

## 3. Wygenerowanie klucza podpisującego (Upload Keystore) dla GitHub Actions
Aby GitHub automatycznie generował podpisany plik **`.aab`** do Google Play:

1. Wygeneruj własny klucz lokalnie:
   ```bash
   keytool -genkeypair -v -keystore my-upload-key.jks -keyalg RSA -keysize 2048 -validity 10000 -alias upload
   ```
2. Zakoduj go do Base64:
   - Linux / macOS: `base64 -w 0 my-upload-key.jks` (na macOS: `base64 -i my-upload-key.jks`)
   - Windows PowerShell: `[Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks"))`
3. W repozytorium GitHub dodaj w **Settings → Secrets and variables → Actions** trzy sekrety:
   - `UPLOAD_KEYSTORE_BASE64` — wynik z kroku 2
   - `STORE_PASSWORD` — hasło do keystore
   - `KEY_PASSWORD` — hasło do klucza (`upload`)

Po dodaniu tych sekretów każdy `git push` wygeneruje w zakładce **Actions** również artefakt **`paczek-jump-release-aab`** gotowy do wgrania w Google Play Console!

## 4. Gotowe grafiki sklepowe w tym folderze
- `store-assets/play-store-icon-512.png` (`512 × 512 px`) — ikona aplikacji do Google Play
- `store-assets/feature-graphic-1024x500.png` (`1024 × 500 px`) — grafika główna (Feature Graphic)
