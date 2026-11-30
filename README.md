<div align="center">

<h1><img src="docs/images/icon.png" width="44" height="44" align="absmiddle" alt="Little Big City" />&nbsp; Little Big City — Native PC Port</h1>

**Unofficial Native Desktop Port & Remaster Enhancement Layer (Windows • Linux • macOS)**  
*Built on Java 21 + LWJGL 3 (GLFW • OpenGL • OpenAL) — Zero Android Emulator Required*

[![Windows](https://img.shields.io/badge/Windows-10%2F11%20(x64%20%26%20ARM64)-0078D6?style=for-the-badge&logo=windows&logoColor=white)](#)
[![Linux](https://img.shields.io/badge/Linux-x64%20%26%20ARM64%20(Steam%20Deck)-FCC624?style=for-the-badge&logo=linux&logoColor=black)](#)
[![macOS](https://img.shields.io/badge/macOS-Apple%20Silicon%20%26%20Intel-000000?style=for-the-badge&logo=apple&logoColor=white)](#)
[![Engine](https://img.shields.io/badge/Runtime-Java%2021%20%2B%20LWJGL%203-ED8B00?style=for-the-badge&logo=openjdk&logoColor=white)](#)
[![Graphics](https://img.shields.io/badge/Graphics-HD%20xBR%20%2B%20Widescreen-6366F1?style=for-the-badge)](#)
[![FPS](https://img.shields.io/badge/Frame%20Rate-Native%20Hz%20%2F%20240%20FPS-16A34A?style=for-the-badge)](#)
[![By](https://img.shields.io/badge/GitHub-Oficina--do--Berg-181717?style=for-the-badge&logo=github)](https://github.com/Oficina-do-Berg)

<p>
  <a href="https://recomplauncher.com/game/little-big-city-port"><picture><source media="(prefers-color-scheme: dark)" srcset="https://recomplauncher.com/assets/press/launcher/badge-light.svg"><img alt="Get it on RecompLauncher" src="https://recomplauncher.com/assets/press/launcher/badge-dark.svg" height="48"></picture></a>
</p>

### Select Your Language / Escolha seu Idioma / Elige tu Idioma

[**English**](#english) &nbsp;•&nbsp; [**Português (Brasil)**](#português-brasil) &nbsp;•&nbsp; [**Español**](#español)

</div>

---

## Screenshots / Capturas de Tela / Capturas de Pantalla

<div align="center">
  <img src="docs/images/gameplay-widescreen.png" alt="Little Big City PC Port — True Widescreen Gameplay" width="96%"/>
  <p><em>True Hor+/Vert+ Widescreen (1:1 square pixels, zero stretching), High-FPS smoothness & optional PC HUD assists</em></p>
</div>

<div align="center">
  <img src="docs/images/launcher-en.png" alt="Native PC Launcher & Settings Dashboard (English)" width="48%"/>
  <img src="docs/images/launcher-pt.png" alt="Painel de Configurações Nativo no PC (Português)" width="48%"/>
  <p><em>Native 1080p/4K Pre-Game Launcher & Live In-Game Settings Modal (10 UI languages + 11 official game languages)</em></p>
</div>

<div align="center">
  <img src="docs/images/smart-building-tools.png" alt="Smart 45-Degree Multi-Move & Continuous Chain Buy" width="96%"/>
  <p><em>Exclusive PC Building Tools: 45° Isometric Area Multi-Move + Smart Grid Auto-Pack & Continuous Road-Aware Shop Buying</em></p>
</div>

<div align="center">
  <img src="docs/images/hd-upscale-xbr.png" alt="Real-time GPU HD xBR Upscaler Comparison" width="48%"/>
  <img src="docs/images/ingame-pause-settings.png" alt="In-Game Pause Menu PC Settings Integration" width="48%"/>
  <p><em>Left: Real-time GPU <code>xBR + AA</code> HD Shader vs Original 2012 • Right: Seamless <code>PC SETTINGS</code> inside the Pause Menu</em></p>
</div>

---

# English

## About the Project
This repository hosts an unofficial **Native Desktop Port & Remaster Layer (Windows, Linux & macOS)** for the classic 2012 city-building game **Little Big City** (Android `v4.0.8` HD `S800x480`), crafted by [Oficina do Berg](https://github.com/Oficina-do-Berg).

Instead of running inside a heavy Android emulator, this port provides a clean-room **Java 21 + LWJGL 3 (GLFW, OpenGL & OpenAL)** runtime and enhancement layer that executes the original game core natively on **Windows (`x64`/`ARM64`), Linux (`x64`/`ARM64` & Steam Deck), and macOS (Apple Silicon `M1–M4` & Intel with Retina HiDPI)** with ultra-low latency and modern PC quality-of-life upgrades.

> [!IMPORTANT]
> **Clean-Room BYO-APK (*Bring Your Own APK*) Architecture:**  
> This repository contains **zero copyrighted game assets, sprites, audio, or Gameloft binaries**. To build and play, you supply your own legally obtained **`Little Big City.apk` (`v4.0.8` — `800x480`)**; the built-in setup wizard automatically extracts the required assets locally on your machine during first launch.

---

## Exclusive PC Features & Enhancements

* **Real-Time GPU HD Upscaler (`F4`):**
  * **HD Remaster (`xBR 2×2 + AA`):** vector-reconstructs pixel staircases on roofs, diagonal streets, coins, icons, and bitmap fonts in real time on the GPU (supporting both 32-bit RGBA and 8-bit paletted LUT textures) with zero bilinear blur. Cycle live with **`F4`** between *HD Remaster (xBR)*, *HD Crisp (AA)*, and *Original (2012)*.
* **True Hor+/Vert+ Adaptive Widescreen (`F10` / `F11`):**
  * Expands your city viewport natively to `16:9`, Ultrawide, `1080p`, or `4K` at **1:1 square pixels with zero stretching**, dynamically re-anchoring all UI menus (with instant `Classic 5:3` toggle).
* **Unlocked High Refresh Rate — Up to 240 FPS (`F8` / `F9`):**
  * Removes the legacy 25 FPS mobile cap in favor of **Native Monitor VSync** (`60Hz–240Hz`) or **Uncapped Turbo 240 FPS**, with real-time velocity compensation for drifting clouds, street cars, and pedestrians, sub-pixel inertial Right-Click camera panning, and 50-step cursor-anchored scroll zoom.
* **Smart Multi-Move & City Organizer (`M` key or `LOTE` button):**
  * **45° Isometric Grid Selection (`P`):** drag clean rectangular blocks aligned 100% with the city's 45° isometric tiles — zero diagonal clipping!
  * **Paint / Eraser Brush Mode (`P`):** brush freely across items to paint or erase selection; single-clicking adds/removes individual tiles with zero `Shift`-key hassle.
  * **1-Click Connected Block (`V`) & Same Type (`N`):** flood-fill an entire contiguous farm block or select all matching buildings on screen/citywide in one click (streets are protected by default; cycle filters with `F`).
  * **Smart Grid Auto-Pack (`G`):** automatically packs scattered farms, trees, or houses into a **gap-free isometric rectangle** (`Q`/`E` adjusts columns, `R` flips street axis) while flowing around obstacles automatically!
* **Smart Continuous Shop Buying & Eyedropper (`C` & `B`):**
  * Chain-place Houses, Businesses, Community Buildings, Decorations, and Wonders continuously just like Farm Plots — **no reopening the Shop after every single item!** Automatically steps to road-connected neighbor tiles and remembers your line spacing.
  * **Eyedropper Clone (`B` key):** hover over any existing building in your city and press **`B`** to buy and place copies immediately without opening the Shop catalog.
* **Native 4K Launcher & Live In-Game `PC SETTINGS`:**
  * Minimalist cartoon Settings Dashboard (defaulting to **English** with a 10-language UI switcher + **live hot-swapping across all 11 official game languages** without restarting), accessible at startup and live inside the **Pause Menu (`ESC` -> `PC SETTINGS`)**.
* **Optional HUD Assists (`F5`, `F6`, `F7`) & 100% Offline Play:**
  * Optional toggles for **Auto-Collect & Auto-Restock (`AUTO`)**, **Infinite Energy (`INF`)**, and **Continuous Time-Skip (`TEMPO >>`)** (can be turned completely off in Settings for a pure classic run). Fully offline with instant Shop pack approval and portable local saves in `./saves/`.

---

## Easy 1-Click Setup Guide (Windows • Linux • macOS)

### Requirements
1. **Windows 10/11**, **Linux** *(Ubuntu, Mint, Fedora, Debian, Arch, SteamOS / Steam Deck — `x64` or `ARM64`)*, or **macOS** *(Apple Silicon `M1–M4` or Intel)*.
2. **Java 21 (JDK 21)** — *if not installed, the setup wizard automatically offers a 1-click official Eclipse Temurin JDK 21 install (via `winget` on Windows, or a portable zero-`sudo` download into `~/.jdks` on Linux/Steam Deck/macOS)!*
3. Your own **`Little Big City.apk`** file *(Android `v4.0.8` HD `S800x480` — `com.gameloft.android.GAND.GloftLCEF`)*.

### Step-by-Step
1. **Download this repository:** click **`Code` -> `Download ZIP`** and extract it anywhere (or run `git clone`).
2. *(Optional)* Drop your **`Little Big City.apk`** into the project folder — **or just leave it in `Downloads`!**
3. **Launch for your OS:**
   * **Windows:** Double-click **`Play Little Big City PC.bat`** (or `Jogar Little Big City PC.bat`).
   * **Linux / Steam Deck:** Run **`./play.sh`** in a terminal (or double-click `play.sh`).
   * **macOS (Apple Silicon & Intel):** Double-click **`Play Little Big City.command`** in Finder *(if macOS blocks a browser-downloaded ZIP on first run, Right-click -> `Open`, or run `bash play.sh` in Terminal)*.
4. **First launch only:** if no `.apk` is in the folder yet, a **native OS File Picker dialog** opens so you can select your `Little Big City.apk`. The wizard validates the APK, extracts game assets locally, compiles the native engine (~15–30s once), and launches the game. **Every subsequent launch starts instantly (< 0.1s)!**

---

## PC Controls & Hotkeys

| Input | Action |
| :--- | :--- |
| **Left-Click / Drag** | Interact with UI, collect income, place & move buildings |
| **Right-Click + Drag** | Smooth inertial camera pan **without accidental building clicks** |
| **Mouse Wheel** | Smooth 50-step city zoom / Smooth Shop & menu scrolling |
| **`W` `A` `S` `D` or Arrow Keys** | Pan camera across the city |
| **`M`** *(or `LOTE` button)* | Toggle **Smart Multi-Move** (`P` 45° Grid / Brush • `V` Connected Block • `N` Same Type • `F` Filter • `G` Smart Grid • `Q`/`E` Columns • `R` Axis) |
| **`B`** *(hovering a building)* | **Eyedropper ("Buy Copy"):** start buying another copy of the hovered item immediately |
| **`C`** *(during Shop placement)* | Toggle **Chain Buy: ON** / **Single 1x** (`Space` places • `ESC` stops) |
| **`F4`** | Cycle GPU Upscaler: **HD Remaster (xBR)** -> **HD Crisp (AA)** -> **Original (2012)** |
| **`F5` / `F6` / `F7`** | Toggle **Auto-Collect** / **Infinite Energy** / **Continuous Time-Skip** |
| **`F8` / `F9`** | Cycle **Frame Rate Mode** (Native VSync / 240 FPS / 25 FPS) / **FPS Counter** |
| **`F10` / `F11` (`Alt+Enter` / `Cmd+Enter`)** | Toggle **True Widescreen vs Classic 5:3** / **Fullscreen** |

---
---

# Português (Brasil)

## Sobre o Projeto
Este repositório contém um **Port Nativo não-oficial para Desktop (Windows, Linux e macOS)** do clássico jogo de construção de cidades **Little Big City** (versão Android `v4.0.8` HD `S800x480`), desenvolvido pela [Oficina do Berg](https://github.com/Oficina-do-Berg).

Em vez de depender de emuladores pesados de Android, este projeto reimplementa em **Java 21 + LWJGL 3 (GLFW, OpenGL e OpenAL)** toda a camada de sistema, vídeo, áudio e controles, executando o motor original do jogo diretamente no **Windows (`x64`/`ARM64`), Linux (`x64`/`ARM64` e Steam Deck) e macOS (Apple Silicon `M1–M4` e Intel com suporte Retina HiDPI)** com altíssimo desempenho e dezenas de melhorias modernas exclusivas para PC.

> [!IMPORTANT]
> **Modelo Limpo (Traga Seu Próprio APK / *Bring Your Own APK*):**  
> Este repositório **não distribui nenhum arquivo protegido por direitos autorais** (sem `.apk`, sprites, músicas ou binários da Gameloft). Para jogar, você fornece a sua própria cópia do arquivo **`Little Big City.apk` (`v4.0.8` — `800x480`)**, e o nosso instalador automático extrai os recursos localmente no seu computador na primeira abertura.

---

## Funcionalidades e Melhorias Exclusivas de PC

* **Upscaler Gráfico HD em Tempo Real via GPU (`F4`):**
  * **HD Remaster (`xBR 2×2 + AA`):** reconstrói diagonais, curvas, telhados, moedas e textos pixelados em tempo real (compatível tanto com texturas RGBA 32-bit quanto sprites indexados de 8-bit por paleta) mantendo 100% a arte cartoon original sem efeito borrado.
  * Alterne ao vivo com **`F4`** (ou nas Configurações) entre *HD Remaster (xBR)*, *HD Nítido (AA)* e *Original (2012)*.
* **Widescreen Adaptativo Real — Sem Esticar (`F10` / `F11`):**
  * Expande o campo de visão real da cidade (**Hor+/Vert+**) mantendo pixels 1:1 perfeitamente quadrados em qualquer janela, monitor Full HD (`1920×1080`), Ultrawide ou `4K` — ou alterne para o modo `Clássico 5:3` a qualquer momento.
* **Alta Taxa de Quadros até 240 FPS (`F8` / `F9`):**
  * Desbloqueia o limite móvel original de 25 FPS para **VSync Nativo do Monitor** (`60Hz / 75Hz / 120Hz / 144Hz / 240Hz`) ou **Modo Turbo 240 FPS**, compensando matematicamente a velocidade das nuvens e dos carros/pedestres nas ruas, com câmera sub-pixel inercial no Botão Direito e zoom suave de 50 níveis no Scroll.
* **Mover em Lote Inteligente (`Tecla M` ou botão `LOTE`):**
  * **Grade Isométrica 45° (`P`):** selecione retângulos e fileiras inteiras alinhadas exatamente aos pisos de 45° da cidade (sem cortar vizinhos na diagonal!).
  * **Modo Pincel / Borracha (`P`):** passe o mouse para pintar ou apagar itens da seleção livremente; **1 clique** adiciona ou remove unidades individuais sem precisar segurar `Shift`.
  * **Bloco Conectado (`V`) & Mesmo Tipo (`N`):** selecione um canteiro inteiro de plantações conectadas ou todos os itens iguais da tela/cidade com 1 clique (ruas ficam protegidas por padrão, com filtro ao vivo na tecla `F`).
  * **Grade Inteligente (`G`):** organiza dezenas de plantações, árvores ou casas espalhadas em um **retângulo perfeito sem buracos** (ajuste colunas em `Q`/`E`, gire o eixo da rua em `R`), desviando automaticamente de árvores e obstáculos!
* **Compra Contínua Inteligente + Conta-Gotas (`C` e `B`):**
  * Compre várias casas, comércios, prédios comunitários e árvores **em sequência sem precisar reabrir a Loja** a cada unidade — avançando automaticamente pelos terrenos livres conectados à rua e memorizando o seu espaçamento!
  * **Conta-Gotas (`Tecla B`):** aponte para qualquer construção já existente na sua cidade e aperte **`B`** para comprar outra igual na hora sem abrir o menu da Loja.
* **Launcher Nativo 4K & Botão `CONFIG. PC` Dentro do Jogo:**
  * Interface minimalista cartoon (10 idiomas de interface, vindo em Inglês por padrão, + troca **ao vivo** entre os **11 idiomas oficiais do jogo** sem reiniciar), acessível tanto ao abrir quanto dentro do menu de **Pause (`ESC` -> `CONFIG. PC`)**.
* **Assistentes Opcionais no HUD (`F5`, `F6`, `F7`) & 100% Offline:**
  * **Auto Coleta (`AUTO`)** (coleta rendas, colhe plantações, puxa itens caídos no chão e reabastece comércios), **Energia Infinita (`INF`)** e **Auto Passar Tempo (`TEMPO >>`)** sem apodrecer colheitas — totalmente opcionais (podem ser ocultados para jogar no modo clássico puro).
  * **100% Offline e Saves Locais:** servidores antigos desativados, Loja de pacotes funcionando offline instantaneamente e progresso salvo de forma limpa na pasta `./saves/`.

---

## Como Instalar e Jogar (Windows • Linux • macOS)

### Pré-requisitos
1. **Windows 10/11**, **Linux** *(Ubuntu, Mint, Fedora, Debian, Arch, SteamOS / Steam Deck — `x64` ou `ARM64`)* ou **macOS** *(Apple Silicon `M1–M4` ou Intel)*.
2. **Java 21 (JDK 21)** — *não tem? Sem problema: o nosso assistente detecta e oferece instalar o Java 21 Oficial automaticamente com 1 clique (via `winget` no Windows ou download portátil em `~/.jdks` sem precisar de `sudo` no Linux/Steam Deck/macOS)!*
3. Sua cópia do arquivo **`Little Big City.apk`** *(versão Android `v4.0.8` HD `S800x480` — pacote `com.gameloft.android.GAND.GloftLCEF`)*.

### Passo a Passo (1 Clique)
1. **Baixe este projeto:** clique em **`Code` -> `Download ZIP`** e extraia em uma pasta (ou rode `git clone`).
2. *(Opcional)* Coloque o seu arquivo **`Little Big City.apk`** dentro da pasta do projeto — **ou deixe na pasta `Downloads` mesmo!**
3. **Abra o inicializador do seu sistema:**
   * **Windows:** Dê dois cliques em **`Jogar Little Big City PC.bat`** (ou `Play Little Big City PC.bat`).
   * **Linux / Steam Deck:** Execute **`./play.sh`** no terminal (ou dê dois cliques em `play.sh`).
   * **macOS (Apple Silicon & Intel):** Dê dois cliques em **`Play Little Big City.command`** no Finder *(se o macOS exibir aviso por ter vindo de um ZIP do navegador, clique com o botão direito -> `Abrir`, ou rode `bash play.sh` no Terminal)*.
4. **Apenas na 1ª abertura:** se o `.apk` ainda não estiver na pasta, uma **janela nativa do seu sistema** abrirá para você escolher onde está o `Little Big City.apk`. O assistente valida o arquivo, extrai os recursos localmente, compila o motor nativo (~15 a 30s uma única vez) e já abre o jogo. **Nas próximas vezes, abre instantaneamente (< 0,1s)!**

---

## Controles e Atalhos no PC

| Comando | Ação |
| :--- | :--- |
| **Clique Esquerdo / Arrastar** | Interagir com menus, coletar, mover construções |
| **Botão Direito (Segurar e Arrastar)** | Mover a câmera com fluidez inercial **sem clicar em prédios por engano** |
| **Roda do Mouse (Scroll)** | Zoom suave na cidade / Rolagem rápida nos menus da Loja |
| **`W` `A` `S` `D` ou Setas** | Movimentar a câmera pelo mapa |
| **`M`** *(ou botão `LOTE`)* | Abrir / fechar o **Mover em Lote Inteligente** (`P` Pincel/Grade 45° • `V` Bloco • `N` Iguais • `F` Filtro • `G` Grade Inteligente • `Q`/`E` Colunas • `R` Eixo) |
| **`B`** *(apontando para um prédio)* | **Conta-Gotas ("Comprar Igual"):** inicia compra do item sob o mouse sem abrir a Loja |
| **`C`** *(durante uma compra)* | Alternar **Compra Contínua: ON** / **1 por vez** (`Espaço` coloca • `ESC` para) |
| **`F4`** | Alternar qualidade gráfica: **HD Remaster (xBR)** -> **HD Nítido (AA)** -> **Original (2012)** |
| **`F5` / `F6` / `F7`** | Alternar **Auto Coleta** / **Energia Infinita** / **Auto Passar Tempo** |
| **`F8` / `F9`** | Alternar **Taxa de Quadros** (VSync / 240 FPS / 25 FPS) / **Contador de FPS na Tela** |
| **`F10` / `F11` (`Alt+Enter` / `Cmd+Enter`)** | Alternar **Widescreen Real vs 5:3** / **Tela Cheia** |

---
---

# Español

## Sobre el Proyecto
Este repositorio contiene un **Port Nativo no oficial para Escritorio (Windows, Linux y macOS)** del clásico juego de construcción de ciudades **Little Big City** (versión Android `v4.0.8` HD `S800x480`), desarrollado por [Oficina do Berg](https://github.com/Oficina-do-Berg).

En lugar de usar emuladores pesados de Android, este proyecto implementa en **Java 21 + LWJGL 3 (GLFW, OpenGL y OpenAL)** toda la capa gráfica, de audio y controles nativos de escritorio, ejecutando el núcleo original directamente en **Windows (`x64`/`ARM64`), Linux (`x64`/`ARM64` y Steam Deck) y macOS (Apple Silicon `M1–M4` e Intel con soporte Retina HiDPI)** con máxima fluidez y herramientas inteligentes exclusivas para PC.

> [!IMPORTANT]
> **Arquitectura Limpia (*Trae Tu Propio APK / Bring Your Own APK*):**  
> Este repositorio **no incluye ningún archivo protegido por derechos de autor** (sin `.apk`, gráficos, música ni binarios de Gameloft). Solo necesitas proporcionar tu propia copia de **`Little Big City.apk` (`v4.0.8` — `800x480`)**, y el asistente automático extraerá los recursos localmente en tu PC al abrirlo por primera vez.

---

## Características Exclusivas de PC

* **Escalado Gráfico HD en Tiempo Real por GPU (`F4`):**
  * **HD Remaster (`xBR 2×2 + AA`):** reconstruye bordes diagonales, curvas, tejados, monedas y textos en tiempo real sin desenfoque borroso. Alterna al instante con **`F4`** entre *HD Remaster (xBR)*, *HD Nítido (AA)* y *Original (2012)*.
* **Pantalla Ancha (Widescreen) Real sin Estirar (`F10` / `F11`):**
  * Amplía la vista de tu ciudad (**Hor+/Vert+**) con píxeles 1:1 perfectamente cuadrados hasta `1080p`, Ultrawide o `4K`, o cambia al modo `Clásico 5:3` cuando quieras.
* **Hasta 240 FPS Reales (`F8` / `F9`):**
  * Desbloquea el límite móvil de 25 FPS hacia **VSync Nativo** (`60Hz–240Hz`) o **Modo Turbo 240 FPS**, ajustando dinámicamente la velocidad de nubes, autos y peatones, con cámara suave en Clic Derecho y zoom de 50 pasos con la rueda del ratón.
* **Movimiento Múltiple Inteligente (`Tecla M` o botón `LOTE`):**
  * **Cuadrícula Isométrica 45° (`P`):** selecciona bloques rectangulares exactos siguiendo el ángulo de 45° de las parcelas sin tocar vecinos por error.
  * **Modo Pincel / Borrador (`P`), Bloque Conectado (`V`) e Iguales (`N`):** pinta o borra la selección pasando el ratón, selecciona todo un cultivo conectado con 1 clic, y usa la **Cuadrícula Inteligente (`G`)** para organizar decenas de objetos en un rectángulo limpio esquivando obstáculos automáticamente (`Q`/`E` columnas, `R` girar eje).
* **Compra Continua Inteligente + Cuentagotas (`C` y `B`):**
  * Construye casas, negocios, edificios comunitarios y árboles **en serie igual que los cultivos**, sin tener que reabrir la Tienda tras cada unidad (avanza solo junto a las calles y recuerda tu espaciado).
  * **Cuentagotas (`Tecla B`):** apunta a cualquier edificio de tu ciudad y pulsa **`B`** para comprar otra copia al instante sin abrir el menú de la Tienda.
* **Launcher Nativo y Ajustes `PC SETTINGS` Dentro del Juego:**
  * Disponible en 10 idiomas de interfaz y cambio **en vivo** entre los **11 idiomas oficiales del juego** (incluyendo Español de Latinoamérica y de España) sin reiniciar, tanto al iniciar como desde el menú de **Pausa (`ESC`)**.
* **Asistentes Opcionales (`F5`, `F6`, `F7`) y 100% Offline:**
  * Auto-Recolección, Energía Infinita y Avance de Tiempo opcionales, compras offline instantáneas y partidas guardadas localmente en `./saves/`.

---

## Instalación Paso a Paso (Windows • Linux • macOS)

### Requisitos
1. **Windows 10/11**, **Linux** *(Ubuntu, Mint, Fedora, Debian, Arch, SteamOS / Steam Deck — `x64` o `ARM64`)* o **macOS** *(Apple Silicon `M1–M4` o Intel)*.
2. **Java 21 (JDK 21)** — *si no lo tienes instalado, el asistente ofrecerá instalar Java 21 Oficial automáticamente en 1 clic (`winget` en Windows o descarga portátil en `~/.jdks` sin `sudo` en Linux/Steam Deck/macOS).*
3. Tu archivo **`Little Big City.apk`** *(Android `v4.0.8` HD `S800x480` — `com.gameloft.android.GAND.GloftLCEF`)*.

### Pasos
1. **Descarga este repositorio:** haz clic en **`Code` -> `Download ZIP`** y descomprímelo en una carpeta (o usa `git clone`).
2. *(Opcional)* Copia tu **`Little Big City.apk`** en la carpeta del proyecto — **¡o déjalo en `Descargas`!**
3. **Inicia según tu sistema operativo:**
   * **Windows:** Haz doble clic en **`Play Little Big City PC.bat`** (o `Jogar Little Big City PC.bat`).
   * **Linux / Steam Deck:** Ejecuta **`./play.sh`** en la terminal (o haz doble clic en `play.sh`).
   * **macOS (Apple Silicon e Intel):** Haz doble clic en **`Play Little Big City.command`** en Finder *(si macOS muestra un aviso al abrir desde un ZIP descargado, haz clic derecho -> `Abrir`, o ejecuta `bash play.sh` en Terminal)*.
4. **Solo la 1ª vez:** si el `.apk` no está en la carpeta, se abrirá un **selector de archivos nativo de tu sistema** para elegir tu `Little Big City.apk`. El asistente validará el archivo, extraerá los recursos, compilará el motor nativo (~15–30 s) e iniciará el juego. **¡Las siguientes veces abrirá al instante (< 0,1 s)!**

---

## How the Build Pipeline Works / Arquitetura Técnica

```mermaid
flowchart LR
    APK["User's Little Big City.apk<br/>(Local only • Git-ignored)"] -->|extractApk| RES["game-resources/<br/>Sprites, Audio & Locales"]
    APK -->|extractApk| DEX["tools/classes.dex"]
    DEX -->|dex2jar + ProGuard fix| CORE["libs/lbc-core.jar<br/>(Core S800x480 bytecode)"]
    SRC["src/main/java/<br/>Native PC Layer, GLES20 xBR,<br/>Launcher, Multi-Move & Smart-Buy"] -->|Gradle Java 21 + LWJGL 3.3.4| DIST["Native Desktop Runtime<br/>Windows • Linux • macOS<br/>(OpenGL + OpenAL + GLFW)"]
    CORE --> DIST
    RES --> DIST
```

---

## Legal Notice / Aviso Legal

* **EN:** Non-commercial, fan-made preservation and interoperability port, not affiliated with or endorsed by Gameloft SE. *Little Big City* and all related trademarks are property of their respective owners. Zero proprietary binaries or game assets are hosted or distributed in this repository.
* **PT:** Projeto de preservação e portabilidade feito por fãs, sem fins lucrativos e sem afiliação com a Gameloft SE. *Little Big City* e suas marcas pertencem aos seus respectivos proprietários. Nenhum código proprietário ou asset gráfico/sonoro do jogo original está incluído neste repositório.
* **ES:** Proyecto no comercial hecho por fans con fines de preservación e interoperabilidad, sin afiliación con Gameloft SE. *Little Big City* y sus marcas pertenecen a sus respectivos propietarios. Este repositorio no aloja ni distribuye binarios ni recursos gráficos/sonoros originales.

<div align="center">
  <br/>
  Developed by <a href="https://github.com/Oficina-do-Berg"><strong>Oficina do Berg</strong></a>
</div>
