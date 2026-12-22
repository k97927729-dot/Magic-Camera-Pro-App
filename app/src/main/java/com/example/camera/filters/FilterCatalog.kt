package com.example.camera.filters

/**
 * Curated catalog of 112 genuinely distinct real-time OpenGL ES GPU camera filters.
 * Every filter drives real color-grading uniforms (3x3 RGB matrix, split-toning, exposure,
 * contrast, saturation, vibrance, temperature, tint, shadows, highlights, fade, vignette,
 * grain, sharpen, bloom, sepia, grayscale mix, chromatic aberration, scanlines, letterbox).
 */
object FilterCatalog {

    val ORIGINAL = CameraFilterSpec(
        id = "original",
        name = "Original",
        category = FilterCategory.ALL,
        swatchTopHex = 0xFF3A3A44,
        swatchBottomHex = 0xFF1A1A20
    )

    private fun mat(
        r0: Float, r1: Float, r2: Float,
        g0: Float, g1: Float, g2: Float,
        b0: Float, b1: Float, b2: Float
    ): FloatArray = floatArrayOf(r0, r1, r2, g0, g1, g2, b0, b1, b2)

    private fun rgb(r: Float, g: Float, b: Float): FloatArray = floatArrayOf(r, g, b)

    val ALL_FILTERS: List<CameraFilterSpec> = listOf(
        ORIGINAL,

        // ==================== CINEMATIC (14) ====================
        CameraFilterSpec(
            id = "cine_teal_orange", name = "Teal & Orange", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFFF8F40, swatchBottomHex = 0xFF0E6C7A,
            contrast = 1.22f, saturation = 1.12f, vibrance = 0.2f, temperature = 0.08f,
            shadows = -0.05f, highlights = -0.08f, vignette = 0.28f,
            splitShadow = rgb(-0.08f, 0.05f, 0.14f),
            splitHighlight = rgb(0.14f, 0.06f, -0.09f),
            rgbMatrix = mat(1.08f, 0.04f, -0.04f, -0.02f, 1.0f, 0.02f, -0.06f, 0.08f, 1.04f)
        ),
        CameraFilterSpec(
            id = "cine_blockbuster", name = "Blockbuster", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFE8A458, swatchBottomHex = 0xFF193C56,
            exposure = -0.04f, contrast = 1.28f, saturation = 0.92f, vibrance = 0.15f,
            shadows = -0.10f, highlights = -0.12f, fade = 0.05f, vignette = 0.35f, letterbox = 1f,
            splitShadow = rgb(-0.07f, 0.02f, 0.12f),
            splitHighlight = rgb(0.12f, 0.05f, -0.08f)
        ),
        CameraFilterSpec(
            id = "cine_dune", name = "Dune Gold", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFD99A4E, swatchBottomHex = 0xFF5D3A1A,
            exposure = 0.05f, contrast = 1.18f, saturation = 0.85f, temperature = 0.42f, tint = 0.06f,
            shadows = -0.04f, highlights = -0.10f, fade = 0.08f, vignette = 0.32f, grain = 0.08f,
            splitShadow = rgb(0.06f, 0.02f, -0.06f),
            splitHighlight = rgb(0.15f, 0.08f, -0.10f)
        ),
        CameraFilterSpec(
            id = "cine_blade", name = "Neo Blade", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFFF5E8E, swatchBottomHex = 0xFF0A3D62,
            exposure = -0.06f, contrast = 1.32f, saturation = 1.22f, temperature = -0.18f, tint = 0.22f,
            bloom = 0.22f, chromaticAberration = 0.003f, vignette = 0.40f,
            splitShadow = rgb(-0.05f, 0.06f, 0.18f),
            splitHighlight = rgb(0.18f, -0.02f, 0.10f)
        ),
        CameraFilterSpec(
            id = "cine_emerald", name = "Gotham Green", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFF56AB7B, swatchBottomHex = 0xFF0D2B22,
            exposure = -0.05f, contrast = 1.26f, saturation = 0.82f, temperature = -0.08f, tint = -0.26f,
            shadows = -0.08f, fade = 0.06f, vignette = 0.36f, grain = 0.09f,
            splitShadow = rgb(-0.08f, 0.08f, 0.03f),
            splitHighlight = rgb(0.06f, 0.09f, -0.06f)
        ),
        CameraFilterSpec(
            id = "cine_oppen", name = "Trinity 70", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFC77D3E, swatchBottomHex = 0xFF28282D,
            contrast = 1.34f, saturation = 0.72f, temperature = 0.14f, shadows = -0.12f,
            highlights = 0.08f, grain = 0.14f, vignette = 0.38f, letterbox = 1f,
            splitShadow = rgb(-0.02f, 0.0f, 0.04f),
            splitHighlight = rgb(0.12f, 0.04f, -0.06f)
        ),
        CameraFilterSpec(
            id = "cine_moonlight", name = "Moonlight", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFF5B86E5, swatchBottomHex = 0xFF141E30,
            exposure = -0.08f, contrast = 1.20f, saturation = 0.88f, temperature = -0.38f, tint = 0.10f,
            shadows = 0.04f, highlights = -0.06f, bloom = 0.15f, vignette = 0.34f,
            splitShadow = rgb(-0.06f, 0.02f, 0.18f),
            splitHighlight = rgb(0.02f, 0.06f, 0.14f)
        ),
        CameraFilterSpec(
            id = "cine_wes", name = "Grand Pastel", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFF4B6C2, swatchBottomHex = 0xFFE6C79C,
            exposure = 0.12f, contrast = 0.94f, saturation = 1.08f, vibrance = 0.22f,
            temperature = 0.20f, tint = 0.14f, shadows = 0.16f, fade = 0.10f,
            splitHighlight = rgb(0.09f, 0.06f, 0.02f)
        ),
        CameraFilterSpec(
            id = "cine_noir", name = "Sin Noir", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFB0B0B8, swatchBottomHex = 0xFF0A0A0C,
            contrast = 1.48f, saturation = 0f, shadows = -0.18f, highlights = 0.14f,
            grain = 0.15f, vignette = 0.52f, letterbox = 1f,
            grayscaleMix = rgb(0.32f, 0.52f, 0.16f)
        ),
        CameraFilterSpec(
            id = "cine_anamorphic", name = "Anamorphic", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFF56CCF2, swatchBottomHex = 0xFF1F2833,
            contrast = 1.20f, saturation = 0.96f, temperature = -0.14f, bloom = 0.18f,
            chromaticAberration = 0.002f, vignette = 0.25f, letterbox = 1f,
            splitShadow = rgb(-0.06f, 0.04f, 0.12f),
            splitHighlight = rgb(0.08f, 0.08f, 0.02f)
        ),
        CameraFilterSpec(
            id = "cine_cyber2099", name = "Cyber 2099", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFF00F2FE, swatchBottomHex = 0xFFB721FF,
            contrast = 1.28f, saturation = 1.35f, tint = 0.24f, temperature = -0.22f,
            bloom = 0.26f, chromaticAberration = 0.004f, vignette = 0.30f,
            splitShadow = rgb(0.02f, 0.08f, 0.18f),
            splitHighlight = rgb(0.16f, -0.02f, 0.16f)
        ),
        CameraFilterSpec(
            id = "cine_mirage", name = "Desert Heat", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFF2994A, swatchBottomHex = 0xFF8E2DE2,
            contrast = 1.15f, saturation = 1.18f, temperature = 0.38f, tint = 0.08f,
            highlights = -0.06f, fade = 0.06f, bloom = 0.14f, vignette = 0.22f
        ),
        CameraFilterSpec(
            id = "cine_midnight", name = "Night Drive", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFFC466B, swatchBottomHex = 0xFF1A1446,
            exposure = -0.05f, contrast = 1.30f, saturation = 1.15f, temperature = -0.25f, tint = 0.18f,
            bloom = 0.25f, grain = 0.08f, vignette = 0.38f,
            splitShadow = rgb(-0.04f, -0.02f, 0.16f),
            splitHighlight = rgb(0.18f, 0.02f, 0.06f)
        ),
        CameraFilterSpec(
            id = "cine_arctic", name = "Arctic Fox", category = FilterCategory.CINEMATIC,
            swatchTopHex = 0xFFB2FEFA, swatchBottomHex = 0xFF1F4E5F,
            exposure = 0.04f, contrast = 1.18f, saturation = 0.72f, temperature = -0.45f, tint = -0.05f,
            shadows = 0.05f, highlights = -0.08f, vignette = 0.20f,
            splitShadow = rgb(-0.08f, 0.03f, 0.12f),
            splitHighlight = rgb(-0.02f, 0.06f, 0.10f)
        ),

        // ==================== PORTRAIT (12) ====================
        CameraFilterSpec(
            id = "port_soft_glow", name = "Soft Glow", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFFFD1C1, swatchBottomHex = 0xFFB5838D,
            exposure = 0.08f, contrast = 0.96f, saturation = 1.04f, temperature = 0.12f,
            shadows = 0.14f, bloom = 0.18f, beautyBoost = 0.35f
        ),
        CameraFilterSpec(
            id = "port_studio_key", name = "Studio Key", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFE6DED8, swatchBottomHex = 0xFF4A423C,
            exposure = 0.06f, contrast = 1.16f, saturation = 0.94f, sharpen = 0.30f,
            shadows = -0.04f, vignette = 0.26f, beautyBoost = 0.22f
        ),
        CameraFilterSpec(
            id = "port_peach", name = "Peach Skin", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFFFB899, swatchBottomHex = 0xFFD9846B,
            exposure = 0.07f, contrast = 1.04f, saturation = 1.08f, temperature = 0.22f, tint = 0.10f,
            shadows = 0.10f, beautyBoost = 0.30f,
            splitHighlight = rgb(0.08f, 0.03f, -0.03f)
        ),
        CameraFilterSpec(
            id = "port_porcelain", name = "Porcelain", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFF7ECE8, swatchBottomHex = 0xFFC5B4B0,
            exposure = 0.14f, contrast = 0.98f, saturation = 0.84f, temperature = -0.06f, tint = 0.08f,
            shadows = 0.18f, highlights = -0.10f, beautyBoost = 0.40f
        ),
        CameraFilterSpec(
            id = "port_bronze", name = "Warm Bronze", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFD49A6A, swatchBottomHex = 0xFF5E3A24,
            exposure = 0.02f, contrast = 1.14f, saturation = 1.10f, temperature = 0.34f, tint = 0.04f,
            vignette = 0.22f, beautyBoost = 0.18f,
            splitShadow = rgb(0.06f, 0.02f, -0.04f)
        ),
        CameraFilterSpec(
            id = "port_editorial", name = "Editorial", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFD9C5B2, swatchBottomHex = 0xFF34312D,
            contrast = 1.22f, saturation = 0.86f, temperature = 0.04f, fade = 0.07f,
            sharpen = 0.25f, vignette = 0.24f
        ),
        CameraFilterSpec(
            id = "port_golden_rim", name = "Golden Rim", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFF5C451, swatchBottomHex = 0xFF6B4C1F,
            exposure = 0.05f, contrast = 1.10f, saturation = 1.14f, temperature = 0.36f,
            bloom = 0.16f, vignette = 0.20f, beautyBoost = 0.25f
        ),
        CameraFilterSpec(
            id = "port_velvet", name = "Velvet Matte", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFCEB8B0, swatchBottomHex = 0xFF473C3E,
            contrast = 1.06f, saturation = 0.88f, fade = 0.16f, shadows = 0.12f,
            highlights = -0.10f, grain = 0.05f, beautyBoost = 0.20f
        ),
        CameraFilterSpec(
            id = "port_ivory", name = "Cool Ivory", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFECEFF4, swatchBottomHex = 0xFF7B8794,
            exposure = 0.10f, contrast = 1.04f, saturation = 0.86f, temperature = -0.16f,
            shadows = 0.12f, beautyBoost = 0.28f
        ),
        CameraFilterSpec(
            id = "port_fashion", name = "Crisp Vogue", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFD6B7A5, swatchBottomHex = 0xFF2B272A,
            contrast = 1.24f, saturation = 0.90f, vibrance = 0.15f, sharpen = 0.38f,
            vignette = 0.18f, beautyBoost = 0.15f
        ),
        CameraFilterSpec(
            id = "port_sunset", name = "Sunset Kiss", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFFF9A76, swatchBottomHex = 0xFF8C485C,
            exposure = 0.04f, contrast = 1.08f, saturation = 1.18f, temperature = 0.30f, tint = 0.18f,
            bloom = 0.14f, beautyBoost = 0.25f
        ),
        CameraFilterSpec(
            id = "port_highkey", name = "High Key", category = FilterCategory.PORTRAIT,
            swatchTopHex = 0xFFFFFFFF, swatchBottomHex = 0xFFC8C8D2,
            exposure = 0.22f, contrast = 1.02f, saturation = 0.78f, shadows = 0.26f,
            highlights = 0.06f, beautyBoost = 0.35f
        ),

        // ==================== BEAUTY (8) ====================
        CameraFilterSpec(
            id = "beauty_silk", name = "Silk Skin", category = FilterCategory.BEAUTY,
            swatchTopHex = 0xFFFFDFD3, swatchBottomHex = 0xFFE6B8B8,
            exposure = 0.10f, contrast = 0.96f, saturation = 1.02f, temperature = 0.06f,
            tint = 0.06f, shadows = 0.12f, bloom = 0.10f, beautyBoost = 0.70f
        ),
        CameraFilterSpec(
            id = "beauty_dewy", name = "Dewy Glass", category = FilterCategory.BEAUTY,
            swatchTopHex = 0xFFE8F5FF, swatchBottomHex = 0xFFDFC7D9,
            exposure = 0.12f, contrast = 1.04f, saturation = 1.06f, temperature = -0.04f,
            bloom = 0.20f, beautyBoost = 0.65f
        ),
        CameraFilterSpec(
            id = "beauty_rosy", name = "Rosy Blush", category = FilterCategory.BEAUTY,
            swatchTopHex = 0xFFFFB5C2, swatchBottomHex = 0xFFCF7687,
            exposure = 0.08f, contrast = 1.00f, saturation = 1.10f, temperature = 0.08f, tint = 0.22f,
            shadows = 0.10f, beautyBoost = 0.60f
        ),
        CameraFilterSpec(
            id = "beauty_airbrush", name = "Airbrush", category = FilterCategory.BEAUTY,
            swatchTopHex = 0xFFF5E6DA, swatchBottomHex = 0xFFD1B3A4,
            exposure = 0.09f, contrast = 0.94f, saturation = 0.98f, fade = 0.04f,
            shadows = 0.16f, beautyBoost = 0.85f
        ),
        CameraFilterSpec(
            id = "beauty_honey", name = "Honey Glow", category = FilterCategory.BEAUTY,
            swatchTopHex = 0xFFFFD89B, swatchBottomHex = 0xFFC58C4C,
            exposure = 0.08f, contrast = 1.06f, saturation = 1.12f, temperature = 0.26f,
            bloom = 0.15f, beautyBoost = 0.55f
        ),
        CameraFilterSpec(
            id = "beauty_clear", name = "Clear Bright", category = FilterCategory.BEAUTY,
            swatchTopHex = 0xFFFDFBFB, swatchBottomHex = 0xFFEBEDEE,
            exposure = 0.15f, contrast = 1.02f, saturation = 1.04f, sharpen = 0.18f,
            shadows = 0.18f, beautyBoost = 0.50f
        ),
        CameraFilterSpec(
            id = "beauty_natural", name = "Natural Retouch", category = FilterCategory.BEAUTY,
            swatchTopHex = 0xFFEED3C5, swatchBottomHex = 0xFFB89687,
            exposure = 0.05f, contrast = 1.04f, saturation = 1.02f, temperature = 0.08f,
            beautyBoost = 0.45f
        ),
        CameraFilterSpec(
            id = "beauty_soft_focus", name = "Soft Dream", category = FilterCategory.BEAUTY,
            swatchTopHex = 0xFFFCE1E4, swatchBottomHex = 0xFFDAA5C7,
            exposure = 0.11f, contrast = 0.92f, saturation = 1.00f, tint = 0.12f,
            bloom = 0.30f, fade = 0.08f, beautyBoost = 0.72f
        ),

        // ==================== FILM (16) ====================
        CameraFilterSpec(
            id = "film_portra400", name = "Portra 400", category = FilterCategory.FILM,
            swatchTopHex = 0xFFF0CDA8, swatchBottomHex = 0xFF7B8E85,
            exposure = 0.06f, contrast = 1.04f, saturation = 0.94f, temperature = 0.16f, tint = 0.05f,
            shadows = 0.12f, highlights = -0.10f, fade = 0.09f, grain = 0.08f,
            splitShadow = rgb(0.02f, 0.03f, 0.04f),
            splitHighlight = rgb(0.06f, 0.04f, -0.02f)
        ),
        CameraFilterSpec(
            id = "film_portra800", name = "Portra 800", category = FilterCategory.FILM,
            swatchTopHex = 0xFFEBC394, swatchBottomHex = 0xFF687A73,
            exposure = 0.04f, contrast = 1.08f, saturation = 1.02f, temperature = 0.22f, tint = 0.06f,
            shadows = 0.10f, fade = 0.08f, grain = 0.13f, vignette = 0.16f
        ),
        CameraFilterSpec(
            id = "film_ektar100", name = "Ektar 100", category = FilterCategory.FILM,
            swatchTopHex = 0xFFFF7E5F, swatchBottomHex = 0xFF2B6777,
            contrast = 1.22f, saturation = 1.32f, vibrance = 0.25f, temperature = 0.10f,
            shadows = -0.04f, grain = 0.05f, vignette = 0.14f
        ),
        CameraFilterSpec(
            id = "film_gold200", name = "Gold 200", category = FilterCategory.FILM,
            swatchTopHex = 0xFFF5C767, swatchBottomHex = 0xFF7D6639,
            exposure = 0.04f, contrast = 1.12f, saturation = 1.14f, temperature = 0.30f, tint = -0.04f,
            shadows = 0.06f, fade = 0.06f, grain = 0.10f
        ),
        CameraFilterSpec(
            id = "film_trix400", name = "Tri-X 400", category = FilterCategory.FILM,
            swatchTopHex = 0xFFCCCCCC, swatchBottomHex = 0xFF1F1F1F,
            contrast = 1.32f, saturation = 0f, shadows = -0.08f, fade = 0.06f,
            grain = 0.18f, vignette = 0.25f,
            grayscaleMix = rgb(0.35f, 0.45f, 0.20f)
        ),
        CameraFilterSpec(
            id = "film_cinestill", name = "CineStill 800T", category = FilterCategory.FILM,
            swatchTopHex = 0xFFFF6E6E, swatchBottomHex = 0xFF1D4E63,
            exposure = -0.02f, contrast = 1.18f, saturation = 1.10f, temperature = -0.26f, tint = 0.06f,
            bloom = 0.24f, grain = 0.14f, vignette = 0.24f,
            splitShadow = rgb(-0.04f, 0.04f, 0.12f),
            splitHighlight = rgb(0.14f, 0.02f, -0.04f)
        ),
        CameraFilterSpec(
            id = "film_velvia50", name = "Velvia 50", category = FilterCategory.FILM,
            swatchTopHex = 0xFFFF416C, swatchBottomHex = 0xFF1D976C,
            contrast = 1.28f, saturation = 1.42f, vibrance = 0.30f, shadows = -0.06f,
            sharpen = 0.22f, vignette = 0.18f
        ),
        CameraFilterSpec(
            id = "film_provia", name = "Provia 100F", category = FilterCategory.FILM,
            swatchTopHex = 0xFF83A4D4, swatchBottomHex = 0xFF3E6A7D,
            contrast = 1.14f, saturation = 1.08f, temperature = -0.10f, tint = 0.04f,
            sharpen = 0.18f, grain = 0.04f
        ),
        CameraFilterSpec(
            id = "film_superia", name = "Superia 400", category = FilterCategory.FILM,
            swatchTopHex = 0xFF91D5A8, swatchBottomHex = 0xFF6B4C7A,
            contrast = 1.10f, saturation = 1.06f, temperature = -0.05f, tint = -0.14f,
            fade = 0.08f, grain = 0.12f,
            splitShadow = rgb(-0.02f, 0.06f, 0.04f),
            splitHighlight = rgb(0.05f, 0.01f, 0.04f)
        ),
        CameraFilterSpec(
            id = "film_astia", name = "Astia 100", category = FilterCategory.FILM,
            swatchTopHex = 0xFFF3C6B8, swatchBottomHex = 0xFF8C7B88,
            exposure = 0.06f, contrast = 1.02f, saturation = 0.96f, temperature = 0.08f, tint = 0.08f,
            shadows = 0.10f, fade = 0.06f
        ),
        CameraFilterSpec(
            id = "film_ilford", name = "Ilford HP5", category = FilterCategory.FILM,
            swatchTopHex = 0xFFB8B8BE, swatchBottomHex = 0xFF2C2C32,
            contrast = 1.18f, saturation = 0f, fade = 0.10f, shadows = 0.06f,
            grain = 0.16f, grayscaleMix = rgb(0.28f, 0.56f, 0.16f)
        ),
        CameraFilterSpec(
            id = "film_agfa", name = "Agfa Vista", category = FilterCategory.FILM,
            swatchTopHex = 0xFFFF8C69, swatchBottomHex = 0xFF3E78B2,
            contrast = 1.16f, saturation = 1.24f, temperature = 0.14f, tint = 0.08f,
            grain = 0.09f, vignette = 0.14f
        ),
        CameraFilterSpec(
            id = "film_lomo", name = "Lomo LC-A", category = FilterCategory.FILM,
            swatchTopHex = 0xFFF7971E, swatchBottomHex = 0xFF1A472A,
            contrast = 1.32f, saturation = 1.30f, vignette = 0.55f, chromaticAberration = 0.003f,
            grain = 0.12f, splitShadow = rgb(-0.06f, 0.06f, 0.02f)
        ),
        CameraFilterSpec(
            id = "film_polaroid", name = "SX-70 Instant", category = FilterCategory.FILM,
            swatchTopHex = 0xFFEFE1C6, swatchBottomHex = 0xFF5D7A8C,
            exposure = 0.05f, contrast = 1.06f, saturation = 0.88f, temperature = 0.18f, tint = -0.06f,
            fade = 0.18f, vignette = 0.28f, grain = 0.10f,
            splitHighlight = rgb(0.08f, 0.06f, -0.04f)
        ),
        CameraFilterSpec(
            id = "film_instant_fade", name = "Instant Fade", category = FilterCategory.FILM,
            swatchTopHex = 0xFFDAD299, swatchBottomHex = 0xFF5B6D75,
            contrast = 0.96f, saturation = 0.78f, fade = 0.24f, shadows = 0.18f,
            temperature = 0.10f, grain = 0.09f
        ),
        CameraFilterSpec(
            id = "film_matte_print", name = "Matte Print", category = FilterCategory.FILM,
            swatchTopHex = 0xFFCFC8BE, swatchBottomHex = 0xFF3E3B39,
            contrast = 1.08f, saturation = 0.84f, fade = 0.22f, highlights = -0.14f,
            shadows = 0.10f, vignette = 0.18f, grain = 0.07f
        ),

        // ==================== NIGHT & HDR (10) ====================
        CameraFilterSpec(
            id = "hdr_vivid", name = "HDR Vivid", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFF4FACFE, swatchBottomHex = 0xFFF5AF19,
            contrast = 1.16f, saturation = 1.24f, vibrance = 0.35f, shadows = 0.38f,
            highlights = -0.34f, sharpen = 0.42f
        ),
        CameraFilterSpec(
            id = "hdr_natural", name = "HDR Natural", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFFA1C4FD, swatchBottomHex = 0xFF5A6D5C,
            contrast = 1.08f, saturation = 1.06f, vibrance = 0.18f, shadows = 0.32f,
            highlights = -0.28f, sharpen = 0.26f
        ),
        CameraFilterSpec(
            id = "hdr_drama", name = "HDR Drama", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFFD38312, swatchBottomHex = 0xFF1F2A38,
            contrast = 1.32f, saturation = 0.92f, vibrance = 0.22f, shadows = 0.42f,
            highlights = -0.40f, sharpen = 0.55f, vignette = 0.36f
        ),
        CameraFilterSpec(
            id = "night_bright", name = "Night Lift", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFF6B8DD6, swatchBottomHex = 0xFF131B2E,
            exposure = 0.32f, contrast = 1.06f, saturation = 1.04f, shadows = 0.48f,
            highlights = -0.22f, beautyBoost = 0.18f
        ),
        CameraFilterSpec(
            id = "night_neon_rain", name = "Neon Rain", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFFFF2A85, swatchBottomHex = 0xFF0A2463,
            exposure = 0.08f, contrast = 1.26f, saturation = 1.34f, temperature = -0.24f, tint = 0.22f,
            shadows = 0.20f, bloom = 0.28f, vignette = 0.28f
        ),
        CameraFilterSpec(
            id = "night_starlight", name = "Starlight", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFF8EC5FC, swatchBottomHex = 0xFF0B0E24,
            exposure = 0.20f, contrast = 1.20f, saturation = 0.92f, temperature = -0.34f,
            shadows = 0.26f, highlights = 0.12f, sharpen = 0.30f, vignette = 0.32f
        ),
        CameraFilterSpec(
            id = "night_blue_hour", name = "Blue Hour", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFF3A7BD5, swatchBottomHex = 0xFF16222A,
            exposure = 0.06f, contrast = 1.16f, saturation = 1.12f, temperature = -0.44f, tint = 0.08f,
            shadows = 0.22f, highlights = -0.10f, bloom = 0.12f
        ),
        CameraFilterSpec(
            id = "night_tokyo", name = "Tokyo Glow", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFF00D2FF, swatchBottomHex = 0xFF928DAB,
            exposure = 0.12f, contrast = 1.22f, saturation = 1.28f, temperature = -0.18f, tint = 0.16f,
            bloom = 0.30f, chromaticAberration = 0.002f
        ),
        CameraFilterSpec(
            id = "night_lowlight", name = "Candle Lift", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFFFFB347, swatchBottomHex = 0xFF23180F,
            exposure = 0.28f, contrast = 1.08f, saturation = 1.08f, temperature = 0.28f,
            shadows = 0.44f, highlights = -0.18f
        ),
        CameraFilterSpec(
            id = "night_twilight", name = "Twilight", category = FilterCategory.NIGHT_HDR,
            swatchTopHex = 0xFF9D50BB, swatchBottomHex = 0xFF1B1931,
            exposure = 0.10f, contrast = 1.18f, saturation = 1.16f, temperature = -0.18f, tint = 0.30f,
            shadows = 0.24f, bloom = 0.16f, vignette = 0.26f
        ),

        // ==================== BLACK & WHITE (12) ====================
        CameraFilterSpec(
            id = "bw_classic", name = "Classic Mono", category = FilterCategory.BW,
            swatchTopHex = 0xFFD9D9DE, swatchBottomHex = 0xFF26262B,
            contrast = 1.14f, saturation = 0f, grayscaleMix = rgb(0.299f, 0.587f, 0.114f)
        ),
        CameraFilterSpec(
            id = "bw_leica", name = "Leica Noir", category = FilterCategory.BW,
            swatchTopHex = 0xFFEEEEEE, swatchBottomHex = 0xFF0A0A0D,
            contrast = 1.38f, saturation = 0f, shadows = -0.10f, highlights = 0.08f,
            sharpen = 0.35f, vignette = 0.28f, grayscaleMix = rgb(0.32f, 0.54f, 0.14f)
        ),
        CameraFilterSpec(
            id = "bw_high_contrast", name = "Ink Contrast", category = FilterCategory.BW,
            swatchTopHex = 0xFFFFFFFF, swatchBottomHex = 0xFF000000,
            contrast = 1.56f, saturation = 0f, shadows = -0.18f, highlights = 0.16f,
            grayscaleMix = rgb(0.30f, 0.55f, 0.15f)
        ),
        CameraFilterSpec(
            id = "bw_silver", name = "Silver Gelatin", category = FilterCategory.BW,
            swatchTopHex = 0xFFE2E5EC, swatchBottomHex = 0xFF343840,
            contrast = 1.22f, saturation = 0f, fade = 0.08f, grain = 0.11f,
            splitShadow = rgb(-0.02f, 0.0f, 0.04f),
            grayscaleMix = rgb(0.27f, 0.59f, 0.14f)
        ),
        CameraFilterSpec(
            id = "bw_soft", name = "Soft Gray", category = FilterCategory.BW,
            swatchTopHex = 0xFFD0D0D6, swatchBottomHex = 0xFF56565E,
            contrast = 0.92f, saturation = 0f, fade = 0.14f, shadows = 0.14f,
            grayscaleMix = rgb(0.30f, 0.58f, 0.12f)
        ),
        CameraFilterSpec(
            id = "bw_red", name = "Red Filter", category = FilterCategory.BW,
            swatchTopHex = 0xFFE8D5D5, swatchBottomHex = 0xFF2E1E1E,
            contrast = 1.28f, saturation = 0f, grayscaleMix = rgb(0.72f, 0.22f, 0.06f)
        ),
        CameraFilterSpec(
            id = "bw_green", name = "Green Filter", category = FilterCategory.BW,
            swatchTopHex = 0xFFD5E8DA, swatchBottomHex = 0xFF1E2E22,
            contrast = 1.18f, saturation = 0f, grayscaleMix = rgb(0.18f, 0.72f, 0.10f)
        ),
        CameraFilterSpec(
            id = "bw_blue", name = "Blue Filter", category = FilterCategory.BW,
            swatchTopHex = 0xFFD5E0E8, swatchBottomHex = 0xFF1E262E,
            contrast = 1.16f, saturation = 0f, grayscaleMix = rgb(0.10f, 0.26f, 0.64f)
        ),
        CameraFilterSpec(
            id = "bw_selenium", name = "Selenium Tone", category = FilterCategory.BW,
            swatchTopHex = 0xFFDDD5E0, swatchBottomHex = 0xFF2A222E,
            contrast = 1.24f, saturation = 0f, fade = 0.05f,
            splitShadow = rgb(0.03f, -0.02f, 0.06f),
            splitHighlight = rgb(0.04f, 0.03f, 0.01f),
            grayscaleMix = rgb(0.30f, 0.58f, 0.12f)
        ),
        CameraFilterSpec(
            id = "bw_charcoal", name = "Charcoal", category = FilterCategory.BW,
            swatchTopHex = 0xFF9C9CA4, swatchBottomHex = 0xFF141416,
            exposure = -0.10f, contrast = 1.30f, saturation = 0f, grain = 0.20f, vignette = 0.36f,
            grayscaleMix = rgb(0.34f, 0.50f, 0.16f)
        ),
        CameraFilterSpec(
            id = "bw_platinum", name = "Platinum", category = FilterCategory.BW,
            swatchTopHex = 0xFFECEAE4, swatchBottomHex = 0xFF3E3B34,
            contrast = 1.10f, saturation = 0f, shadows = 0.10f,
            splitHighlight = rgb(0.05f, 0.04f, 0.01f),
            grayscaleMix = rgb(0.29f, 0.60f, 0.11f)
        ),
        CameraFilterSpec(
            id = "bw_newsprint", name = "Newsprint", category = FilterCategory.BW,
            swatchTopHex = 0xFFDAD5C8, swatchBottomHex = 0xFF423F38,
            contrast = 1.15f, saturation = 0f, fade = 0.22f, grain = 0.22f,
            splitHighlight = rgb(0.06f, 0.05f, -0.02f),
            grayscaleMix = rgb(0.30f, 0.58f, 0.12f)
        ),

        // ==================== VINTAGE (12) ====================
        CameraFilterSpec(
            id = "vin_70s", name = "1970s Warm", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFE6B566, swatchBottomHex = 0xFF6E4B28,
            contrast = 1.06f, saturation = 0.90f, temperature = 0.36f, tint = 0.06f,
            fade = 0.16f, grain = 0.14f, vignette = 0.30f,
            splitShadow = rgb(0.08f, 0.04f, -0.04f)
        ),
        CameraFilterSpec(
            id = "vin_80s_vhs", name = "1980s VHS", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFFF758C, swatchBottomHex = 0xFF3E3852,
            contrast = 1.12f, saturation = 1.16f, fade = 0.14f, grain = 0.18f,
            chromaticAberration = 0.005f, scanlines = 0.45f, vignette = 0.26f
        ),
        CameraFilterSpec(
            id = "vin_90s", name = "90s Cam", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFA2D2A1, swatchBottomHex = 0xFF4A5D52,
            contrast = 1.14f, saturation = 0.96f, temperature = -0.06f, tint = -0.14f,
            fade = 0.14f, grain = 0.16f, vignette = 0.22f
        ),
        CameraFilterSpec(
            id = "vin_sepia", name = "Sepia Relic", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFC9A679, swatchBottomHex = 0xFF4A3520,
            contrast = 1.10f, saturation = 0.20f, sepia = 0.85f, fade = 0.08f,
            grain = 0.14f, vignette = 0.34f
        ),
        CameraFilterSpec(
            id = "vin_faded_cyan", name = "Faded Cyan", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFF9AC5C2, swatchBottomHex = 0xFF3B5254,
            contrast = 0.98f, saturation = 0.78f, temperature = -0.22f, fade = 0.22f,
            grain = 0.10f, splitShadow = rgb(-0.02f, 0.07f, 0.08f)
        ),
        CameraFilterSpec(
            id = "vin_dusty_rose", name = "Dusty Rose", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFD9A5B3, swatchBottomHex = 0xFF6B4C56,
            contrast = 1.00f, saturation = 0.82f, tint = 0.24f, fade = 0.18f,
            grain = 0.09f, splitHighlight = rgb(0.08f, 0.01f, 0.05f)
        ),
        CameraFilterSpec(
            id = "vin_old_cinema", name = "Old Cinema", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFBFA275, swatchBottomHex = 0xFF282018,
            contrast = 1.24f, saturation = 0.45f, sepia = 0.55f, fade = 0.14f,
            grain = 0.24f, vignette = 0.48f, letterbox = 1f
        ),
        CameraFilterSpec(
            id = "vin_amber", name = "Amber Archive", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFD9914E, swatchBottomHex = 0xFF4C2E14,
            contrast = 1.12f, saturation = 0.88f, temperature = 0.48f, fade = 0.12f,
            grain = 0.13f, vignette = 0.28f
        ),
        CameraFilterSpec(
            id = "vin_retro_mint", name = "Retro Mint", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFA8E6CF, swatchBottomHex = 0xFF3E6356,
            contrast = 0.96f, saturation = 0.86f, tint = -0.22f, fade = 0.20f,
            grain = 0.09f
        ),
        CameraFilterSpec(
            id = "vin_sunbleached", name = "Sunbleached", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFF2E2C4, swatchBottomHex = 0xFF8C7E68,
            exposure = 0.16f, contrast = 0.90f, saturation = 0.68f, temperature = 0.24f,
            fade = 0.24f, bloom = 0.12f
        ),
        CameraFilterSpec(
            id = "vin_cross", name = "Cross Process", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFE9D86B, swatchBottomHex = 0xFF2B5C6B,
            contrast = 1.22f, saturation = 1.18f, tint = -0.10f,
            splitShadow = rgb(-0.08f, 0.08f, 0.14f),
            splitHighlight = rgb(0.14f, 0.12f, -0.12f)
        ),
        CameraFilterSpec(
            id = "vin_tea", name = "Tea Stain", category = FilterCategory.VINTAGE,
            swatchTopHex = 0xFFD2B48C, swatchBottomHex = 0xFF5C4033,
            contrast = 1.02f, saturation = 0.60f, sepia = 0.45f, temperature = 0.28f,
            fade = 0.18f, vignette = 0.30f, grain = 0.14f
        ),

        // ==================== NATURE (10) ====================
        CameraFilterSpec(
            id = "nat_emerald", name = "Emerald Pine", category = FilterCategory.NATURE,
            swatchTopHex = 0xFF56AB2F, swatchBottomHex = 0xFF134E5E,
            contrast = 1.18f, saturation = 1.16f, vibrance = 0.22f, tint = -0.18f,
            shadows = 0.06f, sharpen = 0.22f
        ),
        CameraFilterSpec(
            id = "nat_autumn", name = "Autumn Gold", category = FilterCategory.NATURE,
            swatchTopHex = 0xFFF7971E, swatchBottomHex = 0xFF8E2A0B,
            contrast = 1.16f, saturation = 1.26f, temperature = 0.36f, tint = 0.06f,
            vibrance = 0.22f, vignette = 0.16f
        ),
        CameraFilterSpec(
            id = "nat_ocean", name = "Ocean Teal", category = FilterCategory.NATURE,
            swatchTopHex = 0xFF43C6AC, swatchBottomHex = 0xFF191654,
            contrast = 1.16f, saturation = 1.18f, temperature = -0.26f, tint = -0.12f,
            splitHighlight = rgb(-0.04f, 0.08f, 0.10f)
        ),
        CameraFilterSpec(
            id = "nat_alpine", name = "Alpine Crisp", category = FilterCategory.NATURE,
            swatchTopHex = 0xFFE0EAFC, swatchBottomHex = 0xFF3E617D,
            exposure = 0.04f, contrast = 1.20f, saturation = 1.04f, temperature = -0.20f,
            sharpen = 0.40f, highlights = -0.16f, shadows = 0.12f
        ),
        CameraFilterSpec(
            id = "nat_tropical", name = "Tropical Pop", category = FilterCategory.NATURE,
            swatchTopHex = 0xFF38EF7D, swatchBottomHex = 0xFF11998E,
            contrast = 1.18f, saturation = 1.38f, vibrance = 0.32f, temperature = 0.08f,
            shadows = 0.08f
        ),
        CameraFilterSpec(
            id = "nat_lavender", name = "Lavender", category = FilterCategory.NATURE,
            swatchTopHex = 0xFFD299C2, swatchBottomHex = 0xFF5D54A4,
            contrast = 1.06f, saturation = 1.08f, temperature = -0.16f, tint = 0.28f,
            fade = 0.08f, bloom = 0.10f
        ),
        CameraFilterSpec(
            id = "nat_terracotta", name = "Terracotta", category = FilterCategory.NATURE,
            swatchTopHex = 0xFFE07A5F, swatchBottomHex = 0xFF6B3529,
            contrast = 1.14f, saturation = 1.12f, temperature = 0.32f, tint = 0.14f,
            shadows = 0.04f, fade = 0.05f
        ),
        CameraFilterSpec(
            id = "nat_mist", name = "Morning Mist", category = FilterCategory.NATURE,
            swatchTopHex = 0xFFCFE0E8, swatchBottomHex = 0xFF667B85,
            exposure = 0.08f, contrast = 0.94f, saturation = 0.80f, temperature = -0.14f,
            fade = 0.18f, bloom = 0.18f
        ),
        CameraFilterSpec(
            id = "nat_cherry", name = "Sakura Pink", category = FilterCategory.NATURE,
            swatchTopHex = 0xFFFFD1DC, swatchBottomHex = 0xFFC47A92,
            exposure = 0.08f, contrast = 1.02f, saturation = 1.10f, tint = 0.24f,
            shadows = 0.12f, bloom = 0.14f
        ),
        CameraFilterSpec(
            id = "nat_wheat", name = "Golden Field", category = FilterCategory.NATURE,
            swatchTopHex = 0xFFF2D06B, swatchBottomHex = 0xFF8C6B23,
            exposure = 0.06f, contrast = 1.10f, saturation = 1.14f, temperature = 0.34f,
            highlights = -0.08f, bloom = 0.10f
        ),

        // ==================== NEON & CYBER (9) ====================
        CameraFilterSpec(
            id = "neon_synth", name = "Synthwave", category = FilterCategory.NEON,
            swatchTopHex = 0xFFFF00CC, swatchBottomHex = 0xFF333399,
            contrast = 1.30f, saturation = 1.44f, tint = 0.32f, temperature = -0.22f,
            bloom = 0.30f, chromaticAberration = 0.004f,
            splitShadow = rgb(0.06f, -0.06f, 0.22f),
            splitHighlight = rgb(0.22f, -0.04f, 0.16f)
        ),
        CameraFilterSpec(
            id = "neon_vapor", name = "Vaporwave", category = FilterCategory.NEON,
            swatchTopHex = 0xFFFF71CE, swatchBottomHex = 0xFF01CDFE,
            contrast = 1.12f, saturation = 1.32f, fade = 0.10f, tint = 0.28f,
            bloom = 0.24f, chromaticAberration = 0.003f,
            splitShadow = rgb(-0.04f, 0.10f, 0.18f),
            splitHighlight = rgb(0.18f, 0.02f, 0.18f)
        ),
        CameraFilterSpec(
            id = "neon_uv", name = "UV Blacklight", category = FilterCategory.NEON,
            swatchTopHex = 0xFF7F00FF, swatchBottomHex = 0xFF0B0029,
            exposure = -0.06f, contrast = 1.38f, saturation = 1.38f, temperature = -0.42f, tint = 0.36f,
            bloom = 0.32f, vignette = 0.38f
        ),
        CameraFilterSpec(
            id = "neon_acid", name = "Acid Lime", category = FilterCategory.NEON,
            swatchTopHex = 0xFFA8FF78, swatchBottomHex = 0xFF0E3B2B,
            contrast = 1.28f, saturation = 1.40f, tint = -0.34f, bloom = 0.20f,
            chromaticAberration = 0.003f,
            splitHighlight = rgb(0.06f, 0.20f, -0.08f)
        ),
        CameraFilterSpec(
            id = "neon_miami", name = "Miami Vice", category = FilterCategory.NEON,
            swatchTopHex = 0xFFFF6B9D, swatchBottomHex = 0xFF00D2D3,
            contrast = 1.22f, saturation = 1.34f, vibrance = 0.25f, bloom = 0.22f,
            splitShadow = rgb(-0.08f, 0.12f, 0.16f),
            splitHighlight = rgb(0.20f, 0.02f, 0.10f)
        ),
        CameraFilterSpec(
            id = "neon_laser", name = "Laser Red", category = FilterCategory.NEON,
            swatchTopHex = 0xFFFF0844, swatchBottomHex = 0xFF2B000A,
            contrast = 1.34f, saturation = 1.30f, tint = 0.22f, temperature = 0.28f,
            bloom = 0.26f, vignette = 0.38f,
            rgbMatrix = mat(1.28f, 0.08f, 0f, -0.06f, 0.78f, 0f, -0.06f, 0f, 0.82f)
        ),
        CameraFilterSpec(
            id = "neon_holo", name = "Hologram", category = FilterCategory.NEON,
            swatchTopHex = 0xFF00F5D4, swatchBottomHex = 0xFF4361EE,
            contrast = 1.22f, saturation = 1.22f, temperature = -0.36f, scanlines = 0.35f,
            chromaticAberration = 0.005f, bloom = 0.22f
        ),
        CameraFilterSpec(
            id = "neon_plasma", name = "Plasma Violet", category = FilterCategory.NEON,
            swatchTopHex = 0xFFB721FF, swatchBottomHex = 0xFF21D4FD,
            contrast = 1.28f, saturation = 1.40f, tint = 0.30f, bloom = 0.28f,
            splitShadow = rgb(0.08f, -0.04f, 0.20f)
        ),
        CameraFilterSpec(
            id = "neon_electric", name = "Electric Blue", category = FilterCategory.NEON,
            swatchTopHex = 0xFF00C6FF, swatchBottomHex = 0xFF003B73,
            contrast = 1.28f, saturation = 1.32f, temperature = -0.48f, bloom = 0.24f,
            vignette = 0.30f
        ),

        // ==================== ARTISTIC (8) ====================
        CameraFilterSpec(
            id = "art_dreamy", name = "Dream Haze", category = FilterCategory.ARTISTIC,
            swatchTopHex = 0xFFFBC2EB, swatchBottomHex = 0xFFA6C1EE,
            exposure = 0.12f, contrast = 0.88f, saturation = 1.06f, fade = 0.14f,
            bloom = 0.42f, beautyBoost = 0.30f
        ),
        CameraFilterSpec(
            id = "art_pop", name = "Pop Art", category = FilterCategory.ARTISTIC,
            swatchTopHex = 0xFFFFE000, swatchBottomHex = 0xFFFF007F,
            contrast = 1.48f, saturation = 1.85f, vibrance = 0.40f, sharpen = 0.45f
        ),
        CameraFilterSpec(
            id = "art_thermal", name = "Thermal", category = FilterCategory.ARTISTIC,
            swatchTopHex = 0xFFFF512F, swatchBottomHex = 0xFF2A0845,
            contrast = 1.42f, saturation = 1.65f,
            rgbMatrix = mat(1.45f, -0.35f, -0.10f, -0.15f, 0.90f, 0.25f, -0.35f, -0.10f, 1.45f),
            splitShadow = rgb(0.08f, -0.10f, 0.22f),
            splitHighlight = rgb(0.24f, 0.16f, -0.20f)
        ),
        CameraFilterSpec(
            id = "art_xray", name = "X-Ray Neg", category = FilterCategory.ARTISTIC,
            swatchTopHex = 0xFF8EF6E4, swatchBottomHex = 0xFF102A43,
            contrast = 1.24f, saturation = 0.35f, invert = 1f, temperature = -0.25f
        ),
        CameraFilterSpec(
            id = "art_halftone", name = "Print Noir", category = FilterCategory.ARTISTIC,
            swatchTopHex = 0xFFC4B6A6, swatchBottomHex = 0xFF1B1917,
            contrast = 1.42f, saturation = 0.15f, sepia = 0.25f, grain = 0.30f,
            scanlines = 0.28f, vignette = 0.38f
        ),
        CameraFilterSpec(
            id = "art_duo_gold_navy", name = "Gold & Navy", category = FilterCategory.ARTISTIC,
            swatchTopHex = 0xFFF5C451, swatchBottomHex = 0xFF0A1D37,
            contrast = 1.32f, saturation = 0.20f,
            splitShadow = rgb(-0.10f, -0.02f, 0.18f),
            splitHighlight = rgb(0.20f, 0.12f, -0.14f)
        ),
        CameraFilterSpec(
            id = "art_duo_crimson", name = "Crimson Teal", category = FilterCategory.ARTISTIC,
            swatchTopHex = 0xFFE63946, swatchBottomHex = 0xFF1D3557,
            contrast = 1.34f, saturation = 0.30f,
            splitShadow = rgb(-0.08f, 0.08f, 0.14f),
            splitHighlight = rgb(0.22f, -0.06f, -0.04f)
        ),
        CameraFilterSpec(
            id = "art_prism", name = "Prism Glitch", category = FilterCategory.ARTISTIC,
            swatchTopHex = 0xFF00F2FE, swatchBottomHex = 0xFFFF0844,
            contrast = 1.22f, saturation = 1.32f, chromaticAberration = 0.012f,
            bloom = 0.20f, scanlines = 0.22f
        )
    )

    val TOTAL_COUNT: Int get() = ALL_FILTERS.size

    private val BY_ID: Map<String, CameraFilterSpec> = ALL_FILTERS.associateBy { it.id }

    fun findById(id: String?): CameraFilterSpec = BY_ID[id] ?: ORIGINAL

    fun filterByCategory(category: FilterCategory, favorites: Set<String>): List<CameraFilterSpec> {
        return when (category) {
            FilterCategory.ALL -> ALL_FILTERS
            FilterCategory.FAVORITES -> ALL_FILTERS.filter { favorites.contains(it.id) }
            else -> listOf(ORIGINAL) + ALL_FILTERS.filter { it.category == category }
        }
    }

    /**
     * Compact list of filter IDs & names for Gemini AI prompt grounding.
     */
    val AI_FILTER_MENU_SUMMARY: String by lazy {
        ALL_FILTERS.joinToString(", ") { "${it.id}(${it.name})" }
    }
}
