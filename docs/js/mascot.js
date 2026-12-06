/**
 * LUMA Web Edition — Interactive Sculpted Non-Living Companion Renderer
 * 1:1 visual & interaction parity with Android's LumaMascotArtwork.kt:
 * - All 6 sculpted objects: Lumi, Kibo, Origa, Prism, Nori, Solis
 * - All 15 realistic facial expressions (including realistic layered translucent
 *   tears & glossy watery eyes for CRYING — zero water emojis!)
 * - Zero idle GPU loops (battery-friendly); spring squish-hop + sparkle burst on tap.
 */

import { MascotEngine } from "./engines.js";

function hexToRgba(hex, alpha = 1) {
  const clean = String(hex || "#34D399").replace("#", "");
  const full = clean.length === 3 ? clean.split("").map(c => c + c).join("") : clean;
  const n = parseInt(full, 16);
  const r = (n >> 16) & 255;
  const g = (n >> 8) & 255;
  const b = n & 255;
  return `rgba(${r}, ${g}, ${b}, ${alpha})`;
}

function drawStar(ctx, cx, cy, outerR, innerR, points = 4) {
  ctx.beginPath();
  for (let i = 0; i < points * 2; i++) {
    const r = i % 2 === 0 ? outerR : innerR;
    const a = (i * Math.PI) / points - Math.PI / 2;
    const x = cx + Math.cos(a) * r;
    const y = cy + Math.sin(a) * r;
    if (i === 0) ctx.moveTo(x, y);
    else ctx.lineTo(x, y);
  }
  ctx.closePath();
  ctx.fill();
}

function drawRealisticTeardrop(ctx, cx, topY, width, height, alpha = 0.88) {
  ctx.save();
  ctx.beginPath();
  ctx.moveTo(cx, topY);
  ctx.bezierCurveTo(
    cx + width * 0.58, topY + height * 0.45,
    cx + width * 0.62, topY + height * 0.92,
    cx, topY + height
  );
  ctx.bezierCurveTo(
    cx - width * 0.62, topY + height * 0.92,
    cx - width * 0.58, topY + height * 0.45,
    cx, topY
  );
  ctx.closePath();

  const grad = ctx.createLinearGradient(cx, topY, cx, topY + height);
  grad.addColorStop(0, `rgba(224, 242, 254, ${alpha * 0.72})`);
  grad.addColorStop(0.55, `rgba(125, 211, 252, ${alpha * 0.88})`);
  grad.addColorStop(1, `rgba(56, 189, 248, ${alpha})`);
  ctx.fillStyle = grad;
  ctx.fill();

  ctx.strokeStyle = `rgba(255, 255, 255, ${alpha * 0.55})`;
  ctx.lineWidth = Math.max(0.8, width * 0.08);
  ctx.stroke();

  // Specular highlight dot inside the drop
  ctx.beginPath();
  ctx.ellipse(cx - width * 0.14, topY + height * 0.64, width * 0.14, height * 0.12, -0.35, 0, Math.PI * 2);
  ctx.fillStyle = `rgba(255, 255, 255, ${alpha * 0.85})`;
  ctx.fill();
  ctx.restore();
}

function drawBodyForm(ctx, companion, s, cx, cy) {
  const { primary, secondary, accent, form } = companion;

  // Soft ground shadow
  ctx.save();
  ctx.beginPath();
  ctx.ellipse(cx, s * 0.88, s * 0.27, s * 0.055, 0, 0, Math.PI * 2);
  ctx.fillStyle = "rgba(15, 23, 42, 0.16)";
  ctx.fill();
  ctx.restore();

  if (form === "MOON_ORB") {
    // Back orbital ring
    ctx.save();
    ctx.translate(cx, cy + s * 0.03);
    ctx.rotate(-0.24);
    ctx.beginPath();
    ctx.ellipse(0, 0, s * 0.43, s * 0.13, 0, Math.PI, Math.PI * 2);
    ctx.strokeStyle = hexToRgba(primary, 0.45);
    ctx.lineWidth = s * 0.035;
    ctx.lineCap = "round";
    ctx.stroke();
    ctx.restore();

    // Porcelain moon sphere
    const grad = ctx.createRadialGradient(cx - s * 0.11, cy - s * 0.13, s * 0.05, cx, cy, s * 0.34);
    grad.addColorStop(0, "#FFFFFF");
    grad.addColorStop(0.5, secondary);
    grad.addColorStop(1, primary);
    ctx.beginPath();
    ctx.arc(cx, cy, s * 0.31, 0, Math.PI * 2);
    ctx.fillStyle = grad;
    ctx.fill();
    ctx.strokeStyle = hexToRgba(accent, 0.3);
    ctx.lineWidth = s * 0.018;
    ctx.stroke();

    // Front orbital ring + mini satellite
    ctx.save();
    ctx.translate(cx, cy + s * 0.03);
    ctx.rotate(-0.24);
    ctx.beginPath();
    ctx.ellipse(0, 0, s * 0.43, s * 0.13, 0, 0, Math.PI);
    ctx.strokeStyle = hexToRgba(accent, 0.65);
    ctx.lineWidth = s * 0.032;
    ctx.lineCap = "round";
    ctx.stroke();
    ctx.beginPath();
    ctx.arc(s * 0.39, -s * 0.05, s * 0.045, 0, Math.PI * 2);
    ctx.fillStyle = primary;
    ctx.fill();
    ctx.restore();

    return { faceY: cy + s * 0.01, darkVisor: false };
  }

  if (form === "POCKET_BOT") {
    // Antenna
    ctx.strokeStyle = accent;
    ctx.lineWidth = s * 0.028;
    ctx.lineCap = "round";
    ctx.beginPath();
    ctx.moveTo(cx, cy - s * 0.27);
    ctx.lineTo(cx, cy - s * 0.37);
    ctx.stroke();
    ctx.beginPath();
    ctx.arc(cx, cy - s * 0.39, s * 0.042, 0, Math.PI * 2);
    ctx.fillStyle = primary;
    ctx.fill();

    // Chassis squircle
    const w = s * 0.62, h = s * 0.54, x = cx - w / 2, y = cy - h / 2 + s * 0.02;
    const grad = ctx.createLinearGradient(x, y, x, y + h);
    grad.addColorStop(0, "#FFFFFF");
    grad.addColorStop(0.55, secondary);
    grad.addColorStop(1, primary);
    ctx.beginPath();
    ctx.roundRect(x, y, w, h, s * 0.16);
    ctx.fillStyle = grad;
    ctx.fill();
    ctx.strokeStyle = hexToRgba(accent, 0.38);
    ctx.lineWidth = s * 0.02;
    ctx.stroke();

    // OLED Dark Visor
    const vw = s * 0.48, vh = s * 0.32;
    ctx.beginPath();
    ctx.roundRect(cx - vw / 2, cy - vh / 2 + s * 0.02, vw, vh, s * 0.10);
    ctx.fillStyle = "#0B1120";
    ctx.fill();
    ctx.strokeStyle = hexToRgba(primary, 0.5);
    ctx.lineWidth = s * 0.014;
    ctx.stroke();

    return { faceY: cy + s * 0.03, darkVisor: true };
  }

  if (form === "ORIGAMI_LANTERN") {
    // Folded fox-lantern ears
    ctx.fillStyle = accent;
    ctx.beginPath();
    ctx.moveTo(cx - s * 0.26, cy - s * 0.12);
    ctx.lineTo(cx - s * 0.22, cy - s * 0.38);
    ctx.lineTo(cx - s * 0.06, cy - s * 0.22);
    ctx.closePath();
    ctx.fill();

    ctx.beginPath();
    ctx.moveTo(cx + s * 0.26, cy - s * 0.12);
    ctx.lineTo(cx + s * 0.22, cy - s * 0.38);
    ctx.lineTo(cx + s * 0.06, cy - s * 0.22);
    ctx.closePath();
    ctx.fill();

    // Faceted hexagon body
    const grad = ctx.createLinearGradient(cx - s * 0.3, cy - s * 0.25, cx + s * 0.3, cy + s * 0.3);
    grad.addColorStop(0, secondary);
    grad.addColorStop(0.55, primary);
    grad.addColorStop(1, accent);
    ctx.beginPath();
    ctx.moveTo(cx, cy - s * 0.26);
    ctx.lineTo(cx + s * 0.31, cy - s * 0.08);
    ctx.lineTo(cx + s * 0.24, cy + s * 0.26);
    ctx.lineTo(cx, cy + s * 0.34);
    ctx.lineTo(cx - s * 0.24, cy + s * 0.26);
    ctx.lineTo(cx - s * 0.31, cy - s * 0.08);
    ctx.closePath();
    ctx.fillStyle = grad;
    ctx.fill();

    // Inner bright paper facet
    ctx.beginPath();
    ctx.moveTo(cx, cy - s * 0.21);
    ctx.lineTo(cx + s * 0.22, cy - s * 0.05);
    ctx.lineTo(cx + s * 0.17, cy + s * 0.20);
    ctx.lineTo(cx - s * 0.17, cy + s * 0.20);
    ctx.lineTo(cx - s * 0.22, cy - s * 0.05);
    ctx.closePath();
    ctx.fillStyle = "rgba(255, 248, 240, 0.78)";
    ctx.fill();

    return { faceY: cy + s * 0.03, darkVisor: false };
  }

  if (form === "CRYSTAL_PRISM") {
    // Faceted vertical gem
    const grad = ctx.createLinearGradient(cx - s * 0.3, cy - s * 0.35, cx + s * 0.3, cy + s * 0.35);
    grad.addColorStop(0, "#FFFFFF");
    grad.addColorStop(0.42, secondary);
    grad.addColorStop(0.85, primary);
    grad.addColorStop(1, accent);
    ctx.beginPath();
    ctx.moveTo(cx, cy - s * 0.38);
    ctx.lineTo(cx + s * 0.31, cy - s * 0.06);
    ctx.lineTo(cx + s * 0.22, cy + s * 0.28);
    ctx.lineTo(cx, cy + s * 0.36);
    ctx.lineTo(cx - s * 0.22, cy + s * 0.28);
    ctx.lineTo(cx - s * 0.31, cy - s * 0.06);
    ctx.closePath();
    ctx.fillStyle = grad;
    ctx.fill();
    ctx.strokeStyle = hexToRgba(accent, 0.4);
    ctx.lineWidth = s * 0.018;
    ctx.stroke();

    // Specular facet lines
    ctx.strokeStyle = "rgba(255,255,255,0.5)";
    ctx.lineWidth = s * 0.014;
    ctx.beginPath();
    ctx.moveTo(cx, cy - s * 0.38);
    ctx.lineTo(cx - s * 0.16, cy - s * 0.06);
    ctx.lineTo(cx, cy + s * 0.36);
    ctx.moveTo(cx, cy - s * 0.38);
    ctx.lineTo(cx + s * 0.16, cy - s * 0.06);
    ctx.stroke();

    return { faceY: cy + s * 0.02, darkVisor: false };
  }

  if (form === "CLOUD_CHARM") {
    // Soft multi-lobe ceramic cloud
    const grad = ctx.createRadialGradient(cx - s * 0.1, cy - s * 0.14, s * 0.05, cx, cy, s * 0.4);
    grad.addColorStop(0, "#FFFFFF");
    grad.addColorStop(0.65, secondary);
    grad.addColorStop(1, primary);
    ctx.fillStyle = grad;
    ctx.beginPath();
    ctx.arc(cx - s * 0.18, cy + s * 0.04, s * 0.19, 0, Math.PI * 2);
    ctx.arc(cx + s * 0.18, cy + s * 0.04, s * 0.19, 0, Math.PI * 2);
    ctx.arc(cx, cy - s * 0.08, s * 0.23, 0, Math.PI * 2);
    ctx.arc(cx, cy + s * 0.10, s * 0.21, 0, Math.PI * 2);
    ctx.fill();

    // Soft highlight pill
    ctx.beginPath();
    ctx.ellipse(cx - s * 0.08, cy - s * 0.20, s * 0.09, s * 0.04, -0.25, 0, Math.PI * 2);
    ctx.fillStyle = "rgba(255,255,255,0.75)";
    ctx.fill();

    return { faceY: cy + s * 0.05, darkVisor: false };
  }

  // SOLAR_DIAL (Solis)
  ctx.save();
  ctx.translate(cx, cy);
  for (let i = 0; i < 12; i++) {
    ctx.rotate((Math.PI * 2) / 12);
    ctx.beginPath();
    ctx.roundRect(-s * 0.022, -s * 0.41, s * 0.044, s * 0.09, s * 0.02);
    ctx.fillStyle = i % 2 === 0 ? primary : hexToRgba(accent, 0.55);
    ctx.fill();
  }
  ctx.restore();

  const grad = ctx.createRadialGradient(cx - s * 0.09, cy - s * 0.1, s * 0.04, cx, cy, s * 0.30);
  grad.addColorStop(0, "#FFFFFF");
  grad.addColorStop(0.55, secondary);
  grad.addColorStop(1, primary);
  ctx.beginPath();
  ctx.arc(cx, cy, s * 0.28, 0, Math.PI * 2);
  ctx.fillStyle = grad;
  ctx.fill();
  ctx.strokeStyle = hexToRgba(accent, 0.35);
  ctx.lineWidth = s * 0.02;
  ctx.stroke();

  return { faceY: cy + s * 0.01, darkVisor: false };
}

function drawFaceExpression(ctx, expression, companion, s, cx, faceY, darkVisor) {
  const ink = darkVisor ? companion.secondary : "#181B22";
  const glow = darkVisor ? companion.primary : companion.accent;
  const eyeGap = s * 0.105;
  const eyeY = faceY - s * 0.02;
  const mouthY = faceY + s * 0.085;
  const strokeW = Math.max(1.8, s * 0.026);

  ctx.save();
  ctx.strokeStyle = ink;
  ctx.fillStyle = ink;
  ctx.lineWidth = strokeW;
  ctx.lineCap = "round";
  ctx.lineJoin = "round";

  // Soft cheek blush for warm/emotional states
  if (["HAPPY", "VERY_HAPPY", "CELEBRATE", "ENCOURAGING", "CRYING", "SAD"].includes(expression)) {
    const blushColor = expression === "CRYING" || expression === "SAD"
      ? "rgba(244, 114, 182, 0.22)"
      : "rgba(251, 113, 133, 0.28)";
    ctx.fillStyle = blushColor;
    ctx.beginPath();
    ctx.ellipse(cx - eyeGap * 1.42, faceY + s * 0.055, s * 0.048, s * 0.026, 0, 0, Math.PI * 2);
    ctx.ellipse(cx + eyeGap * 1.42, faceY + s * 0.055, s * 0.048, s * 0.026, 0, 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = ink;
  }

  const drawEyeDot = (x, y, rx, ry) => {
    ctx.beginPath();
    ctx.ellipse(x, y, rx, ry, 0, 0, Math.PI * 2);
    ctx.fill();
    // Crisp specular eye highlight
    ctx.fillStyle = darkVisor ? "#FFFFFF" : "#FFFFFF";
    ctx.beginPath();
    ctx.arc(x - rx * 0.3, y - ry * 0.3, Math.max(1.2, rx * 0.36), 0, Math.PI * 2);
    ctx.fill();
    ctx.fillStyle = ink;
  };

  switch (expression) {
    case "HAPPY": {
      // Joyful upturned arc eyes + warm smile
      [-1, 1].forEach(dir => {
        ctx.beginPath();
        ctx.arc(cx + dir * eyeGap, eyeY + s * 0.015, s * 0.042, Math.PI * 1.12, Math.PI * 1.88);
        ctx.stroke();
      });
      ctx.beginPath();
      ctx.arc(cx, mouthY - s * 0.02, s * 0.052, 0.15 * Math.PI, 0.85 * Math.PI);
      ctx.stroke();
      break;
    }

    case "VERY_HAPPY": {
      // Bright happy arcs + open joyful smile
      [-1, 1].forEach(dir => {
        ctx.beginPath();
        ctx.arc(cx + dir * eyeGap, eyeY + s * 0.018, s * 0.046, Math.PI * 1.08, Math.PI * 1.92);
        ctx.stroke();
      });
      ctx.beginPath();
      ctx.arc(cx, mouthY - s * 0.018, s * 0.058, 0, Math.PI);
      ctx.closePath();
      ctx.fillStyle = darkVisor ? companion.primary : "#E11D48";
      ctx.fill();
      ctx.stroke();
      break;
    }

    case "CELEBRATE": {
      // Sparkle star eyes + open cheer mouth + confetti sparkles
      ctx.fillStyle = darkVisor ? "#FACC15" : glow;
      drawStar(ctx, cx - eyeGap, eyeY, s * 0.056, s * 0.022, 4);
      drawStar(ctx, cx + eyeGap, eyeY, s * 0.056, s * 0.022, 4);
      ctx.fillStyle = ink;
      ctx.beginPath();
      ctx.arc(cx, mouthY - s * 0.015, s * 0.06, 0, Math.PI);
      ctx.closePath();
      ctx.fillStyle = "#F43F5E";
      ctx.fill();
      ctx.stroke();
      // Floating mini stars above
      ctx.fillStyle = "#F59E0B";
      drawStar(ctx, cx - s * 0.25, faceY - s * 0.24, s * 0.036, s * 0.014, 4);
      drawStar(ctx, cx + s * 0.26, faceY - s * 0.20, s * 0.032, s * 0.012, 4);
      break;
    }

    case "SLEEPY":
    case "RESTING": {
      // Soft closed downward curved lashes + peaceful tiny o/smile
      [-1, 1].forEach(dir => {
        ctx.beginPath();
        ctx.arc(cx + dir * eyeGap, eyeY - s * 0.01, s * 0.042, 0.15 * Math.PI, 0.85 * Math.PI);
        ctx.stroke();
      });
      if (expression === "SLEEPY") {
        ctx.beginPath();
        ctx.arc(cx, mouthY + s * 0.005, s * 0.024, 0, Math.PI * 2);
        ctx.stroke();
        ctx.font = `700 ${Math.round(s * 0.10)}px 'Space Grotesk', sans-serif`;
        ctx.fillStyle = glow;
        ctx.fillText("z", cx + s * 0.20, faceY - s * 0.16);
        ctx.font = `700 ${Math.round(s * 0.13)}px 'Space Grotesk', sans-serif`;
        ctx.fillText("Z", cx + s * 0.27, faceY - s * 0.24);
      } else {
        ctx.beginPath();
        ctx.moveTo(cx - s * 0.035, mouthY);
        ctx.quadraticCurveTo(cx, mouthY + s * 0.025, cx + s * 0.035, mouthY);
        ctx.stroke();
      }
      break;
    }

    case "CRYING": {
      // Realistic watery eyes, glossy lower-lid meniscus, furrowed sad brows,
      // trembling mouth, and layered translucent teardrops rolling down cheeks!
      // Expressive tilted eyebrows
      ctx.beginPath();
      ctx.moveTo(cx - eyeGap - s * 0.045, eyeY - s * 0.062);
      ctx.lineTo(cx - eyeGap + s * 0.04, eyeY - s * 0.088);
      ctx.moveTo(cx + eyeGap + s * 0.045, eyeY - s * 0.062);
      ctx.lineTo(cx + eyeGap - s * 0.04, eyeY - s * 0.088);
      ctx.stroke();

      // Glossy watery eyes
      [-1, 1].forEach(dir => {
        const ex = cx + dir * eyeGap;
        // Outer eye
        ctx.beginPath();
        ctx.ellipse(ex, eyeY, s * 0.044, s * 0.052, 0, 0, Math.PI * 2);
        ctx.fillStyle = ink;
        ctx.fill();

        // Translucent shimmering tear pool at lower rim of eye
        const poolGrad = ctx.createLinearGradient(ex, eyeY + s * 0.01, ex, eyeY + s * 0.06);
        poolGrad.addColorStop(0, "rgba(186, 230, 253, 0.85)");
        poolGrad.addColorStop(1, "rgba(56, 189, 248, 0.95)");
        ctx.beginPath();
        ctx.ellipse(ex, eyeY + s * 0.038, s * 0.048, s * 0.022, 0, 0, Math.PI * 2);
        ctx.fillStyle = poolGrad;
        ctx.fill();

        // Dual watery highlights inside pupil
        ctx.fillStyle = "#FFFFFF";
        ctx.beginPath();
        ctx.arc(ex - s * 0.014, eyeY - s * 0.016, s * 0.018, 0, Math.PI * 2);
        ctx.arc(ex + s * 0.016, eyeY + s * 0.008, s * 0.010, 0, Math.PI * 2);
        ctx.fill();

        // Subtle glistening tear trail down cheek
        const trailGrad = ctx.createLinearGradient(ex, eyeY + s * 0.045, ex + dir * s * 0.02, faceY + s * 0.19);
        trailGrad.addColorStop(0, "rgba(186, 230, 253, 0.65)");
        trailGrad.addColorStop(1, "rgba(125, 211, 252, 0.05)");
        ctx.strokeStyle = trailGrad;
        ctx.lineWidth = s * 0.022;
        ctx.beginPath();
        ctx.moveTo(ex + dir * s * 0.01, eyeY + s * 0.045);
        ctx.quadraticCurveTo(ex + dir * s * 0.025, faceY + s * 0.11, ex + dir * s * 0.018, faceY + s * 0.18);
        ctx.stroke();
      });

      // Layered realistic teardrops (varying size/depth — zero emojis)
      drawRealisticTeardrop(ctx, cx - eyeGap - s * 0.018, faceY + s * 0.058, s * 0.046, s * 0.072, 0.92);
      drawRealisticTeardrop(ctx, cx + eyeGap + s * 0.02, faceY + s * 0.075, s * 0.042, s * 0.066, 0.88);
      drawRealisticTeardrop(ctx, cx - eyeGap - s * 0.055, faceY + s * 0.135, s * 0.030, s * 0.046, 0.72);

      // Trembling downturned sad mouth
      ctx.strokeStyle = ink;
      ctx.lineWidth = strokeW;
      ctx.beginPath();
      ctx.moveTo(cx - s * 0.052, mouthY + s * 0.022);
      ctx.quadraticCurveTo(cx - s * 0.022, mouthY - s * 0.018, cx, mouthY - s * 0.004);
      ctx.quadraticCurveTo(cx + s * 0.022, mouthY - s * 0.018, cx + s * 0.052, mouthY + s * 0.022);
      ctx.stroke();
      break;
    }

    case "SAD":
    case "DISAPPOINTED": {
      // Tilted sympathetic eyebrows + soft eyes + gentle frown
      ctx.beginPath();
      ctx.moveTo(cx - eyeGap - s * 0.04, eyeY - s * 0.055);
      ctx.lineTo(cx - eyeGap + s * 0.035, eyeY - s * 0.078);
      ctx.moveTo(cx + eyeGap + s * 0.04, eyeY - s * 0.055);
      ctx.lineTo(cx + eyeGap - s * 0.035, eyeY - s * 0.078);
      ctx.stroke();
      drawEyeDot(cx - eyeGap, eyeY, s * 0.035, s * 0.042);
      drawEyeDot(cx + eyeGap, eyeY, s * 0.035, s * 0.042);
      if (expression === "SAD") {
        // One subtle glisten at lower corner
        drawRealisticTeardrop(ctx, cx + eyeGap + s * 0.025, eyeY + s * 0.035, s * 0.028, s * 0.042, 0.8);
      }
      ctx.beginPath();
      ctx.arc(cx, mouthY + s * 0.04, s * 0.048, Math.PI * 1.18, Math.PI * 1.82);
      ctx.stroke();
      break;
    }

    case "WORRIED":
    case "PANIC": {
      // Wide alert eyes + concerned brows + wavy/open tense mouth
      const r = expression === "PANIC" ? s * 0.048 : s * 0.040;
      [-1, 1].forEach(dir => {
        const ex = cx + dir * eyeGap;
        ctx.beginPath();
        ctx.arc(ex, eyeY, r, 0, Math.PI * 2);
        ctx.fillStyle = "#FFFFFF";
        ctx.fill();
        ctx.strokeStyle = ink;
        ctx.stroke();
        ctx.beginPath();
        ctx.arc(ex, eyeY, r * 0.48, 0, Math.PI * 2);
        ctx.fillStyle = ink;
        ctx.fill();
      });
      ctx.beginPath();
      ctx.moveTo(cx - eyeGap - s * 0.04, eyeY - s * 0.072);
      ctx.lineTo(cx - eyeGap + s * 0.035, eyeY - s * 0.095);
      ctx.moveTo(cx + eyeGap + s * 0.04, eyeY - s * 0.072);
      ctx.lineTo(cx + eyeGap - s * 0.035, eyeY - s * 0.095);
      ctx.stroke();

      if (expression === "PANIC") {
        ctx.beginPath();
        ctx.ellipse(cx, mouthY + s * 0.01, s * 0.036, s * 0.044, 0, 0, Math.PI * 2);
        ctx.fillStyle = "#EF4444";
        ctx.fill();
        ctx.stroke();
      } else {
        ctx.beginPath();
        ctx.moveTo(cx - s * 0.048, mouthY + s * 0.01);
        ctx.quadraticCurveTo(cx - s * 0.018, mouthY - s * 0.015, cx, mouthY + s * 0.008);
        ctx.quadraticCurveTo(cx + s * 0.018, mouthY + s * 0.025, cx + s * 0.048, mouthY);
        ctx.stroke();
      }
      break;
    }

    case "ANGRY": {
      // Sharp angled brows + narrowed intense eyes + firm frown
      drawEyeDot(cx - eyeGap, eyeY + s * 0.008, s * 0.038, s * 0.034);
      drawEyeDot(cx + eyeGap, eyeY + s * 0.008, s * 0.038, s * 0.034);
      ctx.beginPath();
      ctx.moveTo(cx - eyeGap - s * 0.048, eyeY - s * 0.068);
      ctx.lineTo(cx - eyeGap + s * 0.045, eyeY - s * 0.032);
      ctx.moveTo(cx + eyeGap + s * 0.048, eyeY - s * 0.068);
      ctx.lineTo(cx + eyeGap - s * 0.045, eyeY - s * 0.032);
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(cx - s * 0.048, mouthY + s * 0.02);
      ctx.quadraticCurveTo(cx, mouthY - s * 0.025, cx + s * 0.048, mouthY + s * 0.02);
      ctx.stroke();
      break;
    }

    case "FOCUSED": {
      // Crisp horizontal determined brows + steady centered eyes + calm flat/slight smile
      drawEyeDot(cx - eyeGap, eyeY + s * 0.005, s * 0.038, s * 0.036);
      drawEyeDot(cx + eyeGap, eyeY + s * 0.005, s * 0.038, s * 0.036);
      ctx.beginPath();
      ctx.moveTo(cx - eyeGap - s * 0.042, eyeY - s * 0.056);
      ctx.lineTo(cx - eyeGap + s * 0.042, eyeY - s * 0.048);
      ctx.moveTo(cx + eyeGap - s * 0.042, eyeY - s * 0.048);
      ctx.lineTo(cx + eyeGap + s * 0.042, eyeY - s * 0.056);
      ctx.stroke();
      ctx.beginPath();
      ctx.moveTo(cx - s * 0.036, mouthY + s * 0.005);
      ctx.lineTo(cx + s * 0.036, mouthY + s * 0.005);
      ctx.stroke();
      break;
    }

    case "CURIOUS": {
      // One raised brow + slightly asymmetric attentive eyes + tiny 'o' mouth
      drawEyeDot(cx - eyeGap, eyeY, s * 0.036, s * 0.044);
      drawEyeDot(cx + eyeGap, eyeY - s * 0.006, s * 0.042, s * 0.048);
      ctx.beginPath();
      ctx.arc(cx + eyeGap, eyeY - s * 0.058, s * 0.042, Math.PI * 1.15, Math.PI * 1.85);
      ctx.stroke();
      ctx.beginPath();
      ctx.arc(cx + s * 0.005, mouthY + s * 0.008, s * 0.022, 0, Math.PI * 2);
      ctx.stroke();
      break;
    }

    case "ENCOURAGING": {
      // Playful wink on left eye, bright dot on right eye + confident smile
      ctx.beginPath();
      ctx.arc(cx - eyeGap, eyeY + s * 0.012, s * 0.040, Math.PI * 1.12, Math.PI * 1.88);
      ctx.stroke();
      drawEyeDot(cx + eyeGap, eyeY, s * 0.038, s * 0.044);
      ctx.beginPath();
      ctx.arc(cx, mouthY - s * 0.022, s * 0.052, 0.12 * Math.PI, 0.88 * Math.PI);
      ctx.stroke();
      break;
    }

    case "NEUTRAL":
    default: {
      drawEyeDot(cx - eyeGap, eyeY, s * 0.036, s * 0.044);
      drawEyeDot(cx + eyeGap, eyeY, s * 0.036, s * 0.044);
      ctx.beginPath();
      ctx.moveTo(cx - s * 0.040, mouthY);
      ctx.quadraticCurveTo(cx, mouthY + s * 0.028, cx + s * 0.040, mouthY);
      ctx.stroke();
      break;
    }
  }

  ctx.restore();
}

export function renderMascotCanvas(canvas, { mascotId = "lumi", expression = "NEUTRAL", burst = 0, scaleX = 1, scaleY = 1, jumpY = 0, tiltDeg = 0 }) {
  if (!canvas) return;
  const companion = MascotEngine.companionById(mascotId);
  const dpr = Math.min(window.devicePixelRatio || 1, 2);
  const cssSize = Number(canvas.dataset.size || 96);
  if (canvas.width !== Math.round(cssSize * dpr) || canvas.height !== Math.round(cssSize * dpr)) {
    canvas.width = Math.round(cssSize * dpr);
    canvas.height = Math.round(cssSize * dpr);
    canvas.style.width = `${cssSize}px`;
    canvas.style.height = `${cssSize}px`;
  }
  const ctx = canvas.getContext("2d");
  ctx.save();
  ctx.scale(dpr, dpr);
  ctx.clearRect(0, 0, cssSize, cssSize);

  const cx = cssSize / 2;
  const cy = cssSize / 2;

  ctx.save();
  ctx.translate(cx, cy + jumpY);
  ctx.rotate((tiltDeg * Math.PI) / 180);
  ctx.scale(scaleX, scaleY);
  ctx.translate(-cx, -cy);

  const { faceY, darkVisor } = drawBodyForm(ctx, companion, cssSize, cx, cy);
  drawFaceExpression(ctx, expression, companion, cssSize, cx, faceY, darkVisor);
  ctx.restore();

  // Tactile sparkle burst on tap/long-press
  if (burst > 0 && burst < 1) {
    const alpha = 1 - burst;
    const radius = cssSize * (0.30 + burst * 0.24);
    for (let i = 0; i < 8; i++) {
      const a = (i * Math.PI) / 4 + burst * 0.4;
      const sx = cx + Math.cos(a) * radius;
      const sy = cy + Math.sin(a) * radius;
      ctx.fillStyle = i % 2 === 0 ? hexToRgba(companion.primary, alpha) : hexToRgba("#F59E0B", alpha);
      drawStar(ctx, sx, sy, cssSize * 0.042 * (1 - burst * 0.4), cssSize * 0.016 * (1 - burst * 0.4), 4);
    }
  }

  ctx.restore();
}

/**
 * Hydrates all `[data-mascot-canvas]` elements in the DOM and attaches
 * zero-idle interactive tap-squish-hop physics where `data-interactive="true"`.
 */
export function hydrateMascots(root = document, { reducedMotion = false, onReaction = null } = {}) {
  root.querySelectorAll("canvas[data-mascot-canvas]").forEach(canvas => {
    const mascotId = canvas.dataset.mascotId || "lumi";
    const baseExpr = canvas.dataset.expression || "NEUTRAL";
    renderMascotCanvas(canvas, { mascotId, expression: baseExpr });

    if (canvas.dataset.interactive === "true" && !canvas.dataset.bound) {
      canvas.dataset.bound = "1";
      let tapIdx = 0;
      let animId = null;

      canvas.addEventListener("click", () => {
        const companion = MascotEngine.companionById(mascotId);
        const quip = companion.tapQuips[tapIdx % companion.tapQuips.length];
        const reactExpr = tapIdx % 3 === 2 ? "CELEBRATE" : "VERY_HAPPY";
        const dir = tapIdx % 2 === 0 ? 7 : -7;
        tapIdx++;
        if (onReaction) onReaction(quip, companion);

        if (reducedMotion) {
          renderMascotCanvas(canvas, { mascotId, expression: reactExpr });
          setTimeout(() => renderMascotCanvas(canvas, { mascotId, expression: canvas.dataset.expression || baseExpr }), 800);
          return;
        }

        if (animId) cancelAnimationFrame(animId);
        const start = performance.now();
        const duration = 680;
        const step = (now) => {
          const t = Math.min(1, (now - start) / duration);
          // Springy squish-hop curve
          const hop = -Math.sin(Math.min(1, t * 1.45) * Math.PI) * 11;
          const squish = Math.exp(-t * 5.2) * Math.cos(t * Math.PI * 3.5);
          const scaleX = 1 + squish * 0.14;
          const scaleY = 1 - squish * 0.14;
          const tiltDeg = Math.sin(Math.min(1, t * 1.8) * Math.PI) * dir;
          const burst = t < 0.78 ? t / 0.78 : 0;

          renderMascotCanvas(canvas, {
            mascotId,
            expression: t < 0.92 ? reactExpr : (canvas.dataset.expression || baseExpr),
            burst, scaleX, scaleY, jumpY: hop, tiltDeg
          });

          if (t < 1) {
            animId = requestAnimationFrame(step);
          } else {
            renderMascotCanvas(canvas, { mascotId, expression: canvas.dataset.expression || baseExpr });
          }
        };
        animId = requestAnimationFrame(step);
      });
    }
  });
}
