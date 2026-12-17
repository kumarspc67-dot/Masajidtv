"use strict";

/* Masajidun Web — Palette Engine, Procedural Ornaments, Safe SVG Icons, Audio & Prayer API */

(function () {
  const DATA = window.MASAJIDUN_DATA;
  const SVG_NS = "http://www.w3.org/2000/svg";

  /* ---------- Color & Contrast Helpers ---------- */
  function clamp(v, lo, hi) {
    return Math.min(hi, Math.max(lo, v));
  }

  function normalizeHexOrNull(raw) {
    if (typeof raw !== "string") return null;
    const cleaned = raw.trim().replace(/^#/, "").toUpperCase();
    if (!/^[0-9A-F]{6}$/.test(cleaned)) return null;
    return "#" + cleaned;
  }

  function hexToRgb(hex) {
    const n = normalizeHexOrNull(hex) || "#000000";
    const num = parseInt(n.slice(1), 16);
    return { r: (num >> 16) & 255, g: (num >> 8) & 255, b: num & 255 };
  }

  function rgbToHex(r, g, b) {
    const c = (x) => clamp(Math.round(x), 0, 255).toString(16).padStart(2, "0").toUpperCase();
    return "#" + c(r) + c(g) + c(b);
  }

  function rgba(hex, alpha) {
    const { r, g, b } = hexToRgb(hex);
    return `rgba(${r}, ${g}, ${b}, ${clamp(alpha, 0, 1).toFixed(3)})`;
  }

  function lerpColor(hexA, hexB, t) {
    const f = clamp(t, 0, 1);
    const a = hexToRgb(hexA);
    const b = hexToRgb(hexB);
    return rgbToHex(a.r + (b.r - a.r) * f, a.g + (b.g - a.g) * f, a.b + (b.b - a.b) * f);
  }

  function relativeLuminance(hex) {
    const { r, g, b } = hexToRgb(hex);
    const lin = (c255) => {
      const c = c255 / 255;
      return c <= 0.03928 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    };
    return 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b);
  }

  function calculateContrastRatio(fgHex, bgHex) {
    const l1 = relativeLuminance(fgHex);
    const l2 = relativeLuminance(bgHex);
    return (Math.max(l1, l2) + 0.05) / (Math.min(l1, l2) + 0.05);
  }

  function contrastRatingFor(ratio) {
    if (ratio >= 4.5) return { id: "HIGH", label: "Sangat Jelas" };
    if (ratio >= 3.0) return { id: "MEDIUM", label: "Cukup Jelas" };
    return { id: "LOW", label: "Kontras Rendah" };
  }

  const TICKER_INK_DARK = "#0A0F0D";
  const TICKER_INK_LIGHT = "#F8FAFC";

  function bestReadableOnColor(bgHex) {
    const darkC = calculateContrastRatio(TICKER_INK_DARK, bgHex);
    const lightC = calculateContrastRatio(TICKER_INK_LIGHT, bgHex);
    return lightC >= darkC ? TICKER_INK_LIGHT : TICKER_INK_DARK;
  }

  function suggestContrastingTextHex(bgHex) {
    return relativeLuminance(bgHex) < 0.32 ? "#FFFFFF" : "#0F172A";
  }

  function hasCustomThemeColors(settings) {
    return Boolean(
      normalizeHexOrNull(settings.customBgTopHex) ||
      normalizeHexOrNull(settings.customBgBottomHex) ||
      normalizeHexOrNull(settings.customOrnamentHex) ||
      normalizeHexOrNull(settings.customAccentHex)
    );
  }

  function eqHex(a, b) {
    return (a || "").trim().toUpperCase() === (b || "").trim().toUpperCase();
  }

  function matchingInteriorPresetId(settings) {
    const found = DATA.INTERIOR_PRESETS.find((p) =>
      eqHex(settings.customBgTopHex, p.bgTopHex) &&
      eqHex(settings.customBgBottomHex, p.bgBottomHex) &&
      eqHex(settings.customOrnamentHex, p.ornamentHex) &&
      eqHex(settings.customAccentHex, p.accentHex) &&
      settings.backgroundGradientStyle === p.gradientStyle &&
      settings.ornamentStyle === p.ornamentStyle
    );
    return found ? found.id : null;
  }

  function matchingTickerPresetId(settings) {
    const found = DATA.RUNNING_TEXT_PRESETS.find((p) =>
      eqHex(settings.runningTextBgHex, p.bgHex) &&
      eqHex(settings.runningTextColorHex, p.textHex) &&
      eqHex(settings.runningTextBadgeHex, p.badgeHex) &&
      eqHex(settings.runningTextBorderHex, p.borderHex)
    );
    return found ? found.id : null;
  }

  function applyInteriorPreset(settings, preset) {
    return Object.assign({}, settings, {
      theme: preset.baseTheme,
      customBgTopHex: preset.bgTopHex,
      customBgBottomHex: preset.bgBottomHex,
      customOrnamentHex: preset.ornamentHex,
      customAccentHex: preset.accentHex,
      backgroundGradientStyle: preset.gradientStyle,
      ornamentStyle: preset.ornamentStyle,
      ornamentFrameStyle: preset.frameStyle,
      patternOpacity: preset.patternOpacity,
      showBackdropTexture: Boolean(preset.showTexture)
    });
  }

  function activeThemeDisplayLabel(settings) {
    const pid = matchingInteriorPresetId(settings);
    if (pid) {
      const p = DATA.INTERIOR_PRESETS.find((x) => x.id === pid);
      if (p) return p.label;
    }
    const base = DATA.THEMES[settings.theme] || DATA.THEMES.EMERALD_GOLD;
    return hasCustomThemeColors(settings) ? `${base.displayName} (Kustom)` : base.displayName;
  }

  function resolveMasajidunPalette(settings) {
    const base = DATA.THEMES[settings.theme] || DATA.THEMES.EMERALD_GOLD;
    const customTop = normalizeHexOrNull(settings.customBgTopHex);
    const customBottom = normalizeHexOrNull(settings.customBgBottomHex);
    const customOrnament = normalizeHexOrNull(settings.customOrnamentHex);
    const customAccent = normalizeHexOrNull(settings.customAccentHex);

    if (!customTop && !customBottom && !customOrnament && !customAccent) {
      return Object.assign({}, base);
    }

    const hasCustomBg = Boolean(customTop || customBottom);
    const bgTop = customTop
      ? customTop
      : customBottom
        ? lerpColor(customBottom, "#FFFFFF", relativeLuminance(customBottom) < 0.25 ? 0.08 : 0.12)
        : base.backgroundTop;
    const bgBottom = customBottom
      ? customBottom
      : customTop
        ? lerpColor(customTop, "#000000", relativeLuminance(customTop) < 0.25 ? 0.48 : 0.08)
        : base.backgroundBottom;

    const effectiveIsDark = hasCustomBg
      ? ((relativeLuminance(bgTop) + relativeLuminance(bgBottom)) / 2) < 0.19
      : base.isDark;

    const surfaceCardOpaque = hasCustomBg
      ? lerpColor(bgTop, "#FFFFFF", effectiveIsDark ? 0.08 : 0.68)
      : base.surfaceCard;

    const primary = customAccent
      ? customAccent
      : effectiveIsDark === base.isDark
        ? base.primary
        : effectiveIsDark
          ? lerpColor(base.primary, "#FFFFFF", 0.30)
          : lerpColor(base.primary, "#000000", 0.34);

    const onPrimary = (customAccent || effectiveIsDark !== base.isDark)
      ? bestReadableOnColor(primary)
      : base.onPrimary;

    const baseGold = effectiveIsDark === base.isDark
      ? base.goldAccent
      : effectiveIsDark ? "#E0B84C" : "#9A6700";

    const ornamentColor = customOrnament || baseGold;
    const goldAccent = (customOrnament && calculateContrastRatio(customOrnament, surfaceCardOpaque) >= 3.0)
      ? customOrnament
      : baseGold;

    return Object.assign({}, base, {
      isDark: effectiveIsDark,
      backgroundTop: bgTop,
      backgroundBottom: bgBottom,
      ambientGlow: primary,
      ambientGlowAlpha: effectiveIsDark ? 0.19 : 0.11,
      surfaceCard: surfaceCardOpaque,
      surfaceCardAlpha: hasCustomBg ? (effectiveIsDark ? 0.90 : 0.94) : base.surfaceCardAlpha,
      surfaceElevated: hasCustomBg
        ? lerpColor(bgTop, "#FFFFFF", effectiveIsDark ? 0.13 : 0.42)
        : base.surfaceElevated,
      surfaceHighlight: hasCustomBg
        ? lerpColor(bgTop, primary, effectiveIsDark ? 0.24 : 0.15)
        : base.surfaceHighlight,
      primary,
      onPrimary,
      goldAccent,
      textPrimary: hasCustomBg ? (effectiveIsDark ? "#F8FAFC" : "#0F172A") : base.textPrimary,
      textSecondary: hasCustomBg
        ? (effectiveIsDark ? lerpColor("#CBD5E1", bgTop, 0.08) : lerpColor("#334155", bgTop, 0.06))
        : base.textSecondary,
      borderSubtle: ornamentColor,
      borderSubtleAlpha: effectiveIsDark ? 0.34 : 0.28,
      tickerBackground: hasCustomBg
        ? (effectiveIsDark ? lerpColor(bgBottom, "#000000", 0.25) : lerpColor(primary, "#000000", 0.58))
        : base.tickerBackground,
      tickerText: hasCustomBg ? (effectiveIsDark ? "#FDE68A" : "#FEF3C7") : base.tickerText,
      statusOnline: effectiveIsDark ? "#34D399" : "#059669",
      statusOffline: effectiveIsDark ? "#F87171" : "#DC2626",
      ornamentColor
    });
  }

  function ornamentContrastRatio(palette) {
    const midBg = lerpColor(palette.backgroundTop, palette.backgroundBottom, 0.5);
    return calculateContrastRatio(palette.ornamentColor, midBg);
  }

  function suggestContrastingOrnamentHex(palette) {
    return palette.isDark ? "#E0B45C" : "#8C5E1A";
  }

  function resolveRunningTextColors(settings, palette) {
    const customBg = normalizeHexOrNull(settings.runningTextBgHex);
    const customText = normalizeHexOrNull(settings.runningTextColorHex);
    const customBadge = normalizeHexOrNull(settings.runningTextBadgeHex);
    const customBorder = normalizeHexOrNull(settings.runningTextBorderHex);
    const isCustom = Boolean(customBg || customText || customBadge || customBorder);

    const bgStart = customBg || palette.tickerBackground;
    const bgCenter = customBg
      ? (relativeLuminance(customBg) < 0.28
          ? lerpColor(customBg, TICKER_INK_LIGHT, 0.09)
          : lerpColor(customBg, TICKER_INK_DARK, 0.06))
      : palette.surfaceElevated;
    const bgCenterAlpha = customBg ? 1 : 0.85;

    const badgeStart = customBadge || palette.goldAccent;
    const badgeEnd = customBadge
      ? (relativeLuminance(customBadge) < 0.35
          ? lerpColor(customBadge, TICKER_INK_LIGHT, 0.14)
          : lerpColor(customBadge, TICKER_INK_DARK, 0.12))
      : palette.primary;

    return {
      backgroundStart: bgStart,
      backgroundCenter: bgCenter,
      backgroundCenterCss: rgba(bgCenter, bgCenterAlpha),
      text: customText || palette.tickerText,
      badgeStart,
      badgeEnd,
      onBadge: customBadge ? bestReadableOnColor(customBadge) : palette.onPrimary,
      border: customBorder ? customBorder : rgba(palette.goldAccent, 0.45),
      borderHex: customBorder || palette.goldAccent,
      isCustom
    };
  }

  function applyPaletteToElement(el, palette, settings) {
    const s = el.style;
    const isDark = palette.isDark;
    const fontScaleObj = DATA.FONT_SCALES.find((f) => f.id === settings.fontScale) || DATA.FONT_SCALES[0];

    let clockFont = "var(--font-display)";
    let clockTracking = "-2.2px";
    if (settings.clockStyle === "DIGITAL_LED") {
      clockFont = "var(--font-led)";
      clockTracking = "1.2px";
    } else if (settings.clockStyle === "CLASSIC_ELEGANT") {
      clockFont = "var(--font-classic)";
      clockTracking = "0.6px";
    }

    s.setProperty("--bg-top", palette.backgroundTop);
    s.setProperty("--bg-bottom", palette.backgroundBottom);
    s.setProperty("--surface-card", rgba(palette.surfaceCard, palette.surfaceCardAlpha));
    s.setProperty("--surface-card-solid", palette.surfaceCard);
    s.setProperty("--surface-elevated", palette.surfaceElevated);
    s.setProperty("--surface-highlight", palette.surfaceHighlight);
    s.setProperty("--primary", palette.primary);
    s.setProperty("--on-primary", palette.onPrimary);
    s.setProperty("--gold", palette.goldAccent);
    s.setProperty("--text-primary", palette.textPrimary);
    s.setProperty("--text-secondary", palette.textSecondary);
    s.setProperty("--border-subtle", rgba(palette.borderSubtle, palette.borderSubtleAlpha));
    s.setProperty("--ticker-bg", palette.tickerBackground);
    s.setProperty("--ticker-text", palette.tickerText);
    s.setProperty("--status-online", palette.statusOnline);
    s.setProperty("--status-offline", palette.statusOffline);
    s.setProperty("--alert-banner", palette.alertBanner);
    s.setProperty("--ornament", palette.ornamentColor);

    s.setProperty("--dock-bg", rgba(palette.surfaceCard, isDark ? 0.76 : 0.88));
    s.setProperty("--sidebar-bg", rgba(palette.surfaceCard, isDark ? 0.78 : 0.90));
    s.setProperty("--pill-bg", rgba(palette.surfaceCard, isDark ? 0.68 : 0.84));
    s.setProperty("--control-bar-bg", rgba(palette.surfaceElevated, isDark ? 0.88 : 0.94));
    s.setProperty("--mihrab-top", rgba(palette.surfaceElevated, isDark ? 0.58 : 0.78));
    s.setProperty("--mihrab-bottom", rgba(palette.surfaceCard, isDark ? 0.72 : 0.88));
    s.setProperty("--sky-shadow", isDark ? "0 1.5px 8px rgba(0, 0, 0, 0.40)" : "0 1px 6px rgba(255, 255, 255, 0.30)");
    s.setProperty("--clock-shadow", isDark ? "0 3px 14px rgba(0, 0, 0, 0.40)" : "0 2px 10px rgba(255, 255, 255, 0.32)");
    s.setProperty("--clock-font", clockFont);
    s.setProperty("--clock-tracking", clockTracking);
    s.setProperty("--colon-color", isDark ? rgba(palette.textPrimary, 0.85) : palette.primary);
    s.setProperty("--font-scale", String(fontScaleObj.multiplier));

    if (el === document.documentElement) {
      const meta = document.querySelector('meta[name="theme-color"]');
      if (meta) meta.setAttribute("content", palette.backgroundTop);
    }
  }

  /* ---------- Image URL Sanitization ---------- */
  function sanitizeImageSrc(raw) {
    if (typeof raw !== "string") return "";
    const trimmed = raw.trim();
    if (!trimmed || trimmed.length > 6 * 1024 * 1024) return "";
    if (/^(\.\/|\/)assets\/[a-zA-Z0-9._-]+(\?[a-zA-Z0-9_=&-]+)?$/.test(trimmed) && !trimmed.includes("..")) {
      return trimmed;
    }
    if (/^data:image\/(png|jpe?g|webp|gif);base64,[A-Za-z0-9+/=\s]+$/i.test(trimmed)) {
      return trimmed;
    }
    return "";
  }

  /* ---------- Canvas Geometry Helpers (IslamicOrnamentPatterns.kt port) ---------- */
  function sizeCanvas(canvas, width, height) {
    const dpr = Math.min(window.devicePixelRatio || 1, 2);
    const w = Math.max(1, Math.round(width));
    const h = Math.max(1, Math.round(height));
    const pw = Math.round(w * dpr);
    const ph = Math.round(h * dpr);
    if (canvas.width !== pw || canvas.height !== ph) {
      canvas.width = pw;
      canvas.height = ph;
    }
    const ctx = canvas.getContext("2d");
    if (!ctx) return null;
    ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    ctx.clearRect(0, 0, w, h);
    return { ctx, w, h };
  }

  function strokeRoundRect(ctx, x, y, w, h, r, color, lw) {
    const rad = Math.max(0, Math.min(r, w / 2, h / 2));
    ctx.beginPath();
    ctx.moveTo(x + rad, y);
    ctx.lineTo(x + w - rad, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + rad);
    ctx.lineTo(x + w, y + h - rad);
    ctx.quadraticCurveTo(x + w, y + h, x + w - rad, y + h);
    ctx.lineTo(x + rad, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - rad);
    ctx.lineTo(x, y + rad);
    ctx.quadraticCurveTo(x, y, x + rad, y);
    ctx.closePath();
    ctx.strokeStyle = color;
    ctx.lineWidth = lw;
    ctx.stroke();
  }

  function fillRoundRect(ctx, x, y, w, h, r, color) {
    const rad = Math.max(0, Math.min(r, w / 2, h / 2));
    ctx.beginPath();
    ctx.moveTo(x + rad, y);
    ctx.lineTo(x + w - rad, y);
    ctx.quadraticCurveTo(x + w, y, x + w, y + rad);
    ctx.lineTo(x + w, y + h - rad);
    ctx.quadraticCurveTo(x + w, y + h, x + w - rad, y + h);
    ctx.lineTo(x + rad, y + h);
    ctx.quadraticCurveTo(x, y + h, x, y + h - rad);
    ctx.lineTo(x, y + rad);
    ctx.quadraticCurveTo(x, y, x + rad, y);
    ctx.closePath();
    ctx.fillStyle = color;
    ctx.fill();
  }

  function strokeDiamond(ctx, cx, cy, r, color, lw) {
    ctx.beginPath();
    ctx.moveTo(cx, cy - r);
    ctx.lineTo(cx + r, cy);
    ctx.lineTo(cx, cy + r);
    ctx.lineTo(cx - r, cy);
    ctx.closePath();
    ctx.strokeStyle = color;
    ctx.lineWidth = lw;
    ctx.stroke();
  }

  function strokeRubElHizbSimple(ctx, cx, cy, r, color, lw) {
    const half = r * 0.72;
    ctx.strokeStyle = color;
    ctx.lineWidth = lw;
    ctx.strokeRect(cx - half, cy - half, half * 2, half * 2);
    strokeDiamond(ctx, cx, cy, r, color, lw);
  }

  function strokeIslamicStar(ctx, cx, cy, outerR, points, hex, alpha, lw) {
    const total = points * 2;
    const innerR = outerR * (points >= 12 ? 0.64 : 0.58);
    ctx.beginPath();
    for (let i = 0; i < total; i++) {
      const angle = (i * (360 / total)) * Math.PI / 180;
      const r = i % 2 === 0 ? outerR : innerR;
      const x = cx + r * Math.cos(angle);
      const y = cy + r * Math.sin(angle);
      if (i === 0) ctx.moveTo(x, y); else ctx.lineTo(x, y);
    }
    ctx.closePath();
    ctx.strokeStyle = rgba(hex, alpha);
    ctx.lineWidth = lw;
    ctx.stroke();
    if (points === 8) {
      strokeRubElHizbSimple(ctx, cx, cy, outerR * 0.88, rgba(hex, alpha * 0.8), lw * 0.85);
    }
  }

  function strokePointedArch(ctx, cx, width, topY, springY, bottomY, color, lw) {
    const hw = width * 0.5;
    ctx.beginPath();
    ctx.moveTo(cx - hw, bottomY);
    ctx.lineTo(cx - hw, springY);
    ctx.bezierCurveTo(
      cx - hw, springY - (springY - topY) * 0.62,
      cx - hw * 0.24, topY + (springY - topY) * 0.22,
      cx, topY
    );
    ctx.bezierCurveTo(
      cx + hw * 0.24, topY + (springY - topY) * 0.22,
      cx + hw, springY - (springY - topY) * 0.62,
      cx + hw, springY
    );
    ctx.lineTo(cx + hw, bottomY);
    ctx.strokeStyle = color;
    ctx.lineWidth = lw;
    ctx.stroke();
  }

  function strokeShamsaRosette(ctx, cx, cy, radius, hex, accentHex, alpha, lw) {
    const circle = (r, c, w) => {
      ctx.beginPath();
      ctx.arc(cx, cy, r, 0, Math.PI * 2);
      ctx.strokeStyle = c;
      ctx.lineWidth = w;
      ctx.stroke();
    };
    circle(radius, rgba(hex, alpha * 0.45), lw * 0.85);
    circle(radius * 0.72, rgba(hex, alpha * 0.30), lw * 0.75);
    strokeIslamicStar(ctx, cx, cy, radius * 0.96, 12, hex, alpha, lw);
    strokeIslamicStar(ctx, cx, cy, radius * 0.56, 12, accentHex, alpha * 0.72, lw * 0.85);
    ctx.strokeStyle = rgba(hex, alpha * 0.32);
    ctx.lineWidth = lw * 0.65;
    ctx.beginPath();
    for (let i = 0; i < 12; i++) {
      const a = (i * 30) * Math.PI / 180;
      ctx.moveTo(cx + radius * 0.20 * Math.cos(a), cy + radius * 0.20 * Math.sin(a));
      ctx.lineTo(cx + radius * 0.96 * Math.cos(a), cy + radius * 0.96 * Math.sin(a));
    }
    ctx.stroke();
    circle(radius * 0.18, rgba(hex, alpha * 0.6), lw * 0.9);
  }

  function drawBackdropOrnament(ctx, w, h, style, hex, accentHex, alpha, scale, rotationDeg) {
    if (alpha <= 0.004 || w <= 1 || h <= 1) return;
    const minD = Math.min(w, h);
    const stroke = clamp(minD * 0.0028, 0.95, 2.2);

    if (style === "OCTAGRAM_CORNERS") {
      const topR = minD * 0.14 * scale;
      const botR = minD * 0.115 * scale;
      const corners = [
        [w * 0.07, h * 0.12, topR, 1],
        [w * 0.93, h * 0.12, topR, 1],
        [w * 0.07, h * 0.88, botR, 0.75],
        [w * 0.93, h * 0.88, botR, 0.75]
      ];
      corners.forEach(([cx, cy, r, af], idx) => {
        ctx.save();
        ctx.translate(cx, cy);
        ctx.rotate(((idx % 2 === 0 ? 1 : -1) * rotationDeg) * Math.PI / 180);
        strokeIslamicStar(ctx, 0, 0, r, 8, hex, alpha * af, stroke);
        ctx.beginPath();
        ctx.arc(0, 0, r * 0.18, 0, Math.PI * 2);
        ctx.strokeStyle = rgba(accentHex, alpha * 0.45 * af);
        ctx.lineWidth = stroke * 0.85;
        ctx.stroke();
        ctx.restore();
      });
      const inset = clamp(minD * 0.03, 4, 18);
      strokeRoundRect(ctx, inset, inset, w - inset * 2, h - inset * 2, inset * 1.1, rgba(hex, alpha * 0.35), stroke * 0.75);
      return;
    }

    if (style === "MOROCCAN_ZELLIJ") {
      const cell = clamp(minD * 0.28 * scale, 22, 160);
      const cols = Math.min(28, Math.ceil(w / cell) + 1);
      const rows = Math.min(28, Math.ceil(h / cell) + 1);
      const ox = (w - (cols - 1) * cell) * 0.5;
      const oy = (h - (rows - 1) * cell) * 0.5;
      const starR = cell * 0.34;
      const diaR = cell * 0.18;
      const pCol = rgba(hex, alpha * 0.90);
      const dCol = rgba(hex, alpha * 0.90 * 0.65);
      const sCol = rgba(accentHex, alpha * 0.55);
      const tlw = stroke * 0.88;
      for (let r = 0; r <= rows; r++) {
        const cy = oy + (r - 0.5) * cell;
        for (let c = 0; c <= cols; c++) {
          const cx = ox + (c - 0.5) * cell;
          strokeRubElHizbSimple(ctx, cx, cy, starR, pCol, tlw);
          ctx.beginPath();
          ctx.arc(cx, cy, starR * 0.12, 0, Math.PI * 2);
          ctx.fillStyle = sCol;
          ctx.fill();
          strokeDiamond(ctx, cx + cell * 0.5, cy + cell * 0.5, diaR, dCol, tlw);
        }
      }
      return;
    }

    if (style === "OTTOMAN_ARCH") {
      const cx = w * 0.5;
      const mainW = Math.min(w * 0.92, w * 0.56 * (0.85 + scale * 0.15));
      const archTop = h * 0.08;
      const archBot = h * 0.92;
      const springY = h * 0.36;
      strokePointedArch(ctx, cx, mainW, archTop, springY, archBot, rgba(hex, alpha), stroke * 1.3);
      const gap = clamp(minD * 0.03, 3, 16);
      strokePointedArch(ctx, cx, Math.max(12, mainW - gap * 2), archTop + gap * 1.1, springY + gap * 0.5, archBot, rgba(hex, alpha * 0.55), stroke * 0.85);
      const finLen = clamp(h * 0.10, 7, 44);
      ctx.beginPath();
      ctx.moveTo(cx, archTop);
      ctx.lineTo(cx, archTop + finLen);
      ctx.strokeStyle = rgba(hex, alpha * 0.7);
      ctx.lineWidth = stroke;
      ctx.stroke();
      strokeDiamond(ctx, cx, archTop + finLen, finLen * 0.22, rgba(accentHex, alpha * 0.85), stroke * 0.9);
      if (w > h * 1.15) {
        const sideW = (w - mainW) * 0.42;
        if (sideW > 20) {
          [cx - mainW * 0.5 - sideW * 0.62, cx + mainW * 0.5 + sideW * 0.62].forEach((sx) => {
            strokePointedArch(ctx, sx, sideW, h * 0.22, h * 0.44, archBot, rgba(hex, alpha * 0.5), stroke * 0.9);
          });
        }
      }
      ctx.beginPath();
      ctx.moveTo(w * 0.04, archBot);
      ctx.lineTo(w * 0.96, archBot);
      ctx.strokeStyle = rgba(hex, alpha * 0.45);
      ctx.lineWidth = stroke;
      ctx.stroke();
      return;
    }

    if (style === "ARABESQUE_MANDALA") {
      const cx = w * 0.5;
      const cy = h * 0.5;
      const radius = minD * 0.46 * scale;
      ctx.save();
      ctx.translate(cx, cy);
      ctx.rotate((rotationDeg * 0.6) * Math.PI / 180);
      strokeShamsaRosette(ctx, 0, 0, radius, hex, accentHex, alpha, stroke * 1.05);
      ctx.restore();
      if (w > h * 1.2) {
        const sr = radius * 0.52;
        [0, w].forEach((sx) => {
          ctx.save();
          ctx.translate(sx, cy);
          ctx.rotate((-rotationDeg * 0.8) * Math.PI / 180);
          strokeShamsaRosette(ctx, 0, 0, sr, hex, accentHex, alpha * 0.55, stroke * 0.85);
          ctx.restore();
        });
      }
      return;
    }

    if (style === "TRELLIS_LATTICE") {
      const step = clamp(minD * 0.22 * scale, 18, 128);
      const cols = Math.min(32, Math.ceil(w / step) + 1);
      const rows = Math.min(32, Math.ceil(h / step) + 1);
      const sx = (w - cols * step) * 0.5;
      const sy = (h - rows * step) * 0.5;
      const lCol = rgba(hex, alpha * 0.82);
      const iCol = rgba(hex, alpha * 0.48);
      const nCol = rgba(accentHex, alpha * 0.72);
      const tlw = stroke * 0.88;
      const nr = clamp(step * 0.045, 1.2, 3.5);
      for (let r = 0; r <= rows; r++) {
        for (let c = 0; c <= cols; c++) {
          const cx = sx + c * step + (r % 2 === 0 ? 0 : step * 0.5);
          const cy = sy + r * step * 0.75;
          strokeDiamond(ctx, cx, cy, step * 0.46, lCol, tlw);
          strokeDiamond(ctx, cx, cy, step * 0.28, iCol, tlw * 0.8);
          ctx.beginPath();
          ctx.arc(cx, cy, nr, 0, Math.PI * 2);
          ctx.fillStyle = nCol;
          ctx.fill();
        }
      }
      return;
    }

    // MINIMAL_FRAME
    const outerInset = clamp(minD * 0.055 * (1.2 - (scale - 1) * 0.25), 4, 24);
    const gap = clamp(minD * 0.024, 2.5, 10);
    const cr = outerInset * 0.9;
    strokeRoundRect(ctx, outerInset, outerInset, w - outerInset * 2, h - outerInset * 2, cr, rgba(hex, alpha * 0.9), stroke * 1.15);
    const inner = outerInset + gap;
    if (w > inner * 2.5 && h > inner * 2.5) {
      strokeRoundRect(ctx, inner, inner, w - inner * 2, h - inner * 2, Math.max(2, cr - gap), rgba(hex, alpha * 0.42), stroke * 0.75);
    }
    const ds = clamp(gap * 1.35, 3, 12);
    const ac = rgba(accentHex, alpha * 0.95);
    [[w * 0.5, outerInset], [w * 0.5, h - outerInset], [outerInset, h * 0.5], [w - outerInset, h * 0.5]].forEach(([px, py]) => {
      strokeDiamond(ctx, px, py, ds, ac, stroke);
    });
  }

  function updateBackdrop(backdropEl, palette, settings, mode, isUrgent, rotationDeg, explicitW, explicitH) {
    if (!backdropEl) return;
    const rect = backdropEl.getBoundingClientRect();
    const w = explicitW || rect.width || window.innerWidth;
    const h = explicitH || rect.height || window.innerHeight;
    if (w <= 1 || h <= 1) return;

    const gradEl = backdropEl.querySelector(".backdrop-gradient");
    const photoEl = backdropEl.querySelector(".backdrop-photo");
    const dimEl = backdropEl.querySelector(".backdrop-custom-dim");
    const scrimCanvas = backdropEl.querySelector(".backdrop-scrim");
    const ornCanvas = backdropEl.querySelector(".backdrop-ornament");
    const veilEl = backdropEl.querySelector(".sholat-veil");
    const atmoEl = backdropEl.querySelector(".mode-atmosphere");

    if (gradEl) {
      let bg = `linear-gradient(180deg, ${palette.backgroundTop}, ${palette.backgroundBottom})`;
      if (settings.backgroundGradientStyle === "DIAGONAL") {
        bg = `linear-gradient(135deg, ${palette.backgroundTop}, ${palette.backgroundBottom})`;
      } else if (settings.backgroundGradientStyle === "RADIAL_CENTER") {
        bg = `radial-gradient(circle at 50% 42%, ${palette.backgroundTop}, ${palette.backgroundBottom} 72%)`;
      } else if (settings.backgroundGradientStyle === "SOLID") {
        bg = palette.backgroundTop;
      }
      gradEl.style.background = bg;
    }

    const customBg = sanitizeImageSrc(settings.backgroundImageUri);
    const usingBundled = !customBg && Boolean(settings.showBackdropTexture);

    if (photoEl && dimEl) {
      if (customBg) {
        if (photoEl.getAttribute("src") !== customBg) photoEl.setAttribute("src", customBg);
        photoEl.classList.remove("hidden", "is-light");
        photoEl.classList.add("is-custom");
        const dim = clamp(Number(settings.backgroundImageDim) || 0.54, 0.25, 0.90);
        dimEl.style.background = `linear-gradient(180deg, ${rgba(palette.backgroundBottom, Math.min(0.92, dim + 0.16))} 0%, ${rgba(palette.backgroundTop, Math.max(0.18, dim * 0.68))} 45%, ${rgba(palette.backgroundBottom, Math.min(0.94, dim + 0.24))} 100%)`;
        dimEl.classList.remove("hidden");
      } else if (usingBundled) {
        const bundled = palette.isDark ? "./assets/img_masjid_twilight.jpg" : "./assets/img_masjid_dawn.jpg";
        if (photoEl.getAttribute("src") !== bundled) photoEl.setAttribute("src", bundled);
        photoEl.classList.remove("hidden", "is-custom");
        photoEl.classList.toggle("is-light", !palette.isDark);
        dimEl.classList.add("hidden");
      } else {
        photoEl.classList.add("hidden");
        dimEl.classList.add("hidden");
      }
    }

    if (scrimCanvas) {
      if (usingBundled) {
        scrimCanvas.classList.remove("hidden");
        const sized = sizeCanvas(scrimCanvas, w, h);
        if (sized) {
          const { ctx } = sized;
          if (w > h) {
            const hg = ctx.createLinearGradient(0, 0, w, 0);
            hg.addColorStop(0.0, rgba(palette.backgroundTop, palette.isDark ? 0.70 : 0.44));
            hg.addColorStop(0.46, rgba(palette.backgroundTop, palette.isDark ? 0.36 : 0.20));
            hg.addColorStop(1.0, rgba(palette.backgroundTop, palette.isDark ? 0.14 : 0.08));
            ctx.fillStyle = hg;
            ctx.fillRect(0, 0, w, h);

            const vg = ctx.createLinearGradient(0, 0, 0, h);
            vg.addColorStop(0.0, rgba(palette.backgroundBottom, palette.isDark ? 0.68 : 0.48));
            vg.addColorStop(0.24, rgba(palette.backgroundTop, palette.isDark ? 0.06 : 0.02));
            vg.addColorStop(0.68, rgba(palette.backgroundBottom, palette.isDark ? 0.14 : 0.06));
            vg.addColorStop(1.0, rgba(palette.backgroundBottom, palette.isDark ? 0.86 : 0.72));
            ctx.fillStyle = vg;
            ctx.fillRect(0, 0, w, h);
          } else {
            const vg = ctx.createLinearGradient(0, 0, 0, h);
            vg.addColorStop(0.0, rgba(palette.backgroundBottom, palette.isDark ? 0.78 : 0.56));
            vg.addColorStop(0.28, rgba(palette.backgroundTop, palette.isDark ? 0.34 : 0.24));
            vg.addColorStop(0.48, rgba(palette.backgroundTop, palette.isDark ? 0.12 : 0.06));
            vg.addColorStop(0.72, rgba(palette.backgroundBottom, palette.isDark ? 0.54 : 0.42));
            vg.addColorStop(1.0, rgba(palette.backgroundBottom, palette.isDark ? 0.88 : 0.78));
            ctx.fillStyle = vg;
            ctx.fillRect(0, 0, w, h);
          }
        }
      } else {
        scrimCanvas.classList.add("hidden");
      }
    }

    if (ornCanvas) {
      const sized = sizeCanvas(ornCanvas, w, h);
      if (sized) {
        const { ctx } = sized;
        const maxD = Math.max(w, h);
        const minD = Math.min(w, h);
        if (settings.ambientGlowEnabled !== false) {
          const glowScale = usingBundled ? 0.45 : 1.0;
          const topG = ctx.createRadialGradient(w * 0.5, h * 0.12, 0, w * 0.5, h * 0.12, maxD * 0.45);
          topG.addColorStop(0, rgba(palette.ornamentColor, (palette.isDark ? 0.11 : 0.06) * glowScale));
          topG.addColorStop(1, "rgba(0,0,0,0)");
          ctx.fillStyle = topG;
          ctx.fillRect(0, 0, w, h);

          const midG = ctx.createRadialGradient(w * 0.36, h * 0.48, 0, w * 0.36, h * 0.48, minD * 0.50);
          midG.addColorStop(0, rgba(palette.ambientGlow, palette.ambientGlowAlpha * glowScale));
          midG.addColorStop(1, "rgba(0,0,0,0)");
          ctx.fillStyle = midG;
          ctx.fillRect(0, 0, w, h);
        }

        const clampedOp = clamp(Number(settings.patternOpacity) || 0, 0, 0.85);
        if (clampedOp > 0.005) {
          const densityBoost = usingBundled
            ? (palette.isDark ? 0.28 : 0.22)
            : !palette.isDark
              ? 0.82
              : !settings.showBackdropTexture
                ? 0.76
                : 0.46;
          const ornAlpha = clamp(clampedOp * densityBoost, 0, 0.68);
          const scaleObj = DATA.ORNAMENT_SCALES.find((o) => o.id === settings.ornamentScale) || DATA.ORNAMENT_SCALES[1];
          drawBackdropOrnament(
            ctx, w, h,
            settings.ornamentStyle || "MINIMAL_FRAME",
            palette.ornamentColor,
            palette.primary,
            ornAlpha,
            scaleObj.factor,
            rotationDeg || 0
          );
        }
      }
    }

    if (veilEl) {
      veilEl.classList.toggle("active", mode === "SHOLAT");
    }

    if (atmoEl) {
      let atmoBg = "none";
      if (mode === "AZAN") {
        atmoBg = `radial-gradient(circle at 50% 42%, ${rgba(palette.goldAccent, 0.22)}, transparent 65%)`;
      } else if (mode === "IQAMAH") {
        const c = isUrgent ? palette.statusOffline : palette.goldAccent;
        atmoBg = `radial-gradient(circle at 50% 45%, ${rgba(c, isUrgent ? 0.22 : 0.14)}, transparent 62%)`;
      } else if (mode === "JUMAT") {
        atmoBg = `radial-gradient(circle at 50% 35%, ${rgba(palette.primary, 0.20)}, transparent 68%)`;
      } else if (mode === "PENGUMUMAN") {
        atmoBg = `linear-gradient(180deg, ${rgba(palette.backgroundBottom, 0.30)}, ${rgba(palette.backgroundBottom, 0.15)})`;
      } else if (mode === "ISTIRAHAT") {
        atmoBg = `radial-gradient(circle at 50% 50%, ${rgba(palette.ornamentColor, 0.10)}, ${rgba(palette.backgroundBottom, 0.36)} 78%)`;
      }
      atmoEl.style.background = atmoBg;
    }
  }

  function drawMihrabFrame(canvas, frameStyle, ornamentHex, accentHex) {
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    if (rect.width <= 1 || rect.height <= 1) return;
    const sized = sizeCanvas(canvas, rect.width, rect.height);
    if (!sized) return;
    const { ctx, w, h } = sized;
    const minD = Math.min(w, h);
    const stroke = clamp(minD * 0.008, 0.95, 2);
    const margin = clamp(minD * 0.06, 4, 14);

    if (frameStyle === "MIHRAB_ARCH") {
      const cx = w * 0.5;
      const aw = Math.min(240, w * 0.32);
      const ad = clamp(h * 0.16, 6, 28);
      ctx.beginPath();
      ctx.moveTo(cx - aw * 0.5, 0);
      ctx.quadraticCurveTo(cx - aw * 0.22, ad * 0.78, cx, ad);
      ctx.quadraticCurveTo(cx + aw * 0.22, ad * 0.78, cx + aw * 0.5, 0);
      ctx.strokeStyle = rgba(ornamentHex, 0.38);
      ctx.lineWidth = stroke * 1.05;
      ctx.stroke();

      const bLen = clamp(minD * 0.11, 6, 22);
      ctx.strokeStyle = rgba(ornamentHex, 0.55);
      ctx.lineWidth = stroke * 1.2;
      ctx.beginPath();
      ctx.moveTo(margin, margin); ctx.lineTo(margin + bLen, margin);
      ctx.moveTo(margin, margin); ctx.lineTo(margin, margin + bLen);
      ctx.moveTo(w - margin, margin); ctx.lineTo(w - margin - bLen, margin);
      ctx.moveTo(w - margin, margin); ctx.lineTo(w - margin, margin + bLen);
      ctx.moveTo(margin, h - margin); ctx.lineTo(margin + bLen, h - margin);
      ctx.moveTo(margin, h - margin); ctx.lineTo(margin, h - margin - bLen);
      ctx.moveTo(w - margin, h - margin); ctx.lineTo(w - margin - bLen, h - margin);
      ctx.moveTo(w - margin, h - margin); ctx.lineTo(w - margin, h - margin - bLen);
      ctx.stroke();
    } else if (frameStyle === "DOUBLE_GOLD_BORDER") {
      if (w > margin * 3 && h > margin * 3) {
        const cr = clamp(minD * 0.09, 5, 18);
        strokeRoundRect(ctx, margin, margin, w - margin * 2, h - margin * 2, cr, rgba(ornamentHex, 0.45), stroke * 0.9);
        const d = clamp(margin * 0.48, 2.5, 6);
        strokeDiamond(ctx, w * 0.5, margin, d, rgba(accentHex, 0.70), stroke);
        strokeDiamond(ctx, w * 0.5, h - margin, d, rgba(accentHex, 0.70), stroke);
      }
    } else if (frameStyle === "CORNER_MEDALLION") {
      const r = clamp(minD * 0.09, 5, 18);
      const inset = margin + r * 0.65;
      const c = rgba(ornamentHex, 0.52);
      [[inset, inset], [w - inset, inset], [inset, h - inset], [w - inset, h - inset]].forEach(([px, py]) => {
        strokeRubElHizbSimple(ctx, px, py, r, c, stroke * 0.9);
      });
    } else {
      const half = Math.min(72, w * 0.12);
      ctx.beginPath();
      ctx.moveTo(w * 0.5 - half, stroke * 2);
      ctx.lineTo(w * 0.5 + half, stroke * 2);
      ctx.strokeStyle = rgba(accentHex, 0.45);
      ctx.lineWidth = stroke * 1.4;
      ctx.stroke();
    }
  }

  function drawModeSchematic(canvas, modeId, palette) {
    if (!canvas) return;
    const rect = canvas.getBoundingClientRect();
    const sized = sizeCanvas(canvas, rect.width || 160, rect.height || 64);
    if (!sized) return;
    const { ctx, w, h } = sized;

    const bg = ctx.createLinearGradient(0, 0, w, h);
    if (modeId === "SHOLAT") {
      bg.addColorStop(0, "#050709");
      bg.addColorStop(1, "#020304");
    } else {
      bg.addColorStop(0, palette.backgroundTop);
      bg.addColorStop(1, palette.backgroundBottom);
    }
    ctx.fillStyle = bg;
    ctx.fillRect(0, 0, w, h);

    const ink = rgba(palette.textPrimary, 0.80);
    const soft = rgba(palette.textPrimary, 0.25);
    const gold = palette.goldAccent;
    const prim = palette.primary;

    if (modeId === "NORMAL") {
      fillRoundRect(ctx, 10, 10, w * 0.36, 12, 3, ink);
      fillRoundRect(ctx, 10, 26, w * 0.28, 5, 2.5, gold);
      fillRoundRect(ctx, w * 0.56, 10, w * 0.34, 24, 5, rgba(palette.surfaceElevated, 0.9));
      strokeRoundRect(ctx, w * 0.56, 10, w * 0.34, 24, 5, rgba(gold, 0.5), 1);
      const cw = (w - 28) / 5;
      for (let i = 0; i < 5; i++) {
        fillRoundRect(ctx, 10 + i * (cw + 2), h - 20, cw, 12, 3, i === 2 ? prim : soft);
      }
    } else if (modeId === "AZAN") {
      ctx.beginPath(); ctx.arc(w * 0.5, 22, 11, 0, Math.PI * 2);
      ctx.strokeStyle = gold; ctx.lineWidth = 2; ctx.stroke();
      fillRoundRect(ctx, w * 0.30, 38, w * 0.40, 7, 3.5, ink);
      fillRoundRect(ctx, w * 0.22, 50, w * 0.56, 4, 2, rgba(gold, 0.7));
      strokeRoundRect(ctx, 2, 2, w - 4, h - 4, 6, rgba(gold, 0.65), 1.6);
    } else if (modeId === "IQAMAH") {
      fillRoundRect(ctx, w * 0.32, 9, w * 0.36, 5, 2.5, gold);
      fillRoundRect(ctx, w * 0.24, 19, w * 0.52, 26, 7, rgba(palette.surfaceElevated, 0.95));
      strokeRoundRect(ctx, w * 0.24, 19, w * 0.52, 26, 7, gold, 1.5);
      fillRoundRect(ctx, w * 0.34, 27, w * 0.32, 10, 3, ink);
      fillRoundRect(ctx, w * 0.28, 51, w * 0.44, 4, 2, soft);
    } else if (modeId === "SHOLAT") {
      ctx.beginPath(); ctx.arc(w * 0.5, 24, 10, 0, Math.PI * 2);
      ctx.strokeStyle = rgba(gold, 0.45); ctx.lineWidth = 1.4; ctx.stroke();
      fillRoundRect(ctx, w * 0.30, 40, w * 0.40, 5, 2.5, "rgba(241,245,249,0.55)");
      fillRoundRect(ctx, w * 0.38, 49, w * 0.24, 4, 2, "rgba(148,163,184,0.4)");
    } else if (modeId === "JUMAT") {
      fillRoundRect(ctx, w * 0.26, 8, w * 0.48, 7, 3.5, prim);
      const cw = (w - 30) / 3;
      for (let i = 0; i < 3; i++) {
        fillRoundRect(ctx, 11 + i * (cw + 4), 21, cw, 22, 4, soft);
      }
      fillRoundRect(ctx, 11, 48, w - 22, 8, 4, rgba(gold, 0.6));
    } else if (modeId === "PENGUMUMAN") {
      fillRoundRect(ctx, 10, 8, w * 0.36, 5, 2.5, gold);
      const cw = (w - 26) / 2;
      fillRoundRect(ctx, 10, 18, cw, 17, 4, soft);
      fillRoundRect(ctx, 16 + cw, 18, cw, 17, 4, soft);
      fillRoundRect(ctx, 10, 39, cw, 17, 4, soft);
      fillRoundRect(ctx, 16 + cw, 39, cw, 17, 4, soft);
    } else {
      fillRoundRect(ctx, w * 0.36, 9, w * 0.28, 6, 3, ink);
      fillRoundRect(ctx, w * 0.16, 20, w * 0.68, 28, 7, rgba(palette.surfaceElevated, 0.85));
      strokeRoundRect(ctx, w * 0.16, 20, w * 0.68, 28, 7, rgba(gold, 0.45), 1.1);
      fillRoundRect(ctx, w * 0.26, 28, w * 0.48, 5, 2.5, gold);
      fillRoundRect(ctx, w * 0.24, 37, w * 0.52, 4, 2, soft);
    }
  }

  /* ---------- Safe SVG Icon Factory (no innerHTML) ---------- */
  const ICON_PATHS = {
    grid: ["M3 3h8v8H3zM13 3h8v8h-8zM3 13h8v8H3zM13 13h8v8h-8z"],
    book: ["M18 2H6c-1.1 0-2 .9-2 2v16c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zM6 4h5v8l-2.5-1.5L6 12V4z"],
    tv: ["M21 3H3a2 2 0 0 0-2 2v12a2 2 0 0 0 2 2h5v2h8v-2h5a2 2 0 0 0 2-2V5a2 2 0 0 0-2-2zm0 14H3V5h18v12z"],
    fullscreen: ["M7 14H5v5h5v-2H7v-3zm-2-4h2V7h3V5H5v5zm12 7h-3v2h5v-5h-2v3zM14 5v2h3v3h2V5h-5z"],
    fullscreenExit: ["M5 16h3v3h2v-5H5v2zm3-8H5v2h5V5H8v3zm6 11h2v-3h3v-2h-5v5zm2-11V5h-2v5h5V8h-3z"],
    admin: ["M19.14 12.94c.04-.31.06-.63.06-.94s-.02-.63-.06-.94l2.03-1.58a.5.5 0 0 0 .12-.64l-1.92-3.32a.5.5 0 0 0-.6-.22l-2.39.96a7.1 7.1 0 0 0-1.63-.94l-.36-2.54a.48.48 0 0 0-.48-.41h-3.84a.48.48 0 0 0-.48.41l-.36 2.54c-.59.24-1.13.56-1.63.94l-2.39-.96a.5.5 0 0 0-.6.22L2.71 8.84a.5.5 0 0 0 .12.64l2.03 1.58c-.04.31-.06.63-.06.94s.02.63.06.94L2.83 14.52a.5.5 0 0 0-.12.64l1.92 3.32c.13.22.39.3.6.22l2.39-.96c.5.38 1.04.7 1.63.94l.36 2.54c.04.24.24.41.48.41h3.84c.24 0 .44-.17.48-.41l.36-2.54c.59-.24 1.13-.56 1.63-.94l2.39.96c.22.08.47 0 .6-.22l1.92-3.32a.5.5 0 0 0-.12-.64l-2.03-1.58zM12 15.5A3.5 3.5 0 1 1 12 8.5a3.5 3.5 0 0 1 0 7z"],
    back: ["M20 11H7.83l5.59-5.59L12 4l-8 8 8 8 1.41-1.41L7.83 13H20v-2z"],
    location: ["M12 2C8.13 2 5 5.13 5 9c0 5.25 7 13 7 13s7-7.75 7-13c0-3.87-3.13-7-7-7zm0 9.5A2.5 2.5 0 1 1 12 6.5a2.5 2.5 0 0 1 0 5z"],
    cloudOff: ["M19.35 10.04A7.49 7.49 0 0 0 12 4c-1.48 0-2.85.43-4.01 1.17l1.46 1.46A5.47 5.47 0 0 1 12 6c3.04 0 5.5 2.46 5.5 5.5v.5H19a3 3 0 0 1 1.78 5.41l1.44 1.44A4.99 4.99 0 0 0 19.35 10.04zM3 5.27l2.75 2.74C2.56 8.15 0 10.77 0 14a6 6 0 0 0 6 6h11.73l2 2 1.27-1.27L4.27 4 3 5.27zM7.73 10l8 8H6a4 4 0 0 1-.42-7.98L7.73 10z"],
    sync: ["M12 4V1L8 5l4 4V6c3.31 0 6 2.69 6 6 0 1.01-.25 1.97-.7 2.8l1.46 1.46A7.93 7.93 0 0 0 20 12c0-4.42-3.58-8-8-8zm0 14c-3.31 0-6-2.69-6-6 0-1.01.25-1.97.7-2.8L5.24 7.74A7.93 7.93 0 0 0 4 12c0 4.42 3.58 8 8 8v3l4-4-4-4v3z"],
    refresh: ["M17.65 6.35A7.96 7.96 0 0 0 12 4a8 8 0 1 0 7.73 10h-2.08A6 6 0 1 1 12 6c1.66 0 3.14.69 4.22 1.78L13 11h7V4l-2.35 2.35z"],
    schedule: ["M11.99 2C6.47 2 2 6.48 2 12s4.47 10 9.99 10C17.52 22 22 17.52 22 12S17.52 2 11.99 2zM12 20c-4.42 0-8-3.58-8-8s3.58-8 8-8 8 3.58 8 8-3.58 8-8 8zm.5-13H11v6l5.25 3.15.75-1.23-4.5-2.67V7z"],
    bell: ["M12 22a2 2 0 0 0 2-2h-4a2 2 0 0 0 2 2zm6-6v-5c0-3.07-1.63-5.64-4.5-6.32V4a1.5 1.5 0 0 0-3 0v.68C7.64 5.36 6 7.92 6 11v5l-2 2v1h16v-1l-2-2z"],
    timer: ["M15 1H9v2h6V1zm-4 13h2V8h-2v6zm8.03-6.61 1.42-1.42c-.43-.51-.9-.99-1.41-1.41l-1.42 1.42A8.96 8.96 0 0 0 12 4a9 9 0 1 0 7.03 3.39zM12 20a7 7 0 1 1 0-14 7 7 0 0 1 0 14z"],
    phoneOff: ["M17 1.01 7 1c-1.1 0-2 .9-2 2v.61l2 2V5h10v10.61l2 2V3c0-1.1-.9-1.99-2-1.99zM2.39 1.73 1.11 3 5 6.89V21c0 1.1.9 2 2 2h10c.72 0 1.34-.39 1.69-.96l2.2 2.2 1.27-1.27L2.39 1.73zM7 19V8.89L17.11 19H7z"],
    mosque: ["M21 8a2 2 0 0 0-2-2 2 2 0 0 0-2 2v2h-1c0-3.28-2.26-5.2-4-7-1.74 1.8-4 3.72-4 7H7V8a2 2 0 1 0-4 0v13h7v-5a2 2 0 1 1 4 0v5h7V8z"],
    campaign: ["M18 11v2h4v-2h-4zm-2 6.61c.96.71 2.21 1.65 3.2 2.39.4-.53.8-1.07 1.2-1.6-.99-.74-2.24-1.68-3.2-2.4-.4.54-.8 1.08-1.2 1.61zM20.4 5.6c-.4-.53-.8-1.07-1.2-1.6-.99.74-2.24 1.68-3.2 2.4.4.53.8 1.07 1.2 1.6.96-.72 2.21-1.65 3.2-2.4zM4 9c-1.1 0-2 .9-2 2v2c0 1.1.9 2 2 2h1v4h2v-4h1l5 3V6L8 9H4zm11.5 3c0-1.33-.58-2.53-1.5-3.35v6.69c.92-.81 1.5-2.01 1.5-3.34z"],
    sparkle: ["M12 2l2.4 7.2L22 12l-7.6 2.8L12 22l-2.4-7.2L2 12l7.6-2.8L12 2z"],
    selfImprovement: ["M12 6a2 2 0 1 0 0-4 2 2 0 0 0 0 4zm7 12c-1.74 0-3.22-.85-4.14-2.16L13.5 13H17v-2h-3.65a2.99 2.99 0 0 0-2.7 0H7v2h3.5l-1.36 2.84A5.02 5.02 0 0 1 5 18H3v2h18v-2h-2z"],
    skipNext: ["M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"],
    volumeUp: ["M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z"],
    volumeOff: ["M16.5 12c0-1.77-1.02-3.29-2.5-4.03v2.21l2.45 2.45c.03-.2.05-.41.05-.63zm2.5 0c0 .94-.2 1.82-.54 2.64l1.51 1.51A8.8 8.8 0 0 0 21 12c0-4.28-2.99-7.86-7-8.77v2.06c2.89.86 5 3.54 5 6.71zM4.27 3 3 4.27 7.73 9H3v6h4l5 5v-6.73l4.25 4.25c-.67.52-1.42.93-2.25 1.18v2.06a8.99 8.99 0 0 0 3.69-1.81L19.73 21 21 19.73l-9-9L4.27 3zM12 4 9.91 6.09 12 8.18V4z"],
    play: ["M8 5v14l11-7z"],
    stop: ["M6 6h12v12H6z"],
    prev: ["M15.41 7.41 14 6l-6 6 6 6 1.41-1.41L10.83 12z"],
    next: ["M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z"],
    check: ["M9 16.17 4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"],
    edit: ["M3 17.25V21h3.75L17.81 9.94l-3.75-3.75L3 17.25zM20.71 7.04a1 1 0 0 0 0-1.41l-2.34-2.34a1 1 0 0 0-1.41 0l-1.83 1.83 3.75 3.75 1.83-1.83z"],
    delete: ["M6 19c0 1.1.9 2 2 2h8c1.1 0 2-.9 2-2V7H6v12zM19 4h-3.5l-1-1h-5l-1 1H5v2h14V4z"],
    up: ["M7.41 15.41 12 10.83l4.59 4.58L18 14l-6-6-6 6z"],
    down: ["M7.41 8.59 12 13.17l4.59-4.58L18 10l-6 6-6-6z"],
    plus: ["M19 13h-6v6h-2v-6H5v-2h6V5h2v6h6v2z"],
    palette: ["M12 3a9 9 0 0 0 0 18 1.5 1.5 0 0 0 1.5-1.5c0-.39-.15-.74-.39-1.01-.23-.26-.38-.61-.38-.99A1.5 1.5 0 0 1 14.23 16H16a5 5 0 0 0 5-5c0-4.42-4.03-8-9-8zM6.5 12a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm3-4a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm5 0a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3zm3 4a1.5 1.5 0 1 1 0-3 1.5 1.5 0 0 1 0 3z"],
    sunrise: ["M3 18h18v2H3v-2zm9-14-4 4h3v4h2V8h3l-4-4zM5.64 11.05 4.22 12.46l1.79 1.79 1.41-1.41-1.78-1.79zm12.72 0-1.78 1.79 1.41 1.41 1.79-1.79-1.42-1.41zM12 13a4 4 0 0 0-4 4h8a4 4 0 0 0-4-4z"],
    person: ["M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z"],
    voice: ["M9 13a4 4 0 1 0 0-8 4 4 0 0 0 0 8zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4zm7.76-9.64-1.68 1.69a3.01 3.01 0 0 1 0 3.9l1.68 1.69a5.45 5.45 0 0 0 0-7.28zm3.31-3.13-1.63 1.63a7.95 7.95 0 0 1 0 10.28l1.63 1.63a10.25 10.25 0 0 0 0-13.54z"],
    search: ["M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0A4.5 4.5 0 1 1 14 9.5 4.5 4.5 0 0 1 9.5 14z"],
    download: ["M19 9h-4V3H9v6H5l7 7 7-7zM5 18v2h14v-2H5z"],
    upload: ["M9 16h6v-6h4l-7-7-7 7h4v6zm-4 2h14v2H5v-2z"],
    gps: ["M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8zm8.94 3A8.99 8.99 0 0 0 13 3.06V1h-2v2.06A8.99 8.99 0 0 0 3.06 11H1v2h2.06A8.99 8.99 0 0 0 11 20.94V23h2v-2.06A8.99 8.99 0 0 0 20.94 13H23v-2h-2.06zM12 19a7 7 0 1 1 0-14 7 7 0 0 1 0 14z"],
    chevronRight: ["M10 6 8.59 7.41 13.17 12l-4.58 4.59L10 18l6-6z"],
    close: ["M19 6.41 17.59 5 12 10.59 6.41 5 5 6.41 10.59 12 5 17.59 6.41 19 12 13.41 17.59 19 19 17.59 13.41 12z"],
    copy: ["M16 1H4a2 2 0 0 0-2 2v14h2V3h12V1zm3 4H8a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h11a2 2 0 0 0 2-2V7a2 2 0 0 0-2-2zm0 16H8V7h11v14z"]
  };

  function makeIcon(name, size) {
    const px = size || 20;
    const span = document.createElement("span");
    span.className = "svg-icon";
    span.setAttribute("aria-hidden", "true");
    span.style.width = px + "px";
    span.style.height = px + "px";
    const svg = document.createElementNS(SVG_NS, "svg");
    svg.setAttribute("viewBox", "0 0 24 24");
    svg.setAttribute("width", String(px));
    svg.setAttribute("height", String(px));
    svg.setAttribute("fill", "currentColor");
    const paths = ICON_PATHS[name] || ICON_PATHS.sparkle;
    paths.forEach((d) => {
      const p = document.createElementNS(SVG_NS, "path");
      p.setAttribute("d", d);
      svg.appendChild(p);
    });
    span.appendChild(svg);
    return span;
  }

  /* ---------- Safe DOM Helper ---------- */
  function el(tag, props, ...children) {
    const node = document.createElement(tag);
    if (props) {
      Object.keys(props).forEach((k) => {
        const v = props[k];
        if (v === null || v === undefined || v === false) return;
        if (k === "className") {
          node.className = v;
        } else if (k === "text") {
          node.textContent = String(v);
        } else if (k === "style" && typeof v === "object") {
          Object.assign(node.style, v);
        } else if (k === "dataset" && typeof v === "object") {
          Object.keys(v).forEach((dk) => { node.dataset[dk] = String(v[dk]); });
        } else if (k.startsWith("on") && typeof v === "function") {
          node.addEventListener(k.slice(2).toLowerCase(), v);
        } else if (k === "value" && (tag === "input" || tag === "textarea" || tag === "select")) {
          node.value = String(v);
        } else if (k === "checked" && tag === "input") {
          node.checked = Boolean(v);
        } else if (k === "disabled") {
          node.disabled = Boolean(v);
        } else {
          node.setAttribute(k, String(v === true ? "" : v));
        }
      });
    }
    const appendChild = (c) => {
      if (c === null || c === undefined || c === false) return;
      if (Array.isArray(c)) {
        c.forEach(appendChild);
      } else if (c instanceof Node) {
        node.appendChild(c);
      } else {
        node.appendChild(document.createTextNode(String(c)));
      }
    };
    children.forEach(appendChild);
    return node;
  }

  /* ---------- Web Audio Alert Synthesizer ---------- */
  const AlertAudio = (function () {
    let ctx = null;
    function getCtx() {
      try {
        const AC = window.AudioContext || window.webkitAudioContext;
        if (!AC) return null;
        if (!ctx) ctx = new AC();
        if (ctx.state === "suspended") ctx.resume().catch(() => {});
        return ctx;
      } catch (_) {
        return null;
      }
    }
    function tone(freq, startOffset, duration, type, peakGain) {
      const c = getCtx();
      if (!c) return;
      const now = c.currentTime + startOffset;
      const osc = c.createOscillator();
      const gain = c.createGain();
      osc.type = type || "sine";
      osc.frequency.setValueAtTime(freq, now);
      gain.gain.setValueAtTime(0.0001, now);
      gain.gain.exponentialRampToValueAtTime(peakGain || 0.14, now + 0.02);
      gain.gain.exponentialRampToValueAtTime(0.0001, now + duration);
      osc.connect(gain);
      gain.connect(c.destination);
      osc.start(now);
      osc.stop(now + duration + 0.03);
    }
    function play(eventType, toneType, muted) {
      if (muted) return;
      if (toneType === "BEEP") {
        tone(880, 0, 0.28, "square", 0.06);
        if (eventType === "AZAN_ARRIVED" || eventType === "IQAMAH_REACHED") {
          tone(880, 0.36, 0.42, "square", 0.07);
        }
        return;
      }
      if (toneType === "DOUBLE_BEEP") {
        tone(1046, 0, 0.18, "triangle", 0.12);
        tone(1318, 0.24, 0.24, "triangle", 0.12);
        if (eventType === "AZAN_ARRIVED" || eventType === "IQAMAH_REACHED") {
          tone(1046, 0.62, 0.18, "triangle", 0.12);
          tone(1318, 0.86, 0.32, "triangle", 0.13);
        }
        return;
      }
      // CHIME
      tone(523.25, 0, 0.65, "sine", 0.13);
      tone(659.25, 0.18, 0.70, "sine", 0.12);
      tone(783.99, 0.36, 0.90, "sine", 0.13);
      if (eventType === "AZAN_ARRIVED" || eventType === "IQAMAH_REACHED") {
        tone(1046.5, 0.56, 1.15, "sine", 0.11);
      }
    }
    function playTick(muted) {
      if (muted) return;
      tone(980, 0, 0.09, "sine", 0.08);
    }
    function unlock() {
      getCtx();
    }
    return { play, playTick, unlock };
  })();

  /* ---------- Date, Time & Prayer API Helpers ---------- */
  function getTimezoneInfo(tzId) {
    return DATA.TIMEZONES.find((t) => t.id === tzId || t.code === tzId) || DATA.TIMEZONES[0];
  }

  function getZonedParts(date, zoneId) {
    try {
      const fmt = new Intl.DateTimeFormat("en-GB", {
        timeZone: zoneId,
        year: "numeric",
        month: "2-digit",
        day: "2-digit",
        weekday: "short",
        hour: "2-digit",
        minute: "2-digit",
        second: "2-digit",
        hourCycle: "h23"
      });
      const map = {};
      fmt.formatToParts(date).forEach((p) => { map[p.type] = p.value; });
      const wdMap = { Sun: 0, Mon: 1, Tue: 2, Wed: 3, Thu: 4, Fri: 5, Sat: 6 };
      const year = parseInt(map.year, 10);
      const month = parseInt(map.month, 10);
      const day = parseInt(map.day, 10);
      const hour = parseInt(map.hour, 10) % 24;
      const minute = parseInt(map.minute, 10);
      const second = parseInt(map.second, 10);
      return {
        year, month, day, hour, minute, second,
        dayOfWeek: wdMap[map.weekday] !== undefined ? wdMap[map.weekday] : date.getDay(),
        isoDate: `${map.year}-${map.month}-${map.day}`,
        hh: String(hour).padStart(2, "0"),
        mm: String(minute).padStart(2, "0"),
        ss: String(second).padStart(2, "0"),
        epochSec: Math.floor(date.getTime() / 1000)
      };
    } catch (_) {
      const year = date.getFullYear();
      const month = date.getMonth() + 1;
      const day = date.getDate();
      const hour = date.getHours();
      const minute = date.getMinutes();
      const second = date.getSeconds();
      return {
        year, month, day, hour, minute, second,
        dayOfWeek: date.getDay(),
        isoDate: `${year}-${String(month).padStart(2, "0")}-${String(day).padStart(2, "0")}`,
        hh: String(hour).padStart(2, "0"),
        mm: String(minute).padStart(2, "0"),
        ss: String(second).padStart(2, "0"),
        epochSec: Math.floor(date.getTime() / 1000)
      };
    }
  }

  function formatGregorianId(parts) {
    const dayName = DATA.ID_DAYS[parts.dayOfWeek] || "Senin";
    const monthName = DATA.ID_MONTHS[parts.month - 1] || "";
    return `${dayName}, ${parts.day} ${monthName} ${parts.year}`;
  }

  function translateHijriMonth(num, fallbackEn) {
    const found = DATA.HIJRI_MONTHS.find((m) => m.number === Number(num));
    return found ? found.name : (fallbackEn || "");
  }

  function cleanAladhanTime(raw) {
    const m = String(raw || "").match(/(\d{1,2}):(\d{2})/);
    if (!m) return "00:00";
    return `${String(clamp(parseInt(m[1], 10), 0, 23)).padStart(2, "0")}:${String(clamp(parseInt(m[2], 10), 0, 59)).padStart(2, "0")}`;
  }

  function applyIhtiyat(hhmm, offsetMin) {
    const [h, m] = hhmm.split(":").map((x) => parseInt(x, 10) || 0);
    const total = ((h * 60 + m + (parseInt(offsetMin, 10) || 0)) % 1440 + 1440) % 1440;
    const nh = Math.floor(total / 60);
    const nm = total % 60;
    return {
      time24: `${String(nh).padStart(2, "0")}:${String(nm).padStart(2, "0")}`,
      hour: nh,
      minute: nm
    };
  }

  function buildPrayerSlots(rawDay, settings, nowParts) {
    if (!rawDay) return [];
    const rawMap = {
      SUBUH: rawDay.subuh,
      DZUHUR: rawDay.dzuhur,
      ASHAR: rawDay.ashar,
      MAGHRIB: rawDay.maghrib,
      ISYA: rawDay.isya
    };
    const nowMin = nowParts.hour * 60 + nowParts.minute;
    const base = DATA.PRAYERS.map((p) => {
      const adj = applyIhtiyat(rawMap[p.id] || "00:00", settings[p.ihtiyatKey] || 0);
      return {
        prayer: p.id,
        time24: adj.time24,
        hour: adj.hour,
        minute: adj.minute,
        isNext: false,
        isCurrentActive: false
      };
    });
    let nextIdx = base.findIndex((s) => (s.hour * 60 + s.minute) > nowMin);
    if (nextIdx === -1) nextIdx = 0;
    base[nextIdx].isNext = true;
    const currentIdx = (nextIdx + base.length - 1) % base.length;
    base[currentIdx].isCurrentActive = true;
    return base;
  }

  function computeNextCountdown(slots, nowParts) {
    const next = (slots || []).find((s) => s.isNext);
    if (!next) return { formatted: "--:--:--", secondsRemaining: null, nextPrayer: null };
    const nowSecOfDay = nowParts.hour * 3600 + nowParts.minute * 60 + nowParts.second;
    let targetSec = next.hour * 3600 + next.minute * 60;
    if (targetSec <= nowSecOfDay) targetSec += 86400;
    const diff = Math.max(0, targetSec - nowSecOfDay);
    return {
      formatted: formatHms(diff),
      secondsRemaining: diff,
      nextPrayer: next.prayer
    };
  }

  function computePrayerWindowProgress(slots, nowParts) {
    if (!slots || slots.length < 2) return 0;
    const nextIdx = slots.findIndex((s) => s.isNext);
    if (nextIdx === -1) return 0;
    const prevIdx = (nextIdx + slots.length - 1) % slots.length;
    const nowSec = nowParts.hour * 3600 + nowParts.minute * 60 + nowParts.second;
    let prevSec = slots[prevIdx].hour * 3600 + slots[prevIdx].minute * 60;
    let nextSec = slots[nextIdx].hour * 3600 + slots[nextIdx].minute * 60;
    if (nextSec <= nowSec) nextSec += 86400;
    if (prevSec > nowSec) prevSec -= 86400;
    if (prevSec >= nextSec) prevSec = nextSec - 3600;
    return clamp((nowSec - prevSec) / Math.max(1, nextSec - prevSec), 0, 1);
  }

  function formatMmSs(totalSec) {
    const s = Math.max(0, Math.floor(Number(totalSec) || 0));
    return `${String(Math.floor(s / 60)).padStart(2, "0")}:${String(s % 60).padStart(2, "0")}`;
  }

  function formatHms(totalSec) {
    const s = Math.max(0, Math.floor(Number(totalSec) || 0));
    const h = Math.floor(s / 3600);
    const m = Math.floor((s % 3600) / 60);
    const r = s % 60;
    return `${String(h).padStart(2, "0")}:${String(m).padStart(2, "0")}:${String(r).padStart(2, "0")}`;
  }

  function inferIndonesiaTimezone(lng, tzStr) {
    const s = String(tzStr || "");
    if (s.includes("Jayapura")) return "WIT";
    if (s.includes("Makassar")) return "WITA";
    if (s.includes("Jakarta") || s.includes("Pontianak")) return "WIB";
    if (lng >= 127.0) return "WIT";
    if (lng >= 114.5) return "WITA";
    return "WIB";
  }

  function scheduleLocationKey(settings) {
    const lat = Number(settings.latitude || 0).toFixed(2);
    const lng = Number(settings.longitude || 0).toFixed(2);
    const loc = settings.useCityEndpoint
      ? `city:${(settings.selectedCityName || "").trim().toLowerCase()}|${(settings.selectedCountryName || "Indonesia").trim().toLowerCase()}`
      : `coord:${lat}|${lng}`;
    return `${loc}|${settings.calculationMethod}|${settings.asrSchool}|${settings.timezone}|${settings.hijriAdjustmentDays || 0}`;
  }

  async function fetchAladhanMonth(settings, year, month) {
    const method = DATA.CALCULATION_METHODS.find((m) => m.id === settings.calculationMethod) || DATA.CALCULATION_METHODS[0];
    const school = DATA.ASR_SCHOOLS.find((s) => s.id === settings.asrSchool) || DATA.ASR_SCHOOLS[0];
    const tz = getTimezoneInfo(settings.timezone);
    const params = new URLSearchParams({
      method: String(method.apiId),
      school: String(school.apiId),
      timezonestring: tz.zoneId,
      adjustment: String(parseInt(settings.hijriAdjustmentDays, 10) || 0)
    });
    let url;
    if (settings.useCityEndpoint && settings.selectedCityName) {
      params.set("city", settings.selectedCityName.trim());
      params.set("country", (settings.selectedCountryName || "Indonesia").trim());
      url = `https://api.aladhan.com/v1/calendarByCity/${year}/${month}?${params.toString()}`;
    } else {
      params.set("latitude", String(Number(settings.latitude || -6.1865).toFixed(5)));
      params.set("longitude", String(Number(settings.longitude || 106.8341).toFixed(5)));
      url = `https://api.aladhan.com/v1/calendar/${year}/${month}?${params.toString()}`;
    }

    const controller = typeof AbortController !== "undefined" ? new AbortController() : null;
    const timer = controller ? setTimeout(() => controller.abort(), 12000) : null;
    try {
      const resp = await fetch(url, { signal: controller ? controller.signal : undefined });
      if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
      const json = await resp.json();
      if (!json || !Array.isArray(json.data)) throw new Error("Format respons Aladhan tidak valid");
      const nowMillis = Date.now();
      const sourceLabel = (settings.locationInputMode === "CITY" && settings.selectedCityName)
        ? `Aladhan API • ${settings.selectedCityName}`
        : "Aladhan API • Koordinat";
      const schoolShort = school.id === "HANAFI" ? "Hanafi" : "Syafi'i";
      const methodLabel = `${method.shortLabel} • ${schoolShort}`;
      const days = {};
      json.data.forEach((d) => {
        const gDate = d && d.date && d.date.gregorian && d.date.gregorian.date;
        const t = d && d.timings;
        const h = d && d.date && d.date.hijri;
        if (!gDate || !t) return;
        const parts = String(gDate).split("-");
        if (parts.length !== 3) return;
        const iso = `${parts[2]}-${parts[1]}-${parts[0]}`;
        days[iso] = {
          gregorianDateIso: iso,
          hijriDay: h ? String(h.day || "") : "",
          hijriMonthEn: h && h.month ? translateHijriMonth(h.month.number, h.month.en) : "",
          hijriMonthAr: h && h.month ? String(h.month.ar || "") : "",
          hijriYear: h ? String(h.year || "") : "",
          subuh: cleanAladhanTime(t.Fajr),
          terbit: cleanAladhanTime(t.Sunrise),
          dzuhur: cleanAladhanTime(t.Dhuhr),
          ashar: cleanAladhanTime(t.Asr),
          maghrib: cleanAladhanTime(t.Maghrib),
          isya: cleanAladhanTime(t.Isha),
          sourceLabel,
          methodLabel,
          syncedAtMillis: nowMillis
        };
      });
      return days;
    } finally {
      if (timer) clearTimeout(timer);
    }
  }

  async function searchCitiesOnline(query) {
    const q = String(query || "").trim();
    if (q.length < 2) return [];
    const params = new URLSearchParams({ name: q, count: "12", language: "id", format: "json" });
    const resp = await fetch(`https://geocoding-api.open-meteo.com/v1/search?${params.toString()}`);
    if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
    const json = await resp.json();
    if (!json || !Array.isArray(json.results)) return [];
    return json.results.map((r) => ({
      name: r.name || "",
      province: r.admin1 || r.country || "",
      country: r.country || "Indonesia",
      latitude: Number(r.latitude),
      longitude: Number(r.longitude),
      timezone: inferIndonesiaTimezone(Number(r.longitude), r.timezone),
      isOnline: true
    }));
  }

  window.MASAJIDUN_RENDER = {
    clamp,
    normalizeHexOrNull,
    rgba,
    lerpColor,
    relativeLuminance,
    calculateContrastRatio,
    contrastRatingFor,
    bestReadableOnColor,
    suggestContrastingTextHex,
    hasCustomThemeColors,
    matchingInteriorPresetId,
    matchingTickerPresetId,
    applyInteriorPreset,
    activeThemeDisplayLabel,
    resolveMasajidunPalette,
    ornamentContrastRatio,
    suggestContrastingOrnamentHex,
    resolveRunningTextColors,
    applyPaletteToElement,
    sanitizeImageSrc,
    updateBackdrop,
    drawMihrabFrame,
    drawModeSchematic,
    makeIcon,
    el,
    AlertAudio,
    getTimezoneInfo,
    getZonedParts,
    formatGregorianId,
    translateHijriMonth,
    buildPrayerSlots,
    computeNextCountdown,
    computePrayerWindowProgress,
    formatMmSs,
    formatHms,
    inferIndonesiaTimezone,
    scheduleLocationKey,
    fetchAladhanMonth,
    searchCitiesOnline
  };
})();
