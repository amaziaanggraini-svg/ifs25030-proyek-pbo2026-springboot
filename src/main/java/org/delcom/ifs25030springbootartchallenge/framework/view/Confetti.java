package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.UI;

/**
 * Animasi konfeti layar penuh (canvas sementara, hilang sendiri dalam beberapa detik).
 * Efek SELALU tampil: bila sistem meminta animasi dikurangi (prefers-reduced-motion), konfeti
 * ditampilkan diam lalu memudar, tanpa gerakan jatuh.
 */
final class Confetti {

    private static final String SCRIPT = """
            (function () {
              const reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
              const canvas = document.createElement('canvas');
              canvas.setAttribute('aria-hidden', 'true');
              canvas.style.cssText = 'position:fixed;left:0;top:0;width:100vw;height:100vh;pointer-events:none;z-index:2147483000';
              document.body.appendChild(canvas);
              const dpr = window.devicePixelRatio || 1;
              const W = window.innerWidth, H = window.innerHeight;
              canvas.width = W * dpr; canvas.height = H * dpr;
              const ctx = canvas.getContext('2d');
              ctx.scale(dpr, dpr);
              const colors = ['#A63A5F', '#FFB800', '#B4D7CD', '#8EA8C3', '#F47321', '#FF6B6B', '#2A9D8F', '#7B2FF7'];
              function piece(x, y, vx, vy) {
                return {
                  x: x, y: y, vx: vx, vy: vy,
                  w: 7 + Math.random() * 9,
                  h: 9 + Math.random() * 11,
                  r: Math.random() * 6.28,
                  vr: -0.25 + Math.random() * 0.5,
                  round: Math.random() < 0.25,
                  color: colors[(Math.random() * colors.length) | 0]
                };
              }
              const pieces = [];
              if (reduce) {
                for (let i = 0; i < 140; i++) { pieces.push(piece(Math.random() * W, Math.random() * H, 0, 0)); }
              } else {
                for (let i = 0; i < 140; i++) {
                  pieces.push(piece(Math.random() * W, -20 - Math.random() * H * 0.4, -1.5 + Math.random() * 3, 2 + Math.random() * 4));
                }
                for (let i = 0; i < 90; i++) {
                  const angle = (-60 - Math.random() * 40) * Math.PI / 180;
                  const speed = 12 + Math.random() * 10;
                  pieces.push(piece(0, H, Math.cos(angle) * speed * -1, Math.sin(angle) * speed));
                  pieces.push(piece(W, H, Math.cos(angle) * speed, Math.sin(angle) * speed));
                }
              }
              const start = performance.now();
              const DURATION = reduce ? 1800 : 4200;
              function frame(now) {
                const elapsed = now - start;
                ctx.clearRect(0, 0, W, H);
                const fade = reduce
                  ? Math.min(1, elapsed / 150) * Math.max(0, 1 - Math.max(0, elapsed - 900) / (DURATION - 900))
                  : Math.max(0, 1 - Math.max(0, elapsed - 1800) / (DURATION - 1800));
                for (const p of pieces) {
                  if (!reduce) {
                    p.x += p.vx + Math.sin((elapsed + p.y) / 300) * 0.6;
                    p.y += p.vy;
                    p.vy += 0.16;
                    p.vx *= 0.99;
                    p.r += p.vr;
                  }
                  ctx.save();
                  ctx.translate(p.x, p.y);
                  ctx.rotate(p.r);
                  ctx.globalAlpha = fade;
                  ctx.fillStyle = p.color;
                  if (p.round) { ctx.beginPath(); ctx.arc(0, 0, p.w / 2, 0, 6.2832); ctx.fill(); }
                  else { ctx.fillRect(-p.w / 2, -p.h / 2, p.w, p.h); }
                  ctx.restore();
                }
                if (elapsed < DURATION) { requestAnimationFrame(frame); } else { canvas.remove(); }
              }
              requestAnimationFrame(frame);
            })();
            """;

    private Confetti() {
    }

    static void burst() {
        UI ui = UI.getCurrent();
        if (ui != null) {
            ui.getPage().executeJs(SCRIPT);
        }
    }
}
