package com.example.data

import com.example.R
import com.example.model.LyricLine
import com.example.model.MoodCategory
import com.example.model.Track
import com.example.model.TrackPalette
import com.example.ui.theme.AuroraAccent
import com.example.ui.theme.AuroraPrimary
import com.example.ui.theme.AuroraSecondary
import com.example.ui.theme.MidnightAccent
import com.example.ui.theme.MidnightPrimary
import com.example.ui.theme.MidnightSecondary
import com.example.ui.theme.MoodChillEnd
import com.example.ui.theme.MoodChillStart
import com.example.ui.theme.MoodFocusEnd
import com.example.ui.theme.MoodFocusStart
import com.example.ui.theme.MoodGoldenEnd
import com.example.ui.theme.MoodGoldenStart
import com.example.ui.theme.MoodLateNightEnd
import com.example.ui.theme.MoodLateNightStart
import com.example.ui.theme.SolsticeAccent
import com.example.ui.theme.SolsticePrimary
import com.example.ui.theme.SolsticeSecondary

object DemoTracks {
    const val URI_MIDNIGHT = "demo://midnight"
    const val URI_SOLSTICE = "demo://solstice"
    const val URI_AURORA = "demo://aurora"

    val tracks: List<Track> = listOf(
        Track(
            id = "demo_midnight_glass",
            title = "Midnight Glass (Afterglow Edit)",
            artist = "Sora Lin",
            album = "Afterglow Sessions",
            durationMs = 64_000L,
            audioUri = URI_MIDNIGHT,
            artworkResId = R.drawable.img_album_midnight_1798283957316,
            palette = TrackPalette(
                primary = MidnightPrimary,
                secondary = MidnightSecondary,
                accent = MidnightAccent
            ),
            genre = "Late Night Electronic",
            audioFormatLabel = "24-bit Lossless",
            lyrics = listOf(
                LyricLine(0L, "City lights fracture through the midnight glass", "真夜中のガラスに砕ける街の光 · Mayonaka no garasu ni kudakeru hikari"),
                LyricLine(4_800L, "Violet static humming as the subway passes", "紫のノイズが地下鉄と響き合う · Murasaki no noizu ga hibikiau"),
                LyricLine(9_600L, "Every reflection holds a quiet melody", "揺れる反射のなかに静かな旋律 · Shizuka na senritsu ga yureru"),
                LyricLine(14_400L, "Drifting slowly where the neon shadows breathe", "ネオンの影が息づく場所へ漂う · Neon no kage e tadayou"),
                LyricLine(19_200L, "Turn the volume up until the walls dissolve", "壁が溶けるまで音を上げて · Kabe ga tokeru made oto o agete"),
                LyricLine(24_000L, "Weightless chords spinning in a velvet hall", "ベルベットの空間に舞う無重力の和音 · Mujuuryoku no waon ga mau"),
                LyricLine(28_800L, "In the afterglow we never lose the beat", "残光の中でビートは消えない · Zankou no naka de biito wa kienai"),
                LyricLine(33_600L, "Silver raindrops dancing on the empty street", "静かな通りに踊る銀の雨粒 · Gin no amatsubu ga odoru"),
                LyricLine(38_400L, "Hold this frequency before the morning breaks", "夜明け前にこの周波数を抱きしめて · Yoake mae ni kono hibiki o"),
                LyricLine(43_200L, "Every synth wave shimmering across the glass", "ガラスを越えて煌めくシンセの波 · Garasu o koete kirameku nami"),
                LyricLine(48_000L, "Soft echoes lingering inside the dark", "暗闇にそっと残るやさしい余韻 · Kurayami ni nokoru yoin"),
                LyricLine(52_800L, "Violet prism fading to a quiet spark", "紫のプリズムが静かな火花へ · Shizuka na hibana e tokete yuku"),
                LyricLine(58_000L, "Midnight glass, still glowing in the dark", "真夜中のガラス、まだ暗闇で光る · Mada kurayami de hikaru")
            )
        ),
        Track(
            id = "demo_golden_solstice",
            title = "Golden Solstice",
            artist = "Kael & The Tides",
            album = "Amber Horizon",
            durationMs = 68_000L,
            audioUri = URI_SOLSTICE,
            artworkResId = R.drawable.img_album_solstice_1798283957075,
            palette = TrackPalette(
                primary = SolsticePrimary,
                secondary = SolsticeSecondary,
                accent = SolsticeAccent
            ),
            genre = "Sunset Soul",
            audioFormatLabel = "Spatial Audio",
            lyrics = listOf(
                LyricLine(0L, "Amber ribbons drifting over quiet tides", "Cintas de ámbar flotando sobre mareas tranquilas"),
                LyricLine(5_200L, "Warmth upon the shoreline where the evening hides", "Calidez en la orilla donde se esconde la tarde"),
                LyricLine(10_400L, "Coral silk suspended in the coastal air", "Seda coral suspendida en la brisa del mar"),
                LyricLine(15_600L, "Every golden second lingers gently there", "Cada segundo dorado permanece suavemente allí"),
                LyricLine(20_800L, "Let the slow groove carry us beyond the bay", "Deja que el ritmo lento nos lleve más allá"),
                LyricLine(26_000L, "Watching sunset embers melt the miles away", "Viendo las brasas del ocaso fundir la distancia"),
                LyricLine(31_200L, "Soft percussion rolling like the summer sea", "Percusión suave rodando como el mar de verano"),
                LyricLine(36_400L, "Golden solstice shining over you and me", "Solsticio dorado brillando sobre ti y sobre mí"),
                LyricLine(41_600L, "Crimson skies unravel into velvet night", "Cielos carmesí se funden en noche de terciopelo"),
                LyricLine(46_800L, "Still your melody is burning warm and bright", "Aún tu melodía arde cálida y brillante"),
                LyricLine(52_000L, "Hold the horizon till the water glows", "Sostén el horizonte hasta que el agua brille"),
                LyricLine(57_500L, "Amber waves humming as the solstice slows", "Olas de ámbar tarareando mientras baja el sol"),
                LyricLine(62_500L, "Golden light resting on the quiet sea", "Luz dorada descansando sobre el mar sereno")
            )
        ),
        Track(
            id = "demo_velvet_horizon",
            title = "Velvet Horizon",
            artist = "Mira Vance",
            album = "Northern Drift",
            durationMs = 66_000L,
            audioUri = URI_AURORA,
            artworkResId = R.drawable.img_album_aurora_1798283968630,
            palette = TrackPalette(
                primary = AuroraPrimary,
                secondary = AuroraSecondary,
                accent = AuroraAccent
            ),
            genre = "Ambient Chill",
            audioFormatLabel = "Hi-Res Lossless",
            lyrics = listOf(
                LyricLine(0L, "Emerald ribbons curling through the frosted pane", "Rubans d'émeraude à travers la vitre givrée"),
                LyricLine(5_000L, "Northern silence humming in a quiet refrain", "Le silence du nord murmure un doux refrain"),
                LyricLine(10_000L, "Sapphire mist rising off the frozen lake", "Brume de saphir s'élevant du lac gelé"),
                LyricLine(15_000L, "Every starlight shimmer keeps the sky awake", "Chaque éclat d'étoile garde le ciel éveillé"),
                LyricLine(20_000L, "Breathe in the stillness of the midnight blue", "Respire le calme du bleu de minuit"),
                LyricLine(25_000L, "Crystalline harmonies are pulling through", "Des harmonies cristallines traversent la nuit"),
                LyricLine(30_000L, "Across the velvet horizon we float away", "Vers l'horizon de velours nous flottons loin"),
                LyricLine(35_000L, "Where cyan echoes turn the night to day", "Où les échos cyan éclairent le chemin"),
                LyricLine(40_000L, "Soft glaciers glowing under aurora skies", "Glaciers luisants sous le ciel d'aurore"),
                LyricLine(45_000L, "Time slows gently as the chorus climbs", "Le temps s'apaise tandis que la voix s'envole"),
                LyricLine(50_000L, "Suspended weightless in the winter air", "Suspendus sans poids dans l'air d'hiver"),
                LyricLine(55_500L, "Northern drift carrying us everywhere", "La dérive boréale nous porte vers la lumière"),
                LyricLine(60_500L, "Velvet horizon fading into emerald light", "Horizon de velours fondu en lueur émeraude")
            )
        )
    )

    val moodCategories: List<MoodCategory> = listOf(
        MoodCategory(
            id = "mood_late_night",
            title = "Late Night",
            subtitle = "Midnight synth & glass echoes",
            queryKeyword = "Midnight",
            startColor = MoodLateNightStart,
            endColor = MoodLateNightEnd
        ),
        MoodCategory(
            id = "mood_sunset",
            title = "Golden Hour",
            subtitle = "Warm amber soul & tides",
            queryKeyword = "Solstice",
            startColor = MoodGoldenStart,
            endColor = MoodGoldenEnd
        ),
        MoodCategory(
            id = "mood_chill",
            title = "Ambient Drift",
            subtitle = "Northern aurora & deep chill",
            queryKeyword = "Horizon",
            startColor = MoodChillStart,
            endColor = MoodChillEnd
        ),
        MoodCategory(
            id = "mood_focus",
            title = "Studio Lossless",
            subtitle = "Crisp spatial instrumentals",
            queryKeyword = "Lossless",
            startColor = MoodFocusStart,
            endColor = MoodFocusEnd
        )
    )
}
