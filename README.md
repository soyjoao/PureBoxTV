# PureBoxTV

**PureBoxTV** é um launcher leve, limpo e personalizável para **Android TV / TV Box**, criado como um fork customizado do excelente [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) (v3.6, licença MIT).

Projetado para oferecer visual moderno de cinema com **carrossel Spotlight em Full HD**, **interface de Configurações estilo tvOS** e **baixíssimo consumo de memória RAM** — testado e otimizado no dia a dia em TV Boxes com apenas **1 GB de RAM** (Allwinner H616).

> 🇧🇷 **Português (BR)** abaixo | 🇺🇸 **[English version](#english-version)**

![PureBoxTV — Tela inicial com Carrossel Spotlight](docs/screenshots/home_spotlight.png)

![PureBoxTV — Carrossel Spotlight em foco](docs/screenshots/home_showcase.png)

---

## Novidades e diferenciais em relação ao `cleanyourtv` original

- **Home responsiva em duas zonas + Densidade da grade**
  - Arquitetura independente entre a zona superior (Relógio/Clima + Spotlight ancorado acima do Dock) e a zona inferior (Dock + Grade), garantindo enquadramento perfeito em 720p, 1080p e 4K sem cortar fileiras.
  - **Densidade da grade:** `Confortável` (1 fileira / apenas Dock), `Compacta` (2 fileiras) e `Denso` (3 fileiras completas com rolagem limpa por linha).
  - **Elementos do Spotlight:** `Título + Sinopse` (com rolagem suave para sinopses longas), `Apenas Títulos` ou `Apenas Capas` (com bolinhas centralizadas acima do dock).

- **Carrossel Spotlight (até 15 itens)**
  - Recomendações reais filtradas pelos apps de streaming instalados (Netflix, Disney+, HBO Max, Prime Video, Apple TV+, YouTube, etc.) + **Continuar assistindo** (*Watch Next*) e **Canais de Prévia** locais.
  - Capas de fundo **Full HD (1920×1080) sem texto** com rotação automática e **crossfade suave em 60 FPS** via `Choreographer`.
  - Seletor visual de serviços com **mini-badges coloridos** (`N`, `D`, `H`, `P`, `A`, `Y`).

- **Configurações redesenhadas no estilo tvOS (Cartões Agrupados)**
  - Barra lateral completa com 5 categorias (*Aparência*, *Spotlight*, *Relógio e Clima*, *Desempenho*, *Geral*), cartões agrupados translúcidos, chaves (*switches*) minimalistas, controles segmentados em trilho único e barra contextual fixa no rodapé.
  - **Fundo translúcido (Vidro) opcional** em *Geral e TV*: exibe a capa do Spotlight ou papel de parede atual desfocado atrás do painel de Configurações (~57 KB de RAM).
  - **5 Temas embutidos** (*PureBox Padrão*, *Vidro Fosco*, *Cinematográfico*, *Minimalista* e *Céu ao Vivo*) com 100% de compatibilidade mantida para temas externos via `config.json` / `wallpaper.jpg`.
  - **Protetor de tela Floating Clock:** escolha entre o relógio `Padrão` e o novo `Flutuante` (60 FPS Zero-GC com deriva anti-burn-in e segundos em fluxo contínuo), tanto no protetor interno quanto no DreamService do sistema.
  - **Clima no relógio (Open-Meteo):** temperatura e condição atual ao vivo abaixo do relógio (gratuito, sem chave de API), com detecção por IP ou busca interativa de cidades.
  - **Verificador de atualizações integrado:** clique na versão em *Geral e TV → Sobre* para checar novas releases no GitHub.

- **Otimização agressiva de RAM e CPU (ideal para TV Box de 1 GB)**
  - Janela deslizante de apenas **3 Bitmaps decodificados na RAM** usando `Bitmap.Config.HARDWARE`.
  - Liberação imediata de memória em `onStop` e `onTrimMemory`, limpeza automática de cache em disco e correções de vazamento em `recreate()`.

---

## Capturas de tela

| Aparência e Grade | Fundo e Spotlight |
| :---: | :---: |
| ![Aparência e Grade](docs/screenshots/settings_top.png) | ![Fundo e Spotlight](docs/screenshots/settings_api.png) |

| Relógio e Clima | Seletor de Temas |
| :---: | :---: |
| ![Relógio e Clima](docs/screenshots/settings_clock_weather.png) | ![Seletor de Temas](docs/screenshots/settings_themes.png) |

| Geral e TV (Modo Vidro) | Protetor de tela (Relógio) |
| :---: | :---: |
| ![Geral e TV](docs/screenshots/settings_glass.png) | ![Protetor de tela](docs/screenshots/clock_screensaver.png) |

---

## Chaves de API (TMDB, Fanart.tv e TheTVDB)

O código público e os APKs de release não incluem chaves pessoais. Você pode usar o launcher **com ou sem chaves**:

- **Sem nenhuma chave:** o launcher funciona normalmente e exibe conteúdos locais (*Watch Next* / Canais de Prévia) ou papel de parede.
- **TMDB (Principal):** necessária para recomendações de catálogo e capas limpas em Full HD. **Funciona perfeitamente sozinha.**
- **Fanart.tv e TheTVDB (Opcionais):** dependem do TMDB e servem apenas para alternar artes de fundo extras de tempos em tempos.

Configure direto na TV em **Configurações → Spotlight → Chaves de API**, ou embutindo em `launcher/local.properties` (ignorado pelo Git) para builds locais.

---

## Como compilar e instalar

Requisitos: **JDK 17** e **Android SDK (API 34)**.

```bash
cd launcher
./gradlew test assembleRelease -PpublicRelease=true
```

Para instalar via ADB preservando suas configurações:

```bash
adb connect <IP_DA_TV_BOX>:5555
adb install -r launcher/app/build/outputs/apk/release/app-release.apk
```

---

## English Version

**PureBoxTV** is a lightweight, clean, and customizable **Android TV / TV Box launcher** forked from [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv) (v3.6, MIT License), engineered for cinematic visuals and low-RAM devices (daily-driven on **1 GB RAM** Allwinner H616 TV Boxes).

### Key Features & Improvements
- **Responsive Two-Zone Home & Grid Density:** Independent top zone (Clock/Weather + bottom-anchored Spotlight) and bottom zone (Dock + App Grid) sized cleanly for 720p/1080p/4K with `Comfortable` (1 row), `Compact` (2 rows), and `Dense` (3 full rows) modes.
- **15-Item Spotlight Carousel:** Real streaming recommendations filtered by installed apps (Netflix, Disney+, HBO Max, Prime Video, Apple TV+, YouTube, etc.) + local *Watch Next* / Preview Channels, Full HD textless backdrops, 60 FPS `Choreographer` crossfades, and selectable display modes (`Title + Synopsis`, `Titles Only`, `Covers Only`).
- **tvOS-Inspired Grouped-Card Settings UI:** Clean 5-tab sidebar, translucent grouped cards, minimalist toggle switches, single-track segmented controls, colored streaming service mini-badges, contextual footer hints, and top-third anchored input dialogs that never collide with the TV virtual keyboard.
- **Optional Frosted-Glass Settings Backdrop:** Toggleable in *General & TV* (off by default) to display a lightweight (`160×90`, ~57 KB RAM) blurred copy of your active Home cover or wallpaper behind Settings.
- **5 Built-In Themes + External Theme Compatibility:** *PureBox Default*, *Frosted Glass*, *Cinematic*, *Minimalist*, and *Live Sky* presets — while keeping full compatibility with external `config.json` / `wallpaper.jpg` themes.
- **Floating Clock Screensaver:** Choose between `Default` and `Floating` (zero-GC 60 FPS burn-in-safe drifting clock with flowing seconds) in *Clock & Weather*, supported on both the built-in idle clock and Android TV DreamService.
- **Live Open-Meteo Weather & Built-In Update Checker:** Free weather under the clock (auto IP or interactive city search) and one-click GitHub Releases update check in *General & TV → About*.
- **Aggressive Low-RAM Optimizations:** 3-item `Bitmap.Config.HARDWARE` sliding window, instant memory trimming on `onStop`/`onTrimMemory`, and automatic disk cache pruning.

### Build & Install (English)
Requirements: **JDK 17** and **Android SDK (API 34)**.

```bash
cd launcher
./gradlew test assembleRelease -PpublicRelease=true
adb connect <TV_BOX_IP>:5555
adb install -r app/build/outputs/apk/release/app-release.apk
```

---

## Créditos e Licença / Credits & License

Baseado em / Based on [Gathin23/cleanyourtv](https://github.com/Gathin23/cleanyourtv). Distribuído sob a **Licença MIT** / Distributed under the **MIT License** — veja [LICENSE](LICENSE).
