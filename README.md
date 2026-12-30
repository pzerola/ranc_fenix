# Ranč Fénix – Android aplikácia

Tento projekt obaľuje pôvodný súbor `index.html` (bez akejkoľvek zmeny obsahu alebo dizajnu) do Android aplikácie (`sk.rancfenix.app`) a obsahuje automatickú GitHub Actions kompiláciu do súboru `.apk`.

## Čo je zahrnuté
- **Presná webová aplikácia:** `app/src/main/assets/www/index.html` (identická kópia pôvodného súboru).
- **Bezpečný HTTPS kontext (`WebViewAssetLoader`):** zabezpečuje plnú funkčnosť `crypto.subtle` (SHA-256 PIN zámku), `localStorage` a `sessionStorage`.
- **Ikona aplikácie:** vygenerovaná zo vstavanej PNG ikony v `index.html` pre všetky Android rozlíšenia (`mdpi` až `xxxhdpi`, vrátane adaptívnej a okrúhlej ikony).
- **Nahrávanie fotografií koní:** podpora výberu z galérie/súborov aj priameho fotenia fotoaparátom.
- **Externé odkazy:** odkazy z poznámok pastvín (napr. Google Mapy) sa otvárajú v prehliadači alebo aplikácii Mapy.
- **Tlačidlo Späť na Androide:** postupne zatvára otvorené modálne okná, potom sa vráti na kartu *Prehľad* a až následne aplikáciu zatvorí.
- **Edge-to-edge zobrazenie (Android 15 / API 35):** stavový riadok má farbu hlavičky (`#422817`), spodná lišta farbu pozadia (`#F5EFE1`) a klávesnica nezakrýva formuláre.

## Ako vytvoriť APK na GitHube

### 1. Nahratie projektu na GitHub
Vytvorte na GitHube nový repozitár (napr. `ranc-fenix-android`) a nahrajte obsah priečinka `RancFenix-Android` (vrátane skrytého priečinka `.github/workflows/build-apk.yml`).

> **Dôležité upozornenie:** Pri nahrávaní cez webové rozhranie GitHubu môže niektorý prehliadač/systém vynechať skrytý priečinok `.github`. Najistejšie je použiť Git z príkazového riadka (alebo GitHub Desktop):
> ```bash
> cd RancFenix-Android
> git init -b main
> git add .
> git commit -m "Ranč Fénix Android aplikácia"
> git remote add origin https://github.com/VASE-MENO/ranc-fenix-android.git
> git push -u origin main
> ```
> Ak používate len webový prehliadač, po nahratí ostatných súborov skontrolujte, či v repozitári existuje `.github/workflows/build-apk.yml`. Ak chýba, vytvorte ho cez **Add file → Create new file**, zadajte cestu `.github/workflows/build-apk.yml` a vložte jeho obsah.

### 2. Spustenie kompilácie
- Po nahratí do vetvy `main` alebo `master` sa kompilácia spustí **automaticky**.
- V repozitári otvorte kartu **Actions** → **Build Android APK (Ranč Fénix)**.
- Môžete ju kedykoľvek spustiť aj ručne tlačidlom **Run workflow**.

### 3. Stiahnutie a inštalácia APK
1. Po dokončení behu (zelená fajka, zvyčajne 2–4 minúty) kliknite na daný beh.
2. V dolnej časti **Artifacts** stiahnite **`RancFenix-APK`** (bude to ZIP obsahujúci `RancFenix.apk`).
3. Rozbaľte súbor `RancFenix.apk`, skopírujte ho do telefónu s Androidom a otvorte ho.
4. Ak sa zobrazí výzva, povoľte **Inštaláciu z neznámych zdrojov** pre správcu súborov / prehliadač a dokončite inštaláciu.

## Poznámky k používaniu
- **Internet:** Pôvodný `index.html` načítava Tailwind CSS a ikony Font Awesome z CDN, preto je na prvé načítanie štýlov a ikon potrebné internetové pripojenie (následne ich WebView ukladá do vyrovnávacej pamäte).
- **Ukladanie fotiek:** Dáta aplikácie sa ukladajú do `localStorage` zariadenia (typický limit WebView je okolo 5–10 MB). Odporúčame nahrávať menšie/skomprimované fotky koní.
- **Lokálne otvorenie v Android Studiu:** Zvoľte **File → Open** a vyberte priečinok `RancFenix-Android` (obsahuje `gradle/wrapper/gradle-wrapper.properties` pre Gradle 8.10.2 a AGP 8.7.2).
