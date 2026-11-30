package lbc.pc;

import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;

import javax.imageio.ImageIO;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.GlyphVector;
import java.awt.font.TextAttribute;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import static org.lwjgl.system.MemoryUtil.NULL;

/**
 * Professional, minimalist cartoon Launcher & Settings Dashboard rendered natively in OpenGL.
 * Crafted with Apple HIG surface hierarchy & typography, Emil Kowalski's tactile micro-interactions
 * (instant pointer-down scale(0.97), 150ms ease-out gliding switches/segments, zero keyboard animation),
 * and Little Big City's sunny pastel cartoon identity.
 *
 * Defaults its own UI language to English with a live top-right UI Language Selector (10 languages).
 */
public final class StartupScreen {
    public static final String GITHUB_URL = "https://github.com/Oficina-do-Berg";

    private static final int DESIGN_W = 1280;
    private static final int DESIGN_H = 720;

    private static final String UI_FONT = resolveBestUiFont();

    // Window resolution presets
    private static final int[][] RESOLUTIONS = {
            {800, 480},
            {1024, 576},
            {1200, 720},
            {1280, 720},
            {1600, 900},
            {1920, 1080}
    };

    // Official game language packs verified in game-resources/assets/800x480 (index order kept stable!)
    private static final String[] GAME_LANG_LABELS = {
            "Português (Brasil)",
            "English",
            "Español (LATAM)",
            "Español (España)",
            "Français",
            "Deutsch",
            "Italiano",
            "Polski",
            "Русский (RU)",
            "Türkçe (TR)",
            "Tiếng Việt (VI)"
    };
    private static final int[] GAME_LANG_JL_IDS = {5, 0, 20, 4, 2, 1, 3, 12, 10, 11, 16};
    private static final String[] GAME_LANG_LOCALES = {
            "pt-BR", "en-US", "es-MX", "es-ES", "fr-FR", "de-DE", "it-IT", "pl-PL", "ru-RU", "tr-TR", "vi-VN"
    };

    private static final int[] VOLUME_STEPS = {0, 25, 50, 75, 100};

    // Launcher UI Languages (0 = English BY DEFAULT)
    private record UiStrings(
            String uiLangName,
            String subtitle,
            String secLeft,
            String secRight,
            String lblDisplayMode,
            String[] valDisplayModes,
            String lblResolution,
            String[] valResolutions,
            String lblAspect,
            String segWide,
            String segClassic,
            String lblHdUpscale,
            String[] valHdModes,
            String lblFps,
            String[] valFpsModes,
            String lblFpsOverlay,
            String lblGameLang,
            String lblAssists,
            String lblVolume,
            String lblMuted,
            String lblBgMute,
            String lblBgSim,
            String footerHint,
            String btnSaves,
            String btnPlay,
            String btnOpening,
            String btnResume,
            String pauseTileLabel
    ) {
    }

    private static final UiStrings[] UI_LANGS = {
            // 0: English (DEFAULT)
            new UiStrings(
                    "English",
                    "Configure display, language, and assists before entering your city",
                    "DISPLAY & PERFORMANCE",
                    "GAME, ASSISTS & SYSTEM",
                    "Display Mode",
                    new String[]{"Windowed", "Maximized", "Fullscreen"},
                    "Window Resolution",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Aspect Ratio",
                    "Widescreen",
                    "Classic 5:3",
                    "Graphics Upscale",
                    new String[]{"HD Remaster (xBR)", "HD Crisp (AA)", "Original (2012)"},
                    "Frame Rate",
                    new String[]{"Native VSync", "Turbo 240 FPS", "Classic 25 FPS"},
                    "On-Screen FPS Counter",
                    "Game Language",
                    "HUD Assist Buttons",
                    "Master Volume",
                    "Muted",
                    "Mute Audio on Alt+Tab",
                    "Run City in Background",
                    "Click or scroll to adjust  •  Right-Click steps back  •  F8 FPS  •  F9 Counter  •  F10 Aspect  •  F11 Fullscreen",
                    "Saves Folder",
                    "PLAY NOW",
                    "OPENING CITY...",
                    "RESUME GAME",
                    "PC SETTINGS"
            ),
            // 1: Português (BR)
            new UiStrings(
                    "Português (BR)",
                    "Ajuste vídeo, idioma e recursos opcionais antes de entrar na cidade",
                    "VÍDEO E DESEMPENHO",
                    "JOGO, AUXILIARES E SISTEMA",
                    "Modo de Exibição",
                    new String[]{"Janela", "Maximizada", "Tela Cheia"},
                    "Resolução da Janela",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Proporção de Tela",
                    "Widescreen",
                    "Clássico 5:3",
                    "Qualidade HD (Upscale)",
                    new String[]{"HD Remaster (xBR)", "HD Nítido (AA)", "Original (2012)"},
                    "Taxa de Quadros",
                    new String[]{"VSync Nativo", "Turbo 240 FPS", "Original 25 FPS"},
                    "Contador de FPS na Tela",
                    "Idioma do Jogo",
                    "Botões Auxiliares no HUD",
                    "Volume Geral",
                    "Mudo",
                    "Silenciar no Alt+Tab",
                    "Cidade em 2º Plano",
                    "Clique ou role o mouse para ajustar  •  Botão Direito volta  •  F8 FPS  •  F9 Contador  •  F10 Tela  •  F11 Cheia",
                    "Pasta de Saves",
                    "JOGAR AGORA",
                    "ABRINDO CIDADE...",
                    "VOLTAR AO JOGO",
                    "CONFIG. PC"
            ),
            // 2: Español
            new UiStrings(
                    "Español",
                    "Configura pantalla, idioma y asistentes antes de entrar a tu ciudad",
                    "VÍDEO Y RENDIMIENTO",
                    "JUEGO, ASISTENTES Y SISTEMA",
                    "Modo de Pantalla",
                    new String[]{"Ventana", "Maximizada", "Pantalla Completa"},
                    "Resolución de Ventana",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Relación de Aspecto",
                    "Widescreen",
                    "Clásico 5:3",
                    "Escalado HD",
                    new String[]{"HD Remaster (xBR)", "HD Nítido (AA)", "Original (2012)"},
                    "Cuadros por Segundo",
                    new String[]{"VSync Nativo", "Turbo 240 FPS", "Original 25 FPS"},
                    "Contador de FPS",
                    "Idioma del Juego",
                    "Botones de Asistencia",
                    "Volumen General",
                    "Silencio",
                    "Silenciar en Alt+Tab",
                    "Ciudad en 2º Plano",
                    "Clic o rueda del ratón para ajustar  •  Clic Derecho retrocede  •  F8 FPS  •  F9 Contador  •  F10/F11 en juego",
                    "Carpeta Saves",
                    "JUGAR AHORA",
                    "ABRIENDO CIUDAD...",
                    "VOLVER AL JUEGO",
                    "AJUSTES PC"
            ),
            // 3: Français
            new UiStrings(
                    "Français",
                    "Réglez l'affichage, la langue et les assistants avant de jouer",
                    "VIDÉO ET FLUIDITÉ",
                    "JEU, ASSISTANTS ET SYSTÈME",
                    "Mode d'Affichage",
                    new String[]{"Fenêtré", "Agrandi", "Plein Écran"},
                    "Résolution de Fenêtre",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Format d'Écran",
                    "Widescreen",
                    "Classique 5:3",
                    "Qualité HD (Upscale)",
                    new String[]{"HD Remaster (xBR)", "HD Net (AA)", "Original (2012)"},
                    "Fréquence d'Images",
                    new String[]{"VSync Natif", "Turbo 240 FPS", "Original 25 FPS"},
                    "Compteur FPS",
                    "Langue du Jeu",
                    "Boutons d'Assistance",
                    "Volume Général",
                    "Muet",
                    "Muet sur Alt+Tab",
                    "Ville en Arrière-Plan",
                    "Cliquez ou utilisez la molette  •  Clic Droit recule  •  F8 FPS  •  F9 Compteur  •  F10 Format  •  F11 Plein Écran",
                    "Dossier Saves",
                    "JOUER",
                    "CHARGEMENT...",
                    "REPRENDRE",
                    "OPTIONS PC"
            ),
            // 4: Deutsch
            new UiStrings(
                    "Deutsch",
                    "Passe Anzeige, Sprache und Hilfen vor dem Spielstart an",
                    "GRAFIK & LEISTUNG",
                    "SPIEL, HILFEN & SYSTEM",
                    "Anzeigemodus",
                    new String[]{"Fenster", "Maximiert", "Vollbild"},
                    "Fensterauflösung",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Seitenverhältnis",
                    "Widescreen",
                    "Klassisch 5:3",
                    "HD-Upscaling",
                    new String[]{"HD Remaster (xBR)", "HD Scharf (AA)", "Original (2012)"},
                    "Bildrate",
                    new String[]{"Natives VSync", "Turbo 240 FPS", "Original 25 FPS"},
                    "FPS-Anzeige",
                    "Spielsprache",
                    "HUD-Hilfstasten",
                    "Lautstärke",
                    "Stumm",
                    "Stumm bei Alt+Tab",
                    "Im Hintergrund laufen",
                    "Klicken oder Mausrad drehen  •  Rechtsklick zurück  •  F8 FPS  •  F9 Zähler  •  F10 Format  •  F11 Vollbild",
                    "Speicherordner",
                    "JETZT SPIELEN",
                    "STADT LÄDT...",
                    "WEITERSPIELEN",
                    "PC-OPTIONEN"
            ),
            // 5: Italiano
            new UiStrings(
                    "Italiano",
                    "Configura schermo, lingua e assistenti prima di iniziare",
                    "VIDEO E FLUIDITÀ",
                    "GIOCO, ASSISTENTI E SISTEMA",
                    "Modalità Schermo",
                    new String[]{"Finestra", "Ingrandita", "Schermo Intero"},
                    "Risoluzione Finestra",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Proporzioni",
                    "Widescreen",
                    "Classico 5:3",
                    "Qualità HD (Upscale)",
                    new String[]{"HD Remaster (xBR)", "HD Nitido (AA)", "Originale (2012)"},
                    "Fotogrammi (FPS)",
                    new String[]{"VSync Nativo", "Turbo 240 FPS", "Originale 25 FPS"},
                    "Contatore FPS",
                    "Lingua del Gioco",
                    "Pulsanti Assistenza",
                    "Volume Generale",
                    "Muto",
                    "Silenzia su Alt+Tab",
                    "Città in Background",
                    "Clicca o usa la rotellina  •  Tasto Destro indietro  •  F8 FPS  •  F9 Contatore  •  F10/F11 attivi in gioco",
                    "Cartella Saves",
                    "GIOCA ORA",
                    "APERTURA CITTÀ...",
                    "TORNA AL GIOCO",
                    "OPZIONI PC"
            ),
            // 6: Polski
            new UiStrings(
                    "Polski",
                    "Dostosuj ekran, język i ułatwienia przed uruchomieniem gry",
                    "WIDEO I PŁYNNOŚĆ",
                    "GRA, ASYSTENCI I SYSTEM",
                    "Tryb Wyświetlania",
                    new String[]{"Okno", "Maksymalne", "Pełny Ekran"},
                    "Rozdzielczość Okna",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Proporcje Ekranu",
                    "Widescreen",
                    "Klasyczne 5:3",
                    "Skalowanie HD",
                    new String[]{"HD Remaster (xBR)", "HD Ostry (AA)", "Oryginał (2012)"},
                    "Płynność Klatek",
                    new String[]{"Natywny VSync", "Turbo 240 FPS", "Oryginał 25 FPS"},
                    "Licznik FPS",
                    "Język Gry",
                    "Przyciski Pomocy HUD",
                    "Głośność",
                    "Cisza",
                    "Wycisz po Alt+Tab",
                    "Miasto w Tle",
                    "Kliknij lub użyj kółka myszy  •  Prawy Przycisk cofa  •  F8 FPS  •  F9 Licznik  •  F10/F11 działają w grze",
                    "Folder Zapisów",
                    "GRAJ TERAZ",
                    "OTWIERANIE...",
                    "WRÓĆ DO GRY",
                    "USTAWIENIA PC"
            ),
            // 7: Русский
            new UiStrings(
                    "Русский",
                    "Настройте экран, язык и помощники перед входом в город",
                    "ВИДЕО И ПЛАВНОСТЬ",
                    "ИГРА, ПОМОЩНИКИ И СИСТЕМА",
                    "Режим Экрана",
                    new String[]{"Окно", "Развёрнуто", "Полный Экран"},
                    "Разрешение Окна",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Соотношение",
                    "Widescreen",
                    "Классика 5:3",
                    "HD-Улучшение",
                    new String[]{"HD Remaster (xBR)", "HD Чёткий (AA)", "Оригинал (2012)"},
                    "Частота Кадров",
                    new String[]{"Нативный VSync", "Турбо 240 FPS", "Оригинал 25 FPS"},
                    "Счётчик FPS",
                    "Язык Игры",
                    "Кнопки Помощи HUD",
                    "Громкость",
                    "Без звука",
                    "Тишина при Alt+Tab",
                    "Город в Фоне",
                    "Клик или колесо мыши для выбора  •  ПКМ назад  •  F8 FPS  •  F9 Счётчик  •  F10/F11 работают в игре",
                    "Сохранения",
                    "ИГРАТЬ",
                    "ЗАГРУЗКА...",
                    "ПРОДОЛЖИТЬ",
                    "НАСТРОЙКИ ПК"
            ),
            // 8: Türkçe
            new UiStrings(
                    "Türkçe",
                    "Şehre girmeden önce ekran, dil ve yardımcıları yapılandırın",
                    "GÖRÜNTÜ VE AKICILIK",
                    "OYUN, YARDIMCILAR VE SİSTEM",
                    "Görüntü Modu",
                    new String[]{"Pencere", "Tam Boyut", "Tam Ekran"},
                    "Pencere Çözünürlüğü",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Ekran Oranı",
                    "Widescreen",
                    "Klasik 5:3",
                    "HD Görüntü (Upscale)",
                    new String[]{"HD Remaster (xBR)", "HD Keskin (AA)", "Orijinal (2012)"},
                    "Kare Hızı",
                    new String[]{"Doğal VSync", "Turbo 240 FPS", "Orijinal 25 FPS"},
                    "FPS Sayacı",
                    "Oyun Dili",
                    "HUD Yardımcıları",
                    "Ana Ses",
                    "Sessiz",
                    "Alt+Tab'da Sessize Al",
                    "Arka Planda Çalışsın",
                    "Değiştirmek için tıklayın veya kaydırın  •  Sağ Tık geri  •  F8 FPS  •  F9 Sayaç  •  F10/F11 oyunda çalışır",
                    "Kayıt Klasörü",
                    "ŞİMDİ OYNA",
                    "ŞEHİR AÇILIYOR...",
                    "OYUNA DÖN",
                    "PC AYARLARI"
            ),
            // 9: Tiếng Việt
            new UiStrings(
                    "Tiếng Việt",
                    "Tùy chỉnh hiển thị, ngôn ngữ và hỗ trợ trước khi vào game",
                    "HIỂN THỊ & ĐỘ MƯỢT",
                    "GAME, HỖ TRỢ & HỆ THỐNG",
                    "Chế Độ Hiển Thị",
                    new String[]{"Cửa Sổ", "Phóng To", "Toàn Màn Hình"},
                    "Độ Phân Giải",
                    new String[]{"800 × 480", "1024 × 576", "1200 × 720", "1280 × 720", "1600 × 900", "1920 × 1080"},
                    "Tỷ Lệ Màn Hình",
                    "Widescreen",
                    "Cổ Điển 5:3",
                    "Nâng Cấp Đồ Họa HD",
                    new String[]{"HD Remaster (xBR)", "HD Sắc Nét (AA)", "Gốc (2012)"},
                    "Tốc Độ Khung Hình",
                    new String[]{"VSync Thực", "Turbo 240 FPS", "Gốc 25 FPS"},
                    "Bộ Đếm FPS",
                    "Ngôn Ngữ Game",
                    "Nút Hỗ Trợ HUD",
                    "Âm Lượng",
                    "Tắt tiếng",
                    "Tắt Tiếng Alt+Tab",
                    "Chạy Nền Thành Phố",
                    "Nhấp hoặc lăn chuột để đổi  •  Chuột Phải lùi  •  F8 FPS  •  F9 Đếm FPS  •  F10/F11 dùng trong game",
                    "Thư Mục Lưu",
                    "CHƠI NGAY",
                    "ĐANG MỞ GAME...",
                    "TIẾP TỤC CHƠI",
                    "CÀI ĐẶT PC"
            )
    };

    // 11 Setting Rows (6 in Left Group Card, 5 in Right Group Card — identical 402px card height!)
    private static final int ROW_DISPLAY_MODE = 0;
    private static final int ROW_RESOLUTION = 1;
    private static final int ROW_ASPECT = 2;
    private static final int ROW_HD_UPSCALE = 3;
    private static final int ROW_FPS = 4;
    private static final int ROW_FPS_OVERLAY = 5;

    private static final int ROW_LANGUAGE = 6;
    private static final int ROW_ASSISTS = 7;
    private static final int ROW_VOLUME = 8;
    private static final int ROW_BG_MUTE = 9;
    private static final int ROW_BG_SIM = 10;
    private static final int ROW_COUNT = 11;

    // 8px Grid Layout Geometry in 1280x720 Design Space
    private static final int PANEL_X = 72;
    private static final int PANEL_Y = 28;
    private static final int PANEL_W = 1136;
    private static final int PANEL_H = 664;

    private static final int GROUP_LEFT_X = 104;
    private static final int GROUP_RIGHT_X = 652;
    private static final int GROUP_Y = 146;
    private static final int GROUP_W = 524;
    private static final int GROUP_H = 402;

    private static final int ROW_START_Y = 190;
    private static final int LEFT_ROW_H = 59;
    private static final int RIGHT_ROW_H = 70;
    private static final int CTRL_W = 240;
    private static final int CTRL_H = 34;
    private static final int CTRL_RIGHT_PAD = 18;

    // Top-right Header UI Language Pill (aligns right edge to 1176 = GROUP_RIGHT_X + GROUP_W!)
    private static final int UI_LANG_X = 956;
    private static final int UI_LANG_Y = 54;
    private static final int UI_LANG_W = 220;
    private static final int UI_LANG_H = 44;

    // Footer Action Bar (aligned to 104..1176 grid)
    private static final int SAVES_BTN_X = 104;
    private static final int SAVES_BTN_Y = 582;
    private static final int SAVES_BTN_W = 244;
    private static final int SAVES_BTN_H = 48;

    private static final int PLAY_BTN_X = 460;
    private static final int PLAY_BTN_Y = 572;
    private static final int PLAY_BTN_W = 360;
    private static final int PLAY_BTN_H = 64;

    private static final int GITHUB_BTN_X = 916;
    private static final int GITHUB_BTN_Y = 582;
    private static final int GITHUB_BTN_W = 260;
    private static final int GITHUB_BTN_H = 48;

    // Hit Target Encoding
    private static final int HIT_NONE = 0;
    private static final int HIT_PLAY = 100;
    private static final int HIT_GITHUB = 101;
    private static final int HIT_SAVES = 102;
    private static final int HIT_UI_LANG_PREV = 110;
    private static final int HIT_UI_LANG_NEXT = 111;
    // Row hits: 200 + row*10 + sub (0=prev / left-seg, 1=next / right-seg / toggle, 2..6=volume steps 0..4)

    public interface WindowControlBridge {
        void applyWindowConfig(int displayMode, int resW, int resH, boolean pauseOnAltTab);
    }

    public static final class LauncherConfig {
        public int uiLangIdx = 0;         // 0 = English BY DEFAULT
        public int displayMode = 0;       // 0=Windowed, 1=Maximized, 2=Fullscreen
        public int resolutionIdx = 3;     // 1280x720 default
        public int aspectIdx = 0;         // 0=Adaptive Hor+, 1=5:3 Classic
        public int hdGraphicsIdx = 0;     // 0=HD Remaster (xBR) [DEFAULT], 1=HD Crisp (AA), 2=Original (2012)
        public int fpsModeIdx = 0;        // 0=Native VSync, 1=Turbo 240, 2=Classic 25
        public boolean showFpsOverlay = false;
        public int languageIdx = 1;       // 1 = English default on clean install (synced with lang.rms if present)
        public boolean assistsEnabled = true;
        public int volumeIdx = 4;         // 100%
        public boolean muteOnAltTab = true;
        public boolean pauseOnAltTab = false;
    }

    /**
     * Smooth critically-damped presentation values for tactile toggle glides, segmented slider,
     * and pointer-down button press scale(0.97). Snapped immediately on keyboard navigation!
     */
    static final class UiAnimState {
        float aspectPos;
        float fpsOverlayPos;
        float assistsPos;
        float bgMutePos;
        float bgSimPos;
        float playScale = 1.0f;
        float savesScale = 1.0f;
        float githubScale = 1.0f;
        float uiLangScale = 1.0f;

        UiAnimState(LauncherConfig cfg) {
            snapTo(cfg);
        }

        void snapTo(LauncherConfig cfg) {
            aspectPos = cfg.aspectIdx == 0 ? 0.0f : 1.0f;
            fpsOverlayPos = cfg.showFpsOverlay ? 1.0f : 0.0f;
            assistsPos = cfg.assistsEnabled ? 1.0f : 0.0f;
            bgMutePos = cfg.muteOnAltTab ? 1.0f : 0.0f;
            bgSimPos = !cfg.pauseOnAltTab ? 1.0f : 0.0f;
        }

        boolean step(LauncherConfig cfg, int pressedHit, float dtSec) {
            float dt = Math.min(0.05f, Math.max(0.001f, dtSec));
            // Fast ease-out (~140ms settle for switches, ~95ms for button press scale)
            float switchK = 1.0f - (float) Math.exp(-22.0 * dt);
            float pressK = 1.0f - (float) Math.exp(-32.0 * dt);

            boolean active = false;
            active |= approach(cfg.aspectIdx == 0 ? 0.0f : 1.0f, switchK, 0);
            active |= approach(cfg.showFpsOverlay ? 1.0f : 0.0f, switchK, 1);
            active |= approach(cfg.assistsEnabled ? 1.0f : 0.0f, switchK, 2);
            active |= approach(cfg.muteOnAltTab ? 1.0f : 0.0f, switchK, 3);
            active |= approach(!cfg.pauseOnAltTab ? 1.0f : 0.0f, switchK, 4);

            active |= approach(pressedHit == HIT_PLAY ? 0.97f : 1.0f, pressK, 5);
            active |= approach(pressedHit == HIT_SAVES ? 0.97f : 1.0f, pressK, 6);
            active |= approach(pressedHit == HIT_GITHUB ? 0.97f : 1.0f, pressK, 7);
            boolean uiLangPressed = (pressedHit == HIT_UI_LANG_PREV || pressedHit == HIT_UI_LANG_NEXT);
            active |= approach(uiLangPressed ? 0.97f : 1.0f, pressK, 8);
            return active;
        }

        private boolean approach(float target, float k, int slot) {
            float cur = getSlot(slot);
            float diff = target - cur;
            if (Math.abs(diff) < 0.002f) {
                if (cur != target) {
                    setSlot(slot, target);
                    return true;
                }
                return false;
            }
            setSlot(slot, cur + diff * k);
            return true;
        }

        private float getSlot(int slot) {
            return switch (slot) {
                case 0 -> aspectPos;
                case 1 -> fpsOverlayPos;
                case 2 -> assistsPos;
                case 3 -> bgMutePos;
                case 4 -> bgSimPos;
                case 5 -> playScale;
                case 6 -> savesScale;
                case 7 -> githubScale;
                default -> uiLangScale;
            };
        }

        private void setSlot(int slot, float val) {
            switch (slot) {
                case 0 -> aspectPos = val;
                case 1 -> fpsOverlayPos = val;
                case 2 -> assistsPos = val;
                case 3 -> bgMutePos = val;
                case 4 -> bgSimPos = val;
                case 5 -> playScale = val;
                case 6 -> savesScale = val;
                case 7 -> githubScale = val;
                default -> uiLangScale = val;
            }
        }
    }

    // Shared in-game live Settings Modal state
    private static volatile int activeUiLangIdx = 0;
    private static volatile boolean inGameModalOpen = false;
    private static long inGameWindow = NULL;
    private static WindowControlBridge inGameWindowBridge = null;
    private static Runnable inGameOnViewportDirty = null;
    private static Runnable inGameOnSwapIntervalDirty = null;
    private static LauncherConfig inGameCfg = null;
    private static UiAnimState inGameAnim = null;
    private static int inGameHovered = HIT_NONE;
    private static int inGamePressed = HIT_NONE;
    private static int inGameSelectedRow = -1;
    private static double inGameMouseWinX = 640.0;
    private static double inGameMouseWinY = 360.0;
    private static boolean inGameUiDirty = true;
    private static int inGameTex = 0;
    private static int inGameTexW = 0;
    private static int inGameTexH = 0;
    private static long inGameHandCursor = NULL;
    private static long inGameArrowCursor = NULL;
    private static BufferedImage cachedGameIcon = null;
    private static BufferedImage cachedIconAuto = null;
    private static BufferedImage cachedIconInf = null;
    private static BufferedImage cachedIconTime = null;
    private static final IntBuffer modalViewportBuf = BufferUtils.createIntBuffer(4);

    private StartupScreen() {
    }

    public static String getPauseTileLabel() {
        int idx = Math.max(0, Math.min(UI_LANGS.length - 1, activeUiLangIdx));
        return UI_LANGS[idx].pauseTileLabel();
    }

    public static boolean isPortugueseUi() {
        return activeUiLangIdx == 1;
    }

    public static void configureInGameModal(
            long window, WindowControlBridge windowBridge,
            Runnable onViewportDirty, Runnable onSwapIntervalDirty
    ) {
        inGameWindow = window;
        inGameWindowBridge = windowBridge;
        inGameOnViewportDirty = onViewportDirty;
        inGameOnSwapIntervalDirty = onSwapIntervalDirty;
    }

    public static boolean isInGameModalOpen() {
        return inGameModalOpen;
    }

    public static void openInGameModal() {
        MultiMoveController.abortCarryAndExit();
        ensureSharedArtLoaded();
        inGameCfg = loadConfig();
        // Sync with any live in-game hotkey changes (F8/F9/F10/F11/Options)
        inGameCfg.aspectIdx = RenderViewport.isAdaptiveWidescreen() ? 0 : 1;
        inGameCfg.hdGraphicsIdx = Math.max(0, Math.min(2, 2 - android.opengl.GLES20.getHdShaderMode()));
        inGameCfg.fpsModeIdx = GameStateBridge.getFpsMode();
        inGameCfg.showFpsOverlay = GameStateBridge.isShowFpsOverlay();
        inGameCfg.assistsEnabled = GameStateBridge.areAssistButtonsAllowed();
        int liveJl = GameStateBridge.getCurrentGameLanguageJl();
        if (liveJl >= 0) {
            for (int i = 0; i < GAME_LANG_JL_IDS.length; i++) {
                if (GAME_LANG_JL_IDS[i] == liveJl) {
                    inGameCfg.languageIdx = i;
                    break;
                }
            }
        }
        activeUiLangIdx = inGameCfg.uiLangIdx;
        inGameAnim = new UiAnimState(inGameCfg);
        inGameHovered = HIT_NONE;
        inGamePressed = HIT_NONE;
        inGameSelectedRow = -1;
        inGameUiDirty = true;
        inGameModalOpen = true;
        if (inGameWindow != NULL && inGameHandCursor == NULL) {
            inGameHandCursor = GLFW.glfwCreateStandardCursor(GLFW.GLFW_HAND_CURSOR);
            inGameArrowCursor = GLFW.glfwCreateStandardCursor(GLFW.GLFW_ARROW_CURSOR);
        }
    }

    public static void closeInGameModal() {
        if (!inGameModalOpen) return;
        inGameModalOpen = false;
        inGameHovered = HIT_NONE;
        inGamePressed = HIT_NONE;
        if (inGameCfg != null) {
            saveConfig(inGameCfg);
        }
        if (inGameWindow != NULL && inGameArrowCursor != NULL) {
            GLFW.glfwSetCursor(inGameWindow, inGameArrowCursor);
        }
    }

    public static void onInGameMouseMove(long win, double xpos, double ypos) {
        inGameMouseWinX = xpos;
        inGameMouseWinY = ypos;
        int hit = hitTest(toDesignX(xpos), toDesignY(ypos));
        if (hit != inGameHovered) {
            inGameHovered = hit;
            inGameUiDirty = true;
            if (inGameHandCursor != NULL && inGameArrowCursor != NULL) {
                GLFW.glfwSetCursor(win, hit != HIT_NONE ? inGameHandCursor : inGameArrowCursor);
            }
        }
    }

    public static void onInGameMouseButton(long win, int button, int action) {
        if (!inGameModalOpen || inGameCfg == null) return;
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT && button != GLFW.GLFW_MOUSE_BUTTON_RIGHT) return;
        double dx = toDesignX(inGameMouseWinX);
        double dy = toDesignY(inGameMouseWinY);
        int hit = hitTest(dx, dy);
        inGameSelectedRow = -1;

        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            if (action == GLFW.GLFW_PRESS) {
                if (hit == HIT_UI_LANG_PREV || hit == HIT_UI_LANG_NEXT) {
                    inGameCfg.uiLangIdx = wrap(inGameCfg.uiLangIdx - 1, UI_LANGS.length);
                    activeUiLangIdx = inGameCfg.uiLangIdx;
                    saveConfig(inGameCfg);
                    inGameUiDirty = true;
                } else if (hit >= 200) {
                    int row = (hit - 200) / 10;
                    stepRowOptionLiveInGame(inGameCfg, row, -1);
                    saveConfig(inGameCfg);
                    inGameUiDirty = true;
                }
            }
            return;
        }

        if (action == GLFW.GLFW_PRESS) {
            // Clicking dark scrim outside modal closes cleanly!
            if (hit == HIT_NONE && (dx < PANEL_X || dx > PANEL_X + PANEL_W || dy < PANEL_Y || dy > PANEL_Y + PANEL_H)) {
                closeInGameModal();
                return;
            }
            inGamePressed = hit;
            inGameUiDirty = true;
        } else if (action == GLFW.GLFW_RELEASE) {
            int wasPressed = inGamePressed;
            inGamePressed = HIT_NONE;
            inGameUiDirty = true;
            if (wasPressed != HIT_NONE && wasPressed == hit) {
                if (hit == HIT_PLAY) {
                    closeInGameModal();
                } else if (hit == HIT_GITHUB) {
                    openExternalUrl(GITHUB_URL);
                } else if (hit == HIT_SAVES) {
                    openSavesFolder();
                } else if (hit == HIT_UI_LANG_PREV) {
                    inGameCfg.uiLangIdx = wrap(inGameCfg.uiLangIdx - 1, UI_LANGS.length);
                    activeUiLangIdx = inGameCfg.uiLangIdx;
                    saveConfig(inGameCfg);
                    inGameUiDirty = true;
                } else if (hit == HIT_UI_LANG_NEXT) {
                    inGameCfg.uiLangIdx = wrap(inGameCfg.uiLangIdx + 1, UI_LANGS.length);
                    activeUiLangIdx = inGameCfg.uiLangIdx;
                    saveConfig(inGameCfg);
                    inGameUiDirty = true;
                } else if (hit >= 200) {
                    int row = (hit - 200) / 10;
                    int sub = (hit - 200) % 10;
                    handleInGameRowClick(inGameCfg, row, sub);
                    saveConfig(inGameCfg);
                    inGameUiDirty = true;
                }
            }
        }
    }

    public static void onInGameScroll(double yoffset) {
        if (!inGameModalOpen || inGameCfg == null || Math.abs(yoffset) < 0.01) return;
        int dir = yoffset > 0 ? 1 : -1;
        int hit = hitTest(toDesignX(inGameMouseWinX), toDesignY(inGameMouseWinY));
        if (hit == HIT_UI_LANG_PREV || hit == HIT_UI_LANG_NEXT) {
            inGameCfg.uiLangIdx = wrap(inGameCfg.uiLangIdx + dir, UI_LANGS.length);
            activeUiLangIdx = inGameCfg.uiLangIdx;
            saveConfig(inGameCfg);
            inGameUiDirty = true;
        } else if (hit >= 200) {
            int row = (hit - 200) / 10;
            stepRowOptionLiveInGame(inGameCfg, row, dir);
            saveConfig(inGameCfg);
            inGameUiDirty = true;
        }
    }

    public static void onInGameKey(long win, int key, int action, int mods) {
        if (!inGameModalOpen || inGameCfg == null) return;
        if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_REPEAT) return;
        if (action == GLFW.GLFW_PRESS && (key == GLFW.GLFW_KEY_F11
                || (key == GLFW.GLFW_KEY_ENTER && (mods & (GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) != 0)
                || (key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0 && (mods & GLFW.GLFW_MOD_SUPER) != 0))) {
            inGameCfg.displayMode = (inGameCfg.displayMode == 2) ? 0 : 2;
            applyWindowLive(inGameCfg, inGameWindowBridge);
            if (inGameOnViewportDirty != null) inGameOnViewportDirty.run();
            saveConfig(inGameCfg);
            inGameUiDirty = true;
            return;
        }
        switch (key) {
            case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> {
                inGameSelectedRow = (inGameSelectedRow < 0) ? 0 : (inGameSelectedRow + ROW_COUNT - 1) % ROW_COUNT;
                inGameUiDirty = true;
            }
            case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_TAB -> {
                inGameSelectedRow = (inGameSelectedRow < 0) ? 0 : (inGameSelectedRow + 1) % ROW_COUNT;
                inGameUiDirty = true;
            }
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> {
                if (inGameSelectedRow < 0) inGameSelectedRow = 0;
                stepRowOptionLiveInGame(inGameCfg, inGameSelectedRow, -1);
                if (inGameAnim != null) inGameAnim.snapTo(inGameCfg);
                saveConfig(inGameCfg);
                inGameUiDirty = true;
            }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> {
                if (inGameSelectedRow < 0) inGameSelectedRow = 0;
                stepRowOptionLiveInGame(inGameCfg, inGameSelectedRow, 1);
                if (inGameAnim != null) inGameAnim.snapTo(inGameCfg);
                saveConfig(inGameCfg);
                inGameUiDirty = true;
            }
            case GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (action == GLFW.GLFW_PRESS) closeInGameModal();
            }
        }
    }

    private static void handleInGameRowClick(LauncherConfig cfg, int row, int sub) {
        if (row == ROW_ASPECT) {
            if (sub == 0) cfg.aspectIdx = 0;
            else if (sub == 1) cfg.aspectIdx = 1;
            else cfg.aspectIdx = (cfg.aspectIdx == 0) ? 1 : 0;
            applyInGameSettingLive(cfg, row);
            return;
        }
        if (row == ROW_VOLUME && sub >= 2 && sub <= 6) {
            cfg.volumeIdx = sub - 2;
            applyInGameSettingLive(cfg, row);
            return;
        }
        stepRowOptionLiveInGame(cfg, row, (sub == 0) ? -1 : 1);
    }

    private static void stepRowOptionLiveInGame(LauncherConfig cfg, int row, int dir) {
        stepRowOption(cfg, row, dir, inGameWindowBridge);
        applyInGameSettingLive(cfg, row);
    }

    private static void applyInGameSettingLive(LauncherConfig cfg, int row) {
        switch (row) {
            case ROW_DISPLAY_MODE, ROW_RESOLUTION -> {
                if (inGameOnViewportDirty != null) inGameOnViewportDirty.run();
            }
            case ROW_ASPECT -> {
                RenderViewport.setAdaptiveWidescreen(cfg.aspectIdx == 0);
                if (inGameOnViewportDirty != null) inGameOnViewportDirty.run();
            }
            case ROW_HD_UPSCALE -> android.opengl.GLES20.setHdShaderMode(2 - cfg.hdGraphicsIdx);
            case ROW_FPS -> {
                GameStateBridge.setFpsMode(cfg.fpsModeIdx);
                if (inGameOnSwapIntervalDirty != null) inGameOnSwapIntervalDirty.run();
            }
            case ROW_FPS_OVERLAY -> GameStateBridge.setShowFpsOverlay(cfg.showFpsOverlay);
            case ROW_LANGUAGE -> {
                int idx = Math.max(0, Math.min(GAME_LANG_LABELS.length - 1, cfg.languageIdx));
                int jlId = GAME_LANG_JL_IDS[idx];
                String locale = GAME_LANG_LOCALES[idx];
                writeGameLanguageRms(jlId);
                GameStateBridge.applyLiveGameLanguage(jlId, locale);
            }
            case ROW_ASSISTS -> GameStateBridge.setAssistButtonsAllowed(cfg.assistsEnabled);
            case ROW_VOLUME -> AudioEngine.setMasterVolume(VOLUME_STEPS[cfg.volumeIdx] / 100.0f);
            case ROW_BG_MUTE -> AudioEngine.setMuteOnUnfocus(cfg.muteOnAltTab);
            case ROW_BG_SIM -> applyWindowLive(cfg, inGameWindowBridge);
        }
    }

    public static void renderInGameModal(double dtSec) {
        if (!inGameModalOpen || inGameCfg == null || inGameAnim == null) return;
        ensureSharedArtLoaded();

        boolean animating = inGameAnim.step(inGameCfg, inGamePressed, (float) dtSec);

        // Save full GLES20 / GL11 state so GLLib rendering stays 100% untouched
        int prevProgram = GL11.glGetInteger(GL20.GL_CURRENT_PROGRAM);
        int prevArrayBuf = GL11.glGetInteger(GL15.GL_ARRAY_BUFFER_BINDING);
        int prevElemBuf = GL11.glGetInteger(GL15.GL_ELEMENT_ARRAY_BUFFER_BINDING);
        int prevActiveTex = GL11.glGetInteger(GL13.GL_ACTIVE_TEXTURE);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        int prevTex2DUnit0 = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        boolean prevScissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        boolean prevBlend = GL11.glIsEnabled(GL11.GL_BLEND);
        boolean prevDepth = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        boolean prevCull = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        boolean prevTexEnabled = GL11.glIsEnabled(GL11.GL_TEXTURE_2D);
        modalViewportBuf.clear();
        GL11.glGetIntegerv(GL11.GL_VIEWPORT, modalViewportBuf);
        int prevVx = modalViewportBuf.get(0);
        int prevVy = modalViewportBuf.get(1);
        int prevVw = modalViewportBuf.get(2);
        int prevVh = modalViewportBuf.get(3);

        try {
            GL20.glUseProgram(0);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, 0);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDisable(GL11.GL_CULL_FACE);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            int winW = RenderViewport.getWindowWidth();
            int winH = RenderViewport.getWindowHeight();
            int[] vp = computeViewportBox(winW, winH);
            int targetW = clampTexDim(vp[2], DESIGN_W, 3840);
            int targetH = clampTexDim(vp[3], DESIGN_H, 2160);

            if (inGameUiDirty || animating || inGameTex == 0 || targetW != inGameTexW || targetH != inGameTexH) {
                inGameUiDirty = false;
                inGameTexW = targetW;
                inGameTexH = targetH;
                BufferedImage frame = renderScreenImage(
                        inGameCfg, inGameAnim, inGameSelectedRow, inGameHovered, inGamePressed, false, true,
                        targetW, targetH,
                        cachedGameIcon, cachedIconAuto, cachedIconInf, cachedIconTime
                );
                inGameTex = uploadOrReplaceTexture(inGameTex, frame);
            }

            // 1. Soft dark-sky translucent scrim dimming the paused game behind the modal
            GL11.glViewport(0, 0, winW, winH);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPushMatrix();
            GL11.glLoadIdentity();
            GL11.glOrtho(0.0, 1.0, 1.0, 0.0, -1.0, 1.0);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPushMatrix();
            GL11.glLoadIdentity();
            GL11.glDisable(GL11.GL_TEXTURE_2D);
            GL11.glColor4f(0.05f, 0.14f, 0.26f, 0.56f);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glVertex2f(0f, 0f);
            GL11.glVertex2f(1f, 0f);
            GL11.glVertex2f(1f, 1f);
            GL11.glVertex2f(0f, 1f);
            GL11.glEnd();

            // 2. Centered frosted-cartoon Settings Modal card at 1:1 native screen pixels
            GL11.glViewport(vp[0], vp[1], vp[2], vp[3]);
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glLoadIdentity();
            GL11.glOrtho(0.0, DESIGN_W, DESIGN_H, 0.0, -1.0, 1.0);
            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glLoadIdentity();

            GL11.glEnable(GL11.GL_TEXTURE_2D);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, inGameTex);
            GL11.glColor4f(1f, 1f, 1f, 1f);
            GL11.glBegin(GL11.GL_QUADS);
            GL11.glTexCoord2f(0f, 0f);
            GL11.glVertex2f(0f, 0f);
            GL11.glTexCoord2f(1f, 0f);
            GL11.glVertex2f(DESIGN_W, 0f);
            GL11.glTexCoord2f(1f, 1f);
            GL11.glVertex2f(DESIGN_W, DESIGN_H);
            GL11.glTexCoord2f(0f, 1f);
            GL11.glVertex2f(0f, DESIGN_H);
            GL11.glEnd();

            GL11.glMatrixMode(GL11.GL_MODELVIEW);
            GL11.glPopMatrix();
            GL11.glMatrixMode(GL11.GL_PROJECTION);
            GL11.glPopMatrix();
        } finally {
            GL11.glColor4f(1f, 1f, 1f, 1f);
            GL11.glViewport(prevVx, prevVy, prevVw, prevVh);
            if (!prevTexEnabled) GL11.glDisable(GL11.GL_TEXTURE_2D);
            if (prevCull) GL11.glEnable(GL11.GL_CULL_FACE);
            if (prevDepth) GL11.glEnable(GL11.GL_DEPTH_TEST);
            if (!prevBlend) GL11.glDisable(GL11.GL_BLEND);
            if (prevScissor) GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, prevTex2DUnit0);
            GL13.glActiveTexture(prevActiveTex);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, prevArrayBuf);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, prevElemBuf);
            GL20.glUseProgram(prevProgram);
        }
    }

    private static void ensureSharedArtLoaded() {
        if (cachedIconAuto != null) return;
        cachedGameIcon = loadGameIcon();
        cachedIconAuto = HudOverlay.createAutoLootButton(
                new Color(0x5E, 0xEC, 0x3D), new Color(0x16, 0xA6, 0x18), new Color(0x0B, 0x5E, 0x10),
                "ON", new Color(0xFF, 0xF5, 0x99), null
        );
        cachedIconInf = HudOverlay.createInfiniteEnergyButton(
                new Color(0xB8, 0x66, 0xFF), new Color(0x69, 0x1E, 0xDB), new Color(0x3B, 0x0C, 0x82),
                "ON", new Color(0xFF, 0xF0, 0x7A), true, null
        );
        cachedIconTime = HudOverlay.createSkipTimeButton(
                new Color(0xFF, 0xD2, 0x40), new Color(0xEB, 0x77, 0x05), new Color(0x8C, 0x3C, 0x00),
                "ON", new Color(0xFF, 0xFB, 0xB0), null
        );
    }

    public static boolean showAndWait(long window, WindowControlBridge windowBridge) {
        LauncherConfig cfg = loadConfig();
        activeUiLangIdx = cfg.uiLangIdx;
        if ("bigpicture".equalsIgnoreCase(System.getenv("RECOMPLAUNCHER_MODE"))) {
            cfg.displayMode = 2; // Open directly in Fullscreen when launched from Big Picture mode
        }
        if (Boolean.getBoolean("lbc.skipLauncher") || "1".equals(System.getenv("RECOMPLAUNCHER"))) {
            applyConfigToEngine(cfg, windowBridge, false);
            return true;
        }

        applyConfigToEngine(cfg, windowBridge, true);

        final int[] hovered = {HIT_NONE};
        final int[] pressed = {HIT_NONE};
        final int[] selectedRow = {-1}; // Only highlight keyboard focus ring when keyboard is used!
        final boolean[] startClicked = {false};
        final boolean[] cancelExit = {false};
        final double[] mouseWin = {640.0, 360.0};
        final boolean[] uiDirty = {true};
        final UiAnimState anim = new UiAnimState(cfg);

        long handCursor = GLFW.glfwCreateStandardCursor(GLFW.GLFW_HAND_CURSOR);
        long arrowCursor = GLFW.glfwCreateStandardCursor(GLFW.GLFW_ARROW_CURSOR);

        BufferedImage gameIcon = loadGameIcon();
        BufferedImage iconAuto = HudOverlay.createAutoLootButton(
                new Color(0x5E, 0xEC, 0x3D), new Color(0x16, 0xA6, 0x18), new Color(0x0B, 0x5E, 0x10),
                "ON", new Color(0xFF, 0xF5, 0x99), null
        );
        BufferedImage iconInf = HudOverlay.createInfiniteEnergyButton(
                new Color(0xB8, 0x66, 0xFF), new Color(0x69, 0x1E, 0xDB), new Color(0x3B, 0x0C, 0x82),
                "ON", new Color(0xFF, 0xF0, 0x7A), true, null
        );
        BufferedImage iconTime = HudOverlay.createSkipTimeButton(
                new Color(0xFF, 0xD2, 0x40), new Color(0xEB, 0x77, 0x05), new Color(0x8C, 0x3C, 0x00),
                "ON", new Color(0xFF, 0xFB, 0xB0), null
        );

        GLFW.glfwSetCursorPosCallback(window, (win, xpos, ypos) -> {
            mouseWin[0] = xpos;
            mouseWin[1] = ypos;
            int hit = hitTest(toDesignX(xpos), toDesignY(ypos));
            if (hit != hovered[0]) {
                hovered[0] = hit;
                uiDirty[0] = true;
                if (handCursor != NULL && arrowCursor != NULL) {
                    GLFW.glfwSetCursor(win, hit != HIT_NONE ? handCursor : arrowCursor);
                }
            }
        });

        GLFW.glfwSetMouseButtonCallback(window, (win, button, action, mods) -> {
            if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT && button != GLFW.GLFW_MOUSE_BUTTON_RIGHT) return;
            int hit = hitTest(toDesignX(mouseWin[0]), toDesignY(mouseWin[1]));
            selectedRow[0] = -1; // Hide keyboard focus ring during pointer use

            if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                if (action == GLFW.GLFW_PRESS) {
                    if (hit == HIT_UI_LANG_PREV || hit == HIT_UI_LANG_NEXT) {
                        cfg.uiLangIdx = wrap(cfg.uiLangIdx - 1, UI_LANGS.length);
                        saveConfig(cfg);
                        uiDirty[0] = true;
                    } else if (hit >= 200) {
                        int row = (hit - 200) / 10;
                        stepRowOption(cfg, row, -1, windowBridge);
                        saveConfig(cfg);
                        uiDirty[0] = true;
                    }
                }
                return;
            }

            if (action == GLFW.GLFW_PRESS) {
                pressed[0] = hit;
                uiDirty[0] = true;
            } else if (action == GLFW.GLFW_RELEASE) {
                int wasPressed = pressed[0];
                pressed[0] = HIT_NONE;
                uiDirty[0] = true;
                if (wasPressed != HIT_NONE && wasPressed == hit) {
                    if (hit == HIT_PLAY) {
                        startClicked[0] = true;
                    } else if (hit == HIT_GITHUB) {
                        openExternalUrl(GITHUB_URL);
                    } else if (hit == HIT_SAVES) {
                        openSavesFolder();
                    } else if (hit == HIT_UI_LANG_PREV) {
                        cfg.uiLangIdx = wrap(cfg.uiLangIdx - 1, UI_LANGS.length);
                        saveConfig(cfg);
                        uiDirty[0] = true;
                    } else if (hit == HIT_UI_LANG_NEXT) {
                        cfg.uiLangIdx = wrap(cfg.uiLangIdx + 1, UI_LANGS.length);
                        saveConfig(cfg);
                        uiDirty[0] = true;
                    } else if (hit >= 200) {
                        int row = (hit - 200) / 10;
                        int sub = (hit - 200) % 10;
                        handleRowClick(cfg, row, sub, windowBridge);
                        saveConfig(cfg);
                        uiDirty[0] = true;
                    }
                }
            }
        });

        GLFW.glfwSetScrollCallback(window, (win, xoffset, yoffset) -> {
            if (Math.abs(yoffset) < 0.01) return;
            int dir = yoffset > 0 ? 1 : -1;
            int hit = hitTest(toDesignX(mouseWin[0]), toDesignY(mouseWin[1]));
            if (hit == HIT_UI_LANG_PREV || hit == HIT_UI_LANG_NEXT) {
                cfg.uiLangIdx = wrap(cfg.uiLangIdx + dir, UI_LANGS.length);
                saveConfig(cfg);
                uiDirty[0] = true;
            } else if (hit >= 200) {
                int row = (hit - 200) / 10;
                stepRowOption(cfg, row, dir, windowBridge);
                saveConfig(cfg);
                uiDirty[0] = true;
            }
        });

        GLFW.glfwSetKeyCallback(window, (win, key, scancode, action, mods) -> {
            if (action != GLFW.GLFW_PRESS && action != GLFW.GLFW_REPEAT) return;
            if (action == GLFW.GLFW_PRESS && (key == GLFW.GLFW_KEY_F11
                || (key == GLFW.GLFW_KEY_ENTER && (mods & (GLFW.GLFW_MOD_ALT | GLFW.GLFW_MOD_SUPER)) != 0)
                || (key == GLFW.GLFW_KEY_F && (mods & GLFW.GLFW_MOD_CONTROL) != 0 && (mods & GLFW.GLFW_MOD_SUPER) != 0))) {
                cfg.displayMode = (cfg.displayMode == 2) ? 0 : 2;
                applyWindowLive(cfg, windowBridge);
                saveConfig(cfg);
                uiDirty[0] = true;
                return;
            }
            // Rule from emil-design-eng: keyboard-initiated actions snap immediately with zero animation delay!
            switch (key) {
                case GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_W -> {
                    selectedRow[0] = (selectedRow[0] < 0) ? 0 : (selectedRow[0] + ROW_COUNT - 1) % ROW_COUNT;
                    uiDirty[0] = true;
                }
                case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_TAB -> {
                    selectedRow[0] = (selectedRow[0] < 0) ? 0 : (selectedRow[0] + 1) % ROW_COUNT;
                    uiDirty[0] = true;
                }
                case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A -> {
                    if (selectedRow[0] < 0) selectedRow[0] = 0;
                    stepRowOption(cfg, selectedRow[0], -1, windowBridge);
                    anim.snapTo(cfg);
                    saveConfig(cfg);
                    uiDirty[0] = true;
                }
                case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_D -> {
                    if (selectedRow[0] < 0) selectedRow[0] = 0;
                    stepRowOption(cfg, selectedRow[0], 1, windowBridge);
                    anim.snapTo(cfg);
                    saveConfig(cfg);
                    uiDirty[0] = true;
                }
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                    if (action == GLFW.GLFW_PRESS) startClicked[0] = true;
                }
                case GLFW.GLFW_KEY_ESCAPE -> {
                    if (action == GLFW.GLFW_PRESS) cancelExit[0] = true;
                }
            }
        });

        GLFW.glfwShowWindow(window);

        int screenTex = 0;
        int lastTexW = 0;
        int lastTexH = 0;
        long prevNs = System.nanoTime();
        try {
            while (!GLFW.glfwWindowShouldClose(window) && !cancelExit[0] && !startClicked[0]) {
                GLFW.glfwPollEvents();
                long nowNs = System.nanoTime();
                float dtSec = (nowNs - prevNs) / 1_000_000_000.0f;
                prevNs = nowNs;

                int[] vp = computeViewportBox(RenderViewport.getWindowWidth(), RenderViewport.getWindowHeight());
                int targetW = clampTexDim(vp[2], DESIGN_W, 3840);
                int targetH = clampTexDim(vp[3], DESIGN_H, 2160);

                boolean animating = anim.step(cfg, pressed[0], dtSec);
                if (uiDirty[0] || animating || screenTex == 0 || targetW != lastTexW || targetH != lastTexH) {
                    uiDirty[0] = false;
                    lastTexW = targetW;
                    lastTexH = targetH;
                    BufferedImage frame = renderScreenImage(
                            cfg, anim, selectedRow[0], hovered[0], pressed[0], false, false,
                            targetW, targetH,
                            gameIcon, iconAuto, iconInf, iconTime
                    );
                    screenTex = uploadOrReplaceTexture(screenTex, frame);
                }

                drawLauncherFrame(screenTex);
                GLFW.glfwSwapBuffers(window);
            }

            if (startClicked[0] && !GLFW.glfwWindowShouldClose(window) && !cancelExit[0]) {
                activeUiLangIdx = cfg.uiLangIdx;
                saveConfig(cfg);
                applyConfigToEngine(cfg, windowBridge, false);
                anim.snapTo(cfg);
                anim.playScale = 1.0f;

                int[] vp = computeViewportBox(RenderViewport.getWindowWidth(), RenderViewport.getWindowHeight());
                int targetW = clampTexDim(vp[2], DESIGN_W, 3840);
                int targetH = clampTexDim(vp[3], DESIGN_H, 2160);
                BufferedImage loadingFrame = renderScreenImage(
                        cfg, anim, -1, HIT_NONE, HIT_NONE, true, false,
                        targetW, targetH,
                        gameIcon, iconAuto, iconInf, iconTime
                );
                screenTex = uploadOrReplaceTexture(screenTex, loadingFrame);
                drawLauncherFrame(screenTex);
                GLFW.glfwSwapBuffers(window);
                return true;
            }
            return false;
        } finally {
            if (screenTex != 0) {
                GL11.glDeleteTextures(screenTex);
            }
            if (arrowCursor != NULL) {
                GLFW.glfwSetCursor(window, arrowCursor);
            }
            if (handCursor != NULL) {
                GLFW.glfwDestroyCursor(handCursor);
            }
        }
    }

    private static void handleRowClick(LauncherConfig cfg, int row, int sub, WindowControlBridge windowBridge) {
        if (row == ROW_ASPECT) {
            if (sub == 0) {
                cfg.aspectIdx = 0;
            } else if (sub == 1) {
                cfg.aspectIdx = 1;
            } else {
                cfg.aspectIdx = (cfg.aspectIdx == 0) ? 1 : 0;
            }
            return;
        }
        if (row == ROW_VOLUME && sub >= 2 && sub <= 6) {
            cfg.volumeIdx = sub - 2;
            AudioEngine.setMasterVolume(VOLUME_STEPS[cfg.volumeIdx] / 100.0f);
            return;
        }
        int dir = (sub == 0) ? -1 : 1;
        stepRowOption(cfg, row, dir, windowBridge);
    }

    private static void stepRowOption(LauncherConfig cfg, int row, int dir, WindowControlBridge windowBridge) {
        switch (row) {
            case ROW_DISPLAY_MODE -> {
                cfg.displayMode = wrap(cfg.displayMode + dir, 3);
                applyWindowLive(cfg, windowBridge);
            }
            case ROW_RESOLUTION -> {
                cfg.resolutionIdx = wrap(cfg.resolutionIdx + dir, RESOLUTIONS.length);
                if (cfg.displayMode != 0) {
                    cfg.displayMode = 0;
                }
                applyWindowLive(cfg, windowBridge);
            }
            case ROW_ASPECT -> cfg.aspectIdx = wrap(cfg.aspectIdx + dir, 2);
            case ROW_HD_UPSCALE -> {
                cfg.hdGraphicsIdx = wrap(cfg.hdGraphicsIdx + dir, 3);
                android.opengl.GLES20.setHdShaderMode(2 - cfg.hdGraphicsIdx);
            }
            case ROW_FPS -> cfg.fpsModeIdx = wrap(cfg.fpsModeIdx + dir, 3);
            case ROW_FPS_OVERLAY -> cfg.showFpsOverlay = !cfg.showFpsOverlay;
            case ROW_LANGUAGE -> cfg.languageIdx = wrap(cfg.languageIdx + dir, GAME_LANG_LABELS.length);
            case ROW_ASSISTS -> cfg.assistsEnabled = !cfg.assistsEnabled;
            case ROW_VOLUME -> {
                cfg.volumeIdx = wrap(cfg.volumeIdx + dir, VOLUME_STEPS.length);
                AudioEngine.setMasterVolume(VOLUME_STEPS[cfg.volumeIdx] / 100.0f);
            }
            case ROW_BG_MUTE -> cfg.muteOnAltTab = !cfg.muteOnAltTab;
            case ROW_BG_SIM -> cfg.pauseOnAltTab = !cfg.pauseOnAltTab;
        }
    }

    private static void applyWindowLive(LauncherConfig cfg, WindowControlBridge windowBridge) {
        if (windowBridge != null) {
            int[] res = RESOLUTIONS[cfg.resolutionIdx];
            windowBridge.applyWindowConfig(cfg.displayMode, res[0], res[1], cfg.pauseOnAltTab);
        }
    }

    private static void applyConfigToEngine(LauncherConfig cfg, WindowControlBridge windowBridge, boolean preShowOnly) {
        applyWindowLive(cfg, windowBridge);
        RenderViewport.setAdaptiveWidescreen(cfg.aspectIdx == 0);
        android.opengl.GLES20.setHdShaderMode(2 - cfg.hdGraphicsIdx);
        GameStateBridge.setFpsMode(cfg.fpsModeIdx);
        GameStateBridge.setShowFpsOverlay(cfg.showFpsOverlay);
        GameStateBridge.setAssistButtonsAllowed(cfg.assistsEnabled);
        AudioEngine.setMasterVolume(VOLUME_STEPS[cfg.volumeIdx] / 100.0f);
        AudioEngine.setMuteOnUnfocus(cfg.muteOnAltTab);

        if (!preShowOnly) {
            int langIdx = Math.max(0, Math.min(GAME_LANG_LABELS.length - 1, cfg.languageIdx));
            String locale = GAME_LANG_LOCALES[langIdx];
            int jlId = GAME_LANG_JL_IDS[langIdx];
            System.setProperty("microedition.locale", locale);
            if (locale.length() >= 5 && locale.charAt(2) == '-') {
                String country = locale.substring(3, 5);
                System.setProperty("microedition.locale.country", country);
                System.setProperty("microedition.locale.simcountry", country);
                System.setProperty("microedition.locale.usercountry", country);
            }
            writeGameLanguageRms(jlId);
        }
    }

    private static int readExistingLanguageIdxFromRms(int fallbackIdx) {
        try {
            javax.microedition.d.a store = javax.microedition.d.a.f("lang", false);
            if (store.sx() >= 1) {
                byte[] rec = store.fV(1);
                if (rec != null && rec.length >= 4) {
                    int jl = (rec[0] & 0xFF)
                            | ((rec[1] & 0xFF) << 8)
                            | ((rec[2] & 0xFF) << 16)
                            | ((rec[3] & 0xFF) << 24);
                    for (int i = 0; i < GAME_LANG_JL_IDS.length; i++) {
                        if (GAME_LANG_JL_IDS[i] == jl) {
                            return i;
                        }
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return fallbackIdx;
    }

    private static void writeGameLanguageRms(int jlId) {
        byte[] payload = new byte[]{
                (byte) (jlId & 0xFF),
                (byte) ((jlId >> 8) & 0xFF),
                (byte) ((jlId >> 16) & 0xFF),
                (byte) ((jlId >> 24) & 0xFF)
        };
        for (String storeName : new String[]{"lang", "lang_backup"}) {
            try {
                javax.microedition.d.a store = javax.microedition.d.a.f(storeName, true);
                if (store.sx() == 0) {
                    store.h(payload, 0, payload.length);
                } else {
                    store.b(1, payload, 0, payload.length);
                }
            } catch (Throwable ignored) {
            }
        }
    }

    private static int wrap(int val, int len) {
        int r = val % len;
        return r < 0 ? r + len : r;
    }

    private static int groupXForRow(int row) {
        return (row < 6) ? GROUP_LEFT_X : GROUP_RIGHT_X;
    }

    private static int rowHeight(int row) {
        return (row < 6) ? LEFT_ROW_H : RIGHT_ROW_H;
    }

    private static int rowY(int row) {
        return (row < 6) ? (ROW_START_Y + row * LEFT_ROW_H) : (ROW_START_Y + (row - 6) * RIGHT_ROW_H);
    }

    static int hitTest(double dx, double dy) {
        if (dx >= UI_LANG_X && dx <= UI_LANG_X + UI_LANG_W && dy >= UI_LANG_Y && dy <= UI_LANG_Y + UI_LANG_H) {
            if (dx <= UI_LANG_X + 60) {
                return HIT_UI_LANG_PREV;
            }
            return HIT_UI_LANG_NEXT;
        }

        for (int r = 0; r < ROW_COUNT; r++) {
            int gx = groupXForRow(r);
            int ry = rowY(r);
            int rh = rowHeight(r);
            if (dx >= gx + 6 && dx <= gx + GROUP_W - 6 && dy >= ry + 2 && dy <= ry + rh - 2) {
                int ctrlX = gx + GROUP_W - CTRL_RIGHT_PAD - CTRL_W;
                if (r == ROW_ASPECT) {
                    if (dx >= ctrlX && dx <= ctrlX + CTRL_W) {
                        return (dx < ctrlX + CTRL_W / 2.0) ? (200 + r * 10) : (200 + r * 10 + 1);
                    }
                    return 200 + r * 10 + 2; // Toggle when clicking row label
                }
                if (r == ROW_VOLUME) {
                    if (dx >= ctrlX && dx <= ctrlX + CTRL_W) {
                        int stepW = CTRL_W / 5;
                        int step = Math.max(0, Math.min(4, (int) ((dx - ctrlX) / stepW)));
                        return 200 + r * 10 + 2 + step;
                    }
                    return 200 + r * 10 + 1;
                }
                if (isToggleRow(r)) {
                    return 200 + r * 10 + 1;
                }
                // Stepper pill rows: left arrow steps back (-1), body/right arrow steps forward (+1)
                if (dx >= ctrlX && dx <= ctrlX + 42) {
                    return 200 + r * 10;
                }
                return 200 + r * 10 + 1;
            }
        }

        if (dx >= PLAY_BTN_X && dx <= PLAY_BTN_X + PLAY_BTN_W && dy >= PLAY_BTN_Y && dy <= PLAY_BTN_Y + PLAY_BTN_H) {
            return HIT_PLAY;
        }
        if (dx >= GITHUB_BTN_X && dx <= GITHUB_BTN_X + GITHUB_BTN_W && dy >= GITHUB_BTN_Y && dy <= GITHUB_BTN_Y + GITHUB_BTN_H) {
            return HIT_GITHUB;
        }
        if (dx >= SAVES_BTN_X && dx <= SAVES_BTN_X + SAVES_BTN_W && dy >= SAVES_BTN_Y && dy <= SAVES_BTN_Y + SAVES_BTN_H) {
            return HIT_SAVES;
        }
        return HIT_NONE;
    }

    private static boolean isToggleRow(int row) {
        return row == ROW_FPS_OVERLAY || row == ROW_ASSISTS || row == ROW_BG_MUTE || row == ROW_BG_SIM;
    }

    // Overload kept for external preview tools / backward compatibility
    static BufferedImage renderScreenImage(
            LauncherConfig cfg, int selectedRow, int hovered, int pressed, boolean loadingState,
            BufferedImage gameIcon, BufferedImage iconAuto, BufferedImage iconInf, BufferedImage iconTime
    ) {
        return renderScreenImage(cfg, new UiAnimState(cfg), selectedRow, hovered, pressed, loadingState, false, gameIcon, iconAuto, iconInf, iconTime);
    }

    static BufferedImage renderScreenImage(
            LauncherConfig cfg, UiAnimState anim, int selectedRow, int hovered, int pressed, boolean loadingState,
            BufferedImage gameIcon, BufferedImage iconAuto, BufferedImage iconInf, BufferedImage iconTime
    ) {
        return renderScreenImage(cfg, anim, selectedRow, hovered, pressed, loadingState, false, gameIcon, iconAuto, iconInf, iconTime);
    }

    static BufferedImage renderScreenImage(
            LauncherConfig cfg, UiAnimState anim, int selectedRow, int hovered, int pressed,
            boolean loadingState, boolean inGameModal,
            BufferedImage gameIcon, BufferedImage iconAuto, BufferedImage iconInf, BufferedImage iconTime
    ) {
        return renderScreenImage(
                cfg, anim, selectedRow, hovered, pressed, loadingState, inGameModal,
                DESIGN_W, DESIGN_H, gameIcon, iconAuto, iconInf, iconTime
        );
    }

    static BufferedImage renderScreenImage(
            LauncherConfig cfg, UiAnimState anim, int selectedRow, int hovered, int pressed,
            boolean loadingState, boolean inGameModal, int outW, int outH,
            BufferedImage gameIcon, BufferedImage iconAuto, BufferedImage iconInf, BufferedImage iconTime
    ) {
        UiStrings ui = UI_LANGS[Math.max(0, Math.min(UI_LANGS.length - 1, cfg.uiLangIdx))];
        int w = Math.max(DESIGN_W, outW);
        int h = Math.max(DESIGN_H, outH);

        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.setComposite(AlphaComposite.SrcOver);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        if (w != DESIGN_W || h != DESIGN_H) {
            g.scale((double) w / (double) DESIGN_W, (double) h / (double) DESIGN_H);
        }

        // 1. Minimalist Pastel Little Big City World Backdrop (skipped in In-Game Modal so dimmed game peeks behind!)
        if (!inGameModal) {
            paintMinimalCartoonBackdrop(g);
        }

        // 2. Elevated Frosted-Glass Main Container (Apple HIG Depth + Soft Cartoon Rounding)
        paintMainCardSurface(g);

        // 3. Clean Open Header: Mayor Squircle + Brand Emblem + Top-Right UI Language Pill
        paintHeader(g, ui, anim, hovered, pressed, gameIcon);

        // 4. Two Calm Grouped Settings Cards (6 rows left, 5 rows right)
        paintGroupCard(g, GROUP_LEFT_X, GROUP_Y, GROUP_W, GROUP_H, ui.secLeft(), 6, LEFT_ROW_H);
        paintGroupCard(g, GROUP_RIGHT_X, GROUP_Y, GROUP_W, GROUP_H, ui.secRight(), 5, RIGHT_ROW_H);

        // Left Card Rows: Display & Performance
        paintStepperRow(g, ROW_DISPLAY_MODE, ui.lblDisplayMode(), null, ui.valDisplayModes()[cfg.displayMode],
                selectedRow, hovered, pressed, false);

        boolean isWindowed = (cfg.displayMode == 0);
        paintStepperRow(g, ROW_RESOLUTION, ui.lblResolution(), null, ui.valResolutions()[cfg.resolutionIdx],
                selectedRow, hovered, pressed, !isWindowed);

        paintSegmentedRow(g, ROW_ASPECT, ui.lblAspect(), "F10", ui.segWide(), ui.segClassic(),
                anim.aspectPos, selectedRow, hovered);

        paintStepperRow(g, ROW_HD_UPSCALE, ui.lblHdUpscale(), "F4", ui.valHdModes()[cfg.hdGraphicsIdx],
                selectedRow, hovered, pressed, false);

        paintStepperRow(g, ROW_FPS, ui.lblFps(), "F8", ui.valFpsModes()[cfg.fpsModeIdx],
                selectedRow, hovered, pressed, false);

        paintToggleRow(g, ROW_FPS_OVERLAY, ui.lblFpsOverlay(), "F9", anim.fpsOverlayPos,
                selectedRow, hovered, null, null, null);

        // Right Card Rows: Game, Assists & System
        paintStepperRow(g, ROW_LANGUAGE, ui.lblGameLang(), null, GAME_LANG_LABELS[cfg.languageIdx],
                selectedRow, hovered, pressed, false);

        paintToggleRow(g, ROW_ASSISTS, ui.lblAssists(), null, anim.assistsPos,
                selectedRow, hovered, iconAuto, iconInf, iconTime);

        paintVolumeRow(g, ROW_VOLUME, ui.lblVolume(), ui.lblMuted(), cfg.volumeIdx, selectedRow, hovered);

        paintToggleRow(g, ROW_BG_MUTE, ui.lblBgMute(), null, anim.bgMutePos,
                selectedRow, hovered, null, null, null);

        paintToggleRow(g, ROW_BG_SIM, ui.lblBgSim(), null, anim.bgSimPos,
                selectedRow, hovered, null, null, null);

        // 5. Footer Action Bar: [Saves Folder]   [▶ PLAY NOW]   [github.com/Oficina-do-Berg]
        paintGhostUtilityButton(g, SAVES_BTN_X, SAVES_BTN_Y, SAVES_BTN_W, SAVES_BTN_H,
                hovered == HIT_SAVES, anim.savesScale, false, ui.btnSaves());

        String ctaLabel = loadingState ? ui.btnOpening() : (inGameModal ? ui.btnResume() : ui.btnPlay());
        paintHeroPlayButton(g, PLAY_BTN_X, PLAY_BTN_Y, PLAY_BTN_W, PLAY_BTN_H,
                hovered == HIT_PLAY, pressed == HIT_PLAY, anim.playScale,
                ctaLabel, loadingState);

        paintGhostUtilityButton(g, GITHUB_BTN_X, GITHUB_BTN_Y, GITHUB_BTN_W, GITHUB_BTN_H,
                hovered == HIT_GITHUB, anim.githubScale, true, "Oficina-do-Berg");

        // 6. Quiet Bottom Hint
        g.setFont(fitFont(g, uiFont(Font.PLAIN, 12), ui.footerHint(), 1080));
        g.setColor(new Color(0x6B, 0x84, 0x9E));
        drawCenteredText(g, ui.footerHint(), DESIGN_W / 2, PANEL_Y + PANEL_H - 18);

        g.dispose();
        return img;
    }

    private static void paintMinimalCartoonBackdrop(Graphics2D g) {
        // Airy sunny sky gradient
        g.setPaint(new GradientPaint(0, 0, new Color(0x3B, 0xA9, 0xF5), 0, 520, new Color(0xC8, 0xEC, 0xFF)));
        g.fillRect(0, 0, DESIGN_W, DESIGN_H);

        // Subtle warm morning sunlight bloom top-left
        g.setPaint(new RadialGradientPaint(
                new Point2D.Float(130, 80), 420f,
                new float[]{0f, 1f},
                new Color[]{new Color(255, 250, 220, 95), new Color(255, 250, 220, 0)}
        ));
        g.fillRect(0, 0, 620, 500);

        // Clean stylized minimalist cartoon clouds
        paintSoftCloud(g, 28, 66, 0.92f, 165);
        paintSoftCloud(g, 1088, 52, 1.05f, 155);
        paintSoftCloud(g, 1140, 215, 0.72f, 115);

        // Subtle pastel cartoon city skyline silhouette peeking along the horizon (reinforces Little Big City mood)
        g.setColor(new Color(0x88, 0xCF, 0xF7, 130));
        int[] bx = {18, 56, 1148, 1188, 1228};
        int[] bw = {36, 44, 38, 42, 34};
        int[] bh = {118, 156, 148, 182, 126};
        for (int i = 0; i < bx.length; i++) {
            int topY = 530 - bh[i];
            g.fillRoundRect(bx[i], topY, bw[i], bh[i] + 40, 10, 10);
            // Tiny clean minimalist windows
            g.setColor(new Color(255, 255, 255, 90));
            for (int wy = topY + 14; wy < 500; wy += 18) {
                g.fillRoundRect(bx[i] + 8, wy, 7, 9, 3, 3);
                g.fillRoundRect(bx[i] + bw[i] - 15, wy, 7, 9, 3, 3);
            }
            g.setColor(new Color(0x88, 0xCF, 0xF7, 130));
        }

        // Smooth rolling pastel-emerald meadow hills
        g.setPaint(new GradientPaint(0, 480, new Color(0x96, 0xDC, 0x4E), 0, DESIGN_H, new Color(0x5E, 0xB3, 0x2F)));
        g.fillOval(-220, 468, 980, 390);
        g.setPaint(new GradientPaint(0, 495, new Color(0x7E, 0xCF, 0x3C), 0, DESIGN_H, new Color(0x4C, 0x9C, 0x22)));
        g.fillOval(500, 482, 1020, 380);
    }

    private static void paintSoftCloud(Graphics2D g, int x, int y, float s, int alpha) {
        g.setColor(new Color(255, 255, 255, alpha));
        g.fill(new RoundRectangle2D.Float(x, y + 22 * s, 136 * s, 32 * s, 32 * s, 32 * s));
        g.fill(new Ellipse2D.Float(x + 18 * s, y + 6 * s, 48 * s, 44 * s));
        g.fill(new Ellipse2D.Float(x + 54 * s, y, 56 * s, 50 * s));
    }

    private static void paintMainCardSurface(Graphics2D g) {
        int arc = 32;
        // Multi-pass diffused ambient shadow (no hard heavy shadow blocks)
        g.setColor(new Color(10, 42, 82, 18));
        g.fillRoundRect(PANEL_X - 4, PANEL_Y + 14, PANEL_W + 8, PANEL_H + 4, arc + 6, arc + 6);
        g.setColor(new Color(10, 42, 82, 26));
        g.fillRoundRect(PANEL_X, PANEL_Y + 8, PANEL_W, PANEL_H, arc + 2, arc + 2);
        g.setColor(new Color(10, 42, 82, 20));
        g.fillRoundRect(PANEL_X + 2, PANEL_Y + 3, PANEL_W - 4, PANEL_H, arc, arc);

        // Translucent frosted porcelain-sky main surface
        g.setPaint(new GradientPaint(0, PANEL_Y, new Color(252, 254, 255, 244), 0, PANEL_Y + PANEL_H, new Color(240, 247, 254, 247)));
        g.fillRoundRect(PANEL_X, PANEL_Y, PANEL_W, PANEL_H, arc, arc);

        // Crisp 1.5px light-catching top rim + subtle outer hairline
        g.setColor(new Color(255, 255, 255, 235));
        g.setStroke(new BasicStroke(2.0f));
        g.drawRoundRect(PANEL_X + 1, PANEL_Y + 1, PANEL_W - 2, PANEL_H - 2, arc - 1, arc - 1);

        g.setColor(new Color(16, 68, 128, 30));
        g.setStroke(new BasicStroke(1.2f));
        g.drawRoundRect(PANEL_X, PANEL_Y, PANEL_W, PANEL_H, arc, arc);
    }

    private static void paintHeader(
            Graphics2D g, UiStrings ui, UiAnimState anim, int hovered, int pressed, BufferedImage gameIcon
    ) {
        int iconX = GROUP_LEFT_X;
        int iconY = 48;
        int iconSize = 58;

        // Mayor Squircle with crisp soft elevation
        if (gameIcon != null) {
            g.setColor(new Color(15, 50, 95, 28));
            g.fillRoundRect(iconX, iconY + 3, iconSize, iconSize, 16, 16);
            Shape oldClip = g.getClip();
            g.setClip(new RoundRectangle2D.Float(iconX, iconY, iconSize, iconSize, 15, 15));
            g.drawImage(gameIcon, iconX, iconY, iconSize, iconSize, null);
            g.setClip(oldClip);
            g.setColor(new Color(255, 255, 255, 230));
            g.setStroke(new BasicStroke(2.2f));
            g.drawRoundRect(iconX, iconY, iconSize, iconSize, 15, 15);
            g.setColor(new Color(15, 55, 105, 36));
            g.setStroke(new BasicStroke(1.0f));
            g.drawRoundRect(iconX, iconY, iconSize, iconSize, 15, 15);
        }

        // Playful yet refined cartoon wordmark (tight negative tracking per apple-design §15)
        int titleX = iconX + iconSize + 18;
        Font brandFont = trackedFont(uiFont(Font.BOLD, 30), -0.025f);
        g.setFont(brandFont);
        String brandText = "Little Big City";
        FontMetrics fmBrand = g.getFontMetrics(brandFont);
        int brandW = fmBrand.stringWidth(brandText);

        GlyphVector gv = brandFont.createGlyphVector(g.getFontRenderContext(), brandText);
        Shape brandShape = gv.getOutline(titleX, 75);
        // Subtle warm cartoon drop shadow + caramel outline + sunny gold gradient
        g.setColor(new Color(120, 58, 0, 42));
        g.translate(0, 2.2);
        g.fill(brandShape);
        g.translate(0, -2.2);

        g.setColor(new Color(0x6E, 0x33, 0x00));
        g.setStroke(new BasicStroke(4.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(brandShape);
        g.setPaint(new GradientPaint(0, 50, new Color(0xFF, 0xE6, 0x5A), 0, 77, new Color(0xFF, 0x94, 0x08)));
        g.fill(brandShape);

        // Crisp minimalist "PC PORT" badge beside title
        int badgeX = titleX + brandW + 14;
        int badgeY = 54;
        int badgeW = 74;
        int badgeH = 22;
        g.setColor(new Color(0xE6, 0xF3, 0xFF));
        g.fillRoundRect(badgeX, badgeY, badgeW, badgeH, 11, 11);
        g.setColor(new Color(0xB8, 0xDC, 0xFA));
        g.setStroke(new BasicStroke(1.0f));
        g.drawRoundRect(badgeX, badgeY, badgeW, badgeH, 11, 11);
        g.setFont(trackedFont(uiFont(Font.BOLD, 10), 0.06f));
        g.setColor(new Color(0x0E, 0x62, 0xB3));
        drawCenteredText(g, "PC PORT", badgeX + badgeW / 2, badgeY + 15);

        // Clean slate subtitle
        int maxSubW = UI_LANG_X - titleX - 24;
        g.setFont(fitFont(g, uiFont(Font.PLAIN, 14), ui.subtitle(), maxSubW));
        g.setColor(new Color(0x5A, 0x73, 0x8E));
        g.drawString(ui.subtitle(), titleX, 100);

        // Top-Right Minimalist UI Language Selector Pill
        paintMinimalUiLanguagePill(g, ui, anim.uiLangScale, hovered, pressed);

        // Whisper-light hairline divider separating header from content
        g.setColor(new Color(15, 55, 105, 18));
        g.fillRect(GROUP_LEFT_X, 126, PANEL_W - 64, 1);
    }

    private static void paintMinimalUiLanguagePill(
            Graphics2D g, UiStrings ui, float scale, int hovered, int pressed
    ) {
        int x = UI_LANG_X;
        int y = UI_LANG_Y;
        int w = UI_LANG_W;
        int h = UI_LANG_H;
        boolean boxHover = (hovered == HIT_UI_LANG_PREV || hovered == HIT_UI_LANG_NEXT);
        boolean prevHover = (hovered == HIT_UI_LANG_PREV);
        boolean nextHover = (hovered == HIT_UI_LANG_NEXT);

        AffineTransform saved = applyCenterScale(g, x + w / 2.0, y + h / 2.0, scale);

        // Soft shadow
        g.setColor(new Color(15, 50, 95, boxHover ? 22 : 12));
        g.fillRoundRect(x, y + 2, w, h, h, h);

        // Clean pure-white capsule with sky tint on hover
        g.setColor(boxHover ? new Color(0xF6, 0xFA, 0xFF) : Color.WHITE);
        g.fillRoundRect(x, y, w, h, h, h);

        g.setColor(boxHover ? new Color(0x3B, 0xA0, 0xF5) : new Color(0xD2, 0xE2, 0xF2));
        g.setStroke(new BasicStroke(boxHover ? 1.5f : 1.1f));
        g.drawRoundRect(x, y, w, h, h, h);

        // Crisp sky-blue vector globe icon
        paintMinimalGlobe(g, x + 21, y + h / 2, 8);

        // Left & Right subtle stepper arrows
        paintSubtleChevron(g, x + 48, y + h / 2, true, prevHover, pressed == HIT_UI_LANG_PREV);
        paintSubtleChevron(g, x + w - 20, y + h / 2, false, nextHover, pressed == HIT_UI_LANG_NEXT);

        // Current UI Language name
        Font f = fitFont(g, uiFont(Font.BOLD, 13), ui.uiLangName(), w - 90);
        g.setFont(f);
        g.setColor(new Color(0x16, 0x32, 0x4F));
        drawCenteredText(g, ui.uiLangName(), x + 48 + (w - 68) / 2, y + h / 2 + 5);

        g.setTransform(saved);
    }

    private static void paintMinimalGlobe(Graphics2D g, int cx, int cy, int r) {
        g.setColor(new Color(0xE8, 0xF4, 0xFF));
        g.fillOval(cx - r, cy - r, r * 2, r * 2);
        g.setColor(new Color(0x1D, 0x82, 0xDC));
        g.setStroke(new BasicStroke(1.4f));
        g.drawOval(cx - r, cy - r, r * 2, r * 2);
        g.drawOval(cx - r / 2, cy - r, r, r * 2);
        g.drawLine(cx - r, cy, cx + r, cy);
    }

    private static void paintGroupCard(Graphics2D g, int x, int y, int w, int h, String sectionTitle, int rowCount, int stepH) {
        int arc = 22;
        // Soft diffused card elevation
        g.setColor(new Color(14, 48, 88, 12));
        g.fillRoundRect(x, y + 4, w, h, arc, arc);
        g.setColor(new Color(14, 48, 88, 10));
        g.fillRoundRect(x, y + 2, w, h, arc, arc);

        // Crisp pure-white card surface
        g.setColor(Color.WHITE);
        g.fillRoundRect(x, y, w, h, arc, arc);

        g.setColor(new Color(18, 66, 122, 22));
        g.setStroke(new BasicStroke(1.1f));
        g.drawRoundRect(x, y, w, h, arc, arc);

        // Clean tracked uppercase section header (apple-design hierarchy)
        g.setFont(trackedFont(uiFont(Font.BOLD, 11), 0.08f));
        g.setColor(new Color(0x6E, 0x88, 0xA3));
        g.drawString(sectionTitle, x + 20, y + 28);

        // Subtle inset separator below group header
        g.setColor(new Color(15, 50, 95, 16));
        g.fillRect(x + 18, y + 42, w - 36, 1);

        // Hairline dividers between rows
        for (int i = 1; i < rowCount; i++) {
            int sepY = ROW_START_Y + i * stepH;
            g.setColor(new Color(15, 50, 95, 13));
            g.fillRect(x + 18, sepY, w - 36, 1);
        }
    }

    private static void paintRowHighlight(Graphics2D g, int row, int selectedRow, int hovered) {
        int gx = groupXForRow(row);
        int ry = rowY(row);
        int rh = rowHeight(row);
        boolean rowHover = (hovered >= 200 + row * 10 && hovered <= 200 + row * 10 + 9);
        boolean keySelected = (selectedRow == row);
        if (!rowHover && !keySelected) return;

        g.setColor(keySelected ? new Color(0xE8, 0xF4, 0xFF) : new Color(0xF5, 0xFA, 0xFF));
        g.fillRoundRect(gx + 6, ry + 4, GROUP_W - 12, rh - 8, 14, 14);
        if (keySelected) {
            g.setColor(new Color(0x36, 0x9E, 0xF5, 150));
            g.setStroke(new BasicStroke(1.5f));
            g.drawRoundRect(gx + 6, ry + 4, GROUP_W - 12, rh - 8, 14, 14);
        }
    }

    private static void paintRowLabelAndKeycap(Graphics2D g, int gx, int ry, int rh, String label, String keycap, int maxW) {
        int lx = gx + 20;
        int cy = ry + rh / 2 + 5;
        int availW = (keycap != null) ? (maxW - 44) : maxW;
        Font lf = fitFont(g, uiFont(Font.BOLD, 14), label, availW);
        g.setFont(lf);
        g.setColor(new Color(0x16, 0x32, 0x4F));
        g.drawString(label, lx, cy);

        if (keycap != null) {
            int kw = 30;
            int kh = 20;
            int kx = lx + g.getFontMetrics(lf).stringWidth(label) + 8;
            int ky = ry + (rh - kh) / 2;
            g.setColor(new Color(0xEE, 0xF4, 0xFA));
            g.fillRoundRect(kx, ky, kw, kh, 6, 6);
            g.setColor(new Color(0xCF, 0xDD, 0xEB));
            g.setStroke(new BasicStroke(1.0f));
            g.drawRoundRect(kx, ky, kw, kh, 6, 6);
            g.setFont(uiFont(Font.BOLD, 10));
            g.setColor(new Color(0x5E, 0x79, 0x94));
            drawCenteredText(g, keycap, kx + kw / 2, ky + 14);
        }
    }

    private static void paintStepperRow(
            Graphics2D g, int row, String label, String keycap, String valueText,
            int selectedRow, int hovered, int pressed, boolean mutedState
    ) {
        paintRowHighlight(g, row, selectedRow, hovered);
        int gx = groupXForRow(row);
        int ry = rowY(row);
        int rh = rowHeight(row);

        int ctrlX = gx + GROUP_W - CTRL_RIGHT_PAD - CTRL_W;
        int ctrlY = ry + (rh - CTRL_H) / 2;
        paintRowLabelAndKeycap(g, gx, ry, rh, label, keycap, ctrlX - (gx + 20) - 10);

        boolean prevHover = (hovered == 200 + row * 10);
        boolean nextHover = (hovered == 200 + row * 10 + 1);
        boolean anyHover = prevHover || nextHover;

        // Clean frosted-sky stepper capsule (calm & tactile — never shouts!)
        g.setColor(anyHover ? new Color(0xE8, 0xF3, 0xFE) : new Color(0xF1, 0xF6, 0xFC));
        g.fillRoundRect(ctrlX, ctrlY, CTRL_W, CTRL_H, 12, 12);

        g.setColor(anyHover ? new Color(0x63, 0xB3, 0xF6) : new Color(0xDC, 0xE7, 0xF3));
        g.setStroke(new BasicStroke(1.1f));
        g.drawRoundRect(ctrlX, ctrlY, CTRL_W, CTRL_H, 12, 12);

        // Left & right subtle circular arrow targets
        paintStepperArrowButton(g, ctrlX + 4, ctrlY + 4, 28, CTRL_H - 8, true, prevHover, pressed == 200 + row * 10);
        paintStepperArrowButton(g, ctrlX + CTRL_W - 32, ctrlY + 4, 28, CTRL_H - 8, false, nextHover, pressed == 200 + row * 10 + 1);

        // Crisp high-contrast value text
        Font vf = fitFont(g, uiFont(Font.BOLD, 13), valueText, CTRL_W - 76);
        g.setFont(vf);
        g.setColor(mutedState ? new Color(0x73, 0x8A, 0xA1) : new Color(0x0F, 0x2C, 0x4A));
        drawCenteredText(g, valueText, ctrlX + CTRL_W / 2, ctrlY + CTRL_H / 2 + 5);
    }

    private static void paintStepperArrowButton(Graphics2D g, int x, int y, int w, int h, boolean left, boolean hover, boolean press) {
        if (hover || press) {
            g.setColor(press ? new Color(0xC8, 0xE2, 0xFA) : Color.WHITE);
            g.fillRoundRect(x, y, w, h, 8, 8);
        }
        paintSubtleChevron(g, x + w / 2, y + h / 2, left, hover, press);
    }

    private static void paintSubtleChevron(Graphics2D g, int cx, int cy, boolean left, boolean hover, boolean press) {
        g.setColor(hover ? new Color(0x0E, 0x6F, 0xC9) : new Color(0x59, 0x76, 0x94));
        g.setStroke(new BasicStroke(2.1f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        int ox = press ? (left ? -1 : 1) : 0;
        if (left) {
            g.drawLine(cx + 2 + ox, cy - 4, cx - 2 + ox, cy);
            g.drawLine(cx - 2 + ox, cy, cx + 2 + ox, cy + 4);
        } else {
            g.drawLine(cx - 2 + ox, cy - 4, cx + 2 + ox, cy);
            g.drawLine(cx + 2 + ox, cy, cx - 2 + ox, cy + 4);
        }
    }

    private static void paintSegmentedRow(
            Graphics2D g, int row, String label, String keycap, String segLeft, String segRight,
            float animPos, int selectedRow, int hovered
    ) {
        paintRowHighlight(g, row, selectedRow, hovered);
        int gx = groupXForRow(row);
        int ry = rowY(row);
        int rh = rowHeight(row);

        int ctrlX = gx + GROUP_W - CTRL_RIGHT_PAD - CTRL_W;
        int ctrlY = ry + (rh - CTRL_H) / 2;
        paintRowLabelAndKeycap(g, gx, ry, rh, label, keycap, ctrlX - (gx + 20) - 10);

        // Recessed track (Apple macOS segmented control)
        g.setColor(new Color(0xEB, 0xF2, 0xF9));
        g.fillRoundRect(ctrlX, ctrlY, CTRL_W, CTRL_H, 12, 12);
        g.setColor(new Color(0xD8, 0xE5, 0xF2));
        g.setStroke(new BasicStroke(1.0f));
        g.drawRoundRect(ctrlX, ctrlY, CTRL_W, CTRL_H, 12, 12);

        // Smooth gliding active white thumb
        int pad = 3;
        int thumbW = (CTRL_W - pad * 2) / 2;
        int thumbH = CTRL_H - pad * 2;
        float thumbX = ctrlX + pad + animPos * thumbW;

        g.setColor(new Color(14, 50, 95, 22));
        g.fill(new RoundRectangle2D.Float(thumbX, ctrlY + pad + 1.5f, thumbW, thumbH, 9, 9));
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Float(thumbX, ctrlY + pad, thumbW, thumbH, 9, 9));
        g.setColor(new Color(0x3B, 0xA0, 0xF5, 95));
        g.setStroke(new BasicStroke(1.0f));
        g.draw(new RoundRectangle2D.Float(thumbX, ctrlY + pad, thumbW, thumbH, 9, 9));

        // Segment labels
        boolean leftActive = animPos < 0.5f;
        g.setFont(fitFont(g, uiFont(Font.BOLD, 12), segLeft, thumbW - 10));
        g.setColor(leftActive ? new Color(0x0D, 0x62, 0xB5) : new Color(0x63, 0x7D, 0x96));
        drawCenteredText(g, segLeft, ctrlX + pad + thumbW / 2, ctrlY + CTRL_H / 2 + 4);

        g.setFont(fitFont(g, uiFont(Font.BOLD, 12), segRight, thumbW - 10));
        g.setColor(!leftActive ? new Color(0x0D, 0x62, 0xB5) : new Color(0x63, 0x7D, 0x96));
        drawCenteredText(g, segRight, ctrlX + pad + thumbW + thumbW / 2, ctrlY + CTRL_H / 2 + 4);
    }

    private static void paintToggleRow(
            Graphics2D g, int row, String label, String keycap, float animPos,
            int selectedRow, int hovered, BufferedImage icon1, BufferedImage icon2, BufferedImage icon3
    ) {
        paintRowHighlight(g, row, selectedRow, hovered);
        int gx = groupXForRow(row);
        int ry = rowY(row);
        int rh = rowHeight(row);

        int swW = 54;
        int swH = 30;
        int swX = gx + GROUP_W - CTRL_RIGHT_PAD - swW;
        int swY = ry + (rh - swH) / 2;

        // Optional 3 crisp mini HUD icons sitting neatly just left of the toggle switch
        int labelLimit = swX - (gx + 20) - 12;
        if (icon1 != null && icon2 != null && icon3 != null) {
            int iw = 24;
            int ih = 23;
            int ix = swX - 92;
            int iy = ry + (rh - ih) / 2;
            g.drawImage(icon1, ix, iy, iw, ih, null);
            g.drawImage(icon2, ix + 27, iy, iw, ih, null);
            g.drawImage(icon3, ix + 54, iy, iw, ih, null);
            labelLimit = ix - (gx + 20) - 10;
        }

        paintRowLabelAndKeycap(g, gx, ry, rh, label, keycap, labelLimit);

        // Smooth color interpolation between Slate OFF (#CBD7E4) and Fresh Cartoon Emerald ON (#2DC63F)
        Color trackTop = lerpColor(new Color(0xC8, 0xD6, 0xE5), new Color(0x3D, 0xD6, 0x45), animPos);
        Color trackBot = lerpColor(new Color(0xB8, 0xC8, 0xDA), new Color(0x1E, 0xAE, 0x2A), animPos);
        g.setPaint(new GradientPaint(0, swY, trackTop, 0, swY + swH, trackBot));
        g.fillRoundRect(swX, swY, swW, swH, swH, swH);

        // Subtle inner rim
        g.setColor(new Color(0, 35, 70, 22));
        g.setStroke(new BasicStroke(1.0f));
        g.drawRoundRect(swX, swY, swW, swH, swH, swH);

        // Tactile white gliding thumb
        float knobD = swH - 6;
        float knobX = swX + 3 + animPos * (swW - knobD - 6);
        float knobY = swY + 3;
        g.setColor(new Color(0, 30, 60, 42));
        g.fill(new Ellipse2D.Float(knobX, knobY + 1.5f, knobD, knobD));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Float(knobX, knobY, knobD, knobD));
    }

    private static void paintVolumeRow(
            Graphics2D g, int row, String label, String mutedLabel, int volumeIdx, int selectedRow, int hovered
    ) {
        paintRowHighlight(g, row, selectedRow, hovered);
        int gx = groupXForRow(row);
        int ry = rowY(row);
        int rh = rowHeight(row);

        int ctrlX = gx + GROUP_W - CTRL_RIGHT_PAD - CTRL_W;
        int ctrlY = ry + (rh - CTRL_H) / 2;
        paintRowLabelAndKeycap(g, gx, ry, rh, label, null, ctrlX - (gx + 20) - 10);

        // Recessed sleek capsule holding 5 clickable volume steps: [Mute] [25] [50] [75] [100]
        g.setColor(new Color(0xF1, 0xF6, 0xFC));
        g.fillRoundRect(ctrlX, ctrlY, CTRL_W, CTRL_H, 12, 12);
        g.setColor(new Color(0xDC, 0xE7, 0xF3));
        g.setStroke(new BasicStroke(1.0f));
        g.drawRoundRect(ctrlX, ctrlY, CTRL_W, CTRL_H, 12, 12);

        int pad = 3;
        int gap = 3;
        int stepW = (CTRL_W - pad * 2 - gap * 4) / 5;
        int stepH = CTRL_H - pad * 2;
        String[] shortTags = {"0%", "25%", "50%", "75%", "100%"};

        for (int i = 0; i < 5; i++) {
            int sx = ctrlX + pad + i * (stepW + gap);
            int sy = ctrlY + pad;
            boolean isSelected = (volumeIdx == i);
            boolean isFilled = (i > 0 && i <= volumeIdx);
            boolean isStepHover = (hovered == 200 + row * 10 + 2 + i);

            if (isSelected) {
                if (i == 0) {
                    g.setColor(new Color(0x64, 0x7A, 0x91));
                } else {
                    g.setPaint(new GradientPaint(0, sy, new Color(0x3B, 0xD2, 0x45), 0, sy + stepH, new Color(0x1D, 0xA8, 0x29)));
                }
                g.fillRoundRect(sx, sy, stepW, stepH, 8, 8);
            } else if (isFilled) {
                g.setColor(isStepHover ? new Color(0xC6, 0xF2, 0xCA) : new Color(0xDB, 0xF6, 0xDE));
                g.fillRoundRect(sx, sy, stepW, stepH, 8, 8);
            } else if (isStepHover) {
                g.setColor(Color.WHITE);
                g.fillRoundRect(sx, sy, stepW, stepH, 8, 8);
            }

            g.setFont(uiFont(Font.BOLD, 11));
            g.setColor(isSelected ? Color.WHITE : (isFilled ? new Color(0x15, 0x74, 0x20) : new Color(0x69, 0x82, 0x9B)));
            drawCenteredText(g, i == 0 && isSelected ? "OFF" : shortTags[i], sx + stepW / 2, sy + stepH / 2 + 4);
        }
    }

    private static void paintHeroPlayButton(
            Graphics2D g, int x, int y, int w, int h, boolean hovered, boolean pressed, float scale, String label, boolean loading
    ) {
        AffineTransform saved = applyCenterScale(g, x + w / 2.0, y + h / 2.0, scale);
        int arc = 32;

        // Soft emerald glow behind hero CTA
        g.setColor(new Color(22, 165, 38, hovered && !loading ? 72 : 42));
        g.fillRoundRect(x + 2, y + 8, w - 4, h, arc, arc);

        // Candy-cartoon 3D bottom lip (compresses smoothly when pressed!)
        int lip = pressed ? 2 : 5;
        g.setColor(new Color(0x10, 0x78, 0x1A));
        g.fillRoundRect(x, y + lip, w, h - lip + 2, arc, arc);

        // Vibrant glossy cartoon emerald body
        Color top = hovered ? new Color(0x5A, 0xEE, 0x44) : new Color(0x46, 0xE0, 0x35);
        Color bot = hovered ? new Color(0x1B, 0xB8, 0x26) : new Color(0x16, 0xA6, 0x20);
        int bodyY = pressed ? y + 2 : y;
        int bodyH = h - 4;
        g.setPaint(new GradientPaint(0, bodyY, top, 0, bodyY + bodyH, bot));
        g.fillRoundRect(x, bodyY, w, bodyH, arc, arc);

        // Refined subtle specular glass highlight along top edge
        g.setPaint(new GradientPaint(0, bodyY + 2, new Color(255, 255, 255, 115), 0, bodyY + bodyH / 2f, new Color(255, 255, 255, 8)));
        g.fillRoundRect(x + 10, bodyY + 3, w - 20, bodyH / 2 - 4, arc - 10, arc - 10);

        // Crisp subtle inner white rim
        g.setColor(new Color(255, 255, 255, 90));
        g.setStroke(new BasicStroke(1.3f));
        g.drawRoundRect(x + 1, bodyY + 1, w - 2, bodyH - 2, arc - 1, arc - 1);

        // Clean vector play triangle + crisp bold label
        Font f = fitFont(g, trackedFont(uiFont(Font.BOLD, 22), 0.03f), label, w - 84);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics(f);
        int textW = fm.stringWidth(label);
        int iconGap = loading ? 0 : 12;
        int triW = loading ? 0 : 14;
        int totalW = triW + iconGap + textW;
        int startX = x + (w - totalW) / 2;
        int centerY = bodyY + bodyH / 2;

        if (!loading) {
            Polygon tri = new Polygon(
                    new int[]{startX, startX + triW, startX},
                    new int[]{centerY - 9, centerY, centerY + 9}, 3
            );
            g.setColor(new Color(8, 72, 14, 70));
            g.translate(0, 1.5);
            g.fillPolygon(tri);
            g.translate(0, -1.5);
            g.setColor(Color.WHITE);
            g.fillPolygon(tri);
        }

        int textX = startX + triW + iconGap;
        int textY = centerY + fm.getAscent() / 2 - 2;
        g.setColor(new Color(8, 72, 14, 75));
        g.drawString(label, textX, textY + 1.5f);
        g.setColor(Color.WHITE);
        g.drawString(label, textX, textY);

        g.setTransform(saved);
    }

    private static void paintGhostUtilityButton(
            Graphics2D g, int x, int y, int w, int h, boolean hovered, float scale, boolean isGithub, String text
    ) {
        AffineTransform saved = applyCenterScale(g, x + w / 2.0, y + h / 2.0, scale);
        int arc = 24;

        g.setColor(new Color(14, 48, 88, hovered ? 22 : 12));
        g.fillRoundRect(x, y + 2, w, h, arc, arc);

        if (isGithub) {
            g.setPaint(new GradientPaint(
                    0, y, hovered ? new Color(0x28, 0x35, 0x4A) : new Color(0x1B, 0x24, 0x34),
                    0, y + h, hovered ? new Color(0x18, 0x21, 0x30) : new Color(0x11, 0x17, 0x22)
            ));
            g.fillRoundRect(x, y, w, h, arc, arc);
            g.setColor(hovered ? new Color(0x5E, 0xB4, 0xF8) : new Color(255, 255, 255, 36));
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(x, y, w, h, arc, arc);

            int cx = x + 28;
            int cy = y + h / 2;
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Float(cx - 12, cy - 12, 24, 24));
            g.setColor(new Color(0x17, 0x20, 0x2E));
            g.fill(new Ellipse2D.Float(cx - 8, cy - 5, 16, 12));
            g.fillPolygon(new int[]{cx - 7, cx - 2, cx - 8}, new int[]{cy - 2, cy - 5, cy - 9}, 3);
            g.fillPolygon(new int[]{cx + 7, cx + 2, cx + 8}, new int[]{cy - 2, cy - 5, cy - 9}, 3);
            g.fillRoundRect(cx - 3, cy + 4, 6, 8, 3, 3);

            String full = "github.com/" + text;
            Font gf = fitFont(g, uiFont(Font.BOLD, 13), full, w - 76);
            g.setFont(gf);
            Color fg = hovered ? new Color(0xB8, 0xE6, 0xFF) : new Color(0xEE, 0xF4, 0xFA);
            g.setColor(fg);
            drawCenteredText(g, full, x + w / 2 + 5, y + h / 2 + 5);
            paintExternalLinkArrow(g, x + w - 23, cy, hovered ? new Color(0x88, 0xD2, 0xFF) : new Color(0x98, 0xAE, 0xC4));
        } else {
            g.setColor(hovered ? new Color(0xEE, 0xF6, 0xFF) : Color.WHITE);
            g.fillRoundRect(x, y, w, h, arc, arc);
            g.setColor(hovered ? new Color(0x4D, 0xA8, 0xF5) : new Color(0xD2, 0xE1, 0xF0));
            g.setStroke(new BasicStroke(1.2f));
            g.drawRoundRect(x, y, w, h, arc, arc);

            int cx = x + 28;
            int cy = y + h / 2;
            g.setColor(new Color(0xF5, 0xB8, 0x2E));
            g.fillRoundRect(cx - 11, cy - 8, 10, 5, 3, 3);
            g.fillRoundRect(cx - 11, cy - 5, 22, 14, 4, 4);
            g.setColor(new Color(0xFF, 0xD6, 0x62));
            g.fillRoundRect(cx - 11, cy - 1, 22, 10, 4, 4);

            g.setFont(fitFont(g, uiFont(Font.BOLD, 14), text, w - 78));
            g.setColor(new Color(0x1A, 0x3A, 0x5C));
            drawCenteredText(g, text, x + w / 2 + 2, y + h / 2 + 5);
            paintExternalLinkArrow(g, x + w - 23, cy, hovered ? new Color(0x1D, 0x82, 0xDC) : new Color(0x7B, 0x95, 0xAE));
        }

        g.setTransform(saved);
    }

    private static void paintExternalLinkArrow(Graphics2D g, int cx, int cy, Color col) {
        g.setColor(col);
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(cx - 4, cy + 4, cx + 4, cy - 4);
        g.drawLine(cx - 1, cy - 4, cx + 4, cy - 4);
        g.drawLine(cx + 4, cy - 4, cx + 4, cy + 1);
    }

    private static AffineTransform applyCenterScale(Graphics2D g, double cx, double cy, float scale) {
        AffineTransform saved = g.getTransform();
        if (Math.abs(scale - 1.0f) > 0.001f) {
            g.translate(cx, cy);
            g.scale(scale, scale);
            g.translate(-cx, -cy);
        }
        return saved;
    }

    private static Color lerpColor(Color a, Color b, float t) {
        float c = Math.max(0f, Math.min(1f, t));
        int r = Math.round(a.getRed() + (b.getRed() - a.getRed()) * c);
        int gr = Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * c);
        int bl = Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * c);
        return new Color(r, gr, bl);
    }

    private static String resolveBestUiFont() {
        try {
            String[] installed = java.awt.GraphicsEnvironment
                    .getLocalGraphicsEnvironment()
                    .getAvailableFontFamilyNames();
            java.util.Set<String> set = new java.util.HashSet<>();
            for (String f : installed) {
                set.add(f.toLowerCase(java.util.Locale.ROOT));
            }
            String[] candidates;
            if (ProjectPaths.isWindows()) {
                candidates = new String[]{"Segoe UI", "Calibri", "Arial"};
            } else if (ProjectPaths.isMacOs()) {
                candidates = new String[]{"SF Pro Display", "Avenir Next", "Helvetica Neue", "Helvetica"};
            } else {
                candidates = new String[]{"Ubuntu", "Inter", "Cantarell", "Noto Sans", "DejaVu Sans", "Liberation Sans"};
            }
            for (String c : candidates) {
                if (set.contains(c.toLowerCase(java.util.Locale.ROOT))) {
                    return c;
                }
            }
        } catch (Throwable ignored) {
        }
        return "SansSerif";
    }

    private static Font uiFont(int style, int size) {
        return new Font(UI_FONT, style, size);
    }

    private static Font trackedFont(Font base, float tracking) {
        Map<TextAttribute, Object> attrs = new HashMap<>();
        attrs.put(TextAttribute.TRACKING, tracking);
        return base.deriveFont(attrs);
    }

    private static Font fitFont(Graphics2D g, Font baseFont, String text, int maxWidth) {
        Font f = baseFont;
        while (f.getSize() > 10 && g.getFontMetrics(f).stringWidth(text) > maxWidth) {
            f = f.deriveFont((float) (f.getSize() - 1));
        }
        return f;
    }

    private static void drawCenteredText(Graphics2D g, String text, int centerX, int baselineY) {
        FontMetrics fm = g.getFontMetrics();
        g.drawString(text, centerX - fm.stringWidth(text) / 2, baselineY);
    }

    private static void drawLauncherFrame(int texId) {
        int winW = RenderViewport.getWindowWidth();
        int winH = RenderViewport.getWindowHeight();

        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glViewport(0, 0, winW, winH);
        GL11.glClearColor(0.23f, 0.66f, 0.96f, 1.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);

        double targetAspect = (double) DESIGN_W / (double) DESIGN_H;
        double winAspect = (double) winW / (double) winH;
        int vx, vy, vw, vh;
        if (winAspect > targetAspect) {
            vh = winH;
            vw = (int) Math.round(vh * targetAspect);
            vx = (winW - vw) / 2;
            vy = 0;
        } else {
            vw = winW;
            vh = (int) Math.round(vw / targetAspect);
            vx = 0;
            vy = (winH - vh) / 2;
        }

        GL11.glViewport(vx, vy, vw, vh);
        GL11.glMatrixMode(GL11.GL_PROJECTION);
        GL11.glLoadIdentity();
        GL11.glOrtho(0.0, DESIGN_W, DESIGN_H, 0.0, -1.0, 1.0);
        GL11.glMatrixMode(GL11.GL_MODELVIEW);
        GL11.glLoadIdentity();

        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glColor4f(1f, 1f, 1f, 1f);

        GL11.glBegin(GL11.GL_QUADS);
        GL11.glTexCoord2f(0f, 0f);
        GL11.glVertex2f(0f, 0f);
        GL11.glTexCoord2f(1f, 0f);
        GL11.glVertex2f(DESIGN_W, 0f);
        GL11.glTexCoord2f(1f, 1f);
        GL11.glVertex2f(DESIGN_W, DESIGN_H);
        GL11.glTexCoord2f(0f, 1f);
        GL11.glVertex2f(0f, DESIGN_H);
        GL11.glEnd();
    }

    private static double toDesignX(double winX) {
        double fbX = RenderViewport.toFramebufferX(winX);
        int winW = RenderViewport.getWindowWidth();
        int winH = RenderViewport.getWindowHeight();
        double targetAspect = (double) DESIGN_W / (double) DESIGN_H;
        double winAspect = (double) winW / (double) winH;
        double vx = 0.0, vw = winW;
        if (winAspect > targetAspect) {
            vw = winH * targetAspect;
            vx = (winW - vw) * 0.5;
        }
        return (fbX - vx) * (DESIGN_W / vw);
    }

    private static double toDesignY(double winY) {
        double fbY = RenderViewport.toFramebufferY(winY);
        int winW = RenderViewport.getWindowWidth();
        int winH = RenderViewport.getWindowHeight();
        double targetAspect = (double) DESIGN_W / (double) DESIGN_H;
        double winAspect = (double) winW / (double) winH;
        double vy = 0.0, vh = winH;
        if (winAspect <= targetAspect) {
            vh = winW / targetAspect;
            vy = (winH - vh) * 0.5;
        }
        return (fbY - vy) * (DESIGN_H / vh);
    }

    private static BufferedImage loadGameIcon() {
        try {
            Path p = ProjectPaths.resolveResource(ProjectPaths.RESOURCES_DIR, "res/drawable-xhdpi/icon.png");
            if (Files.exists(p)) {
                return ImageIO.read(p.toFile());
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    private static int[] computeViewportBox(int winW, int winH) {
        double targetAspect = (double) DESIGN_W / (double) DESIGN_H;
        double winAspect = (double) Math.max(1, winW) / (double) Math.max(1, winH);
        int vx, vy, vw, vh;
        if (winAspect > targetAspect) {
            vh = Math.max(1, winH);
            vw = (int) Math.round(vh * targetAspect);
            vx = (winW - vw) / 2;
            vy = 0;
        } else {
            vw = Math.max(1, winW);
            vh = (int) Math.round(vw / targetAspect);
            vx = 0;
            vy = (winH - vh) / 2;
        }
        return new int[]{vx, vy, vw, vh};
    }

    private static int clampTexDim(int value, int minVal, int maxVal) {
        return Math.max(minVal, Math.min(maxVal, value));
    }

    private static int uploadOrReplaceTexture(int existingTex, BufferedImage img) {
        int w = img.getWidth();
        int h = img.getHeight();
        int[] pixels = ((DataBufferInt) img.getRaster().getDataBuffer()).getData();

        int texId = (existingTex != 0) ? existingTex : GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texId);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, w, h, 0, GL12.GL_BGRA, GL11.GL_UNSIGNED_BYTE, pixels);
        return texId;
    }

    private static Path configFilePath() {
        return ProjectPaths.SAVES_DIR.resolve("pc-launcher.properties");
    }

    private static LauncherConfig loadConfig() {
        LauncherConfig cfg = new LauncherConfig();
        cfg.languageIdx = readExistingLanguageIdxFromRms(cfg.languageIdx);

        Path path = configFilePath();
        if (!Files.exists(path)) {
            return cfg;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(path)) {
            props.load(in);
            cfg.uiLangIdx = clampInt(props.getProperty("uiLangIdx"), 0, UI_LANGS.length - 1, 0);
            cfg.displayMode = clampInt(props.getProperty("displayMode"), 0, 2, cfg.displayMode);
            cfg.resolutionIdx = clampInt(props.getProperty("resolutionIdx"), 0, RESOLUTIONS.length - 1, cfg.resolutionIdx);
            cfg.aspectIdx = clampInt(props.getProperty("aspectIdx"), 0, 1, cfg.aspectIdx);
            cfg.hdGraphicsIdx = clampInt(props.getProperty("hdGraphicsIdx"), 0, 2, cfg.hdGraphicsIdx);
            cfg.fpsModeIdx = clampInt(props.getProperty("fpsModeIdx"), 0, 2, cfg.fpsModeIdx);
            cfg.showFpsOverlay = Boolean.parseBoolean(props.getProperty("showFpsOverlay", "false"));

            int savedLauncherLang = clampInt(props.getProperty("languageIdx"), 0, GAME_LANG_LABELS.length - 1, cfg.languageIdx);
            Path langRms = ProjectPaths.SAVES_DIR.resolve("lang.rms");
            if (props.getProperty("languageIdx") != null
                    && (!Files.exists(langRms) || Files.getLastModifiedTime(path).compareTo(Files.getLastModifiedTime(langRms)) >= 0)) {
                cfg.languageIdx = savedLauncherLang;
            } else {
                cfg.languageIdx = readExistingLanguageIdxFromRms(savedLauncherLang);
            }
            cfg.assistsEnabled = Boolean.parseBoolean(props.getProperty("assistButtonsEnabled", "true"));
            cfg.volumeIdx = clampInt(props.getProperty("volumeIdx"), 0, VOLUME_STEPS.length - 1, cfg.volumeIdx);
            cfg.muteOnAltTab = Boolean.parseBoolean(props.getProperty("muteOnAltTab", "true"));
            cfg.pauseOnAltTab = Boolean.parseBoolean(props.getProperty("pauseOnAltTab", "false"));
        } catch (Exception ignored) {
        }
        return cfg;
    }

    private static void saveConfig(LauncherConfig cfg) {
        Path path = configFilePath();
        Properties props = new Properties();
        props.setProperty("uiLangIdx", String.valueOf(cfg.uiLangIdx));
        props.setProperty("displayMode", String.valueOf(cfg.displayMode));
        props.setProperty("resolutionIdx", String.valueOf(cfg.resolutionIdx));
        props.setProperty("aspectIdx", String.valueOf(cfg.aspectIdx));
        props.setProperty("hdGraphicsIdx", String.valueOf(cfg.hdGraphicsIdx));
        props.setProperty("fpsModeIdx", String.valueOf(cfg.fpsModeIdx));
        props.setProperty("showFpsOverlay", String.valueOf(cfg.showFpsOverlay));
        props.setProperty("languageIdx", String.valueOf(cfg.languageIdx));
        props.setProperty("assistButtonsEnabled", String.valueOf(cfg.assistsEnabled));
        props.setProperty("volumeIdx", String.valueOf(cfg.volumeIdx));
        props.setProperty("muteOnAltTab", String.valueOf(cfg.muteOnAltTab));
        props.setProperty("pauseOnAltTab", String.valueOf(cfg.pauseOnAltTab));
        try (OutputStream out = Files.newOutputStream(path)) {
            Files.createDirectories(ProjectPaths.SAVES_DIR);
            props.store(out, "Little Big City PC Port - Launcher Configuration");
        } catch (Exception ignored) {
        }
    }

    private static int clampInt(String raw, int min, int max, int fallback) {
        if (raw == null) return fallback;
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(raw.trim())));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static void openExternalUrl(String url) {
        try {
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", url).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", url).start();
            } else {
                new ProcessBuilder("xdg-open", url).start();
            }
        } catch (Exception e) {
            System.err.println("[StartupScreen] Failed to open URL: " + e.getMessage());
        }
    }

    private static void openSavesFolder() {
        try {
            Files.createDirectories(ProjectPaths.SAVES_DIR);
            String path = ProjectPaths.SAVES_DIR.toAbsolutePath().toString();
            String os = System.getProperty("os.name", "").toLowerCase();
            if (os.contains("win")) {
                new ProcessBuilder("explorer.exe", path).start();
            } else if (os.contains("mac")) {
                new ProcessBuilder("open", path).start();
            } else {
                new ProcessBuilder("xdg-open", path).start();
            }
        } catch (Exception e) {
            System.err.println("[StartupScreen] Failed to open saves dir: " + e.getMessage());
        }
    }
}
