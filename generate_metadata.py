# -*- coding: utf-8 -*-
import csv
import re

# Localized Google Play Store listing data for PlayVitals v1.3.0 across all 32 Google Play locales
# Policy Compliance:
# - App Title <= 30 characters (no emojis, no ALL CAPS title, no buzzwords like Free, Best, #1, Top, New)
# - Short Description <= 80 characters
# - Full Description <= 4000 characters

STORE_LISTINGS = [
    (
        "en-US",
        "English (United States)",
        "PlayVitals: Gaming HUD & Stats",
        "Real-time gaming performance HUD, latency meter, reflex trainer & AI coach.",
        """PlayVitals is a gaming telemetry monitor, floating HUD, and performance companion designed to help mobile gamers track live hardware vitals, analyze post-session stability, and sharpen reaction speed.

REAL-TIME FLOATING GAMING HUD
• Monitor live device telemetry over any game with a draggable floating overlay.
• Track available RAM, network ping latency with a 2-minute live waveform, battery temperature, and screen refresh rate (Hz).
• Choose from 5 high-contrast visual themes (Cyberpunk Neon, Minimal Dark, Velvet Purple, Glass Cyan, Amber Overdrive) with adjustable opacity and compact or expanded modes.
• Auto Eco 60 Hz Refresh Limiter alerts you when battery drops below your configured threshold.

POST-SESSION PERFORMANCE REPORTS & EXPORT
• Automatically log session telemetry summaries after gameplay.
• Review Ping Stability, Memory Headroom, Thermal Control, and Overall Session Scores (0-100).
• Compare historical RAM and battery temperature trend charts across sessions.
• Export and share formatted PDF performance reports or portable JSON telemetry files.

GFX GUIDE & SMART AI PERFORMANCE COACH
• Receive hardware-aware in-game graphics presets (Resolution Scale, Target FPS, Shadows, Quality Tier) tailored to your device specifications.
• Built-in On-Device Smart Engine delivers instant, offline hardware diagnostics, session breakdowns, and reflex coaching out of the box.
• Optional Bring-Your-Own-Key (BYOK) support for Google AI Studio Gemini 2.5 Flash and Flash-Lite cloud analysis with automatic on-device fallback when offline or rate-limited.

GAME MODE & DO NOT DISTURB CONTROL CENTER
• Trim background process memory caches before launching demanding titles.
• Automatically silence notification interruptions during matches with Do Not Disturb integration.
• Keep the screen awake while monitoring active telemetry.

REFLEX TRAINER & AIM DRILL
• Warm up before competitive matches with Reaction Speed and 12-Target Blitz drills.
• Track personal records, average reaction latency, and shot-to-shot consistency stored in Room database with an interactive progression trend chart.

SMART GAME LAUNCHER, PRIVACY & OPTIONAL CLOUD SYNC
• Auto-detects installed games into a customizable launcher shelf with user-defined category tags and favorites.
• Local-first architecture keeps your telemetry on your device by default, with full JSON backup export and optional Google Sign-In + Firebase Firestore cloud backup."""
    ),
    (
        "es-419",
        "Spanish (Latin America)",
        "PlayVitals: HUD de Juegos",
        "HUD de rendimiento en tiempo real, medidor de ping, reflejos y entrenador IA.",
        """PlayVitals es un monitor de telemetría para juegos, HUD flotante y asistente de rendimiento diseñado para supervisar las estadísticas del dispositivo en vivo, analizar la estabilidad de cada partida y entrenar tu velocidad de reacción.

HUD FLOTANTE EN TIEMPO REAL
• Supervisa métricas clave del sistema sobre cualquier juego mediante un panel flotante arrastrable.
• Consulta memoria RAM libre, latencia de red (ping) con gráfico en vivo de 2 minutos, temperatura de la batería y tasa de refresco (Hz).
• Elige entre 5 estilos visuales (Cyberpunk Neon, Minimal Dark, Velvet Purple, Glass Cyan y Amber Overdrive) con opacidad ajustable y vista compacta o expandida.
• Limitador Eco automático a 60 Hz cuando la batería baja del umbral configurado.

REPORTES DE SESIÓN Y EXPORTACIÓN PDF / JSON
• Registra resúmenes automáticos de telemetría al finalizar cada sesión de juego.
• Evalúa puntuaciones de estabilidad de ping, margen de memoria, control térmico y puntuación general (0-100).
• Analiza gráficos históricos de tendencias de RAM y temperatura.
• Exporta y comparte reportes de sesión en formato PDF o archivos de telemetría JSON.

GUÍA GFX Y ENTRENADOR INTELIGENTE DE RENDIMIENTO
• Obtén ajustes gráficos recomendados (escala de resolución, FPS objetivo y sombras) según el hardware real de tu dispositivo.
• Motor inteligente integrado en el dispositivo para diagnósticos sin conexión, análisis de sesiones y consejos de reflejos.
• Soporte opcional para usar tu propia clave (BYOK) de Gemini 2.5 Flash / Flash-Lite con respaldo automático en el dispositivo si no hay conexión.

MODO JUEGO Y CONTROL DE NO MOLESTAR
• Libera caché de procesos en segundo plano antes de iniciar tus juegos.
• Silencia notificaciones automáticamente durante tus partidas mediante la integración con No Molestar.
• Mantén la pantalla encendida mientras supervisas la telemetría.

ENTRENADOR DE REFLEJOS Y PUNTERÍA
• Calienta antes de partidas competitivas con pruebas de Velocidad de Reacción y Blitz de 12 Objetivos.
• Registra tus récords personales y visualiza tu curva de progreso almacenada localmente.

LANZADOR DE JUEGOS, PRIVACIDAD Y NUBE OPCIONAL
• Organiza tus juegos instalados con etiquetas personalizadas y filtros de favoritos.
• Diseño centrado en la privacidad local con exportación de respaldo JSON y sincronización opcional en la nube con Google Sign-In y Firebase Firestore."""
    ),
    (
        "es-ES",
        "Spanish (Spain)",
        "PlayVitals: HUD y Telemetría",
        "HUD flotante de rendimiento en juegos, ping en vivo, reflejos y asesor IA.",
        """PlayVitals es una herramienta de telemetría para juegos, HUD flotante y centro de control diseñada para monitorizar las constantes del dispositivo en tiempo real, analizar la estabilidad tras cada partida y entrenar tus reflejos.

HUD FLOTANTE EN TIEMPO REAL
• Monitoriza métricas del sistema sobre cualquier juego con un panel flotante desplazable.
• Controla la RAM libre, latencia de red (ping) con onda de 2 minutos, temperatura de la batería y tasa de refresco (Hz).
• Personaliza el HUD con 5 temas visuales, control de opacidad y modos compacto o expandido.
• Limitador Eco automático a 60 Hz cuando la batería desciende del nivel configurado.

INFORMES DE SESIÓN Y EXPORTACIÓN PDF / JSON
• Guarda informes detallados de rendimiento al terminar cada sesión.
• Revisa las puntuaciones de estabilidad de red, memoria disponible y control térmico (0-100).
• Consulta gráficos de tendencias de uso de RAM y temperatura a lo largo del tiempo.
• Exporta informes completos en PDF o archivos portátiles JSON.

GUÍA GFX Y ENTRENADOR IA DE RENDIMIENTO
• Recomendaciones de ajustes gráficos adaptadas a la memoria, pantalla y procesador de tu dispositivo.
• Motor inteligente local que ofrece diagnósticos sin conexión y análisis de partidas al instante.
• Integración opcional con tu propia clave API (BYOK) de Gemini 2.5 Flash / Flash-Lite con retorno automático al motor local si estás sin conexión.

MODO JUEGO Y NO MOLESTAR
• Optimiza la caché de procesos en segundo plano antes de jugar.
• Silencia alertas y notificaciones durante la partida con el modo No Molestar.
• Evita que la pantalla se apague mientras el panel está activo.

ENTRENADOR DE REFLEJOS Y PRECISIÓN
• Entrena tu tiempo de respuesta con los modos Velocidad de Reacción y Blitz de 12 Objetivos.
• Sigue tu evolución con estadísticas detalladas y gráficos de tendencia.

BIBLIOTECA DE JUEGOS, PRIVACIDAD Y COPIA EN LA NUBE
• Detecta automáticamente tus juegos instalados y organízalos mediante etiquetas personalizadas.
• Todos los datos se procesan localmente en tu dispositivo, con opción de copia de seguridad JSON o sincronización opcional con Firebase Firestore."""
    ),
    (
        "pt-BR",
        "Portuguese (Brazil)",
        "PlayVitals: HUD e Desempenho",
        "HUD flutuante de desempenho em jogos, medidor de ping, reflexos e técnico IA.",
        """PlayVitals é um monitor de telemetria para jogos, HUD flutuante e assistente de desempenho criado para ajudar jogadores mobile a acompanhar métricas de hardware ao vivo, analisar a estabilidade das sessões e treinar o tempo de reação.

HUD FLUTUANTE EM TEMPO REAL
• Monitore métricas do dispositivo sobre qualquer jogo com um painel flutuante arrastável.
• Acompanhe RAM livre, latência de rede (ping) com gráfico ao vivo de 2 minutos, temperatura da bateria e taxa de atualização (Hz).
• Escolha entre 5 temas visuais com opacidade ajustável e modos compacto ou expandido.
• Limitador Eco automático de 60 Hz alerta quando a bateria cai abaixo do nível definido.

RELATÓRIOS PÓS-SESSÃO E EXPORTAÇÃO PDF / JSON
• Registre resumos de telemetria automaticamente após cada sessão de jogo.
• Avalie pontuações de estabilidade de ping, folga de memória, controle térmico e nota geral (0-100).
• Visualize gráficos de tendências de RAM e temperatura ao longo das partidas.
• Exporte e compartilhe relatórios de desempenho em PDF ou arquivos JSON.

GUIA GFX E TÉCNICO INTELIGENTE DE DESEMPENHO
• Receba sugestões de ajustes gráficos (escala de resolução, FPS alvo e sombras) baseadas no hardware real do seu aparelho.
• Motor inteligente local ofrece diagnósticos offline instantâneos, análise de partidas e dicas de reflexo.
• Suporte opcional para usar sua própria chave (BYOK) do Gemini 2.5 Flash / Flash-Lite com retorno automático ao motor local quando offline.

MODO JOGO E CONTROLE NÃO PERTURBE
• Limpe o cache de memória de processos em segundo plano antes de iniciar seus jogos.
• Silencie notificações automaticamente durante as partidas com integração ao Não Perturbe.
• Mantenha a tela acesa enquanto acompanha a telemetria.

TREINADOR DE REFLEXOS E MIRA
• Aqueça antes de partidas ranqueadas com os treinos de Velocidade de Reação e Blitz de 12 Alvos.
• Acompanhe seus recordes pessoais e gráfico de evolução salvos localmente.

LANÇADOR DE JOGOS, PRIVACIDADE E NUVEM OPCIONAL
• Organize seus jogos instalados com tags personalizadas e filtro de favoritos.
• Processamento local com foco em privacidade, exportação de backup em JSON e sincronização opcional na nuvem via Google Sign-In e Firebase Firestore."""
    ),
    (
        "pt-PT",
        "Portuguese (Portugal)",
        "PlayVitals: HUD de Jogos",
        "HUD de desempenho em tempo real, latência, treinador de reflexos e consultor IA.",
        """PlayVitals é um monitor de telemetria de jogos, HUD flutuante e centro de controlo concebido para acompanhar o estado do hardware em tempo real, analisar relatórios pós-sessão e treinar a velocidade de reação.

HUD FLUTUANTE EM TEMPO REAL
• Monitorize o desempenho do dispositivo sobre qualquer jogo através de um painel flutuante.
• Veja a memória RAM livre, latência de rede (ping) com gráfico de 2 minutos, temperatura da bateria e taxa de atualização (Hz).
• 5 estilos visuais personalizáveis com controlo de opacidade e vista compacta ou expandida.
• Limitador Eco automático a 60 Hz quando a bateria desce abaixo do limite definido.

RELATÓRIOS DE SESSÃO E EXPORTAÇÃO PDF / JSON
• Registe relatórios de estabilidade após cada sessão de jogo.
• Consulte pontuações de estabilidade de ping, margem de memória e controlo térmico (0-100).
• Exporte relatórios detalhados em PDF ou ficheiros de telemetria JSON.

GUIA GFX E CONSULTOR IA DE DESEMPENHO
• Recomendações de definição gráfica adaptadas às especificações reais do seu dispositivo.
• Motor inteligente no dispositivo para diagnósticos offline imediatos e análise de sessões.
• Suporte opcional para chave própria (BYOK) Gemini 2.5 Flash / Flash-Lite com transição automática para análise local sem ligação.

MODO DE JOGO E NÃO INCOMODAR
•Liberte memória cache de processos em segundo plano antes de jogar.
• Silencie notificações durante os jogos através do acesso Não Incomodar.

TREINADOR DE REFLEXOS E PRECISÃO
• Treine o tempo de resposta com os exercícios Velocidade de Reação e Blitz de 12 Alvos, com gráfico de progresso histórico.

BIBLIOTECA DE JOGOS, PRIVACIDADE E SINCRONIZAÇÃO OPCIONAL
• Deteção automática de jogos instalados, etiquetas personalizadas, cópia de segurança JSON local e sincronização opcional na nuvem com Firebase Firestore."""
    ),
    (
        "fr-FR",
        "French (France)",
        "PlayVitals : HUD & Télémetrie",
        "HUD flottant de performance jeu, ping en direct, réflexes et coach IA.",
        """PlayVitals est un moniteur de télémetrie gaming, un HUD flottant et un assistant de performance conçu pour suivre les constantes matérielles en direct, analyser la stabilité des sessions et entraîner votre vitesse de réaction.

HUD GAMING FLOTTANT EN TEMPS RÉEL
• Surveillez les métriques de l'appareil par-dessus n'importe quel jeu grâce à un panneau flottant déplaçable.
• Suivez la RAM disponible, la latence réseau (ping) avec courbe en direct sur 2 minutes, la température de la batterie et le taux de rafraîchissement (Hz).
• 5 thèmes visuels personnalisables avec réglage de l'opacité et modes compact ou étendu.
• Limiteur Eco 60 Hz automatique lorsque la batterie descend sous votre seuil.

RAPPORTS DE SESSION & EXPORT PDF / JSON
• Enregistrez automatiquement un bilan de télémetrie après chaque session de jeu.
• Consultez les scores de stabilité du ping, de marge mémoire, de contrôle thermique et le score global (0-100).
• Visualisez les courbes d'évolution de la RAM et de la température et exportez vos rapports en PDF ou JSON.

GUIDE GFX & COACH IA DE PERFORMANCE
• Obtenez des préréglages graphiques adaptés aux spécifications réelles de votre appareil.
• Moteur intelligent embarqué fonctionnant hors ligne pour diagnostiquer le matériel et analyser vos sessions.
• Prise en charge optionnelle de votre propre clé API (BYOK) Gemini 2.5 Flash / Flash-Lite avec basculement automatique sur l'appareil hors ligne.

MODE JEU & NE PAS DÉRANGER
• Libérez le cache mémoire des processus en arrière-plan avant de lancer un jeu.
• Coupez automatiquement les notifications pendant vos parties grâce au mode Ne pas déranger.

ENTRAÎNEUR DE RÉFLEXES & PRÉCISION
• Échauffez-vous avant vos matchs classés avec les exercices Vitesse de réaction et Blitz 12 cibles, avec graphique de progression.

LANCEUR DE JEUX, CONFIDENTIALITÉ & CLOUD OPTIONNEL
• Classez vos jeux installés avec des tags personnalisés. Traitement local respectueux de la vie privée, sauvegarde JSON portable et synchronisation cloud optionnelle via Google Sign-In et Firebase Firestore."""
    ),
    (
        "de-DE",
        "German (Germany)",
        "PlayVitals: Gaming-HUD & Werte",
        "Echtzeit-Gaming-HUD, Ping-Messung, Sitzungsberichte, Reflextrainer & KI-Coach.",
        """PlayVitals ist ein Telemetrie-Monitor, schwebendes Gaming-HUD und Performance-Begleiter, mit dem Mobile-Gamer Hardwarewerte in Echtzeit überwachen, die Sitzungsstabilität analysieren und ihre Reaktionszeit trainieren können.

SCHWEBENDES ECHTZEIT-GAMING-HUD
• Überwachen Sie wichtige Systemwerte direkt über jedem Spiel mit einem frei verschiebbaren Overlay.
• Live-Anzeige für freien RAM, Netzwerk-Ping inklusive 2-Minuten-Wellenform, Batterietemperatur und Bildwiederholrate (Hz).
• 5 visuelle Designs mit anpassbarer Deckkraft sowie Kompakt- und Detailansicht.
• Automatischer Eco-60-Hz-Begrenzer bei niedrigem Akkustand.

SITZUNGSBERICHTE & PDF-/JSON-EXPORT
• Automatische Aufzeichnung von Telemetrie-Zusammenfassungen nach jeder Spielsitzung.
• Bewertung von Ping-Stabilität, Speicherreserve, Thermik und Gesamtstabilität (0-100).
• Langzeit-Trenddiagramme für RAM und Temperatur sowie Export als PDF-Bericht oder JSON-Datei.

GFX-GUIDE & SMARTER KI-PERFORMANCE-COACH
• Hardwarebasierte Grafikempfehlungen (Auflösungsskalierung, Ziel-FPS, Schatten) passend zu Ihrem Gerät.
• Integrierte On-Device Smart Engine für sofortige Offline-Diagnosen, Sitzungsanalysen und Reflex-Coaching.
• Optionale Nutzung eines eigenen Google AI Studio API-Schlüssels (BYOK) für Gemini 2.5 Flash / Flash-Lite mit automatischem Offline-Fallback.

SPIELMODUS & NICHT-STÖREN-ZENTRALE
• Bereinigen Sie Hintergrund-Speichercaches vor dem Spielstart und schalten Sie Benachrichtigungen automatisch über den Nicht-stören-Modus stumm.

REFLEXTRAINER & ZIELÜBUNG
• Trainieren Sie Ihre Reaktionsgeschwindigkeit und Zielgenauigkeit im 12-Ziele-Blitz mit lokal gespeicherter Fortschrittskurve.

SPIELE-LAUNCHER, DATENSCHUTZ & OPTIONALE CLOUD
• Automatische Spielerkennung, eigene Kategorietags, lokale Datenverarbeitung auf dem Gerät, JSON-Backup und optionale Cloud-Synchronisierung über Firebase Firestore."""
    ),
    (
        "it-IT",
        "Italian (Italy)",
        "PlayVitals: HUD & Telemetria",
        "HUD flottante prestazioni di gioco, ping live, allenamento riflessi e coach IA.",
        """PlayVitals è un monitor di telemetria per il gaming, HUD flottante e centro di controllo progettato per monitorare i parametri hardware in tempo reale, analizzare la stabilità delle sessioni e allenare la velocità di reazione.

HUD GAMING FLOTTANTE IN TEMPO REALE
• Monitora le metriche del dispositivo sopra qualsiasi gioco con un pannello flottante trascinabile.
• Controlla RAM libera, latenza di rete (ping) con grafico live di 2 minuti, temperatura della batteria e frequenza di aggiornamento (Hz).
• 5 temi visivi personalizzabili con regolazione dell'opacità e vista compatta o espansa.
• Limitatore Eco automatico a 60 Hz quando la batteria scende sotto la soglia impostata.

REPORT DI SESSIONE & ESPORTAZIONE PDF / JSON
• Registra automaticamente riepiloghi delle prestazioni al termine di ogni partita.
• Valuta i punteggi di stabilità del ping, margine di memoria, controllo termico e punteggio complessivo (0-100).
• Esporta e condividi report dettagliati in formato PDF o file di telemetria JSON.

GUIDA GFX & COACH IA DELLE PRESTAZIONI
• Ricevi consigli sulle impostazioni grafiche basati sulle specifiche reali del tuo dispositivo.
• Motore intelligente sul dispositivo per diagnostica offline immediata, analisi post-partita e consigli sui riflessi.
• Supporto opzionale per chiave personale (BYOK) Gemini 2.5 Flash / Flash-Lite con ritorno automatico al motore locale se offline.

MODALITÀ GIOCO & NON DISTURBARE
• Rilascia la cache di memoria dei processi in background prima dell'avvio e silenzia le notifiche durante il gioco con Non disturbare.

ALLENATORE DI RIFLESSI & MIRA
• Riscaldati prima delle partite competitive con gli esercizi Velocità di reazione e Blitz a 12 bersagli con grafico dei progressi.

LAUNCHER GIOCHI, PRIVACY & CLOUD OPZIONALE
• Organizza i giochi installati con tag personalizzati. Elaborazione locale orientata alla privacy con backup JSON e sincronizzazione cloud opzionale su Firebase Firestore."""
    ),
    (
        "vi",
        "Vietnamese",
        "PlayVitals: HUD & Đo Hiệu Năng",
        "HUD nổi đo hiệu năng game, độ trễ ping, luyện phản xạ và huấn luyện viên AI.",
        """PlayVitals là ứng dụng theo dõi hiệu năng chơi game, màn hình HUD nổi và trợ lý tối ưu phần cứng giúp game thủ di động giám sát thông số thiết bị theo thời gian thực, phân tích độ ổn định sau trận đấu và rèn luyện tốc độ phản xạ.

MÀN HÌNH HUD NỔI THỜI GIAN THỰC
• Hiển thị thông số phần cứng trực tiếp trên mọi tựa game bằng bảng điều khiển nổi có thể kéo thả.
• Theo dõi RAM trống, độ trễ mạng (Ping) kèm biểu đồ sóng 2 phút, nhiệt độ pin và tần số quét màn hình (Hz).
• Tùy chỉnh 5 giao diện màu sắc, độ mờ nền và chế độ thu gọn hoặc mở rộng.
• Tự động cảnh báo giới hạn Eco 60 Hz khi dung lượng pin giảm xuống dưới ngưỡng cài đặt.

BÁO CÁO SAU PHIÊN CHƠI & XUẤT PDF / JSON
• Tự động ghi lại báo cáo hiệu năng sau mỗi phiên chơi game.
• Đánh giá điểm ổn định Ping, độ dư bộ nhớ RAM, kiểm soát nhiệt độ và điểm tổng kết (0-100).
• Xem biểu đồ xu hướng RAM và nhiệt độ qua các phiên chơi, đồng thời xuất báo cáo PDF hoặc tệp JSON để chia sẻ.

HƯỚNG DẪN ĐỒ HỌA GFX & HUẤN LUYỆN VIÊN AI THÔNG MINH
• Gợi ý thiết lập đồ họa trong game (tỷ lệ độ phân giải, FPS mục tiêu, đổ bóng) dựa trên cấu hình phần cứng thực tế.
• Công cụ thông minh tích hợp sẵn trên thiết bị giúp chẩn đoán ngoại tuyến, phân tích phiên chơi và tư vấn phản xạ ngay lập tức.
• Hỗ trợ tùy chọn dùng khóa API cá nhân (BYOK) với Gemini 2.5 Flash / Flash-Lite kèm cơ chế tự động chuyển về xử lý cục bộ khi ngoại tuyến.

CHẾ ĐỘ TRÒ CHƠI & KHÔNG LÀM PHIỀN
• Giải phóng bộ nhớ đệm nền trước khi vào game và tự động tắt tiếng thông báo bằng chế độ Không làm phiền.

LUYỆN PHẢN XẠ & NGẮM BẮN
• Khởi động trước trận đấu xếp hạng với bài tập Tốc độ phản xạ và Bắn nhanh 12 mục tiêu kèm biểu đồ tiến bộ.

THƯ VIỆN GAME, QUYỀN RIÊNG TƯ & ĐỒNG BỘ ĐÁM MÂY TÙY CHỌN
• Tự động nhận diện game đã cài đặt, gắn thẻ phân loại, xử lý dữ liệu cục bộ bảo mật, sao lưu JSON và tùy chọn đồng bộ đám mây qua Firebase Firestore."""
    ),
    (
        "ja-JP",
        "Japanese",
        "PlayVitals: ゲームHUD＆性能計測",
        "リアルタイムのフローティングHUD、Ping遅延計測、反射神経トレーナー＆AIコーチ。",
        """PlayVitalsは、モバイルゲーマー向けのリアルタイム・テレメトリモニター、フローティングHUD、およびパフォーマンス支援ツールです。プレイ中のハードウェア状態の監視、セッション後の安定性分析、反射神経のトレーニングを一つのアプリで行えます。

リアルタイム・フローティングHUD
• ドラッグ可能なオーバーレイパネルで、あらゆるゲーム上にデバイスの計測値をライブ表示します。
• 空きRAM、ネットワーク遅延（Ping）と直近2分間の波形グラフ、バッテリー温度、画面リフレッシュレート（Hz）をリアルタイムに追跡。
• 5種類のビジュアルスタイル、背景の不透明度調整、コンパクト／展開モードの切り替えに対応。
• バッテリー残量が設定値を下回ると自動でEco 60 Hz制限を推奨します。

セッション後レポート＆PDF / JSON出力
• ゲーム終了後にパフォーマンスサマリーを自動記録。
• Ping安定性、メモリ余裕、温度コントロール、総合スコア（0〜100）を分かりやすく評価します。
• 過去のセッションにわたるRAM使用率や温度のトレンドグラフを確認し、PDFレポートやJSONファイルとしてエクスポート・共有できます。

GFXガイド＆スマートAIパフォーマンスコーチ
• デバイスの実ハードウェア仕様に基づいた最適なインゲームグラフィック設定を提案します。
• 内蔵のオンデバイス・スマートエンジンにより、オフラインで即座にハードウェア診断、セッション振り返り、反射神経コーチングを実行。
• ご自身のGoogle AI Studio APIキー（BYOK）を使用したGemini 2.5 Flash / Flash-Liteクラウド分析にもオプション対応し、オフライン時は自動的にオンデバイスエンジンへ切り替わります。

ゲームモード＆サイレントモード制御
• ゲーム起動前のバックグラウンドメモリキャッシュ整理や、サイレントモード（DND）連携による通知の自動ミュートに対応。

反射神経トレーナー＆エイムドリル
• 「反応速度」と「12ターゲット・ブリッツ」ドリルで試合前にウォームアップし、上達トレンドチャートで推移を確認できます。

スマートゲームランチャー＆ローカル重視のプライバシー
• インストール済みゲームの自動検出、カスタムタグ管理、JSONバックアップ出力、およびGoogleログイン＋Firebase Firestoreによる任意のクラウド同期に対応しています。"""
    ),
    (
        "ko-KR",
        "Korean",
        "PlayVitals: 게이밍 HUD & 성능 측정",
        "실시간 게이밍 성능 플로팅 HUD, 핑 지연 시간 측정, 반응 속도 훈련 및 AI 코치.",
        """PlayVitals는 모바일 게이머가 실시간 하드웨어 상태를 모니터링하고, 플레이 후 세션 안정성을 분석하며, 반응 속도를 훈련할 수 있도록 설계된 게이밍 텔레메트리 모니터 및 플로팅 HUD 컴패니언입니다.

실시간 플로팅 게이밍 HUD
• 드래그 가능한 플로팅 오버레이로 모든 게임 위에서 실시간 기기 지표를 모니터링하세요.
• 여유 RAM, 2분 실시간 파형이 포함된 네트워크 핑 지연 시간, 배터리 온도 및 화면 주사율(Hz)을 추적합니다.
• 5가지 비주얼 테마, 배경 불투명도 조절 및 컴팩트/확장 뷰 모드를 지원합니다.
• 배터리가 설정한 기준 아래로 내려가면 자동 Eco 60 Hz 주사율 제한기가 알려줍니다.

세션 후 성능 리포트 및 PDF / JSON 내보내기
• 게임 플레이 후 세션 텔레메트리 요약을 자동으로 기록합니다.
• 핑 안정성, 메모리 여유 공간, 발열 제어 및 종합 세션 점수(0-100)를 확인하세요.
• 세션별 RAM 및 배터리 온도 추이 그래프를 비교하고, PDF 리포트 또는 휴대용 JSON 파일로 내보내 공유할 수 있습니다.

GFX 가이드 및 스마트 AI 성능 코치
• 기기 하드웨어 사양에 맞춘 인게임 그래픽 프리셋(해상도 배율, 목표 FPS, 그림자)을 제공합니다.
• 내장된 온디바이스 스마트 엔진이 오프라인 상태에서 즉시 하드웨어 진단, 세션 분석 및 반응 코칭을 수행합니다.
• 개인 Google AI Studio 키(BYOK)를 활용한 Gemini 2.5 Flash / Flash-Lite 클라우드 분석을 선택적으로 지원하며, 오프라인 시 온디바이스 엔진으로 자동 전환됩니다.

게임 모드 및 방해 금지 모드 컨트롤 센터
• 게임 실행 전 백그라운드 프로세스 메모리 캐시를 정리하고, 방해 금지 모드 연동으로 매치 중 알림을 자동으로 무음 처리합니다.

반응 속도 트레이너 및 에임 훈련
• 반응 속도 및 12-타겟 블리츠 훈련으로 경쟁전 전에 워밍업하고 향상 추이 차트로 실력을 추적하세요.

스마트 게임 런처, 개인정보 보호 및 선택적 클라우드 동기화
• 설치된 게임 자동 감지, 사용자 지정 태그, 기기 내 로컬 처리, JSON 백업 및 선택적 Firebase Firestore 클라우드 백업을 지원합니다."""
    ),
    (
        "zh-CN",
        "Chinese (Simplified)",
        "PlayVitals: 游戏悬浮窗与性能监测",
        "实时游戏性能悬浮 HUD、网络延迟监测、赛后报告、反应力训练与智能 AI 教练。",
        """PlayVitals 是一款专为移动游戏玩家打造的游戏遥测监测器、悬浮性能 HUD 与硬件调优助手，帮助您实时追踪设备核心指标、分析赛后稳定性并训练触控反应速度。

实时悬浮游戏 HUD
• 通过可自由拖动的悬浮面板，在任何游戏上方实时查看设备遥测数据。
• 实时追踪可用内存 (RAM)、网络延迟 (Ping) 及 2 分钟动态波形、电池温度与屏幕刷新率 (Hz)。
• 提供 5 款高对比度视觉主题，支持调节背景不透明度以及切换紧凑或展开视图。
• 自动 Eco 60 Hz 刷新率限制器可在电量低于设定阈值时及时发出提醒。

赛后性能报告与 PDF / JSON 导出
• 每次游戏结束后自动生成会话遥测总结报告。
• 查看延迟稳定性、可用内存余量、温控表现及综合稳定性评分 (0-100)。
• 对比历史会话的内存与温度趋势图，并支持一键导出格式化的 PDF 报告或便携式 JSON 文件。

GFX 画质指南与智能 AI 性能教练
• 基于您设备的真实硬件规格，提供游戏内画质预设建议（分辨率缩放、目标帧率、阴影等级）。
• 内置本地端侧智能引擎，无需联网即可立即生成硬件诊断、赛后复盘与反应训练建议。
• 可选支持绑定您自己的 Google AI Studio 密钥 (BYOK) 调用 Gemini 2.5 Flash / Flash-Lite 云端分析，在离线或配额受限时自动无缝回退至本地端侧引擎。

游戏模式与勿扰控制中心
• 启动游戏前清理后台缓存进程，并通过勿扰模式集成在对局期间自动静音通知弹窗。

反应力与瞄准训练器
• 提供“反应速度”与“12 目标闪电战”训练，配备本地保存的进步趋势曲线图，助您在排位赛前充分热身。

智能游戏启动器、本地隐私与可选云同步
• 自动识别已安装游戏，支持自定义分类标签、本地 JSON 备份导出，以及通过 Google 登录与 Firebase Firestore 进行可选的云端备份。"""
    ),
    (
        "zh-TW",
        "Chinese (Traditional)",
        "PlayVitals: 遊戲懸浮窗與效能監測",
        "即時遊戲效能懸浮 HUD、網路延遲監測、賽後報告、反應力訓練與智慧 AI 教練。",
        """PlayVitals 是一款專為行動遊戲玩家打造的遊戲遙測監測器、懸浮效能 HUD 與硬體調校助手，協助您即時追蹤裝置核心指標、分析賽後穩定性並訓練觸控反應速度。

即時懸浮遊戲 HUD
• 透過可自由拖曳的懸浮面板，在任何遊戲上方即時檢視裝置遙測數據。
• 即時追蹤可用記憶體 (RAM)、網路延遲 (Ping) 及 2 分鐘動態波形、電池溫度與螢幕更新率 (Hz)。
• 提供 5 款高對比度視覺主題，支援調整背景不透明度以及切換精簡或展開檢視。
• 自動 Eco 60 Hz 更新率限制器可在電量低於設定閾值時及時發出提醒。

賽後效能報告與 PDF / JSON 匯出
• 每次遊戲結束後自動產生工作階段遙測總結報告。
• 檢視延遲穩定性、可用記憶體餘裕、溫控表現及綜合穩定性評分 (0-100)。
• 對比歷史工作階段的記憶體與溫度趨勢圖，並支援一鍵匯出格式化的 PDF 報告或可攜式 JSON 檔案。

GFX 畫質指南與智慧 AI 效能教練
• 根據您裝置的真實硬體規格，提供遊戲內畫質預設建議（解析度縮放、目標幀率、陰影等級）。
• 內建本機端側智慧引擎，無需連線即可立即產生硬體診斷、賽後復盤與反應訓練建議。
• 可選支援綁定您自己的 Google AI Studio 金鑰 (BYOK) 呼叫 Gemini 2.5 Flash / Flash-Lite 雲端分析，在離線或配額受限時自動無縫退回至本機端側引擎。

遊戲模式與勿擾控制中心
• 啟動遊戲前清理背景快取程序，並透過勿擾模式整合在對局期間自動將通知靜音。

反應力與瞄準訓練器
• 提供「反應速度」與「12 目標閃電戰」訓練，配備本機儲存的進步趨勢曲線圖，助您在排位賽前充分暖身。

智慧遊戲啟動器、本機隱私與選用雲端同步
• 自動識別已安裝遊戲，支援自訂分類標籤、本機 JSON 備份匯出，以及透過 Google 登入與 Firebase Firestore 進行選用的雲端備份。"""
    ),
    (
        "ar",
        "Arabic",
        "PlayVitals: شاشة أداء الألعاب",
        "شاشة HUD عائمة لأداء الألعاب، قياس البينج، تقارير الجلسات ومدرب رد الفعل الذكي.",
        """PlayVitals هو مراقب قياس أداء الألعاب، وشاشة HUD عائمة، ومساعد تحسين مصمم لمساعدة لاعبي الهواتف على تتبع مؤشرات الجهاز مباشرة، وتحليل استقرار الجلسات، وتدريب سرعة رد الفعل.

شاشة HUD عائمة في الوقت الفعلي
• راقب مؤشرات الجهاز فوق أي لعبة عبر لوحة عائمة قابلة للسحب.
• تتبع الذاكرة العشوائية المتاحة (RAM)، وزمن استجابة الشبكة (Ping) مع مخطط موجي مباشر لمدة دقيقتين، وحرارة البطارية، ومعدل تحديث الشاشة (Hz).
• اختر من بين 5 سمات مرئية مع التحكم في الشفافية والوضع المصغر أو الموسع.
• محدد Eco التلقائي بتردد 60 هرتز ينبهك عند انخفاض البطارية عن الحد المعين.

تقارير أداء ما بعد الجلسة وتصدير PDF / JSON
• تسجيل ملخصات الأداء تلقائياً بعد كل جلسة لعب.
• مراجعة درجات استقرار البينج، ووفرة الذاكرة، والتحكم الحراري، والنتيجة الإجمالية (0-100).
• تصدير ومشاركة تقارير الأداء بصيغة PDF أو ملفات JSON.

دليل الرسومات GFX ومدرب الأداء الذكي بالذكاء الاصطناعي
• احصل على توصيات إعدادات الرسومات بناءً على مواصفات جهازك الفعلية.
• محرك ذكي مدمج يعمل على الجهاز دون اتصال لتشخيص العتاد وتحليل الجلسات فوراً.
• دعم اختياري لاستخدام مفتاحك الخاص (BYOK) لنماذج Gemini 2.5 Flash / Flash-Lite مع العودة التلقائية للمحرك المحلي عند انقطاع الاتصال.

وضع اللعب ومركز التحكم بعدم الإزعاج
• تحرير ذاكرة التخزين المؤقت للعمليات الخلفية وكتم الإشعارات تلقائياً أثناء اللعب عبر وضع عدم الإزعاج.

مدرب سرعة رد الفعل والتصويب
• تدرب قبل المباريات التنافسية مع اختبارات سرعة الاستجابة وتحدي 12 هدفاً مع مخطط لتتبع التقدم.

مشغل ألعاب ذكي، خصوصية ومزامنة سحابية اختيارية
• اكتشاف تلقائي للألعاب المثبتة، وسوم مخصصة، ومعالجة محلية تحترم الخصوصية مع نسخ احتياطي JSON ومزامنة سحابية اختيارية عبر Firebase Firestore."""
    ),
    (
        "ru-RU",
        "Russian",
        "PlayVitals: Игровой HUD и Пинг",
        "Плавающий игровой HUD, мониторинг пинга и ОЗУ, тренажер реакции и ИИ-тренер.",
        """PlayVitals — это монитор игровой телеметрии, плавающий HUD и помощник по производительности, созданный для отслеживания параметров устройства в реальном времени, анализа стабильности игровых сессий и тренировки скорости реакции.

ПЛАВАЮЩИЙ ИГРОВОЙ HUD В РЕАЛЬНОМ ВРЕМЕНИ
• Отслеживайте показатели системы поверх любой игры с помощью перемещаемой панели.
• Контролируйте свободную ОЗУ (RAM), сетевую задержку (пинг) с графиком за 2 минуты, температуру батареи и частоту обновления экрана (Гц).
• 5 визуальных тем оформления, настройка прозрачности, компактный и развернутый режимы.
• Автоматический эко-ограничитель 60 Гц при снижении заряда батареи ниже заданного порога.

ОТЧЕТЫ ПОСЛЕ СЕССИЙ И ЭКСПОРТ В PDF / JSON
• Автоматическое сохранение сводки телеметрии после каждой игровой сессии.
• Оценка стабильности пинга, запаса памяти, термоконтроля и общий балл сессии (0–100).
• Графики трендов ОЗУ и температуры, а также экспорт отчетов в PDF или JSON.

ГИД ПО ГРАФИКЕ (GFX) И УМНЫЙ ИИ-ТРЕНЕР
• Рекомендации по настройкам графики (масштаб разрешения, целевой FPS, тени) на основе реальных характеристик вашего устройства.
• Встроенный локальный умный движок мгновенно анализирует оборудование и сессии без подключения к интернету.
• Опциональная поддержка собственного ключа (BYOK) Gemini 2.5 Flash / Flash-Lite с автоматическим переключением на локальный движок офлайн.

ИГРОВОЙ РЕЖИМ И «НЕ БЕСПОКОИТЬ»
• Очистка фонового кэша памяти перед запуском игр и автоматическое отключение звука уведомлений в режиме «Не беспокоить».

ТРЕНАЖЕР РЕАКЦИИ И ТОЧНОСТИ
• Разминайтесь перед рейтинговыми матчами в режимах «Скорость реакции» и «Блиц по 12 мишеням» с графиком прогресса.

ИГРОВОЙ ЛАУНЧЕР, ПРИВАТНОСТЬ И ОБЛАКО
• Автоопределение установленных игр, пользовательские теги, локальная обработка данных, резервное копирование в JSON и опциональная синхронизация с Firebase Firestore."""
    ),
    (
        "hi-IN",
        "Hindi",
        "PlayVitals: गेमिंग HUD व पिंग",
        "रीयल-टाइम गेमिंग परफॉर्मेंस HUD, पिंग मीटर, रिफ्लेक्स ट्रेनर और स्मार्ट AI कोच।",
        """PlayVitals मोबाइल गेमर्स के लिए डिज़ाइन किया गया एक गेमिंग टेलीमेट्री मॉनिटर, फ़्लोटिंग HUD और परफॉर्मेंस कंपैनियन है जो लाइव हार्डवेयर स्थिति ट्रैक करने, सेशन स्थिरता का विश्लेषण करने और रिएक्शन स्पीड बढ़ाने में मदद करता है।

रीयल-टाइम फ़्लोटिंग गेमिंग HUD
• किसी भी गेम के ऊपर ड्रैग किए जा सकने वाले फ़्लोटिंग पैनल के साथ लाइव डिवाइस मेट्रिक्स देखें।
• खाली RAM, 2-मिनट के लाइव वेवफ़ॉर्म के साथ नेटवर्क पिंग लेटेंसी, बैटरी तापमान और स्क्रीन रिफ़्रेश रेट (Hz) ट्रैक करें।
• 5 विज़ुअल थीम, बैकग्राउंड पारदर्शिता और कॉम्पैक्ट या विस्तृत मोड में से चुनें।
• बैटरी कम होने पर ऑटो इको 60 Hz रिफ़्रेश लिमिटर अलर्ट।

पोस्ट-सेशन परफॉर्मेंस रिपोर्ट और PDF / JSON एक्सपोर्ट
• गेमप्ले के बाद अपने आप सेशन टेलीमेट्री सारांश रिकॉर्ड करें।
• पिंग स्थिरता, मेमोरी हेडरूम, थर्मल कंट्रोल और कुल सेशन स्कोर (0-100) देखें।
• सेशन रिपोर्ट को PDF या पोर्टेबल JSON फ़ाइल के रूप में एक्सपोर्ट और शेयर करें।

GFX गाइड और स्मार्ट AI परफॉर्मेंस कोच
• अपने डिवाइस के वास्तविक हार्डवेयर स्पेसिफिकेशन के अनुसार इन-गेम ग्राफ़िक्स प्रीसेट प्राप्त करें।
• इन-बिल्ट ऑन-डिवाइस स्मार्ट इंजन बिना इंटरनेट के तुरंत हार्डवेयर डायग्नोस्टिक्स और सेशन कोचिंग प्रदान करता है।
• अपनी स्वयं की Google AI Studio कुंजी (BYOK) के साथ Gemini 2.5 Flash / Flash-Lite क्लाउड विश्लेषण का वैकल्पिक समर्थन, ऑफ़लाइन होने पर ऑटो-फ़ॉलबैक के साथ।

गेम मोड और डू नॉट डिस्टर्ब कंट्रोल सेंटर
• गेम शुरू करने से पहले बैकग्राउंड मेमोरी कैश साफ़ करें और डू नॉट डिस्टर्ब के साथ मैच के दौरान नोटिफ़िकेशन साइलेंट करें।

रिफ्लेक्स ट्रेनर और ऐम ड्रिल
• रिएक्शन स्पीड और 12-टारगेट ब्लिट्ज़ ड्रिल के साथ अभ्यास करें और प्रोग्रेस चार्ट में अपना सुधार देखें।

स्मार्ट गेम लॉन्चर, प्राइवेसी और वैकल्पिक क्लाउड सिंक
• इंस्टॉल किए गए गेम्स की ऑटो-डिटेक्शन, कस्टम टैग्स, डिवाइस पर सुरक्षित लोकल डेटा प्रोसेसिंग, JSON बैकअप और वैकल्पिक Firebase Firestore क्लाउड बैकअप।"""
    ),
    (
        "id",
        "Indonesian",
        "PlayVitals: HUD & Info Game",
        "HUD performa gaming real-time, pengukur ping, pelatih refleks & pelatih AI.",
        """PlayVitals adalah monitor telemetri gaming, HUD melayang, dan pendamping performa yang dirancang untuk membantu gamer mobile memantau kondisi perangkat secara langsung, menganalisis stabilitas sesi, dan melatih kecepatan reaksi.

HUD GAMING MELAYANG REAL-TIME
• Pantau metrik perangkat di atas game apa pun dengan panel melayang yang dapat digeser.
• Lacak sisa RAM, latensi ping jaringan dengan grafik gelombang 2 menit, suhu baterai, dan refresh rate layar (Hz).
• Pilihan 5 tema visual dengan pengaturan transparansi serta mode ringkas atau diperluas.
• Pembatas Eco 60 Hz otomatis memberi peringatan saat baterai turun di bawah batas yang diatur.

LAPORAN SESI & EKSPOR PDF / JSON
• Catat ringkasan telemetri secara otomatis setelah selesai bermain.
• Tinjau skor stabilitas ping, ruang memori, kontrol suhu, dan skor keseluruhan (0-100).
• Lihat grafik tren RAM serta suhu, dan ekspor laporan ke format PDF atau file JSON.

PANDUAN GFX & PELATIH PERFORMA AI CERDAS
• Dapatkan rekomendasi preset grafis dalam game berdasarkan spesifikasi perangkat keras Anda.
• Mesin Cerdas bawaan di perangkat memberikan diagnostik offline instan, evaluasi sesi, dan saran refleks.
• Dukungan opsional untuk menggunakan kunci API pribadi (BYOK) Gemini 2.5 Flash / Flash-Lite dengan fallback otomatis ke mesin lokal saat offline.

MODE GAME & PUSAT KONTROL JANGAN GANGGU
• Bersihkan cache memori proses latar belakang sebelum bermain dan bisukan notifikasi otomatis dengan integrasi Jangan Ganggu.

PELATIH REFLEKS & BIDIKAN
• Pemanasan sebelum pertandingan kompetitif dengan latihan Kecepatan Reaksi dan Blitz 12 Target lengkap dengan grafik perkembangan.

PELUNCUR GAME CERDAS, PRIVASI & SINKRONISASI CLOUD OPSIONAL
• Deteksi otomatis game terinstal, tag kategori kustom, pemrosesan lokal yang mengutamakan privasi, cadangan JSON, dan sinkronisasi cloud Firebase Firestore opsional."""
    ),
    (
        "th",
        "Thai",
        "PlayVitals: HUD เกมและวัดค่าสด",
        "HUD ประสิทธิภาพการเล่นเกมแบบลอย วัดค่าปิง ฝึกปฏิกิริยา และโค้ชปรับแต่ง AI",
        """PlayVitals คือเครื่องมือติดตามข้อมูลการวัดประสิทธิภาพเกม โอเวอร์เลย์ HUD แบบลอย และผู้ช่วยปรับแต่งที่ออกแบบมาเพื่อช่วยให้เกมเมอร์มือถือตรวจสอบสถานะฮาร์ดแวร์แบบสด วิเคราะห์ความเสถียรหลังจบเซสชัน และฝึกความเร็วในการตอบสนอง

HUD เกมแบบลอยแบบเรียลไทม์
• ตรวจสอบตัวชี้วัดของอุปกรณ์ทับเกมใดก็ได้ด้วยแผงลอยที่ลากย้ายตำแหน่งได้
• ติดตาม RAM ว่าง ความหน่วงปิงเครือข่ายพร้อมกราฟคลื่นสด 2 นาที อุณหภูมิแบตเตอรี่ และอัตรารีเฟรชหน้าจอ (Hz)
• เลือกธีมสีได้ 5 สไตล์ พร้อมปรับความทึบแสงและสลับโหมดแบบย่อหรือแบบขยาย
• ตัวจำกัดอัตรารีเฟรช Eco 60 Hz อัตโนมัติเมื่อแบตเตอรี่ลดต่ำกว่าเกณฑ์ที่ตั้งไว้

รายงานประสิทธิภาพหลังเซสชัน & ส่งออก PDF / JSON
• บันทึกสรุปข้อมูลการวัดโดยอัตโนมัติหลังจบแต่ละเซสชัน
• ตรวจสอบคะแนนความเสถียรของปิง พื้นที่ว่างหน่วยความจำ การควบคุมความร้อน และคะแนนรวม (0-100)
• ดูกราฟแนวโน้มการใช้ RAM และอุณหภูมิย้อนหลัง พร้อมส่งออกรายงานเป็นไฟล์ PDF หรือ JSON

คู่มือกราฟิก GFX & โค้ชประสิทธิภาพ AI อัจฉริยะ
• รับคำแนะนำการตั้งค่ากราฟิกในเกมตามสเปกฮาร์ดแวร์จริงของอุปกรณ์คุณ
• เอนจินอัจฉริยะในเครื่องให้การวิเคราะห์แบบออฟไลน์ สรุปผลเซสชัน และคำแนะนำการฝึกปฏิกิริยาได้ทันที
• รองรับการใช้คีย์ส่วนตัว (BYOK) สำหรับ Gemini 2.5 Flash / Flash-Lite เป็นทางเลือก พร้อมระบบสลับกลับมาทำงานในเครื่องอัตโนมัติเมื่อออฟไลน์

โหมดเกม & ศูนย์ควบคุมห้ามรบกวน
• ล้างแคชหน่วยความจำของกระบวนการพื้นหลังก่อนเริ่มเกม และปิดเสียงการแจ้งเตือนอัตโนมัติด้วยโหมดห้ามรบกวน

ศูนย์ฝึกปฏิกิริยา & ความแม่นยำ
• อุ่นเครื่องก่อนลงแมตช์แข่งขันด้วยโหมดความเร็วปฏิกิริยาและเล็งด่วน 12 เป้าหมาย พร้อมกราฟแสดงความก้าวหน้า

ลอนเชอร์เกมอัจฉริยะ ความเป็นส่วนตัว & การซิงค์คลาวด์ทางเลือก
• ตรวจหาเกมที่ติดตั้งอัตโนมัติ จัดการแท็กหมวดหมู่ ประมวลผลข้อมูลในเครื่องเพื่อความเป็นส่วนตัว ส่งออกข้อมูลสำรอง JSON และเลือกสำรองข้อมูลบนคลาวด์ผ่าน Firebase Firestore ได้"""
    ),
    (
        "tr-TR",
        "Turkish",
        "PlayVitals: Oyun HUD & Analiz",
        "Gerçek zamanlı oyun performans HUD'u, ping ölçer, refleks eğiticisi ve AI koçu.",
        """PlayVitals, mobil oyuncuların donanım değerlerini canlı takip etmesi, oturum sonrası kararlılığı analiz etmesi ve tepki hızını geliştirmesi için tasarlanmış bir oyun telemetri monitörü, yüzen HUD ve performans yardımcısıdır.

GERÇEK ZAMANLI YÜZEN OYUN HUD'U
• Sürüklenebilir yüzen panel ile herhangi bir oyunun üzerinde canlı cihaz verilerini izleyin.
• Boş RAM, 2 dakikalık canlı dalga grafiğiyle ağ ping gecikmesi, pil sıcaklığı ve ekran yenileme hızını (Hz) takip edin.
• 5 görsel tema, ayarlanabilir arka plan opaklığı ve kompakt veya genişletilmiş görünüm modları.
• Pil seviyesi belirlediğiniz eşiğin altına düştüğünde Otomatik Eco 60 Hz yenileme sınırlayıcı uyarısı.

OTURUM SONRASI RAPORLAR & PDF / JSON DIŞA AKTARMA
• Oyun sonrasında oturum telemetri özetlerini otomatik olarak kaydedin.
• Ping kararlılığı, bellek payı, termal kontrol ve genel oturum puanlarını (0-100) inceleyin.
• Geçmiş RAM ve sıcaklık trend grafiklerini karşılaştırın; raporları PDF veya taşınabilir JSON dosyası olarak dışa aktarın.

GFX REHBERİ & AKILLI AI PERFORMANS KOÇU
• Cihazınızın gerçek donanım özelliklerine göre uyarlanmış oyun içi grafik ön ayarları (çözünürlük ölçeği, hedef FPS, gölgeler) alın.
• Yerleşik Cihaz İçi Akıllı Motor, çevrimdışı donanım teşhisi, oturum analizi ve refleks koçluğunu anında sunar.
• Kendi Google AI Studio anahtarınızla (BYOK) isteğe bağlı Gemini 2.5 Flash / Flash-Lite bulut analizi ve çevrimdışı durumda otomatik yerel motora geçiş desteği.

OYUN MODU & RAHATSIZ ETMEYİN MERKEZİ
• Oyuna girmeden önce arka plan bellek önbelleğini temizleyin ve Rahatsız Etmeyin entegrasyonu ile maç sırasında bildirimleri susturun.

REFLEKS EĞİTİCİSİ & NİŞAN ANTRENMANI
• Tepki Hızı ve 12 Hedef Blitz antrenmanlarıyla rekabetçi maçlardan önce ısının ve ilerleme grafiğiyle gelişiminizi izleyin.

AKILLI OYUN BAŞLATICI, GİZLİLİK & İSTEĞE BAĞLI BULUT YEDEKLEME
• Yüklü oyunları otomatik algılama, özel etiketler, cihaz içi gizlilik odaklı mimari, JSON yedekleme ve isteğe bağlı Firebase Firestore bulut senkronizasyonu."""
    ),
    (
        "pl-PL",
        "Polish",
        "PlayVitals: HUD Gry i Ping",
        "Pływający HUD wydajności w grach, pomiar pingu, trener refleksu i trener AI.",
        """PlayVitals to monitor telemetrii w grach, pływający panel HUD i asystent wydajności zaprojektowany, aby pomagać graczom mobilnym śledzić parametry sprzętowe na żywo, analizować stabilność sesji i trenować czas reakcji.

PŁYWAJĄCY HUD W CZASIE RZECZYWISTYM
• Monitoruj parametry urządzenia nad dowolną grą za pomocą przesuwanego panelu.
• Śledź wolną pamięć RAM, opóźnienie sieci (ping) z 2-minutowym wykresem falowym, temperaturę baterii oraz odświeżanie ekranu (Hz).
• Wybieraj spośród 5 motywów wizualnych z regulacją przezroczystości oraz trybem kompaktowym lub rozwiniętym.
• Automatyczny ogranicznik Eco 60 Hz ostrzega, gdy poziom baterii spadnie poniżej ustalonego progu.

RAPORTY PO SESJI I EKSPORT PDF / JSON
• Automatycznie zapisuj podsumowania telemetrii po każdej sesji gry.
• Sprawdzaj oceny stabilności pingu, zapasu pamięci, kontroli temperatury oraz wynik ogólny (0-100).
• Analizuj wykresy trendów RAM i temperatury oraz eksportuj raporty do plików PDF lub JSON.

PRZEWODNIK GFX I INTELIGENTNY TRENER AI
• Otrzymuj rekomendacje ustawień graficznych dopasowane do rzeczywistej specyfikacji Twojego urządzenia.
• Wbudowany lokalny silnik diagnostyczny działa w pełni offline, analizując sprzęt, sesje i refleks.
• Opcjonalna obsługa własnego klucza API (BYOK) Gemini 2.5 Flash / Flash-Lite z automatycznym powrotem do silnika lokalnego w trybie offline.

TRYB GRY I CENTRUM NIE PRZESZKADZAĆ
• Zwalniaj pamięć podręczną procesów w tle przed uruchomieniem gry i automatycznie wyciszaj powiadomienia dzięki integracji z trybem Nie przeszkadzać.

TRENER REFLEKSU I CELNOŚCI
• Rozgrzej się przed meczem rankingowym w trybach Szybkość reakcji oraz Blitz 12 celów z wykresem postępów.

BIBLIOTEKA GIER, PRYWATNOŚĆ I OPCJONALNA CHMURA
• Automatyczne wykrywanie zainstalowanych gier, własne tagi, lokalne przetwarzanie danych na urządzeniu, kopia zapasowa JSON oraz opcjonalna synchronizacja z Firebase Firestore."""
    ),
    (
        "nl-NL",
        "Dutch",
        "PlayVitals: Game-HUD & Stats",
        "Realtime gaming-HUD, pingmeter, sessierapporten, reflextrainer en AI-coach.",
        """PlayVitals is een gaming-telemetriemonitor, zwevende HUD en prestatie-assistent waarmee mobiele gamers live hardwarestatistieken kunnen volgen, sessiestabiliteit kunnen analyseren en hun reactiesnelheid kunnen trainen.

REALTIME ZWEVENDE GAMING-HUD
• Volg live apparaatmetingen boven elke game met een versleepbaar zwevend paneel.
• Bekijk vrije RAM, netwerkping met een live golfvorm van 2 minuten, batterijtemperatuur en schermverversingssnelheid (Hz).
• Kies uit 5 visuele thema's met instelbare dekking en een compacte of uitgebreide weergave.
• Automatische Eco 60 Hz-begrenzer waarschuwt wanneer de batterij onder je ingestelde drempel zakt.

SESSIERAPPORTEN & PDF-/JSON-EXPORT
• Leg na elke gamesessie automatisch een telemetrieoverzicht vast.
• Bekijk scores voor pingstabiliteit, geheugenruimte, thermische controle en de totaalscore (0-100).
• Vergelijk historische RAM- en temperatuurtrends en exporteer rapporten als PDF of JSON-bestand.

GFX-GIDS & SLIMME AI-PRESTATIECOACH
• Ontvang grafische instellingen op maat op basis van de werkelijke hardwarespecificaties van je toestel.
• De ingebouwde On-Device Smart Engine biedt direct offline hardwarediagnoses, sessie-analyses en reflexcoaching.
• Optionele ondersteuning voor je eigen Google AI Studio-sleutel (BYOK) met Gemini 2.5 Flash / Flash-Lite en automatische lokale terugval zonder internet.

GAMEMODUS & NIET STOREN-BEHEER
• Maak achtergrondgeheugencaches vrij vóór het starten en demp meldingen automatisch tijdens wedstrijden via Niet storen.

REFLEXTRAINER & RICHTDRILL
• Warm op voor competitieve potjes met Reactiesnelheid en 12-doelen Blitz inclusief voortgangsgrafiek.

GAMELAUNCHER, PRIVACY & OPTIONELE CLOUDSYNC
• Automatische gamedetectie, aangepaste tags, lokale gegevensverwerking op het toestel, JSON-back-up en optionele Firebase Firestore-cloudback-up."""
    ),
    (
        "sv-SE",
        "Swedish",
        "PlayVitals: Spel-HUD & Ping",
        "Realtids-HUD för spelprestanda, pingmätare, reflextränare och smart AI-coach.",
        """PlayVitals är en telemetrimonitor för spel, flytande HUD och prestandaassistent som hjälper mobilspelare att övervaka hårdvaruvärden i realtid, analysera sessionsstabilitet och träna sin reaktionssnabbhet.

FLYTANDE SPEL-HUD I REALTID
• Övervaka enhetsvärden ovanpå vilket spel som helst med en flyttbar panel.
• Följ ledigt RAM-minne, nätverksping med 2-minuters vågform, batteritemperatur och skärmens uppdateringsfrekvens (Hz).
• 5 visuella teman med justerbar opacitet samt kompakt eller expanderat läge.
• Automatisk Eco 60 Hz-begränsare när batteriet sjunker under din valda gräns.

SESSIONSRAPPORTER & PDF-/JSON-EXPORT
• Spara automatiska telemetrisammanfattningar efter varje spelsession.
• Granska poäng för pingstabilitet, minnesmarginal, temperaturkontroll och totalpoäng (0-100).
• Exportera och dela rapporter som PDF eller portabla JSON-filer.

GFX-GUIDE & SMART AI-PRESTANDACOACH
• Få rekommenderade grafikinställningar baserade på enhetens faktiska hårdvara.
• Inbyggd On-Device Smart Engine ger omedelbara diagnoser och sessionsanalyser helt offline.
• Valfritt stöd för egen API-nyckel (BYOK) till Gemini 2.5 Flash / Flash-Lite med automatisk lokal reservfunktion.

SPELLÄGE & STÖR EJ-KONTROLL
• Rensa bakgrundscache före spelstart och tysta aviseringar automatiskt med Stör ej.

REFLEXTRÄNARE & SIKTESÖVNING
• Värm upp med Reaktionshastighet och 12-måls Blitz och följ din utveckling i trenddiagrammet.

SPELBIBLIOTEK, INTEGRITET & VALFRI MOLNSYNK
• Automatisk spelidentifiering, egna taggar, lokal databehandling på enheten, JSON-säkerhetskopia och valfri molnsynkronisering via Firebase Firestore."""
    ),
    (
        "da-DK",
        "Danish",
        "PlayVitals: Spil-HUD & Ping",
        "Flydende spil-HUD i realtid, pingmåler, sessionsrapporter, reflekstræner & AI.",
        """PlayVitals er en telemetrimonitor til spil, flydende HUD og ydeevneassistent, der hjælper mobilspillere med at overvåge hardwaredata i realtid, analysere sessionsstabilitet og træne reaktionshastighed.

FLYDENDE SPIL-HUD I REALTID
• Overvåg enhedsmålinger oven på ethvert spil med et flytbart panel.
• Følg ledig RAM, netværksping med 2-minutters kurve, batteritemperatur og skærmens opdateringshastighed (Hz).
• 5 visuelle temaer med justerbar gennemsigtighed samt kompakt eller udvidet visning.
• Automatisk Eco 60 Hz-begrænser ved lavt batteriniveau.

SESSIONSRAPPORTER & PDF-/JSON-EKSPORT
• Gem automatisk telemetrioversigter efter hver spilsession.
• Se scorer for pingstabilitet, hukommelsesoverskud, temperaturkontrol og samlet score (0-100).
• Eksporter og del rapporter som PDF eller JSON-filer.

GFX-GUIDE & SMART AI-YDEEVNECOACH
• Få anbefalede grafikindstillinger tilpasset din enheds faktiske hardware.
• Indbygget On-Device Smart Engine leverer øjeblikkelige offline-diagnoser og sessionsanalyser.
• Valgfri understøttelse af egen API-nøgle (BYOK) til Gemini 2.5 Flash / Flash-Lite med automatisk lokal fallback.

SPILTILSTAND & FORSTYR IKKE
• Ryd baggrundscache før spilstart, og slå notifikationer fra automatisk via Forstyr ikke.

REFLEKSTRÆNER & SIGTEØVELSE
• Varm op med Reaktionshastighed og 12-måls Blitz, og følg din udvikling på fremskridtsgrafen.

SPILBIBLIOTEK, PRIVATLIV & VALGFRI CLOUDSYNK
• Automatisk spilregistrering, egne tags, lokal databehandling på enheden, JSON-backup og valgfri Firebase Firestore-cloudsynkronisering."""
    ),
    (
        "fi-FI",
        "Finnish",
        "PlayVitals: Peli-HUD & Ping",
        "Reaaliaikainen peli-HUD, ping-mittari, istuntoraportit, refleksitreeni & AI.",
        """PlayVitals on pelaamisen telemetriamonitori, kelluva HUD ja suorituskykykumppani, jonka avulla mobiilipelaajat voivat seurata laitteiston tilaa reaaliajassa, analysoida pelisessioiden vakautta ja harjoitella reaktionopeutta.

REAALIAIKAINEN KELLUVA PELI-HUD
• Seuraa laitteen mittausarvoja minkä tahansa pelin päällä siirrettävällä paneelilla.
• Näe vapaa RAM-muisti, verkon ping-viive ja 2 minuutin käyrä, akun lämpötila sekä näytön virkistystaajuus (Hz).
• 5 visuaalista teemaa, säädettävä läpinäkyvyys sekä kompakti tai laajennettu näkymä.
• Automaattinen Eco 60 Hz -rajoitin akun varauksen laskiessa asetetun rajan alle.

ISTUNTORAPORTIT & PDF-/JSON-VIENTI
• Tallenna automaattisesti suorituskykyyhteenveto jokaisen pelisession jälkeen.
• Tarkastele ping-vakauden, muistivaran ja lämmönhallinnan pisteitä sekä kokonaisarvosanaa (0-100).
• Vie ja jaa raportit PDF-muodossa tai JSON-tiedostoina.

GFX-OPAS & ÄLYKÄS AI-SUORITUSKYKYVALMENTAJA
• Saat laitteesi todelliseen kokoonpanoon perustuvat grafiikkasuositukset.
• Sisäänrakennettu On-Device Smart Engine tarjoaa välittömät offline-diagnoosit ja istuntoanalyysit.
• Valinnainen oman API-avaimen (BYOK) tuki Gemini 2.5 Flash / Flash-Lite -pilvianalyysille automaattisella paikallisella varajärjestelmällä.

PELITILA & ÄLÄ HÄIRITSE -KESKUS
• Vapauta taustaprosessien välimuistia ennen pelin käynnistystä ja hiljennä ilmoitukset Älä häiritse -tilalla.

REFLEKSITREENI & TÄHTÄYSHARJOITUS
• Lämmittele ennen kilpailullisia otteluita Reaktionopeus- ja 12 kohteen Blitz-harjoituksilla ja seuraa kehitystäsi käyrältä.

PELIKIRJASTO, TIETOSUOJA & VALINNAINEN PILVISYNKRONOINTI
• Asennettujen pelien automaattinen tunnistus, omat tunnisteet, paikallinen tietojenkäsittely, JSON-varmuuskopiointi ja valinnainen Firebase Firestore -pilvisynkronointi."""
    ),
    (
        "nb-NO",
        "Norwegian",
        "PlayVitals: Spill-HUD & Målere",
        "Flytende spill-HUD i sanntid, pingmåler, øktrapporter, reflekstrener & AI-coach.",
        """PlayVitals er en telemetrimonitor for spill, flytende HUD og ytelsesassistent utviklet for å hjelpe mobilspillere med å overvåke maskinvareverdier i sanntid, analysere øktstabilitet og trene reaksjonshastighet.

FLYTENDE SPILL-HUD I SANNTID
• Overvåk enhetsmålinger over ethvert spill med et flyttbart panel.
• Følg ledig RAM, nettverksping med 2-minutters bølgeform, batteritemperatur og skjermens oppdateringsfrekvens (Hz).
• 5 visuelle temaer med justerbar gjennomsiktighet samt kompakt eller utvidet visning.
• Automatisk Eco 60 Hz-begrenser når batteriet faller under valgt grense.

ØKTRAPPORTER & PDF-/JSON-EKSPORT
• Loggfør automatiske telemetrisammendrag etter hver spilløkt.
• Se poeng for pingstabilitet, minnemargin, temperaturkontroll og totalscore (0-100).
• Eksporter og del rapporter som PDF eller JSON-filer.

GFX-GUIDE & SMART AI-YTELSESCOACH
• Få anbefalte grafikkinntillinger tilpasset enhetens faktiske maskinvare.
• Innebygd On-Device Smart Engine gir umiddelbare offline-diagnoser og øktanalyser.
• Valgfri støtte for egen API-nøkkel (BYOK) til Gemini 2.5 Flash / Flash-Lite med automatisk lokal reservefunksjon.

SPILLMODUS & IKKE FORSTYRR
• Frigjør hurtigbuffer i bakgrunnen før spillstart og demp varsler automatisk med Ikke forstyrr.

REFLEKSTRENER & SIKTEØVELSE
• Varm opp med Reaksjonshastighet og 12-måls Blitz og følg fremgangen din i trendgrafen.

SPILLBIBLIOTEK, PERSONVERN & VALGFRI SKYSYNK
• Automatisk spillgjenkjenning, egne tagger, lokal databehandling på enheten, JSON-sikkerhetskopi og valgfri Firebase Firestore-skysynkronisering."""
    ),
    (
        "hu-HU",
        "Hungarian",
        "PlayVitals: Játék HUD & Adatok",
        "Valós idejű játék HUD, pingmérő, munkamenet-jelentések, reflextréner és AI.",
        """A PlayVitals egy játéktelemetria-monitor, lebegő HUD és teljesítménysegéd, amely segít a mobiljátékosoknak élőben követni a hardveres értékeket, elemezni a játékmenetek stabilitását és fejleszteni a reakcióidőt.

VALÓS IDEJŰ LEBEGŐ JÁTÉK HUD
• Kövesd az eszköz adatait bármely játék felett egy szabadon mozgatható lebegő panellel.
• Figyeld a szabad RAM-ot, a hálózati pinget 2 perces élő hullámgörbével, az akkumulátor hőmérsékletét és a képfrissítést (Hz).
• 5 vizuális téma állítható átlátszósággal, kompakt vagy részletes nézettel.
• Automatikus Eco 60 Hz korlátozó figyelmeztetés alacsony töltöttségnél.

MUNKAMENET-JELENTÉSEK ÉS PDF / JSON EXPORTÁLÁS
• Automatikus telemetriai összefoglalók mentése minden játék után.
• Ping-stabilitás, memóriatartalék, hőmérséklet-szabályozás és összpontszám (0-100) értékelése.
• Jelentések exportálása és megosztása PDF vagy hordozható JSON formátumban.

GFX ÚTMUTATÓ ÉS INTELLIGENS AI TELJESÍTMÉNYEDZŐ
• A készülék valós hardveradataira szabott játékbeli grafikai javaslatok.
• A beépített eszközoldali intelligens motor azonnal, offline kínál hardverdiagnosztikát és munkamenet-elemzést.
• Opcionális saját API-kulcs (BYOK) támogatás a Gemini 2.5 Flash / Flash-Lite felhőelemzéshez, automatikus helyi visszaállással offline állapotban.

JÁTÉKMÓD ÉS NE ZAVARJANAK VEZÉRLŐ
• Háttérfolyamatok memóriájának felszabadítása indítás előtt és az értesítések automatikus némítása a Ne zavarjanak móddal.

REFLEXTRÉNER ÉS CÉLZÁSI GYAKORLAT
• Melegíts be a Reakciósebesség és a 12 célpontos Blitz gyakorlatokkal, és kövesd a fejlődésedet grafikonon.

JÁTÉKKÖNYVTÁR, ADATVÉDELEM ÉS OPCIONÁLIS FELHŐ
• Telepített játékok automatikus felismerése, egyéni címkék, helyi adatfeldolgozás, JSON biztonsági mentés és opcionális Firebase Firestore szinkronizálás."""
    ),
    (
        "ro",
        "Romanian",
        "PlayVitals: HUD Jocuri & Ping",
        "HUD flotant de performanță în jocuri, ping live, antrenor reflexe și coach AI.",
        """PlayVitals este un monitor de telemetrie pentru jocuri, HUD flotant și asistent de performanță conceput pentru a ajuta jucătorii pe mobil să urmărească parametrii hardware în timp real, să analizeze stabilitatea sesiunilor și să își antreneze viteza de reacție.

HUD FLOTANT ÎN TIMP REAL
• Monitorizează parametrii dispozitivului peste orice joc printr-un panou flotant glisabil.
• Urmărește memoria RAM liberă, latența rețelei (ping) cu grafic live pe 2 minute, temperatura bateriei și rata de reîmprospătare (Hz).
• 5 teme vizuale personalizabile cu opacitate reglabilă și mod compact sau extins.
• Limitator Eco automat la 60 Hz când bateria scade sub pragul setat.

RAPOARTE DE SESIUNE & EXPORT PDF / JSON
• Înregistrează automat rezumate de telemetrie după fiecare sesiune de joc.
• Verifică scorurile pentru stabilitatea ping-ului, rezerva de memorie, controlul termic și scorul general (0-100).
• Exportează și distribuie rapoarte detaliate în format PDF sau fișiere JSON.

GHID GFX & ANTRENOR AI DE PERFORMANȚĂ
• Primește recomandări de setări grafice adaptate specificațiilor reale ale dispozitivului tău.
• Motorul inteligent local oferă instantaneu diagnosticare offline, analiza sesiunilor și sfaturi pentru reflexe.
• Suport opțional pentru propria cheie API (BYOK) Gemini 2.5 Flash / Flash-Lite cu revenire automată la motorul local când ești offline.

MOD JOC & CENTRU NU DERANJAȚI
• Eliberează memoria cache a proceselor din fundal înainte de lansare și dezactivează sunetul notificărilor prin modul Nu deranjați.

ANTRENOR DE REFLEXE & ȚINTIRE
• Încălzește-te înainte de meciurile competitive cu exercițiile Viteză de reacție și Blitz 12 ținte cu grafic de evoluție.

LANSATOR DE JOCURI, CONFIDENȚIALITATE & CLOUD OPȚIONAL
• Detectare automată a jocurilor instalate, etichete personalizate, procesare locală pe dispozitiv, backup JSON și sincronizare opțională în cloud prin Firebase Firestore."""
    ),
    (
        "cs-CZ",
        "Czech",
        "PlayVitals: Herní HUD a Výkon",
        "Plovoucí herní HUD v reálném čase, měřič pingu, trenér reflexů a chytrý AI kouč.",
        """PlayVitals je monitor herní telemetrie, plovoucí HUD a asistent výkonu navržený tak, aby мобиálním hráčům pomáhal sledovat živé parametry hardwaru, analyzovat stabilitu herních relací a trénovat rychlost reakce.

PLOVOUCÍ HERNÍ HUD V REÁLNÉM ČASE
• Sledujte metriky zařízení nad jakoukoli hrou pomocí přesouvatelného plovoucího panelu.
• Kontrolujte volnou paměť RAM, odezvu sítě (ping) s 2minutovým živým grafem, teplotu baterie a obnovovací frekvenci obrazovky (Hz).
• Vyberte si z 5 vizuálních motivů s nastavitelnou průhledností a kompaktním či rozšířeným režimem.
• Automatický Eco omezovač na 60 Hz při poklesu baterie pod nastavenou hranici.

ZPRÁVY O RELACÍCH A EXPORT DO PDF / JSON
• Automaticky zaznamenávejte souhrny telemetrie po každém hraní.
• Prohlížejte skóre stability pingu, rezervy paměti, řízení teploty a celkové hodnocení (0-100).
• Exportujte a sdílejte přehledné PDF zprávy nebo přenosné soubory JSON.

PRŮVODCE GFX A CHYTRÝ AI KOUČ VÝKONU
• Získejte doporučené grafické předvolby přizpůsobené skutečným parametrům vašeho zařízení.
• Vestavěný lokální chytrý engine poskytuje okamžitou offline diagnostiku hardwaru, rozbor relací a trénink reflexů.
• Volitelná podpora vlastního klíče (BYOK) pro cloudovou analýzu Gemini 2.5 Flash / Flash-Lite s automatickým přepnutím na lokální engine v režimu offline.

HERNÍ REŽIM A CENTRUM NERUŠIT
• Uvolněte mezipaměť procesů na pozadí před spuštěním hry a automaticky ztište oznámení pomocí režimu Nerušit.

TRENÉR REFLEXŮ A PŘESNOSTI
• Rozcvičte se před hodnocenými zápasy v režimech Rychlost reakce a Blitz na 12 cílů s grafem postupu.

KNIHOVNA HER, SOUKROMÍ A VOLITELNÝ CLOUD
• Automatická detekce nainstalovaných her, vlastní štítky, lokální zpracování dat v zařízení, JSON záloha a volitelná cloudová synchronizace přes Firebase Firestore."""
    ),
    (
        "el-GR",
        "Greek",
        "PlayVitals: HUD Παιχνιδιών",
        "Πλωτό HUD απόδοσης παιχνιδιών, μέτρηση ping, προπονητής αντανακλαστικών & AI.",
        """Το PlayVitals είναι ένα εργαλείο τηλεμετρίας παιχνιδιών, πλωτό HUD και βοηθός απόδοσης σχεδιασμένο για να βοηθά τους παίκτες κινητών να παρακολουθούν ζωντανά τις μετρήσεις υλικού, να αναλύουν τη σταθερότητα των συνεδριών και να εξασκούν την ταχύτητα αντίδρασής τους.

ΠΛΩΤΟ HUD ΠΑΙΧΝΙΔΙΩΝ ΣΕ ΠΡΑΓΜΑΤΙΚΟ ΧΡΟΝΟ
• Παρακολουθήστε τις μετρήσεις της συσκευής πάνω από οποιοδήποτε παιχνίδι με ένα μετακινούμενο πλωτό πλαίσιο.
• Δείτε την ελεύθερη μνήμη RAM, την καθυστέρηση δικτύου (ping) με ζωντανό γράφημα 2 λεπτών, τη θερμοκρασία μπαταρίας και τον ρυθμό ανανέωσης οθόνης (Hz).
• 5 οπτικά θέματα με ρυθμιζόμενη αδιαφάνεια και συμπαγή ή εκτεταμένη προβολή.
• Αυτόματος περιοριστής Eco 60 Hz όταν η μπαταρία πέφτει κάτω από το όριο που έχετε ορίσει.

ΑΝΑΦΟΡΕΣ ΣΥΝΕΔΡΙΩΝ & ΕΞΑΓΩΓΗ PDF / JSON
• Αυτόματη καταγραφή συνόψεων τηλεμετρίας μετά από κάθε συνεδρία παιχνιδιού.
• Αξιολόγηση σταθερότητας ping, περιθωρίου μνήμης, θερμικού ελέγχου και συνολικής βαθμολογίας (0-100).
• Εξαγωγή και κοινοποίηση αναφορών σε μορφή PDF ή αρχεία JSON.

ΟΔΗΓΟΣ ΓΡΑΦΙΚΩΝ GFX & ΕΞΥΠΝΟΣ ΠΡΟΠΟΝΗΤΗΣ AI
• Προτάσεις ρυθμίσεων γραφικών προσαρμοσμένες στις πραγματικές προδιαγραφές της συσκευής σας.
• Ενσωματωμένη τοπική έξυπνη μηχανή για άμεση διάγνωση εκτός σύνδεσης και ανάλυση συνεδριών.
• Προαιρετική υποστήριξη προσωπικού κλειδιού (BYOK) για Gemini 2.5 Flash / Flash-Lite με αυτόματη εναλλαγή στην τοπική μηχανή όταν είστε εκτός σύνδεσης.

ΛΕΙΤΟΥΡΓΙΑ ΠΑΙΧΝΙΔΙΟΥ & ΜΗΝ ΕΝΟΧΛΕΙΤΕ
• Απελευθερώστε τη μνήμη cache διεργασιών παρασκηνίου πριν από την εκκίνηση και θέστε σε σίγαση τις ειδοποιήσεις με τη λειτουργία Μην ενοχλείτε.

ΠΡΟΠΟΝΗΤΗΣ ΑΝΤΑΝΑΚΛΑΣΤΙΚΩΝ & ΣΚΟΠΕΥΣΗΣ
• Προθερμανθείτε με τις ασκήσεις Ταχύτητα αντίδρασης και Blitz 12 στόχων με διάγραμμα προόδου.

ΒΙΒΛΙΟΘΗΚΗ ΠΑΙΧΝΙΔΙΩΝ, ΑΠΟΡΡΗΤΟ & ΠΡΟΑΙΡΕΤΙΚΟ CLOUD
• Αυτόματος εντοπισμός εγκατεστημένων παιχνιδιών, προσαρμοσμένες ετικέτες, τοπική επεξεργασία δεδομένων, αντίγραφο ασφαλείας JSON και προαιρετικός συγχρονισμός Firebase Firestore."""
    ),
    (
        "he-IL",
        "Hebrew",
        "PlayVitals: HUD וניטור משחקים",
        "תצוגת HUD צפה בזמן אמת, מד פינג, דוחות ביצועים, מאמן רפלקסים ומאמן AI חכם.",
        """PlayVitals הוא מוניטור טלמטריה למשחקים, תצוגת HUD צפה ועוזר ביצועים שנועד לעזור לגיימרים בנייד לעקוב אחר מדדי החומרה בזמן אמת, לנתח את יציבות סשן המשחק ולאמן את מהירות התגובה.

תצוגת HUD צפה בזמן אמת
• עקבו אחר מדדי המכשיר מעל כל משחק באמצעות חלונית צפה הניתנת לגרירה.
• צפו בזיכרון RAM פנוי, השהיית רשת (Ping) כולל גרף גל חי של 2 דקות, טמפרטורת סוללה וקצב רענון מסך (Hz).
• בחרו מתוך 5 ערכות נושא חזותיות עם שליטה בשקיפות ומצב ממוזער או מורחב.
• מגביל Eco 60 Hz אוטומטי המתריע כאשר הסוללה יורדת מתחת לסף שהוגדר.

דוחות ביצועים לאחר משחק וייצוא PDF / JSON
• תיעוד אוטומטי של סיכומי טלמטריה בסיום כל סשן משחק.
• בדיקת ציוני יציבות פינג, מרווח זיכרון, בקרה תרמית וציון כולל (0-100).
• ייצוא ושיתוף דוחות ביצועים כקובצי PDF או JSON.

מדריך גרפיקה GFX ומאמן ביצועים חכם (AI)
• קבלו המלצות להגדרות גרפיקה מותאמות למפרט החומרה האמיתי של המכשיר שלכם.
• מנוע חכם מובנה במכשיר מספק אבחון חומרה וניתוח משחקים באופן מיידי וללא צורך בחיבור לאינטרנט.
• תמיכה אופציונלית במפתח אישי (BYOK) עבור Gemini 2.5 Flash / Flash-Lite עם חזרה אוטומטית למנוע המקומי במצב לא מקוון.

מצב משחק ומרכז בקרה 'נא לא להפריע'
• ניקוי מטמון זיכרון של תהליכי רקע לפני הפעלת משחק והשתקת התראות אוטומטית באמצעות מצב 'נא לא להפריע'.

מאמן רפלקסים ודיוק
• התחממו לפני משחקים תחרותיים עם תרגילי מהירות תגובה ובליץ 12 מטרות כולל גרף מגמת שיפור.

משגר משחקים חכם, פרטיות וגיבוי ענן אופציונלי
• זיהוי אוטומטי של משחקים מותקנים, תגיות מותאמות אישית, עיבוד מקומי השומר על פרטיותכם, גיבוי JSON וסנכרון ענן אופציונלי באמצעות Firebase Firestore."""
    ),
    (
        "ms-MY",
        "Malay",
        "PlayVitals: HUD & Prestasi",
        "HUD prestasi permainan masa nyata, meter ping, pelatih refleks & jurulatih AI.",
        """PlayVitals ialah pemantau telemetri permainan, HUD terapung dan pembantu prestasi yang direka untuk membantu pemain mudah alih memantau status perkakasan secara langsung, menganalisis kestabilan sesi dan melatih kelajuan tindak balas.

HUD PERMAINAN TERAPUNG MASA NYATA
• Pantau metrik peranti di atas mana-mana permainan dengan panel terapung boleh seret.
• Jejaki RAM bebas, kependaman ping rangkaian dengan graf gelombang 2 minit, suhu bateri dan kadar segar semula skrin (Hz).
• Pilihan 5 tema visual dengan pelarasan kelegapan serta mod padat atau dikembangkan.
• Penghad Eco 60 Hz automatik memberi amaran apabila bateri turun di bawah ambang tetapan anda.

LAPORAN SELEPAS SESI & EKSPORT PDF / JSON
• Rekod ringkasan telemetri secara automatik selepas setiap sesi permainan.
• Semak skor kestabilan ping, ruang memori, kawalan haba dan skor keseluruhan (0-100).
• Eksport dan kongsi laporan prestasi dalam format PDF atau fail JSON.

PANDUAN GFX & JURULATIH PRESTASI AI PINTAR
• Dapatkan cadangan praset grafik dalam permainan berdasarkan spesifikasi perkakasan sebenar peranti anda.
• Enjin Pintar Dalam Peranti memberikan diagnostik luar talian serta-merta, analisis sesi dan bimbingan refleks.
• Sokongan pilihan untuk kunci API peribadi (BYOK) Gemini 2.5 Flash / Flash-Lite dengan pengunduran automatik ke enjin tempatan apabila luar talian.

MOD PERMAINAN & KAWALAN JANGAN GANGGU
• Kosongkan cache memori proses latar belakang sebelum melancarkan permainan dan senyapkan pemberitahuan secara automatik melalui Jangan Ganggu.

PELATIH REFLEKS & SASARAN
• Panaskan badan sebelum perlawanan kompetitif dengan latihan Kelajuan Reaksi dan Blitz 12 Sasaran lengkap dengan carta kemajuan.

PELANCAR PERMAINAN, PRIVASI & AWAN PILIHAN
• Pengesanan automatik permainan dipasang, tag tersuai, pemprosesan tempatan pada peranti, sandaran JSON dan penyegerakan awan Firebase Firestore pilihan."""
    ),
    (
        "uk",
        "Ukrainian",
        "PlayVitals: Ігровий HUD і Пінг",
        "Плаваючий ігровий HUD у реальному часі, вимірювач пінгу, тренажер реакції та ШІ.",
        """PlayVitals — це монітор ігрової телеметрії, плаваючий HUD та помічник із продуктивності, створений для відстеження показників пристрою в реальному часі, аналізу стабільності сесій та тренування швидкості реакції.

ПЛАВАЮЧИЙ ІГРОВИЙ HUD У РЕАЛЬНОМУ ЧАСІ
• Контролюйте показники системи поверх будь-якої гри за допомогою рухомої панелі.
• Відстежуйте вільну ОЗП (RAM), мережеву затримку (пінг) із графіком хвилі за 2 хвилини, температуру батареї та частоту оновлення екрана (Гц).
• 5 візуальних тем оформлення, налаштування прозорості, компактний і розгорнутий режими.
• Автоматичний еко-обмежувач 60 Гц при зниженні заряду батареї нижче заданого порогу.

ЗВІТИ ПІСЛЯ СЕСІЙ ТА ЕКСПОРТ У PDF / JSON
• Автоматичне збереження підсумків телеметрії після кожної ігрової сесії.
• Оцінка стабільності пінгу, запасу пам’яті, термоконтролю та загальний бал сесії (0–100).
• Графіки трендів ОЗП і температури, а також експорт звітів у формати PDF або JSON.

ГІД ІЗ ГРАФІКИ (GFX) ТА РОЗУМНИЙ ШІ-ТРЕНЕР
• Рекомендації щодо налаштувань графіки (масштаб роздільної здатності, цільовий FPS, тіні) на основі реальних характеристик вашого пристрою.
• Вбудований локальний розумний рушій миттєво виконує діагностику обладнання та аналіз сесій без інтернету.
• Опціональна підтримка власного ключа (BYOK) Gemini 2.5 Flash / Flash-Lite з автоматичним перемиканням на локальний рушій офлайн.

ІГРОВИЙ РЕЖИМ І «НЕ ТУРБУВАТИ»
• Очищення фонового кешу пам’яті перед запуском ігор та автоматичне вимкнення звуку сповіщень у режимі «Не турбувати».

ТРЕНАЖЕР РЕАКЦІЇ ТА ВЛУЧНОСТІ
• Розминайтеся перед рейтинговими матчами у вправах «Швидкість реакції» та «Бліц по 12 цілях» із графіком прогресу.

ІГРОВИЙ ЛАУНЧЕР, ПРИВАТНІСТЬ І ХМАРА
• Автовизначення встановлених ігор, власні теги, локальна обробка даних на пристрої, резервне копіювання у JSON та опціональна синхронізація з Firebase Firestore."""
    ),
]

PROHIBITED_WORDS = re.compile(r"\b(free|100%\s*free|best|#1|top|new)\b", re.IGNORECASE)


def validate_and_write():
    for code, lang, title, short_desc, full_desc in STORE_LISTINGS:
        if len(title) > 30:
            raise ValueError(f"[{code}] Title too long ({len(title)} > 30): {title}")
        if len(short_desc) > 80:
            raise ValueError(f"[{code}] Short desc too long ({len(short_desc)} > 80): {short_desc}")
        if len(full_desc) > 4000:
            raise ValueError(f"[{code}] Full desc too long ({len(full_desc)} > 4000)")
        if PROHIBITED_WORDS.search(title):
            raise ValueError(f"[{code}] Prohibited buzzword in title: {title}")

    with open("store_listing.csv", "w", encoding="utf-8", newline="") as f:
        writer = csv.writer(f, quoting=csv.QUOTE_ALL, lineterminator="\n")
        writer.writerow(["Language Code", "Language", "App Title", "Short Description", "Full Description"])
        for row in STORE_LISTINGS:
            writer.writerow(row)
    print(f"Successfully generated store_listing.csv for {len(STORE_LISTINGS)} locales.")


if __name__ == "__main__":
    validate_and_write()
