# -*- coding: utf-8 -*-
import csv
import re

# Localized Google Play Store listing data for PlayVitals v1.8.0 across all 32 Google Play locales
# Policy Compliance & ASO Rules:
# - App Title <= 30 characters with concise no-ads message (no emojis, no ALL CAPS, no buzzwords like Free/Best/#1/Top/New)
# - Short Description <= 80 characters
# - Full Description <= 4000 characters

STORE_LISTINGS = [
    (
        "en-US",
        "English (United States)",
        "PlayVitals: No-Ads Gaming HUD",
        "No-ads gaming HUD, live FPS, frame-pacing bar, touch lab, crosshair & reflex.",
        """PlayVitals is an ad-free gaming telemetry monitor, floating HUD, FPS crosshair overlay, and aim training lab built to help mobile and Android TV players monitor hardware vitals, review session stability, and sharpen reaction speed.

LIVE FPS COUNTER & FRAME-PACING JANK METER
• Track real-time Choreographer frame times, live FPS readout, and color-coded frame-pacing stability bar to detect micro-stutters and drops.
• Monitor P95 frame times and jank percentage (Smooth, Minor Jank, Stutter) to evaluate gaming performance objectively.

FLOATING GAMING HUD & QUICK-CONTROLS DRAWER
• Monitor live RAM headroom, network ping latency with a 2-minute waveform, battery temperature, and screen refresh rate (Hz) over any game.
• Expand the built-in Quick-Controls Drawer mid-match for a Round Stopwatch Timer, Crosshair toggle, Do Not Disturb switch, Memory Trim, and Break Timer.
• Choose from 5 visual themes (Cyberpunk Neon, Minimal Dark, Velvet Purple, Glass Cyan, Amber Overdrive) with adjustable opacity and Auto Eco 60 Hz alerts.

TOUCH POLLING-RATE & DEADZONE HARDWARE TESTER
• Test true sub-frame touch digitizer polling Hz (60Hz / 120Hz / 240Hz+ Pro), sample interval (ms), and edge deadzone coverage with interactive swipe lab.
• Trace touch paths to check digitizer responsiveness and ensure 4-edge margin accuracy across high-refresh displays.

CUSTOM FPS CROSSHAIR & PER-GAME PROFILES
• Overlay a precision FPS reticle with 6 styles, custom color, size, and opacity.
• Save automatic per-game crosshair presets so your preferred reticle activates as soon as you launch a match.

QUICK SETTINGS TILE, HOME WIDGET & SHORTCUTS
• Start or stop your floating HUD straight from the Android Quick Settings tile, resizable Home Screen Widget, or dynamic favorite game launcher shortcuts.
• Enable the optional HUD Break Reminder timer to pace long sessions comfortably.

4-MODE REFLEX, AIM & TRACKING LAB + AUDIO CUE
• Warm up with Reaction Speed, 12-Target Blitz, 30s Gridshot, and 20s Target Tracking drills.
• Train reaction discipline with Audio Cue Mode using generated confirmation tones without microphone access.
• Export shareable PNG scorecards and review accuracy or millisecond progress charts.

WEEKLY GOALS, BADGES & RECAP PNG CARD
• Set weekly playtime targets, earn 8 progression badges, and share a generated Weekly Recap PNG card.

CROSS-GAME SENSITIVITY & CM/360 CONVERTER
• Convert mouse/touch sensitivity and eDPI across popular shooters with exact cm/360 calculations.

GFX GUIDE, REPORTS, ANDROID TV & PRIVACY
• Hardware-aware GFX presets plus On-Device Smart Coach (and optional user-provided Gemini BYOK analysis).
• Auto-log session stability scores (0-100), export PDF or JSON reports, browse comfortably on Android TV, and keep data local by default with optional Google Sign-In and Firebase Firestore sync."""
    ),
    (
        "es-419",
        "Spanish (Latin America)",
        "PlayVitals: HUD Sin Anuncios",
        "HUD sin anuncios, FPS en vivo, ritmo de fotogramas, prueba táctil y reflejos.",
        """PlayVitals es un monitor de telemetría para juegos sin anuncios, HUD flotante, mira FPS y laboratorio de reflejos para seguir el rendimiento en tiempo real, analizar partidas y mejorar tu precisión en Android y Android TV.

MEDIDOR DE FPS EN VIVO Y RITMO DE FOTOGRAMAS
• Registra tiempos de fotograma con Choreographer, lectura de FPS en vivo y barra de estabilidad de ritmo de fotogramas por colores.
• Consulta percentil P95 y porcentaje de tirones (Fluido, Leve, Tirones) para evaluar la estabilidad objetivamente.

HUD FLOTANTE Y CAJÓN DE CONTROLES RÁPIDOS
• Supervisa RAM libre, latencia ping con gráfico de 2 minutos, temperatura de batería y tasa de refresco (Hz) sobre cualquier juego.
• Despliega el cajón de controles en partida con cronómetro de ronda, mira FPS, No Molestar, limpieza de caché y temporizador de descanso.
• Elige entre 5 temas visuales con opacidad ajustable y alerta Eco 60 Hz.

PROBADOR DE MUESTREO TÁCTIL Y ZONA MUERTA
• Mide la tasa de sondeo táctil real (60Hz / 120Hz / 240Hz+ Pro), intervalo (ms) y cobertura de bordes con el panel interactivo.
• Traza trayectorias para verificar la respuesta del digitalizador en pantallas de alta frecuencia.

MIRA FPS PERSONALIZABLE POR JUEGO
• Activa una retícula de precisión con 6 estilos, color, tamaño y opacidad ajustables, además de perfiles automáticos para cada juego.

ACCESO RÁPIDO, WIDGET Y RECORDATORIO DE PAUSA
• Inicia el HUD desde el mosaico de Ajustes Rápidos, widget de inicio o accesos directos dinámicos de tus juegos favoritos.

ENTRENAMIENTO DE 4 MODOS Y SEÑAL DE AUDIO
• Practica Velocidad de Reacción, Blitz de 12 objetivos, Gridshot 30s y Seguimiento 20s con modo de señal sonora sin usar micrófono.
• Exporta tarjetas PNG con tus puntuaciones y sigue tu progreso en gráfico.

METAS SEMANALES, INSIGNIAS Y CONVERSOR CM/360
• Define objetivos semanales, desbloquea 8 insignias, comparte tu tarjeta de resumen semanal PNG y convierte sensibilidad y cm/360 entre juegos.

GUÍA GFX, REPORTES PDF/JSON Y PRIVACIDAD LOCAL
• Ajustes GFX según tu hardware, entrenador inteligente local (con BYOK opcional de Gemini), exportación PDF/JSON, soporte Android TV y sincronización opcional con Firebase Firestore."""
    ),
    (
        "es-ES",
        "Spanish (Spain)",
        "PlayVitals: HUD Sin Anuncios",
        "HUD gaming sin anuncios, FPS en vivo, ritmo de cuadros, prueba táctil y mira.",
        """PlayVitals es un monitor de telemetría sin anuncios, HUD flotante, mira FPS y centro de entrenamiento diseñado para controlar tu hardware en tiempo real, analizar sesiones y mejorar tu tiempo de reacción en móvil y Android TV.

CONTADOR DE FPS EN VIVO Y RITMO DE CUADROS
• Mide tiempos exactos de fotograma con Choreographer, lectura de FPS en directo y barra de ritmo de cuadros con código de colores.
• Analiza tiempos P95 y porcentaje de tirones (Fluido, Microtirones, Inestable) para evaluar la estabilidad de cada partida.

HUD FLOTANTE Y PANEL DE CONTROLES RÁPIDOS
• Controla memoria RAM libre, latencia ping con onda de 2 minutos, temperatura de batería y frecuencia (Hz) sobre cualquier juego.
• Abre el panel desplegable rápido en plena partida para usar el cronómetro de ronda, alternar la mira FPS, activar No Molestar, liberar caché y pausar.
• 5 temas visuales, opacidad regulable y aviso automático Eco 60 Hz.

PROBADOR DE SONDEO TÁCTIL Y ZONAS MUERTAS
• Comprueba la frecuencia de sondeo táctil (60Hz / 120Hz / 240Hz+ Pro), latencia de muestreo (ms) y cobertura en los 4 bordes.
• Panel interactivo para revisar la precisión del digitalizador en pantallas de alta tasa de refresco.

MIRA FPS Y PERFILES POR JUEGO
• Retícula de precisión con 6 estilos, color, tamaño y opacidad configurables, con guardado automático por título.

MOSAICO RÁPIDO, WIDGET Y ACCESOS DIRECTOS
• Activa el HUD al instante desde Ajustes Rápidos, widget en pantalla o accesos directos a tus juegos favoritos, con recordatorio de descanso opcional.

ENTRENADOR DE 4 MODOS Y AVISO SONORO
• Entrena con Velocidad de Reacción, Blitz 12 objetivos, Gridshot 30s y Seguimiento 20s, además de señales sonoras locales sin micrófono.
• Comparte tarjetas PNG de resultados y consulta tus curvas de mejora.

METAS SEMANALES, INSIGNIAS Y SENSIBILIDAD
• Fija metas semanales, consigue 8 insignias, comparte tu resumen semanal en PNG y convierte sensibilidad y cm/360 entre títulos.

GUÍA GFX, INFORMES PDF/JSON Y PRIVACIDAD
• Recomendaciones GFX locales, asesor inteligente integrado (y BYOK opcional con Gemini), exportación PDF/JSON, Android TV y copia opcional en Firebase Firestore."""
    ),
    (
        "pt-BR",
        "Portuguese (Brazil)",
        "PlayVitals: HUD Sem Anúncios",
        "HUD gamer sem anúncios, FPS ao vivo, ritmo de quadros, teste de toque e mira.",
        """PlayVitals é um monitor de telemetria gamer sem anúncios, HUD flutuante, mira FPS e laboratório de reflexos criado para acompanhar seu hardware ao vivo, analisar sessões e evoluir a mira no celular e na Android TV.

CONTADOR DE FPS AO VIVO E RITMO DE QUADROS
• Acompanhe tempos reais de quadros via Choreographer, leitura de FPS ao vivo e barra colorida de estabilidade de ritmo.
• Veja tempos P95 e porcentagem de engasgos (Fluido, Leve, Travamentos) para avaliar a fluidez do jogo com precisão.

HUD FLUTUANTE E GAVETA DE CONTROLES RÁPIDOS
• Monitore RAM livre, ping com gráfico de 2 minutos, temperatura da bateria e taxa de atualização (Hz) sobre qualquer jogo.
• Expanda a gaveta de controles na partida com cronômetro de rodada, mira FPS, Não Perturbe, limpeza de memória e alerta de pausa.
• 5 temas visuais com opacidade ajustável e alerta Eco 60 Hz.

TESTADOR DE TAXA DE TOQUE E ZONA MORTA
• Meça a frequência real de amostragem do digitalizador (60Hz / 120Hz / 240Hz+ Pro), intervalo (ms) e cobertura nas 4 bordas.
• Prancha interativa para testar a resposta ao toque em telas de alta taxa de atualização.

MIRA FPS COM PERFIS POR JOGO
• Sobreposição de mira com 6 estilos, cor, tamanho e opacidade personalizáveis, salvando ajustes exclusivos para cada jogo.

ATALHO RÁPIDO, WIDGET E LEMBRETE DE PAUSA
• Ative o HUD pelo bloco de Configurações Rápidas, widget na tela inicial ou atalhos dinâmicos dos seus jogos favoritos.

TREINO EM 4 MODOS E SINAL SONORO
• Aqueça com Velocidade de Reação, Blitz 12 Alvos, Gridshot 30s e Rastreamento 20s, com modo de estímulo sonoro sem acesso ao microfone.
• Exporte cartões PNG de pontuação e acompanhe gráficos de precisão e ms.

METAS SEMANAIS, MEDALHAS E CONVERSOR CM/360
• Defina metas semanais de tempo de jogo, conquiste 8 medalhas, compartilhe seu Resumo Semanal em PNG e converta sensibilidade e cm/360.

GUIA GFX, PDF/JSON, ANDROID TV E PRIVACIDADE
• Guia GFX por hardware, técnico inteligente offline (e BYOK opcional do Gemini), exportação PDF/JSON, Android TV e backup opcional via Firebase Firestore."""
    ),
    (
        "pt-PT",
        "Portuguese (Portugal)",
        "PlayVitals: HUD Sem Anúncios",
        "HUD de jogos sem anúncios, FPS ao vivo, ritmo de quadros e teste de toque.",
        """PlayVitals é um monitor de telemetria sem anúncios, HUD flutuante, mira FPS e centro de reflexos para acompanhar o hardware em tempo real, analisar cada sessão e treinar a reação no telemóvel e Android TV.

CONTADOR DE FPS AO VIVO E RITMO DE QUADROS
• Monitorize tempos de fotogramas com Choreographer, leitura de FPS em direto e barra dinâmica de estabilidade de ritmo.
• Analise tempos P95 e percentagem de quebras (Fluido, Ligeiro, Falhas) para avaliação rigorosa do desempenho.

HUD FLUTUANTE E GAVETA DE CONTROLOS RÁPIDOS
• Acompanhe RAM livre, ping com gráfico de 2 minutos, temperatura da bateria e Hz sobre qualquer jogo.
• Aceda durante o jogo ao cronómetro de ronda, mira FPS, Não Incomodar, limpeza de memória e temporizador de pausa.
• 5 temas visuais com opacidade regulável e aviso Eco 60 Hz.

TESTADOR DE TAXA DE TOQUE E ZONA MORTA
• Verifique a frequência do digitalizador (60Hz / 120Hz / 240Hz+ Pro), latência de amostragem (ms) e alcance dos 4 rebordos.
• Área de teste tátil interativa para aferir precisão em ecrãs rápidos.

MIRA FPS E PERFILES POR JOGO
• Mira personalizável com 6 estilos, cor, tamanho e opacidade, com perfis automáticos por título instalado.

MOSAICO RÁPIDO, WIDGET E ATALHOS
• Inicie o HUD a partir das Definições Rápidas, widget no ecrã inicial ou atalhos dinâmicos de jogos favoritos, com lembrete de pausa opcional.

TREINO DE 4 MODOS E ESTÍMULO SONORO
• Pratique Velocidade de Reação, Blitz 12 Alvos, Gridshot 30s e Seguimento 20s, incluindo modo sonoro sem microfone.
• Exporte cartões PNG de resultados e consulte gráficos de evolução.

METAS SEMANAIS, MEDALHAS E CONVERSOR CM/360
• Defina metas semanais, desbloqueie 8 medalhas, partilhe o resumo semanal em PNG e converta sensibilidade e cm/360 entre jogos.

GUIA GFX, PDF/JSON E PRIVACIDADE LOCAL
• Sugestões GFX por hardware, consultor local offline (e BYOK opcional Gemini), relatórios PDF/JSON, Android TV e sincronização opcional Firebase Firestore."""
    ),
    (
        "fr-FR",
        "French (France)",
        "PlayVitals : HUD Sans Pub",
        "HUD gaming sans pub, FPS en direct, régularité d'image, test tactile et viseur.",
        """PlayVitals est un moniteur de télémétrie sans publicité, HUD flottant, viseur FPS et laboratoire de réflexes conçu pour suivre votre matériel en direct, analyser vos sessions et affûter votre précision sur mobile et Android TV.

COMPTEUR FPS EN DIRECT ET STABILITÉ DU RYTHME D'IMAGE
• Suivi en temps réel des temps d'affichage via Choreographer, affichage des FPS et barre colorée de fluidité de trame.
• Mesure des temps P95 et du pourcentage de saccades (Fluide, Légères saccades, Instable) pour évaluer la régularité.

HUD FLOTTANT ET TIROIR DE CONTRÔLES RAPIDES
• Suivez la RAM libre, le ping avec courbe 2 minutes, la température batterie et le taux Hz par-dessus n'importe quel jeu.
• Dépliez le tiroir rapide en partie : chronomètre de manche, viseur FPS, Ne pas déranger, purge mémoire et rappel de pause.
• 5 thèmes visuels, opacité réglable et alerte Eco 60 Hz automatique.

TESTEUR DE TAUX DE SCAN TACTILE ET ZONE MORTE
• Évaluez la fréquence réelle du numériseur tactile (60Hz / 120Hz / 240Hz+ Pro), l'intervalle (ms) et la couverture des 4 bords.
• Piste tactile interactive pour vérifier la réactivité sur écrans haute fréquence.

VISEUR FPS ET PROFILS PAR JEU
• Affichez un réticule de précision (6 styles, couleur, taille, opacité) mémorisé automatiquement pour chaque jeu.

TUILES RAPIDES, WIDGET ET RACCOURCIS
• Lancez le HUD depuis les Paramètres rapides, le widget d'accueil ou les raccourcis dynamiques de vos jeux favoris, avec minuteur de pause optionnel.

ENTRAÎNEMENT 4 MODES ET SIGNAL AUDIO
• Échauffez-vous avec Vitesse de réaction, Blitz 12 cibles, Gridshot 30s et Suivi de cible 20s, plus un mode Signal audio sans microphone.
• Partagez vos cartes de score PNG et suivez vos courbes de progression.

OBJECTIFS HEBDO, BADGES ET CONVERSION CM/360
• Fixez des objectifs hebdomadaires, débloquez 8 badges, partagez votre bilan hebdomadaire PNG et convertissez vos sensibilités et cm/360.

GUIDE GFX, EXPORT PDF/JSON ET VIE PRIVÉE
• Préréglages GFX matériels, coach local hors ligne (et BYOK Gemini optionnel), export PDF/JSON, support Android TV et synchro Firebase Firestore optionnelle."""
    ),
    (
        "de-DE",
        "German (Germany)",
        "PlayVitals: HUD Ohne Werbung",
        "Werbefreies Gaming-HUD, Live-FPS, Frame-Pacing-Leiste, Touch-Test & Fadenkreuz.",
        """PlayVitals ist ein werbefreier Telemetrie-Monitor mit schwebendem Gaming-HUD, FPS-Fadenkreuz und Reflex-Labor für Smartphone und Android TV – perfekt für Live-Hardwarewerte, Sitzungsanalysen und Reaktions-Training.

LIVE-FPS-ZÄHLER & FRAME-PACING-JANK-METER
• Exakte Frame-Zeiten per Choreographer, Live-FPS-Anzeige und farbcodierte Frame-Pacing-Leiste zum Erkennen von Mikrorucklern.
• P95-Frame-Zeiten und Ruckel-Prozentsatz (Flüssig, Leichtes Ruckeln, Stottern) zur objektiven Leistungsbeurteilung.

SCHWEBENDES HUD & SCHNELLSTEUERUNG
• Verfolge freien RAM, Netzwerk-Ping mit 2-Minuten-Kurve, Akkutemperatur und Bildwiederholrate (Hz) direkt über jedem Spiel.
• Klappe im Match die Schnellsteuerung auf: Runden-Stoppuhr, Fadenkreuz, Nicht-stören-Modus, Speicherbereinigung und Pausen-Timer.
• 5 Designs mit einstellbarer Transparenz und automatischer Eco-60-Hz-Warnung.

TOUCH-ABTASTRATEN- & DEADZONE-TESTER
• Teste die echte Touch-Digitizer-Abtastrate (60Hz / 120Hz / 240Hz+ Pro), Abstände (ms) und Randabdeckung im Touch-Testfeld.
• Zeichne Touch-Pfade auf, um Reaktionszeit und Kantenpräzision auf High-Refresh-Displays zu prüfen.

FPS-FADENKREUZ & SPIELPROFILE
• Präzisions-Fadenkreuz mit 6 Stilen, wählbarer Farbe, Größe und Deckkraft sowie separaten Profilen pro Spiel.

SCHNELLKACHEL, WIDGET & SHORTCUTS
• Starte das HUD direkt über die Schnelleinstellungen, das Startbildschirm-Widget oder dynamische Spiel-Shortcuts inklusive Pausen-Erinnerung.

4-MODI-REFLEX- & TRACKING-TRAINER
• Trainiere Reaktionszeit, 12-Ziele-Blitz, 30s Gridshot und 20s Zielverfolgung – inklusive Audio-Cue-Modus ohne Mikrofonzugriff.
• Teile Ergebnis-Karten als PNG und verfolge deinen Fortschritt im Diagramm.

WOCHENZIELE, ABZEICHEN & CM/360-RECHNER
• Setze wöchentliche Spielzeitziele, sammle 8 Abzeichen, teile deinen Wochenrückblick als PNG und rechne Empfindlichkeit sowie cm/360 exakt um.

GFX-GUIDE, PDF/JSON-EXPORT & DATENSCHUTZ
• Hardware-basierte GFX-Tipps, lokale Smart-Diagnose (plus optionales Gemini-BYOK), PDF/JSON-Berichte, Android TV und optionaler Firebase-Sync."""
    ),
    (
        "it-IT",
        "Italian (Italy)",
        "PlayVitals: HUD Senza Ads",
        "HUD gaming senza pubblicità, FPS live, barra frame-pacing, test touch e mira.",
        """PlayVitals è un monitor di telemetria senza pubblicità, HUD flottante, mirino FPS e laboratorio di riflessi per monitorare l'hardware dal vivo, analizzare le sessioni e migliorare la mira su smartphone e Android TV.

CONTATORE FPS LIVE E MISURATORE FRAME-PACING
• Monitora i tempi di rendering Choreographer, lettura FPS in tempo reale e barra di frame-pacing colorata per rilevare micro-scatti.
• Controlla tempi P95 e percentuale di jank (Fluido, Lieve jank, Scatti) per valutare la stabilità in modo affidabile.

HUD FLOTTANTE E CASSETTO CONTROLLI RAPIDI
• Controlla RAM libera, latenza ping con onda da 2 minuti, temperatura batteria e Hz sopra ogni gioco.
• Apri il cassetto rapido in partita per cronometro round, mirino FPS, Non disturbare, pulizia memoria e timer pausa.
• 5 temi visivi, opacità regolabile e avviso automatico Eco 60 Hz.

TESTER DI POLLING TOUCH E DEADZONE
• Misura il polling rate effettivo del touch screen (60Hz / 120Hz / 240Hz+ Pro), intervallo (ms) e copertura dei 4 bordi.
• Area interattiva per verificare la reattività del digitalizzatore sui display ad alto refresh.

MIRINO FPS E PROFILI PER GIOCO
• Sovrapponi un reticolo personalizzabile con 6 stili, colore, dimensione e opacità, salvando preset automatici per ciascun titolo.

IMPOSTAZIONI RAPIDE, WIDGET E SCORCIATOIE
• Avvia l'HUD dal riquadro Impostazioni rapide, dal widget Home o dalle scorciatoie dinamiche dei giochi preferiti, con promemoria pausa.

ALLENAMENTO A 4 MODALITÀ E SEGNALE AUDIO
• Allenati con Velocità di reazione, Blitz 12 bersagli, Gridshot 30s e Tracciamento 20s, anche con segnale audio locale senza microfono.
• Esporta schede PNG dei risultati e controlla i grafici di precisione.

OBIETTIVI SETTIMANALI, BADGE E CM/360
• Imposta traguardi settimanali, sblocca 8 badge, condividi il riepilogo settimanale in PNG e converti sensibilità e cm/360 tra giochi.

GUIDA GFX, PDF/JSON, ANDROID TV E PRIVACY
• Preset GFX per il tuo hardware, coach locale offline (con BYOK Gemini opzionale), report PDF/JSON, Android TV e backup opzionale Firebase Firestore."""
    ),
    (
        "vi",
        "Vietnamese",
        "PlayVitals: HUD Không QC",
        "HUD game không quảng cáo, FPS trực tiếp, nhịp khung hình, đo cảm ứng & tâm ngắm.",
        """PlayVitals là công cụ theo dõi hiệu năng game không quảng cáo, màn hình HUD nổi, tâm ngắm FPS và phòng luyện phản xạ giúp game thủ theo dõi phần cứng trực tiếp, đánh giá trận đấu và nâng cao phản xạ trên di động lẫn Android TV.

ĐO FPS TRỰC TIẾP & BIỂU ĐỒ NHỊP KHUNG HÌNH (FRAME-PACING)
• Đo lường thời gian hiển thị khung hình theo thời gian thực từ Choreographer, số FPS và thanh nhịp khung hình phân màu trực quan.
• Theo dõi độ trễ khung hình P95 cùng tỷ lệ giật khung hình (Mượt mà, Giật nhẹ, Khựng hình) để phân tích độ ổn định chuẩn xác.

HUD NỔI & NGĂN ĐIỀU KHIỂN NHANH TRONG TRẬN
• Theo dõi RAM trống, độ trễ ping kèm biểu đồ 2 phút, nhiệt độ pin và tần số quét (Hz) ngay trên mọi trò chơi.
• Mở ngăn điều khiển nhanh để bật đồng hồ bấm giờ hiệp đấu, tâm ngắm FPS, Không làm phiền, dọn bộ nhớ đệm và hẹn giờ nghỉ ngơi.
• 5 giao diện trực quan, chỉnh độ mờ nền và cảnh báo tiết kiệm Eco 60 Hz.

CÔNG CỤ ĐO TẦN SỐ QUÉT CẢM ỨNG & VÙNG CHẾT VIỀN
• Đo tần số lấy mẫu cảm ứng thực (60Hz / 120Hz / 240Hz+ Pro), chu kỳ lấy mẫu (ms) và độ phủ 4 cạnh màn hình trên bảng vuốt tương tác.
• Kiểm tra độ nhạy và khoảng cách viền giúp thao tác bắn súng chính xác hơn.

TÂM NGẮM FPS & HỒ SƠ TỪNG TỰA GAME
• Hiển thị tâm ngắm tùy biến với 6 kiểu dáng, màu sắc, kích thước, độ mờ và lưu cấu hình riêng cho từng game.

Ô CÀI ĐẶT NHANH, WIDGET & LỐI TẮT
• Bật tắt HUD nhanh từ thanh Cài đặt nhanh Android, Widget màn hình chính hoặc lối tắt game yêu thích, kèm nhắc nghỉ ngơi hợp lý.

PHÒNG LUYỆN PHẢN XẠ 4 CHẾ ĐỘ & ÂM THANH
• Khởi động với Tốc độ phản xạ, Blitz 12 mục tiêu, Gridshot 30 giây và Bám mục tiêu 20 giây, hỗ trợ chế độ tín hiệu âm thanh không cần micro.
• Xuất thẻ thành tích PNG sắc nét và theo dõi biểu đồ tiến bộ theo thời gian.

MỤC TIÊU TUẦN, HUY HIỆU & ĐỔI ĐỘ NHẠY CM/360
• Đặt mục tiêu giờ chơi tuần, mở khóa 8 huy hiệu, chia sẻ thẻ Tổng kết tuần PNG và quy đổi độ nhạy chuột/chạm cùng chỉ số cm/360 chuẩn xác.

HƯỚNG DẪN GFX, XUẤT PDF/JSON & QUYỀN RIÊNG TƯ
• Gợi ý đồ họa GFX theo phần cứng thật, trợ lý thông minh ngoại tuyến (tùy chọn BYOK Gemini), báo cáo PDF/JSON, Android TV và đồng bộ đám mây Firebase Firestore tùy chọn."""
    ),
    (
        "ja-JP",
        "Japanese",
        "PlayVitals: 広告なしゲームHUD",
        "広告なしゲームHUD、リアルタイムFPS、フレームペーシング、タッチ計測、クロスヘア。",
        """PlayVitalsは、広告なしのゲームテレメトリーモニター、フローティングHUD、FPSクロスヘア、反射神経トレーニングラボを備え、モバイルおよびAndroid TVでハードウェア監視・セッション分析・エイム練習を行えるアプリです。

リアルタイムFPS＆フレームペーシング・ジャンクメーター
• Choreographerに直結した正確なフレーム時間計測、リアルタイムFPS数値、色分けフレームペーシングバーで微細なカクつきを検知。
• P95フレーム時間とジャンク発生率（滑らか、微細な引っかかり、カクつき）で客観的な動作確認が可能。

フローティングHUD＆クイック操作ドロワー
• あらゆるゲーム上で空きRAM、2分間のPing波形グラフ、バッテリー温度、リフレッシュレート（Hz）をリアルタイム表示。
• 試合中にクイック操作ドロワーを開き、ラウンドストップウォッチ、クロスヘア切替、おやすみモード、メモリ整理、休憩タイマーを即座に操作できます。
• 5種類のビジュアルテーマ、不透明度調整、Eco 60 Hz警告に対応。

タッチサンプリングレート＆デッドゾーン計測
• 実測タッチサンプリングHz（60Hz / 120Hz / 240Hz+ Pro）、サンプリング間隔（ms）、4辺のデッドゾーン端域到達度をタッチパッドで診断。
• 高リフレッシュレート端末のタッチ応答性と端付近の感度を検証できます。

カスタムFPSクロスヘア＆ゲーム別プロファイル
• 6種類のレティクル形状、色、サイズ、不透明度を自由に設定し、ゲームごとの専用プリセットを自動適用します。

クイック設定タイル、ウィジェット＆ショートカット
• Androidクイック設定タイル、ホーム画面ウィジェット、お気に入りゲームの動的ショートカットからHUDを素早く起動し、休憩リマインダーも設定可能です。

4モード反射・エイム練習＆オーディオキュー
• 反応速度、12ターゲットブリッツ、30秒グリッドショット、20秒ターゲット追従の4種目を搭載。マイク不要の音合図モードにも対応。
• スコアカードPNG出力と推移グラフで精度や反応時間を確認できます。

週間目標、バッジ＆週間サマリーPNGカード
• 週間プレイ目標の達成で8種類のバッジを獲得し、週間サマリー画像をSNS等へ共有できます。

クロスゲーム感度＆cm/360コンバーター
• 複数タイトル間で感度・eDPI・cm/360を正確に相互変換。

GFXガイド、PDF/JSON出力、Android TV＆ローカル重視
• 端末仕様に応じたGFX提案、オンデバイス診断（任意でGemini BYOK対応）、PDF/JSONレポート出力、Android TV操作、任意のFirebase Firestore同期に対応。"""
    ),
    (
        "ko-KR",
        "Korean",
        "PlayVitals: 광고 없는 게임 HUD",
        "광고 없는 게이밍 HUD, 실시간 FPS, 프레임 페이싱 바, 터치 진단, 조준선.",
        """PlayVitals는 광고 없이 깔끔하게 사용할 수 있는 게이밍 텔레메트리 모니터, 플로팅 HUD, FPS 조준선 오버레이 및 반응 속도 훈련 앱으로, 모바일과 Android TV에서 실시간 성능 측정과 에임 워밍업을 지원합니다.

실시간 FPS 카운터 및 프레임 페이싱 미터
• Choreographer 기반의 정밀 프레임 시간, 실시간 FPS 표시, 색상별 프레임 페이싱 안정도 바로 끊김 현상을 정밀 감지합니다.
• P95 프레임 시간 및 지연율(부드러움, 경미한 지연, 끊김)을 통해 경기 안정성을 객관적으로 확인하세요.

플로팅 HUD 및 빠른 제어 서랍
• 모든 게임 위에서 여유 RAM, 2분 핑 파형 그래프, 배터리 온도, 화면 주사율(Hz)을 실시간 확인하세요.
• 경기 중 빠른 제어 서랍을 열어 라운드 스톱워치, 조준선 전환, 방해 금지 모드, 메모리 정리, 휴식 타이머를 즉시 조작할 수 있습니다.
• 5가지 테마, 투명도 조절 및 자동 Eco 60 Hz 절전 알림을 지원합니다.

터치 폴링레이트 및 데드존 하드웨어 측정기
• 인터랙티브 스와이프 패드를 통해 실제 터치 주사율(60Hz / 120Hz / 240Hz+ Pro), 샘플 간격(ms), 4변 데드존 도달율을 측정합니다.
• 고주사율 디스플레이의 터치 정밀도와 가장자리 여백을 검증하세요.

맞춤 FPS 조준선 및 게임별 프로필
• 6가지 조준점 스타일, 색상, 크기, 투명도를 세밀하게 설정하고 게임별 프로필을 자동으로 불러옵니다.

빠른 설정 타일, 홈 위젯 및 바로가기
• Android 빠른 설정 타일, 홈 화면 위젯, 즐겨찾기 게임 동적 바로가기로 HUD를 빠르게 실행하고 휴식 알림을 설정하세요.

4가지 반사·트래킹 훈련 및 오디오 큐 모드
• 반응 속도, 12타겟 블리츠, 30초 그리드샷, 20초 타겟 트래킹 모드를 제공하며 마이크 권한 없는 오디오 신호 훈련을 지원합니다.
• 성적표 PNG 이미지를 저장하고 정확도 및 ms 추이 차트를 확인하세요.

주간 목표, 배지 및 주간 요약 PNG 카드
• 주간 플레이 목표를 달성해 8종 배지를 모으고 공유용 주간 요약 PNG 카드를 생성하세요.

게임 간 감도 및 cm/360 변환기
• 주요 슈팅 게임 간 감도, eDPI, cm/360 수치를 정확하게 변환합니다.

GFX 가이드, PDF/JSON 내보내기 및 개인정보 보호
• 기기 사양 기반 GFX 추천, 온디바이스 스마트 진단(선택적 Gemini BYOK 지원), PDF/JSON 리포트, Android TV 및 선택적 Firebase Firestore 동기화를 지원합니다."""
    ),
    (
        "zh-CN",
        "Chinese (Simplified)",
        "PlayVitals: 无广告游戏HUD",
        "无广告游戏悬浮 HUD、实时 FPS、帧生成时间条、触控采样率与准星。",
        """PlayVitals 是一款无广告的移动游戏遥测监测器、悬浮 HUD、FPS 准星与反应瞄准训练实验室，帮助手机和 Android TV 玩家实时掌握硬件状态、复盘对局稳定性并提升操作手感。

实时 FPS 计数器与帧生成时间分析
• 基于 Choreographer 实时获取精确单帧耗时，提供实时 FPS 显示与彩色帧生成时间条，敏锐捕获微掉帧。
• 统计 P95 帧时间与卡顿百分比（流畅、轻微波动、严重卡顿），客观评估游戏流畅度。

悬浮游戏 HUD 与快捷控制抽屉
• 在任意游戏上方实时显示可用内存 RAM、2 分钟网络 Ping 波形、电池温度与屏幕刷新率 (Hz)。
• 局内展开快捷控制抽屉，一键使用回合秒表计时器、准星开关、勿扰模式、后台内存清理与休息倒计时。
• 支持 5 款高对比度主题、透明度调节与 Eco 60 Hz 省电提醒。

触控采样率与边缘死区测试
• 交互式触控板实测真实触控报点率 (60Hz / 120Hz / 240Hz+ Pro)、采样间隔 (ms) 与四周边缘覆盖率。
• 跟踪触控轨迹，验证高刷屏触控灵敏度与边缘手感。

自定义 FPS 准星与分游戏配置
• 提供 6 种准星样式、自定义颜色、大小与透明度，并支持为不同游戏自动匹配专属准星预设。

快捷设置磁贴、桌面微件与动态快捷方式
• 通过系统快捷设置磁贴、桌面小组件或收藏游戏快捷方式快速开启 HUD，可启用贴心休息提醒计时器。

4 模式反应与追踪训练 + 声音提示模式
• 涵盖反应速度、12 目标闪电战、30 秒网格连点与 20 秒目标追踪训练，支持无需麦克风权限的音频提示模式。
• 导出精美战绩 PNG 卡片，直观追踪准确率与毫秒级进步趋势。

每周游戏目标、徽章与周报 PNG 分享卡
• 设定每周时长目标、解锁 8 枚成就徽章，并一键生成可分享的每周回顾 PNG 卡片。

跨游戏灵敏度与 cm/360 换算器
• 在多款热门射击游戏间精准换算鼠标/触控灵敏度、eDPI 与 cm/360 数据。

GFX 指南、PDF/JSON 导出、Android TV 与本地隐私
• 硬件感知 GFX 画质建议、端侧智能引擎（可选绑定个人 Gemini BYOK）、PDF/JSON 报告导出、Android TV 适配及可选 Firebase Firestore 云同步。"""
    ),
    (
        "zh-TW",
        "Chinese (Traditional)",
        "PlayVitals: 無廣告遊戲HUD",
        "無廣告遊戲懸浮 HUD、即時 FPS、幀生成時間條、觸控採樣率與準星。",
        """PlayVitals 是一款無廣告的行動遊戲遙測監測器、懸浮 HUD、FPS 準星與反應瞄準訓練室，協助手機與 Android TV 玩家即時掌握硬體指標、分析對局穩定性並強化操作反應。

即時 FPS 幀率與幀生成時間監控
• 透過 Choreographer 即時量測每幀耗時，提供動態 FPS 讀數與分色幀穩定條，即時洞察掉幀與頓挫。
• 記錄 P95 幀時間與卡頓比例（順暢、輕度頓挫、卡頓），以科學數據分析遊戲表現。

懸浮遊戲 HUD 與快捷控制抽屜
• 在任意遊戲上方即時檢視可用記憶體 RAM、2 分鐘網路 Ping 波形、電池溫度與螢幕更新率 (Hz)。
• 局內展開快捷控制抽屜，快速操作回合碼表計時器、準星切換、勿擾模式、記憶體釋放與休息倒數計時。
• 內建 5 種視覺主題、透明度調整與 Eco 60 Hz 低電量提醒。

觸控採樣率與螢幕邊緣死區檢測
• 透過滑動測試板量測實際觸控更新頻率 (60Hz / 120Hz / 240Hz+ Pro)、採樣間隔 (ms) 及四邊邊緣覆蓋率。
• 實測螢幕邊緣邊界餘裕，驗證高更新率螢幕的觸控精確度。

自訂 FPS 準星與各遊戲專屬設定檔
• 支援 6 種準星樣式、顏色、尺寸與透明度調整，並為不同遊戲自動套用個別準星設定。

快速設定圖塊、桌面小工具與動態捷徑
• 透過系統快速設定圖塊、主畫面小工具或常用遊戲捷徑一鍵啟動 HUD，亦可開啟定時休息提醒。

4 模式反應與追蹤訓練 + 音效提示模式
• 內含反應速度、12 目標閃電戰、30 秒網格連點與 20 秒目標追蹤訓練，並提供免麥克風的音效提示模式。
• 匯出戰績 PNG 圖卡，透過曲線圖追蹤準確率與毫秒表現變化。

每週目標、徽章與週報 PNG 分享卡
• 設定每週遊玩目標、解鎖 8 枚成就徽章，並產生可分享的每週回顧 PNG 圖卡。

跨遊戲靈敏度與 cm/360 換算器
• 在多款射擊遊戲間精準換算靈敏度、eDPI 與 cm/360 數值。

GFX 指南、PDF/JSON 匯出、Android TV 與本機隱私
• 硬體感知 GFX 畫質建議、本機智慧診斷（選用個人 Gemini BYOK）、PDF/JSON 報告匯出、Android TV 支援與選用 Firebase Firestore 雲端同步。"""
    ),
    (
        "ar",
        "Arabic",
        "PlayVitals: HUD بلا إعلانات",
        "شاشة HUD بلا إعلانات، قياس FPS مباشر، استقرار الإطارات، واختبار اللمس.",
        """PlayVitals هو مراقب قياس أداء للألعاب بدون إعلانات، مع شاشة HUD عائمة، ومؤشر تصويب FPS، ومختبر تدريب رد الفعل لمساعدة لاعبي الهواتف وأجهزة Android TV على متابعة المؤشرات مباشرة وتحليل استقرار الجلسات.

عداد FPS المباشر ومقياس استقرار الإطارات
• تتبع دقيق لزمن الإطارات عبر Choreographer، مع قراءة FPS مباشرة وشريط ملون يبين اتساق الإطارات ورصد التقطيع.
• عرض زمن الإطار P95 ونسبة التقطيع (سلس، تقطيع طفيف، تذبذب) لتقييم الأداء بدقة وموضوعية.

شاشة HUD عائمة ودرج تحكم سريع
• راقب الذاكرة العشوائية المتاحة، زمن Ping بمخطط موجي لمدة دقيقتين، حرارة البطارية، ومعدل التحديث (Hz) فوق أي لعبة.
• افتح درج التحكم السريع أثناء اللعب لاستخدام مؤقت الجولة، تبديل مؤشر التصويب، عدم الإزعاج، تحرير الذاكرة، ومؤقت الاستراحة.
• 5 سمات مرئية مع تحكم بالشفافية وتنبيه Eco 60 Hz التلقائي.

أداة فحص معدل استجابة اللمس والمنطقة الميتة
• اختبر تردد استجابة اللمس الفعلي (60Hz / 120Hz / 240Hz+ Pro) وزمن العينة (ms) وتغطية الحواف الأربعة.
• لوحة تفاعلية للتحقق من حساسية اللمس ودقة الأطراف على الشاشات السريعة.

مؤشر تصويب FPS مخصص لكل لعبة
• خصص شبكة التصويب من 6 أنماط وألوان وأحجام وشفافية مع حفظ ملفات تعريف تلقائية لكل لعبة.

مربع الإعدادات السريعة والودجت والاختصارات
• شغّل HUD فوراً من الإعدادات السريعة، أداة الشاشة الرئيسية، أو اختصارات الألعاب المفضلة مع تذكير اختياري للاستراحة.

4 أوضاع لتدريب رد الفعل والتتبع وإشارات صوتية
• تدرب على سرعة الاستجابة، تحدي 12 هدفاً، شبكة 30 ثانية، وتتبع الهدف 20 ثانية مع وضع الإشارة الصوتية دون الحاجة للميكروفون.
• صدّر بطاقات النتائج PNG وتابع مخطط التقدم.

أهداف أسبوعية وشارات ومحول الحساسية cm/360
• حدد أهداف اللعب الأسبوعية، افتح 8 شارات، شارك بطاقة الملخص الأسبوعي PNG، وحول حساسية التصويب وcm/360 بين الألعاب.

دليل GFX وتقارير PDF/JSON والخصوصية المحلية
• توصيات GFX حسب العتاد، محرك ذكي محلي (مع دعم Gemini BYOK الاختياري)، تصدير PDF/JSON، دعم Android TV، ومزامنة Firebase Firestore اختيارية."""
    ),
    (
        "ru-RU",
        "Russian",
        "PlayVitals: HUD без рекламы",
        "Игровой HUD без рекламы, FPS в реальном времени, график фреймрейта и тест тача.",
        """PlayVitals — игровой монитор телеметрии без рекламы, плавающий HUD, прицел FPS и лаборатория реакции для смартфонов и Android TV, помогающая следить за железом в реальном времени и развивать скорость отклика.

СЧЁТЧИК FPS И ИЗМЕРИТЕЛЬ СТАБИЛЬНОСТИ КАДРОВ
• Точные интервалы кадров через Choreographer, счётчик FPS в реальном времени и цветовая полоса фреймпейсинга для выявления микрофризов.
• Мониторинг времени P95 и процента статтеров (Плавно, Микрофризы, Просадки) для объективной оценки производительности.

ПЛАВАЮЩИЙ HUD И ПАНЕЛЬ БЫСТРОГО УПРАВЛЕНИЯ
• Контролируйте свободную ОЗУ, пинг с 2-минутным графиком, температуру батареи и герцовку (Hz) поверх любой игры.
• Открывайте шторку быстрого управления в матче: секундомер раунда, прицел FPS, режим «Не беспокоить», очистка памяти и таймер перерыва.
• 5 тем оформления, настройка прозрачности и авто-уведомление Eco 60 Hz.

ТЕСТЕР ЧАСТОТЫ ОПРОСА СЕНСОРА И МЁРТВЫХ ЗОН
• Измеряйте реальную частоту сенсора (60Hz / 120Hz / 240Hz+ Pro), интервал опроса (мс) и охват 4 краёв экрана на интерактивной панели.
• Проверяйте отзывчивость тача и точность краёв на дисплеях с высокой частотой обновления.

НАСТРАИВАЕМЫЙ ПРИЦЕЛ FPS И ПРОФИЛИ ИГР
• 6 стилей перекрестия с выбором цвета, размера и прозрачности, а также отдельными профилями для каждой игры.

ПЛИТКА БЫСТРЫХ НАСТРОЕК, ВИДЖЕТ И ЯРЛЫКИ
• Запускайте HUD из панели быстрых настроек, виджета рабочего стола или ярлыков любимых игр с таймером перерывов.

4 РЕЖИМА ТРЕНИРОВКИ И ЗВУКОВОЙ СИГНАЛ
• Тренируйте скорость реакции, блиц по 12 мишеням, гридшот 30 с и трекинг цели 20 с, включая звуковой режим без доступа к микрофону.
• Сохраняйте карточки результатов в PNG и следите за графиком прогресса.

ЦЕЛИ НЕДЕЛИ, НАГРАДЫ И КОНВЕРТЕР CM/360
• Ставьте еженедельные цели, получайте 8 значков, делитесь карточкой итогов недели PNG и переводите чувствительность и cm/360 между играми.

ГИД GFX, ОТЧЁТЫ PDF/JSON, ANDROID TV И ПРИВАТНОСТЬ
• Подбор настроек GFX под ваше железо, локальный ИИ-помощник (и опциональный BYOK для Gemini), экспорт PDF/JSON, Android TV и опциональная синхронизация Firebase Firestore."""
    ),
    (
        "hi-IN",
        "Hindi",
        "PlayVitals: बिना विज्ञापन HUD",
        "बिना विज्ञापन गेमिंग HUD, लाइव FPS, फ़्रेम-पेसिंग मीटर, टच टेस्ट व क्रॉसहेयर।",
        """PlayVitals बिना विज्ञापन वाला गेमिंग टेलीमेट्री मॉनिटर, फ़्लोटिंग HUD, FPS क्रॉसहेयर और रिफ्लेक्स लैब है, जो मोबाइल और Android TV पर लाइव हार्डवेयर निगरानी, सेशन विश्लेषण और प्रतिक्रिया गति बढ़ाने में मदद करता है।

लाइव FPS काउंटर और फ़्रेम-पेसिंग जंक मीटर
• Choreographer आधारित सटीक फ़्रेम समय, लाइव FPS और कलर-कोडेड फ़्रेम-पेसिंग बार से लैग और माइक्रो-स्टटर पकड़ें।
• P95 फ़्रेम समय और जंक प्रतिशत (स्मूथ, हल्का जंक, स्टटर) से गेमिंग स्थिरता की सटीक जांच करें।

फ़्लोटिंग HUD और क्विक-कंट्रोल ड्रॉअर
• किसी भी गेम के ऊपर खाली RAM, 2-मिनट पिंग वेवफॉर्म, बैटरी तापमान और स्क्रीन रिफ़्रेश रेट (Hz) देखें।
• मैच के बीच में क्विक-कंट्रोल ड्रॉअर खोलकर राउंड स्टॉपवॉच, क्रॉसहेयर टॉगल, डू नॉट डिस्टर्ब, मेमोरी ट्रिम और ब्रेक टाइमर चलाएं।
• 5 थीम, पारदर्शिता नियंत्रण और ऑटो Eco 60 Hz अलर्ट।

टच पोलिंग-रेट और डेडज़ोन टेस्टर
• इंटरैक्टिव स्वाइप पैड पर टच पोलिंग दर (60Hz / 120Hz / 240Hz+ Pro), सैंपल अंतराल (ms) और 4 किनारों की कवरेज मापें।
• हाई रिफ्रेश डिस्प्ले पर टच रिस्पॉन्स और बॉर्डर सटीकता की जांच करें।

कस्टम FPS क्रॉसहेयर और गेम-वार प्रोफ़ाइल
• 6 स्टाइल, रंग, आकार और पारदर्शिता के साथ सटीक रेटिकल सेट करें और हर गेम के लिए अलग प्रोफ़ाइल सेव करें।

क्विक सेटिंग्स टाइल, विजेट और शॉर्टकट
• क्विक सेटिंग्स टाइल, होम विजेट या पसंदीदा गेम शॉर्टकट से HUD शुरू करें और ब्रेक रिमाइंडर सेट करें।

4-मोड रिफ्लेक्स, ऐम व ट्रैकिंग लैब + ऑडियो क्यू
• रिएक्शन स्पीड, 12-टारगेट ब्लिट्ज़, 30s ग्रिडशॉट और 20s टारगेट ट्रैकिंग का अभ्यास करें; माइक्रोफ़ोन के बिना ऑडियो क्यू मोड भी उपलब्ध है।
• स्कोरकार्ड PNG शेयर करें और सुधार चार्ट देखें।

साप्ताहिक लक्ष्य, बैज और CM/360 कन्वर्टर
• साप्ताहिक लक्ष्य तय करें, 8 बैज अनलॉक करें, वीकली रीकैप PNG कार्ड शेयर करें और गेम्स के बीच सेंसिटिविटी व cm/360 बदलें।

GFX गाइड, PDF/JSON रिपोर्ट व स्थानीय गोपनीयता
• हार्डवेयर-आधारित GFX प्रीसेट, ऑन-डिवाइस स्मार्ट इंजन (वैकल्पिक Gemini BYOK सहित), PDF/JSON एक्सपोर्ट, Android TV सपोर्ट और वैकल्पिक Firebase Firestore सिंक।"""
    ),
    (
        "id",
        "Indonesian",
        "PlayVitals: HUD Tanpa Iklan",
        "HUD game tanpa iklan, FPS langsung, ritme frame, tes polling sentuh & refleks.",
        """PlayVitals adalah monitor telemetri gaming tanpa iklan, HUD melayang, crosshair FPS, dan lab latihan refleks untuk memantau perangkat secara langsung, menganalisis stabilitas sesi, serta melatih kecepatan reaksi di ponsel dan Android TV.

PENGHITUNG FPS LANGSUNG & PENGUKUR JANK FRAME-PACING
• Lacak durasi frame Choreographer secara real-time, angka FPS langsung, dan bar stabilitas ritme frame berwarna untuk mendeteksi stutter.
• Pantau durasi frame P95 serta persentase jank (Mulus, Jank Ringan, Patah-patah) guna evaluasi performa objektif.

HUD MELAYANG & LACI KONTROL CEPAT
• Pantau sisa RAM, latensi ping dengan gelombang 2 menit, suhu baterai, dan refresh rate (Hz) di atas game apa pun.
• Buka Laci Kontrol Cepat saat bertanding untuk stopwatch ronde, tombol crosshair, Jangan Ganggu, pembersih memori, dan pengatur waktu istirahat.
• 5 tema visual dengan pengaturan transparansi serta peringatan Eco 60 Hz otomatis.

PENGUJI POLLING RATE & DEADZONE SENTUH
• Uji frekuensi polling digitizer sentuh (60Hz / 120Hz / 240Hz+ Pro), interval sampel (ms), dan cakupan 4 tepi layar pada pad geser interaktif.
• Pastikan sensitivitas dan akurasi margin tepi pada layar refresh rate tinggi.

CROSSHAIR FPS & PROFIL PER GAME
• Pasang bidikan presisi dengan 6 gaya, warna, ukuran, dan opasitas khusus yang tersimpan otomatis untuk setiap game.

TILE PENGATURAN CEPAT, WIDGET & PINTASAN
• Nyalakan HUD langsung dari Tile Pengaturan Cepat, Widget layar utama, atau pintasan dinamis game favorit beserta pengingat jeda istirahat.

LAB REFLEKS 4 MODE & MODE SINYAL AUDIO
• Latih Kecepatan Reaksi, Blitz 12 Target, Gridshot 30d, dan Pelacakan Target 20d, termasuk mode isyarat audio tanpa akses mikrofon.
• Ekspor kartu skor PNG dan lihat grafik kemajuan akurasi maupun milidetik.

TARGET MINGGUAN, LENCANA & KONVERTER CM/360
• Atur target bermain mingguan, kumpulkan 8 lencana, bagikan kartu Rekap Mingguan PNG, dan konversi sensitivitas serta cm/360 antar game.

PANDUAN GFX, PDF/JSON, ANDROID TV & PRIVASI
• Rekomendasi GFX sesuai perangkat keras, pelatih cerdas lokal (plus BYOK Gemini opsional), ekspor PDF/JSON, dukungan Android TV, dan sinkronisasi Firebase Firestore opsional."""
    ),
    (
        "th",
        "Thai",
        "PlayVitals: HUD ไร้โฆษณา",
        "HUD เกมไร้โฆษณา วัด FPS สด จังหวะเฟรม ทดสอบความไวสัมผัส เป้าเล็งและแล็บตอบสนอง",
        """PlayVitals คือเครื่องมือวัดประสิทธิภาพเกมแบบไม่มีโฆษณา มาพร้อม HUD แบบลอย เป้าเล็ง FPS และห้องฝึกปฏิกิริยาสำหรับมือถือและ Android TV เพื่อดูสถานะเครื่องแบบสด วิเคราะห์ความเสถียร และฝึกความแม่นยำก่อนลงสนาม

ตัววัด FPS แบบสดและเกจจังหวะเฟรมภาพ (Frame-Pacing)
• วัดเวลาสร้างเฟรมภาพผ่าน Choreographer แบบเรียลไทม์ พร้อมแถบแสดงความเสถียรของเฟรมเรตแยกตามสีเพื่อตรวจจับอาการกระตุก
• ดูเวลาเฟรม P95 และเปอร์เซ็นต์เฟรมตก (ลื่นไหล, สะดุดเล็กน้อย, กระตุก) เพื่อวิเคราะห์สมรรถนะอย่างตรงไปตรงมา

HUD แบบลอยและลิ้นชักควบคุมด่วน
• ดู RAM ว่าง กราฟปิง 2 นาที อุณหภูมิแบตเตอรี่ และอัตรารีเฟรชหน้าจอ (Hz) ทับทุกเกมแบบเรียลไทม์
• เปิดลิ้นชักควบคุมด่วนระหว่างแข่งเพื่อใช้นาฬิกาจับเวลารอบ สลับเป้าเล็ง โหมดห้ามรบกวน เคลียร์หน่วยความจำ และตั้งเตือนพักสายตา
• 5 ธีมสี ปรับความโปร่งใสได้ พร้อมแจ้งเตือนประหยัดพลังงาน Eco 60 Hz อัตโนมัติ

เครื่องมือวัด Polling Rate สัมผัสและตรวจจับ Deadzone
• วัดความถี่การตอบสนองของการสัมผัสจริง (60Hz / 120Hz / 240Hz+ Pro) ช่วงเวลาส่งข้อมูล (ms) และพื้นที่ครอบคลุมขอบทั้ง 4 ด้าน
• ทดสอบการลากนิ้วบนหน้าจอความถี่สูงเพื่อความแม่นยำในจังหวะยิง

เป้าเล็ง FPS แบบปรับแต่งได้และโปรไฟล์รายเกม
• ตั้งค่าเป้าเล็ง 6 รูปแบบ เลือกสี ขนาด ความทึบ และบันทึกค่าอัตโนมัติแยกตามแต่ละเกม

ไทล์ตั้งค่าด่วน วิดเจ็ต และทางลัดเกม
• เปิด HUD ทันทีจากแถบตั้งค่าด่วน วิดเจ็ตหน้าจอหลัก หรือทางลัดเกมโปรด พร้อมตัวจับเวลาเตือนพัก

ห้องฝึก 4 โหมดและโหมดสัญญาณเสียง
• ฝึกความเร็วปฏิกิริยา Blitz 12 เป้า Gridshot 30 วินาที และติดตามเป้า 20 วินาที พร้อมโหมดเสียงเตือนโดยไม่ใช้ไมโครโฟน
• ส่งออกการ์ดคะแนน PNG และติดตามกราฟความก้าวหน้า

เป้าหมายรายสัปดาห์ เหรียญตรา และตัวแปลง cm/360
• ตั้งเป้าเวลาเล่นรายสัปดาห์ สะสม 8 เหรียญตรา แชร์การ์ดสรุปรายสัปดาห์ PNG และแปลงค่าความไวเมาส์กับ cm/360 ข้ามเกมได้แม่นยำ

คู่มือ GFX, PDF/JSON, Android TV และความเป็นส่วนตัว
• แนะนำค่า GFX ตามสเปกจริง โค้ชอัจฉริยะในเครื่อง (รองรับ Gemini BYOK ทางเลือก) ส่งออก PDF/JSON และซิงค์ Firebase Firestore ตามต้องการ"""
    ),
    (
        "tr-TR",
        "Turkish",
        "PlayVitals: Reklamsız Oyun HUD",
        "Reklamsız oyun HUD'u, canlı FPS, kare gecikme çubuğu, dokunma testi ve nişangah.",
        """PlayVitals; mobil ve Android TV oyuncularının canlı donanım verilerini izlemesi, oturum kararlılığını analiz etmesi ve tepki süresini geliştirmesi için tasarlanmış reklamsız bir telemetri monitörü, yüzen HUD, FPS nişangahı ve refleks laboratuvarıdır.

CANLI FPS SAYACI VE FRAME-PACING JANK ÖLÇER
• Choreographer ile gerçek zamanlı kare süreleri, anlık FPS ve mikro takılmaları tespit eden renk kodlu kare düzeni çubuğu.
• P95 kare sürelerini ve takılma yüzdesini (Akıcı, Hafif Takılma, Takılma) izleyerek akıcılığı tarafsızca değerlendirin.

YÜZEN HUD VE HIZLI KONTROL ÇEKMECESİ
• Her oyunun üzerinde boş RAM, 2 dakikalık ping dalga grafiği, pil sıcaklığı ve ekran yenileme hızını (Hz) canlı izleyin.
• Maç ortasında hızlı kontrol çekmecesini açarak tur kronometresi, nişangah anahtarı, Rahatsız Etmeyin, bellek temizleme ve mola sayacına ulaşın.
• 5 görsel tema, ayarlanabilir opaklık ve otomatik Eco 60 Hz uyarısı.

DOKUNMA TAZELENME HIZI VE ÖLÜ BÖLGE TESTİ
• Gerçek dokunma algılama hızını (60Hz / 120Hz / 240Hz+ Pro), örnekleme aralığını (ms) ve 4 kenar kapsama oranını ölçün.
• Yüksek yenileme hızlı ekranlarda kenar hassasiyetini ve tepkiselliği doğrulayın.

ÖZEL FPS NİŞANGAHI VE OYUN PROFİLLERİ
• 6 stil, renk, boyut ve opaklık seçenekli hassas FPS nişangahı oluşturun; her oyun için ayrı profil kaydedin.

HIZLI AYAR KAROSU, WIDGET VE KISAYOLLAR
• Android Hızlı Ayarlar karosundan, ana ekran widget'ından veya favori oyun kısayollarından HUD'u anında başlatın ve mola hatırlatıcısı ekleyin.

4 MODLU REFLEKS, NİŞAN VE SESLİ UYARI LABORATUVARI
• Tepki Hızı, 12 Hedef Blitz, 30sn Gridshot ve 20sn Hedef Takibi ile ısının; mikrofon erişimi gerektirmeyen Sesli Uyarı Modu ile çalışın.
• Paylaşılabilir PNG skor kartları dışa aktarın ve ilerleme grafiklerini inceleyin.

HAFTALIK HEDEFLER, ROZETLER VE CM/360 DÖNÜŞTÜRÜCÜ
• Haftalık oyun hedefleri belirleyin, 8 rozet kazanın, Haftalık Özet PNG kartı paylaşın ve oyunlar arası hassasiyet ile cm/360 dönüştürün.

GFX REHBERİ, PDF/JSON, ANDROID TV VE GİZLİLİK
• Donanıma uygun GFX önerileri, cihaz içi akıllı koç (isteğe bağlı Gemini BYOK ile), PDF/JSON dışa aktarma, Android TV desteği ve isteğe bağlı Firebase Firestore eşitlemesi."""
    ),
    (
        "pl-PL",
        "Polish",
        "PlayVitals: HUD Bez Reklam",
        "HUD bez reklam, FPS na żywo, pacing klatek, test próbkowania dotyku i celownik.",
        """PlayVitals to wolny od reklam monitor telemetrii w grach, pływający panel HUD, celownik FPS i laboratorium refleksu dla smartfonów i Android TV, które pomagają śledzić parametry sprzętu na żywo i ćwiczyć czas reakcji.

LICZNIK FPS NA ŻYWO I WSKAŹNIK STABILNOŚCI KLATEK
• Dokładny pomiar klatek przez Choreographer, odczyt FPS na żywo i kolorowy pasek frame-pacingu wykrywający mikro-przycięcia.
• Odczyt czasu P95 i procentu zacięć (Płynnie, Drobne zacięcia, Przycięcia) do rzetelnej oceny stabilności.

PŁYWAJĄCY HUD I SZUFLADA SZYBKICH STEROWNIKÓW
• Monitoruj wolny RAM, ping z 2-minutowym wykresem, temperaturę baterii oraz odświeżanie (Hz) nad dowolną grą.
• Rozwiń szufladę w trakcie meczu, aby użyć stopera rundy, przełącznika celownika, trybu Nie przeszkadzać, czyszczenia pamięci i przypomnienia o przerwie.
• 5 motywów wizualnych, regulacja przezroczystości oraz ostrzeżenie Eco 60 Hz.

TESTER CZĘSTOTLIWOŚCI DOTYKU I MARTWYCH STREF
• Zmierz faktyczne próbkowanie digitizera (60Hz / 120Hz / 240Hz+ Pro), interwał próbkowania (ms) i pokrycie 4 krawędzi.
• Płytka dotykowa do badania responsywności i marginesów na ekranach z wysokim odświeżaniem.

CELOWNIK FPS I PROFILE DLA GIER
• Ustaw precyzyjny celownik (6 stylów, kolor, rozmiar i krycie) z automatycznym zapisem profilu dla każdej gry.

KAFELEK SZYBKICH USTAWIEŃ, WIDŻET I SKRÓTY
• Włączaj HUD bezpośrednio z Szybkich ustawień, widżetu ekranu głównego lub dynamicznych skrótów ulubionych gier.

4-TRYBOWY TRENING REFLEKSU I SYGNAŁ AUDIO
• Ćwicz Szybkość reakcji, Blitz 12 celów, Gridshot 30s oraz Śledzenie celu 20s, a także tryb sygnału dźwiękowego bez dostępu do mikrofonu.
• Eksportuj karty wyników PNG i analizuj wykresy postępów.

CELE TYGODNIOWE, ODZNAKI I KONWERTER CM/360
• Ustawiaj tygodniowe cele gry, zdobywaj 8 odznak, udostępniaj kartę podsumowania tygodnia PNG oraz przeliczaj czułość i cm/360.

PRZEWODNIK GFX, PDF/JSON, ANDROID TV I PRYWATNOŚĆ
• Zalecenia GFX dopasowane do sprzętu, lokalny trener offline (z opcjonalnym Gemini BYOK), raporty PDF/JSON, obsługa Android TV i opcjonalna chmura Firebase Firestore."""
    ),
    (
        "nl-NL",
        "Dutch",
        "PlayVitals: HUD Zonder Ads",
        "Reclamevrije gaming-HUD, live FPS, frame-pacingbalk, touchtest en vizier.",
        """PlayVitals is een reclamevrije telemetriemonitor, zwevende gaming-HUD, FPS-vizier en reflextrainingslab voor mobiel en Android TV om hardwarewaarden live te volgen, sessies te analyseren en je reactietijd te verscherpen.

LIVE FPS-TELLER & FRAME-PACING JANK-METER
• Volg Choreographer frametijden in real-time, live FPS-uitlezing en kleurgecodeerde frame-pacingbalk om micro-stotters op te sporen.
• Bekijk P95 frametijden en haperingspercentages (Soepel, Lichte jank, Haperend) voor objectieve analyse.

ZWEVENDE HUD & SNELLE BEDIENINGSLADE
• Volg vrije RAM, netwerkping met een 2-minutengolfvorm, batterijtemperatuur en verversingssnelheid (Hz) boven elke game.
• Klap tijdens een match de lade uit voor een rondestopwatch, vizierschakelaar, Niet storen, geheugenopschoning en pauzetimer.
• 5 visuele thema's met instelbare dekking en automatische Eco 60 Hz-melding.

TOUCHSAMPLING & DEADZONE TESTER
• Meet de daadwerkelijke touch-pollingfrequentie (60Hz / 120Hz / 240Hz+ Pro), sample-interval (ms) en bereik langs alle 4 randen.
• Interactief testvlak om aanraakgevoeligheid en randmarges op snelle schermen te controleren.

AANGEPAST FPS-VIZIER & GAMEPROFIELEN
• Toon een nauwkeurig richtkruis met 6 stijlen, eigen kleur, grootte en dekking, met automatische profielen per game.

SNELLE INSTELLINGEN, WIDGET & SNELKOPPELINGEN
• Start de HUD vanuit de tegel Snelle instellingen, de startschermwidget of dynamische snelkoppelingen voor favoriete games inclusief pauzeherinnering.

4-STANDEN REFLEX- & VOLGLAB + AUDIOSIGNAAL
• Train met Reactiesnelheid, 12-doelen Blitz, 30s Gridshot en 20s Doelvolgen, plus een geluidssignaalmodus zonder microfoonrechten.
• Deel PNG-scorekaarten en volg nauwkeurigheids- en ms-grafieken.

WEEKDOELEN, BADGES & CM/360-OMZETTER
• Stel wekelijkse speeltijddoelen in, verdien 8 badges, deel een Weekoverzicht PNG-kaart en reken gevoeligheid en cm/360 om tussen games.

GFX-GIDS, PDF/JSON, ANDROID TV & PRIVACY
• Hardware-specifieke GFX-tips, lokale slimme coach (met optionele Gemini BYOK), PDF/JSON-export, Android TV-support en optionele Firebase Firestore-sync."""
    ),
    (
        "sv-SE",
        "Swedish",
        "PlayVitals: HUD Utan Reklam",
        "Reklamfri spel-HUD, live-FPS, frame-pacing, pekskärmstest och sikte.",
        """PlayVitals är en reklamfri telemetrimonitor, flytande spel-HUD, FPS-sikte och reflexlabb för mobil och Android TV som hjälper dig övervaka hårdvara i realtid, analysera sessioner och vässa reaktionssnabbheten.

LIVE-FPS OCH FRAME-PACING JANK-MÄTARE
• Exakt mätning av bildrutor via Choreographer, live-FPS och färgkodad frame-pacing-stapel för att upptäcka mikroryck.
• Övervaka P95-bildtider och ryckprocent (Jämn, Småryckig, Hackig) för objektiv prestandabedömning.

FLYTANDE HUD & SNABBLÅDA FÖR KONTROLLER
• Följ ledigt RAM, nätverksping med 2-minuterskurva, batteritemperatur och uppdateringsfrekvens (Hz) ovanpå vilket spel som helst.
• Fäll ut snabbkontrollerna i matchen för rundtimer, siktreglage, Stör ej, minnesrensning och paustimer.
• 5 visuella teman med justerbar opacitet och Eco 60 Hz-varning.

TESTARE FÖR TOUCH-POLLING & DÖD ZON
• Mät verklig touch-avläsning (60Hz / 120Hz / 240Hz+ Pro), intervall (ms) och kanttäckning på den interaktiva testytan.
• Kontrollera pekskärmens responsivitet och kantmarginaler på skärmar med hög uppdateringsfrekvens.

ANPASSAT FPS-SIKTE & SPELPROFILER
• Visa ett precisionssikte med 6 stilar, färg, storlek och opacitet som sparas separat för varje spel.

SNABBINSTÄLLNINGAR, WIDGET & GENVÄGAR
• Starta HUD från Androids snabbinställningar, hemskärmswidget eller dynamiska genvägar till favoritspel med valfri pauspåminnelse.

4-LÄGES REFLEX- & SPÅRNINGSLABB + LJUDSIGNAL
• Träna Reaktionshastighet, 12-måls Blitz, 30s Gridshot och 20s Målspårning inklusive ljudsignalläge utan mikrofonåtkomst.
• Exportera PNG-resultatkort och följ dina framsteg i diagram.

VECKOMÅL, UTMÄRKELSER & CM/360-OMVANDLARE
• Sätt veckomål för speltid, lås upp 8 märken, dela ditt veckosammandrag som PNG-kort och konvertera känslighet och cm/360 mellan spel.

GFX-GUIDE, PDF/JSON, ANDROID TV & INTEGRITET
• Hårdvaruanpassade GFX-råd, lokal smart coach (och valfri Gemini BYOK), PDF/JSON-export, Android TV-stöd och valfri Firebase Firestore-synk."""
    ),
    (
        "da-DK",
        "Danish",
        "PlayVitals: HUD Uden Reklamer",
        "Reklamefri spil-HUD, live-FPS, frame-pacing-bjælke, touch-lab og sigtekorn.",
        """PlayVitals er en reklamefri telemetrimonitor, flydende spil-HUD, FPS-sigtekorn og reflekstræningslab til mobil og Android TV, der hjælper dig med at overvåge hardware i realtid, analysere sessioner og skærpe reaktionstiden.

LIVE-FPS OG FRAME-PACING JANK-MÅLER
• Registrer Choreographer-billedtider i realtid, vis live-FPS og farvekodet frame-pacing-bjælke til at opdage småhak.
• Aflæs P95-tider og hak-procentdel (Flydende, Mindre hak, Hakker) for objektiv spilevaluering.

FLYTANDE HUD & HURTIGKONTROL-SKUFFE
• Overvåg ledig RAM, netværksping med 2-minutters graf, batteritemperatur og skærmens opdateringshastighed (Hz) oven på ethvert spil.
• Fold skuffen ud under kampen for rundestopur, sigtekorn, Forstyr ikke, hukommelsesrensning og pausetimer.
• 5 visuelle temaer med justerbar gennemsigtighed samt automatisk Eco 60 Hz-advarsel.

TESTER AF TOUCH-POLLING & DØDZONE
• Mål den reelle berøringsfrekvens (60Hz / 120Hz / 240Hz+ Pro), prøveinterval (ms) og dækning af 4 kanter på testfladen.
• Bekræft berøringsrespons og kantpræcision på skærme med høj opdateringsfrekvens.

TILPASSET FPS-SIGTEKORN & SPILPROFILER
• Tilpas et præcisionssigte med 6 stilarter, farve, størrelse og gennemsigtighed samt automatiske profiler pr. spil.

HURTIGINDSTILLINGER, WIDGET & GENVEJE
• Start HUD direkte fra Hurtigindstillinger, hjemmeskærmswidget eller dynamiske favoritspilgenveje med valgfri pausepåmindelse.

4-TRINS REFLEKS- & SPORINGSLAB + LYDSIGNAL
• Træn med Reaktionshastighed, 12-måls Blitz, 30s Gridshot og 20s Målsporing samt lydsignaltilstand uden mikrofonadgang.
• Eksporter PNG-resultatkort og følg din udvikling på grafer.

UGENTLIGE MÅL, BADGES & CM/360-OMREGNER
• Sæt ugentlige spilletidsmål, optjen 8 badges, del dit ugentlige PNG-opsummeringskort, og omregn følsomhed samt cm/360 mellem spil.

GFX-GUIDE, PDF/JSON, ANDROID TV & PRIVATLIV
• Hardwarebaserede GFX-tips, lokal smart coach (plus valgfri Gemini BYOK), PDF/JSON-rapporter, Android TV-support og valgfri Firebase Firestore-synk."""
    ),
    (
        "fi-FI",
        "Finnish",
        "PlayVitals: HUD Ei Mainoksia",
        "Mainokseton peli-HUD, live-FPS, ruututahdistus, kosketustesti ja tähtäin.",
        """PlayVitals on mainokseton pelaamisen telemetriamonitori, kelluva HUD, FPS-tähtäin ja refleksilaboratorio mobiiliin ja Android TV:hen – suunniteltu laitteiston reaaliaikaiseen seurantaan, sessioanalyyseihin ja reaktioharjoitteluun.

LIVE-FPS JA RUUTUTAHDISTUKSEN (FRAME-PACING) MITTARI
• Seuraa reaaliaikaisia Choreographer-kehysaikoja, live-FPS-lukemaa ja värikoodattua tahdistuspalkkia mikronypyn havaitsemiseen.
• Mittaa P95-kehysajat ja nykimisprosentti (Tasainen, Pieni nypytys, Pätkivä) puolueetonta arviointia varten.

KELLUVA HUD & PIKAOHJAINVALIKKO
• Seuraa vapaata RAM-muistia, 2 minuutin ping-käyrää, akun lämpötilaa ja virkistystaajuutta (Hz) minkä tahansa pelin päällä.
• Avaa pikaohjain kesken ottelun: kierrossekuntikello, tähtäinkytkin, Älä häiritse, muistinvapautus ja taukokello.
• 5 visuaalista teemaa, säädettävä läpinäkyvyys ja Eco 60 Hz -varoitus.

KOSKETUSTAAJUUDEN JA KUOLLEEN KULMAN TESTAAJA
• Mittaa todellinen kosketustaajuus (60Hz / 120Hz / 240Hz+ Pro), näyteväli (ms) ja neljän reunan kattavuus pyyhkäisypinnalla.
• Varmista kosketustarkkuus ja reunamarginaalit nopeilla näytöillä.

MUOKATTAVA FPS-TÄHTÄIN & PELIPROFIILIT
• Aseta tarkkuustähtäin (6 tyyliä, väri, koko, läpinäkyvyys) pelikohtaisilla profiileilla.

PIKA-ASETUSRUUTU, WIDGET & PIKAKUVAKKEET
• Käynnistä HUD suoraan pika-asetuksista, aloitusnäytön widgetistä tai suosikkipelien pikakuvakkeista taukohälytyksen kera.

4 TILAN REFLEKSI- & SEURANTALABRA + ÄÄNIMERKKI
• Harjoittele Reaktionopeus-, 12 kohteen Blitz-, 30s Gridshot- ja 20s Seurantatiloissa, myös ilman mikrofonia toimivalla äänimerkkitilalla.
• Jaa PNG-tuloskortit ja seuraa kehityskäyriä.

VIIKKOTAVOITTEET, MERKIT & CM/360-MUUNNIN
• Aseta viikoittaiset peliaikatavoitteet, kerää 8 merkkiä, jaa viikkoyhteenvedon PNG-kortti ja muunna herkkyys sekä cm/360 pelien välillä.

GFX-OPAS, PDF/JSON, ANDROID TV & TIETOSUOJA
• Laitekohtaiset GFX-suositukset, paikallinen älyvalmentaja (sekä valinnainen Gemini BYOK), PDF/JSON-vienti, Android TV ja valinnainen Firebase Firestore -synkronointi."""
    ),
    (
        "nb-NO",
        "Norwegian",
        "PlayVitals: HUD Uten Reklame",
        "Reklamefri spill-HUD, live-FPS, frame-pacing-søyle, berøringstest og sikte.",
        """PlayVitals er en reklamefri telemetrimonitor, flytende spill-HUD, FPS-sikte og reflekslaboratorium for mobil og Android TV som lar deg overvåke maskinvare i sanntid, analysere økter og trene reaksjonstid.

LIVE FPS-TELLER OG FRAME-PACING JANK-MÅLER
• Spor sanntids Choreographer-rammetider, se live FPS og fargekodet frame-pacing-søyle for å avdekke mikronykk.
• Følg med på P95-rammetider og hakkeprosent (Jevn, Lett hakking, Ujevn) for nøyaktig ytelseskontroll.

FLYTENDE HUD & HURTIGKONTROLL-SKUFF
• Følg ledig RAM, nettverksping med 2-minutters graf, batteritemperatur og oppdateringsfrekvens (Hz) over ethvert spill.
• Trekk ut hurtigkontrollene under kamp for rundestoppeklokke, siktebryter, Ikke forstyrr, minnefrigjøring og pausetimer.
• 5 visuelle temaer med justerbar gjennomsiktighet og automatisk Eco 60 Hz-varsel.

TESTER FOR BERØRINGSRATE & DØDSONE
• Test reell berøringsfrekvens (60Hz / 120Hz / 240Hz+ Pro), intervall (ms) og dekning langs alle 4 kanter.
• Bruk den interaktive flaten for å verifisere presisjon og kantmarginer på raske skjermer.

TILPASSET FPS-SIKTE & SPILLPROFILER
• Velg mellom 6 siktestiler med egen farge, størrelse og opasitet, lagret automatisk per spill.

HURTIGINNSTILLING, WIDGET & SNARVEIER
• Start HUD-en fra hurtiginnstillinger, startskjermwidget eller dynamiske snarveier til favorittspill, med valgfri pausepåminnelse.

4-MODUS REFLEKS- & SPORINGSLAB + LYDSIGNAL
• Tren Reaksjonshastighet, 12-måls Blitz, 30s Gridshot og 20s Målsporing, inkludert lydsignalmodus uten mikrofontilgang.
• Eksporter PNG-resultatkort og følg fremgangen i diagrammer.

UKEMÅL, MERKER & CM/360-KONVERTERER
• Sett ukentlige spilletidsmål, lås opp 8 merker, del ditt ukentlige PNG-oppsummeringskort og konverter følsomhet og cm/360 mellom spill.

GFX-GUIDE, PDF/JSON, ANDROID TV & PERSONVERN
• Maskinvaretilpassede GFX-råd, lokal smart coach (med valgfri Gemini BYOK), PDF/JSON-eksport, Android TV og valgfri Firebase Firestore-synk."""
    ),
    (
        "hu-HU",
        "Hungarian",
        "PlayVitals: HUD Reklám Nélkül",
        "Reklámmentes játék HUD, élő FPS, frame-pacing sáv, érintésteszt és célkereszt.",
        """A PlayVitals egy reklámmentes játéktelemetria-monitor, lebegő HUD, FPS célkereszt és reflexlabor mobilra és Android TV-re, amellyel élőben figyelheted a hardvert, elemezheted a meneteidet és fejlesztheted a reakcióidődet.

ÉLŐ FPS SZÁMLÁLÓ ÉS KÉPKOCKA-IDŐZÍTÉS (FRAME-PACING) MÉRŐ
• Valós idejű Choreographer képkocka-idők, élő FPS kijelzés és színkódolt frame-pacing sáv a mikroakadozások kiszűrésére.
• Kísérd figyelemmel a P95 időket és az akadozási arányt (Sima, Enyhe akadozás, Ugrálás) a stabilitás ellenőrzéséhez.

LEBEGŐ HUD ÉS GYORSVEZÉRLŐ FIÓK
• Kövesd a szabad RAM-ot, a 2 perces ping hullámgörbét, az akkumulátor hőmérsékletét és a képfrissítést (Hz) bármely játék felett.
• Nyisd ki a gyorsvezérlő fiókot meccs közben: köridőmérő, célkereszt kapcsoló, Ne zavarjanak, memória-ürítés és szünetidőzítő.
• 5 vizuális téma állítható átlátszósággal és Eco 60 Hz figyelmeztetéssel.

ÉRINTÉSI LEKÉRDEZÉSI SEBESSÉG ÉS HOLTTÉR TESZTELŐ
• Mérd a valós érintési frekvenciát (60Hz / 120Hz / 240Hz+ Pro), mintavételi időt (ms) és a 4 szélső él lefedettségét.
• Interaktív felületen tesztelheted az érintés pontosságát nagy képfrissítésű kijelzőkön.

EGYEDI FPS CÉLKERESZT ÉS JÁTÉKPROFILOK
• Állíts be 6 stílusú, színezhető és méretezhető célkeresztet játékonkénti automatikus profilokkal.

GYORSBEÁLLÍTÁS CSEMPÉK, WIDGET ÉS PARANCSIKONOK
• Indítsd a HUD-ot a Gyorsbeállítások csempéről, a kezdőképernyő widgetről vagy a kedvenc játékok parancsikonjairól szünet-emlékeztetővel.

4 MÓDOS REFLEXLABOR ÉS HANGJELZÉS ÜZEMMÓD
• Gyakorolj Reakciósebesség, 12 célpontos Blitz, 30 mp Gridshot és 20 mp Célkövetés módban, mikrofon nélküli hangjelzéses opcióval.
• Oszd meg az eredménykártyát PNG-ként és kövesd a fejlődési grafikonokat.

HETI CÉLOK, JELVÉNYEK ÉS CM/360 ÁTVÁLTÓ
• Állíts be heti játékidő-célokat, szerezz 8 jelvényt, oszd meg a heti összefoglaló PNG kártyát, és váltsd át az érzékenységet és a cm/360 értéket.

GFX ÚTMUTATÓ, PDF/JSON, ANDROID TV ÉS ADATVÉDELEM
• Hardver alapú GFX javaslatok, helyi intelligens edző (opcionális Gemini BYOK-kal), PDF/JSON export, Android TV és opcionális Firebase Firestore szinkronizálás."""
    ),
    (
        "ro",
        "Romanian",
        "PlayVitals: HUD Fără Reclame",
        "HUD fără reclame, FPS live, bară frame-pacing, test tactil și reticul.",
        """PlayVitals este un monitor de telemetrie fără reclame, HUD flotant, reticul FPS și laborator de reflexe pentru telefon și Android TV, creat pentru a urmări hardware-ul în timp real, a analiza sesiunile și a exersa reacția.

CONTOR FPS LIVE ȘI MONITOR RITM CADRE (FRAME-PACING)
• Înregistrează timpii exacți de cadru prin Choreographer, afișare FPS live și bară colorată pentru depistarea micro-sacadărilor.
• Monitorizează timpii P95 și procentul de instabilitate (Fluid, Sacadare minoră, Instabil) pentru o evaluare fidelă a jocului.

HUD FLOTANT ȘI SERTAR DE CONTROALE RAPIDE
• Monitorizează RAM liberă, ping-ul cu grafic pe 2 minute, temperatura bateriei și rata Hz peste orice joc.
• Deschide sertarul rapid în meci pentru cronometru de rundă, reticul FPS, Nu deranjați, eliberare memorie și cronometru de pauză.
• 5 teme vizuale cu opacitate reglabilă și alertă Eco 60 Hz.

TESTER RATĂ DE INTEROGARE TACTILĂ ȘI ZONĂ MOARTĂ
• Măsoară frecvența reală de eșantionare a atingerii (60Hz / 120Hz / 240Hz+ Pro), intervalul (ms) și acoperirea celor 4 margini.
• Suprafață tactilă interactivă pentru verificarea preciziei pe ecrane rapide.

RETICUL FPS PERSONALIZAT ȘI PROFILE PE JOC
• Alege din 6 stiluri de reticul cu culoare, dimensiune și opacitate ajustabile, salvate automat pentru fiecare joc.

DALĂ RAPIDĂ, WIDGET ȘI SCURTĂTURI
• Pornește HUD-ul din Setări rapide, widget-ul de acasă sau scurtăturile dinamice ale jocurilor favorite, cu memento de pauză.

ANTRENAMENT ÎN 4 MODURI ȘI SEMNAL AUDIO
• Exersează cu Viteză de reacție, Blitz 12 ținte, Gridshot 30s și Urmărire țintă 20s, inclusiv mod cu semnal audio fără microfon.
• Exportă carduri PNG cu scoruri și urmărește graficele de progres.

OBIECTIVE SĂPTĂMÂNALE, INSIGNE ȘI CONVERSIE CM/360
• Stabilește ținte săptămânale, deblochează 8 insigne, distribuie cardul PNG cu recapitularea săptămânii și convertește sensibilitatea și cm/360.

GHID GFX, PDF/JSON, ANDROID TV ȘI CONFIDENȚIALITATE
• Presetări GFX adaptate hardware-ului, antrenor local offline (și Gemini BYOK opțional), export PDF/JSON, suport Android TV și sincronizare Firebase Firestore opțională."""
    ),
    (
        "cs-CZ",
        "Czech",
        "PlayVitals: HUD Bez Reklam",
        "Herní HUD bez reklam, živé FPS, plynulost snímků, test dotyku a zaměřovač.",
        """PlayVitals je monitor herní telemetrie bez reklam, plovoucí HUD, FPS zaměřovač a tréninková laboratoř pro mobil i Android TV, které mobilním hráčům pomáhají sledovat hardware živě, vyhodnocovat relace a zlepšovat reakce.

ŽIVÉ POČÍTADLO FPS A MĚŘIČ PLYNULOSTI SNÍMKŮ
• Přesný záznam časů snímků přes Choreographer, živá hodnota FPS a barevný indikátor plynulosti pro odhalení mikro-zadrhávání.
• Sledujte časy P95 a procento trhání (Plynulé, Mírné trhání, Trhání) pro objektivní posouzení výkonu.

PLOVOUCÍ HUD A PANEL RYCHLÝCH OVLADAČŮ
• Sledujte volnou RAM, odezvu sítě (ping) s 2minutovým grafem, teplotu baterie a obnovovací frekvenci (Hz) nad jakoukoli hrou.
• Během zápasu vysuňte rychlý panel se stopkami kola, přepínačem zaměřovače, režimem Nerušit, uvolněním paměti a časovačem přestávky.
• 5 vizuálních motivů, nastavení průhlednosti a upozornění Eco 60 Hz.

TESTER DOTYKOVÉ FREKVENCE A MRTVÝCH ZÓN
• Změřte skutečnou vzorkovací frekvenci dotyku (60Hz / 120Hz / 240Hz+ Pro), interval (ms) a pokrytí 4 hran na dotykové ploše.
• Prověřte odezvu dotykové vrstvy a přesnost okrajů na displejích s vysokou frekvencí.

VLASTNÍ FPS ZAMĚŘOVAČ A PROFILY HER
• Vyberte si z 6 stylů zaměřovače, upravte barvu, velikost i průhlednost a uložte profil pro každou hru zvlášť.

DLAŽDICE RYCHLÉHO NASTAVENÍ, WIDGET A ZKRATKY
• Spouštějte HUD z Rychlého nastavení, widgetu na ploše nebo dynamických zkratek oblíbených her včetně připomenutí přestávky.

4 REŽIMY TRÉNINKU A ZVUKOVÝ SIGNÁL
• Zahřejte se v režimech Rychlost reakce, Blitz 12 cílů, Gridshot 30s a Sledování cíle 20s včetně zvukového režimu bez přístupu k mikrofonu.
• Sdílejte výsledkové karty v PNG a sledujte grafy pokroku.

TÝDENNÍ CÍLE, ODZNAKY A PŘEVODNÍK CM/360
• Plňte týdenní herní cíle, získejte 8 odznaků, sdílejte týdenní přehledovou PNG kartu a přepočítávejte citlivost i cm/360 mezi hrami.

PRŮVODCE GFX, PDF/JSON, ANDROID TV A SOUKROMÍ
• Grafické tipy dle hardwaru, lokální chytrý kouč (s volitelným Gemini BYOK), export PDF/JSON, Android TV a volitelná synchronizace Firebase Firestore."""
    ),
    (
        "el-GR",
        "Greek",
        "PlayVitals: HUD Χωρίς Ads",
        "HUD gaming χωρίς διαφημίσεις, ζωντανά FPS, ρυθμός καρέ, δοκιμή αφής & στόχαστρο.",
        """Το PlayVitals είναι ένα εργαλείο τηλεμετρίας χωρίς διαφημίσεις, πλωτό HUD, στόχαστρο FPS και εργαστήριο αντανακλαστικών για κινητά και Android TV, για ζωντανή παρακολούθηση υλικού, ανάλυση συνεδριών και εξάσκηση ακρίβειας.

ΜΕΤΡΗΤΗΣ FPS ΖΩΝΤΑΝΑ ΚΑΙ ΡΥΘΜΟΣ ΚΑΡΕ (FRAME-PACING)
• Απευθείας μέτρηση χρόνων καρέ μέσω Choreographer, ζωντανά FPS και έγχρωμη ράβδος ομαλότητας για εντοπισμό μικροκολλημάτων.
• Παρακολούθηση P95 και ποσοστού κολλήματος (Ομαλό, Ελαφρύ κόλλημα, Διακοπές) για αντικειμενικό έλεγχο απόδοσης.

ΠΛΩΤΟ HUD ΚΑΙ ΣΥΡΤΑΡΙ ΓΡΗΓΟΡΟΥ ΕΛΕΓΧΟΥ
• Παρακολουθήστε ελεύθερη RAM, ping με καμπύλη 2 λεπτών, θερμοκρασία μπαταρίας και Hz πάνω από κάθε παιχνίδι.
• Ανοίξτε το συρτάρι γρήγορου ελέγχου μέσα στον αγώνα για χρονόμετρο γύρου, στόχαστρο, Μην ενοχλείτε, καθαρισμό μνήμης και χρονόμετρο διαλείμματος.
• 5 οπτικά θέματα, ρύθμιση αδιαφάνειας και ειδοποίηση Eco 60 Hz.

ΕΛΕΓΚΤΗΣ ΔΕΙΓΜΑΤΟΛΗΨΙΑΣ ΑΦΗΣ ΚΑΙ ΝΕΚΡΗΣ ΖΩΝΗΣ
• Μετρήστε τον πραγματικό ρυθμό αφής (60Hz / 120Hz / 240Hz+ Pro), διάστημα (ms) και κάλυψη των 4 άκρων.
• Διαδραστική επιφάνεια για έλεγχο ακρίβειας στις οθόνες υψηλού ρυθμού ανανέωσης.

ΠΡΟΣΑΡΜΟΣΜΕΝΟ ΣΤΟΧΑΣΤΡΟ FPS & ΠΡΟΦΙΛ ΠΑΙΧΝΙΔΙΩΝ
• Επιλέξτε 6 στυλ, χρώμα, μέγεθος και αδιαφάνεια με αυτόματη αποθήκευση ανά παιχνίδι.

ΠΛΑΚΙΔΙΟ ΓΡΗΓΟΡΩΝ ΡΥΘΜΙΣΕΩΝ, WIDGET & ΣΥΝΤΟΜΕΥΣΕΙΣ
• Ενεργοποιήστε το HUD από τις Γρήγορες ρυθμίσεις, το widget αρχικής οθόνης ή τις συντομεύσεις αγαπημένων παιχνιδιών με υπενθύμιση διαλείμματος.

ΑΣΚΗΣΕΙΣ 4 ΛΕΙΤΟΥΡΓΙΩΝ & ΗΧΗΤΙΚΟ ΣΗΜΑ
• Προθερμανθείτε με Ταχύτητα αντίδρασης, Blitz 12 στόχων, Gridshot 30s και Παρακολούθηση στόχου 20s με λειτουργία ηχητικού σήματος χωρίς μικρόφωνο.
• Εξάγετε κάρτες σκορ PNG και παρακολουθήστε γραφήματα προόδου.

ΕΒΔΟΜΑΔΙΑΙΟΙ ΣΤΟΧΟΙ, ΣΗΜΑΤΑ & ΜΕΤΑΤΡΟΠΕΑΣ CM/360
• Θέστε εβδομαδιαίους στόχους, ξεκλειδώστε 8 σήματα, μοιραστείτε την κάρτα εβδομαδιαίας ανασκόπησης PNG και μετατρέψτε ευαισθησία και cm/360.

ΟΔΗΓΟΣ GFX, PDF/JSON, ANDROID TV & ΑΠΟΡΡΗΤΟ
• Προτάσεις GFX ανά συσκευή, τοπικός έξυπνος προπονητής (με προαιρετικό Gemini BYOK), εξαγωγή PDF/JSON, Android TV και προαιρετικό Firebase Firestore."""
    ),
    (
        "he-IL",
        "Hebrew",
        "PlayVitals: HUD ללא פרסומות",
        "תצוגת HUD ללא פרסומות, מדידת FPS חיה, קצב פריימים, בדיקת מגע וכוונת.",
        """PlayVitals היא אפליקציית טלמטריה למשחקים ללא פרסומות, תצוגת HUD צפה, כוונת FPS ומעבדת רפלקסים למובייל ול-Android TV למעקב בזמן אמת אחר החומרה, ניתוח סשנים ושיפור מהירות התגובה.

מונה FPS חי ומד קצב פריימים (Frame-Pacing)
• מעקב בזמן אמת אחר זמני פריימים ב-Choreographer, קריאת FPS חיה ופס יציבות צבעוני לאיתור נפילות וקפיצות.
• צפייה בזמני פריימים P95 ואחוז תקיעות (חלק, גמגום קל, לא יציב) להערכת ביצועים מדויקת.

תצוגת HUD צפה ומגירת פקדים מהירה
• עקבו אחר זיכרון RAM פנוי, השהיית פינג עם גרף של 2 דקות, טמפרטורת סוללה וקצב רענון (Hz) מעל כל משחק.
• פתחו את מגירת הפקדים המהירה באמצע המשחק לשעון עצר לסיבוב, החלפת כוונת, מצב 'נא לא להפריע', ניקוי זיכרון וטיימר הפסקה.
• 5 ערכות נושא, שליטה בשקיפות והתראת Eco 60 Hz אוטומטית.

בודק קצב דגימת מגע ושטחים מתים
• בדקו את תדר דגימת המגע (60Hz / 120Hz / 240Hz+ Pro), מרווחי דגימה (ms) וכיסוי 4 הקצוות במשטח המגע.
• אימות מהירות התגובה ודיוק השוליים במסכי קצב רענון גבוה.

כוונת FPS מותאמת ופרופילים למשחקים
• 6 סגנונות כוונת עם בחירת צבע, גודל ושקיפות, כולל שמירה נפרדת לכל משחק.

אריח הגדרות מהירות, ווידג'ט וקיצורי דרך
• הפעילו את ה-HUD מהגדרות מהירות, מווידג'ט במסך הבית או מקיצורי משחקים מועדפים עם תזכורת הפסקה אופציונלית.

4 מצבי אימון רפלקס ומעקב + אות קולי
• התאמנו במהירות תגובה, בליץ 12 מטרות, גרידשוט 30 שניות ומעקב מטרה 20 שניות, כולל מצב אות קולי ללא גישה למיקרופון.
• ייצאו כרטיסי תוצאה ב-PNG ועקבו אחר גרף ההתקדמות.

יעדים שבועיים, תגים וממיר CM/360
• הגדירו יעדי משחק שבועיים, פתחו 8 תגים, שתפו כרטיס סיכום שבועי ב-PNG והמירו רגישות ו-cm/360 בין משחקים.

מדריך GFX, דוחות PDF/JSON, ANDROID TV ופרטיות
• המלצות GFX לפי חומרה, מאמן חכם מקומי (עם Gemini BYOK אופציונלי), ייצוא PDF/JSON, תמיכת Android TV וגיבוי אופציונלי ב-Firebase Firestore."""
    ),
    (
        "ms-MY",
        "Malay",
        "PlayVitals: HUD Tanpa Iklan",
        "HUD tanpa iklan, FPS langsung, bar kadar bingkai, ujian sentuhan & sasaran.",
        """PlayVitals ialah pemantau telemetri permainan tanpa iklan, HUD terapung, crosshair FPS dan makmal latihan refleks untuk telefon serta Android TV bagi memantau perkakasan secara langsung, menganalisis sesi dan menajamkan tindak balas.

PENGIRA FPS LANGSUNG & PENGUKUR JANK FRAME-PACING
• Jejak masa bingkai Choreographer masa nyata, bacaan FPS langsung dan bar kestabilan rentak bingkai berkod warna bagi mengesan kelambatan mikro.
• Pantau masa bingkai P95 dan peratusan jank (Lancar, Sedikit Jank, Tersekat) bagi menilai prestasi secara objektif.

HUD TERAPUNG & LACI KAWALAN PANTAS
• Pantau RAM bebas, kependaman ping dengan graf gelombang 2 minit, suhu bateri dan kadar segar semula (Hz) di atas mana-mana permainan.
• Buka Laci Kawalan Pantas ketika perlawanan untuk jam randik pusingan, suis crosshair, Jangan Ganggu, pembersihan memori dan pemasa rehat.
• 5 tema visual, kelegapan boleh laras dan amaran Eco 60 Hz automatik.

PENGUJI POLING SENTUH & ZON MATI TEPI
• Uji frekuensi poling sentuhan (60Hz / 120Hz / 240Hz+ Pro), selang sampel (ms) dan liputan 4 bahagian tepi pada pad interaktif.
• Sahkan kepekaan dan jidar tepi pada paparan kadar segar semula tinggi.

CROSSHAIR FPS & PROFIL SETIAP PERMAINAN
• Tetapkan sasaran tepat dengan 6 gaya, warna, saiz dan kelegapan yang disimpan berasingan untuk setiap permainan.

JUBIN TETAPAN PANTAS, WIDGET & PINTASAN
• Lancarkan HUD terus daripada Tetapan Pantas, widget skrin utama atau pintasan dinamik permainan kegemaran bersama peringatan rehat.

MAKMAL REFLEKS 4 MOD & MOD ISYARAT AUDIO
• Berlatih Kelajuan Reaksi, Blitz 12 Sasaran, Gridshot 30s dan Penjejakan Sasaran 20s termasuk mod isyarat audio tanpa akses mikrofon.
• Eksport kad skor PNG boleh kongsi dan semak graf kemajuan.

SASARAN MINGGUAN, LENCANA & PENUKAR CM/360
• Tetapkan sasaran masa bermain mingguan, peroleh 8 lencana, kongsi kad Imbasan Mingguan PNG dan tukar kepekaan serta cm/360 antara permainan.

PANDUAN GFX, PDF/JSON, ANDROID TV & PRIVASI
• Praset GFX mengikut perkakasan, jurulatih pintar tempatan (serta BYOK Gemini pilihan), laporan PDF/JSON, sokongan Android TV dan penyegerakan Firebase Firestore pilihan."""
    ),
    (
        "uk",
        "Ukrainian",
        "PlayVitals: HUD без реклами",
        "HUD без реклами, живий FPS, стабільність кадрів, тест тачу та приціл.",
        """PlayVitals — це монітор ігрової телеметрії без реклами, плаваючий HUD, приціл FPS і лабораторія тренування реакції для смартфонів та Android TV, що допомагає стежити за залізом наживо й покращувати влучність.

ЛІЧИЛЬНИК ЖИВОГО FPS ТА ВИМІРЮВАЧ СТАБІЛЬНОСТІ КАДРІВ
• Точний моніторинг часу рендерингу через Choreographer, показник FPS наживо та кольорова шкала фреймпейсингу для виявлення мікрофризів.
• Відстеження часу P95 та відсотка затримок (Плавно, Дрібні затримки, Просідання) для об'єктивного аналізу стабільності.

ПЛАВАЮЧИЙ HUD І ПАНЕЛЬ ШВИДКОГО КЕРУВАННЯ
• Відстежуйте вільну ОЗП (RAM), пінг із 2-хвилинним графіком, температуру батареї та частоту оновлення (Гц) поверх будь-якої гри.
• Розгортайте швидку панель у матчі для секундоміра раунду, прицілу FPS, режиму «Не турбувати», очищення пам’яті та таймера перерви.
• 5 візуальних тем, налаштування прозорості та автоматичне попередження Eco 60 Гц.

ТЕСТЕР ЧАСТОТИ ОПИТУВАННЯ СЕНСОРА ТА МЕРТВИХ ЗОН
• Вимірюйте фактичну частоту дискретизації тачу (60Hz / 120Hz / 240Hz+ Pro), інтервал відгуку (мс) та охоплення 4 країв екрана.
• Перевіряйте чутливість і точність країв на швидких дисплеях.

НАЛАШТОВУВАНИЙ ПРИЦІЛ FPS І ПРОФІЛІ ІГОР
• 6 стилів перехрестя з вибором кольору, розміру й прозорості та окремим збереженням для кожної гри.

ПЛИТКА ШВИДКИХ НАЛАШТУВАНЬ, ВІДЖЕТ І ЯРЛИКИ
• Запускайте HUD зі швидких налаштувань, віджета на екрані чи динамічних ярликів улюблених ігор із нагадуванням про відпочинок.

4 РЕЖИМИ ТРЕНУВАННЯ ТА ЗВУКОВИЙ СИГНАЛ
• Тренуйте Швидкість реакції, Бліц по 12 цілях, Грідшот 30 с і Відстеження цілі 20 с, включно зі звуковим режимом без доступу до мікрофона.
• Зберігайте картки результатів PNG і переглядайте графіки прогресу.

ТИЖНЕВІ ЦІЛІ, ВІДЗНАКИ ТА КОНВЕРТЕР CM/360
• Ставте тижневі цілі гри, відкривайте 8 відзнак, діліться карткою тижневих підсумків PNG і перераховуйте чутливість та cm/360 між іграми.

ГІД GFX, ЗВІТИ PDF/JSON, ANDROID TV І ПРИВАТНІСТЬ
• Рекомендації GFX за характеристиками, локальний розумний тренер (і опціональний Gemini BYOK), експорт PDF/JSON, Android TV та опціональна синхронізація Firebase Firestore."""
    ),
]

PROHIBITED_WORDS = re.compile(r"\b(free|100%\s*free|best|#1|top|new)\b", re.IGNORECASE)
EMOJI_PATTERN = re.compile(
    "["
    "\U0001F300-\U0001F9FF"
    "\U00002600-\U000027BF"
    "\U0001FA00-\U0001FAFF"
    "]",
    flags=re.UNICODE,
)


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
        if PROHIBITED_WORDS.search(short_desc):
            raise ValueError(f"[{code}] Prohibited buzzword in short desc: {short_desc}")
        if EMOJI_PATTERN.search(title) or EMOJI_PATTERN.search(short_desc) or EMOJI_PATTERN.search(full_desc):
            raise ValueError(f"[{code}] Emoji detected in listing text")
        if title == title.upper():
            raise ValueError(f"[{code}] ALL CAPS title not allowed: {title}")

    with open("store_listing.csv", "w", encoding="utf-8", newline="") as f:
        writer = csv.writer(f, quoting=csv.QUOTE_ALL, lineterminator="\n")
        writer.writerow(["Language Code", "Language", "App Title", "Short Description", "Full Description"])
        for row in STORE_LISTINGS:
            writer.writerow(row)
    print(f"Successfully generated store_listing.csv for {len(STORE_LISTINGS)} locales.")


if __name__ == "__main__":
    validate_and_write()
