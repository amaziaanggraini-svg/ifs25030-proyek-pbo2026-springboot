package org.delcom.ifs25030springbootartchallenge.framework.view;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.H1;
import com.vaadin.flow.component.html.Main;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;

import java.util.List;

/**
 * Bingkai halaman masuk/daftar: panel sambutan interaktif (gumpalan cat yang mengikuti kursor,
 * percikan cat saat diklik, ide gambar acak, titik warna) di samping kartu formulir.
 * Semua teks lewat komponen teks; skrip hanya memakai data tetap dari kode ini.
 */
final class AuthShell {

    private static final List<String> IDEAS = List.of(
            "Secangkir teh mengepul di ambang jendela saat hujan gerimis.",
            "Perahu kecil terikat di dermaga danau berkabut saat fajar.",
            "Penjual roti keliling mengayuh sepeda di gang sempit saat matahari terbit.",
            "Radio tua memutar lagu lawas di meja kayu, dikelilingi foto-foto lama.",
            "Pendaki berdiri di puncak berangin, di atas lautan awan.",
            "Kedai kopi kecil di malam hujan dengan jendela berembun.",
            "Kucing meringkuk di sofa, ditemani buku dan lilin yang menyala pelan.",
            "Pasar bunga yang ramai, dengan ember-ember penuh bunga matahari.");

    private static final List<String> DOTS = List.of("#A63A5F", "#FFB800", "#B4D7CD", "#8EA8C3", "#F47321");

    private static final String SCRIPT = """
            const root = this;
            if (root.__acInit) { return; }
            root.__acInit = true;
            const ideas = $0.split('|');
            const colors = $1.split('|');
            const reduce = window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches;
            const blobs = root.querySelectorAll('.ac-blob');
            if (!reduce) {
              root.addEventListener('pointermove', (e) => {
                const x = e.clientX / window.innerWidth - 0.5;
                const y = e.clientY / window.innerHeight - 0.5;
                blobs.forEach((blob, i) => {
                  const depth = (i + 1) * 16;
                  blob.style.transform = 'translate(' + (x * depth) + 'px,' + (y * depth) + 'px)';
                });
              });
            }
            const NS = 'http://www.w3.org/2000/svg';
            const INK = '#1F2A37';
            function el(name, attrs) {
              const node = document.createElementNS(NS, name);
              for (const key in attrs) { node.setAttribute(key, attrs[key]); }
              return node;
            }
            // Bentuk cipratan organik: titik acak di sekeliling pusat, disambung kurva halus.
            function blobPath(R) {
              const n = 12, pts = [];
              for (let i = 0; i < n; i++) {
                const a = (i / n) * Math.PI * 2;
                const r = R * (0.62 + Math.random() * 0.6);
                pts.push([Math.cos(a) * r, Math.sin(a) * r]);
              }
              let d = '';
              for (let i = 0; i < n; i++) {
                const p0 = pts[i], p1 = pts[(i + 1) % n];
                if (i === 0) {
                  const last = pts[n - 1];
                  d += 'M' + ((last[0] + p0[0]) / 2) + ' ' + ((last[1] + p0[1]) / 2);
                }
                d += ' Q' + p0[0] + ' ' + p0[1] + ' ' + ((p0[0] + p1[0]) / 2) + ' ' + ((p0[1] + p1[1]) / 2);
              }
              return d + ' Z';
            }
            // Cat tumpah: gumpalan utama, percikan yang terlempar, dan tetesan yang meleleh ke bawah.
            // Tetap tampil (tanpa gerakan) bila sistem meminta animasi dikurangi.
            function splat(x, y, color, size) {
              const R = size / 2;
              const S = R * 7;
              const box = root.getBoundingClientRect();
              const svg = el('svg', { viewBox: (-S / 2) + ' ' + (-S / 2) + ' ' + S + ' ' + S, width: S, height: S, 'aria-hidden': 'true' });
              svg.setAttribute('class', 'ac-paint');
              svg.style.left = (x - box.left - S / 2) + 'px';
              svg.style.top = (y - box.top - S / 2) + 'px';
              const paint = { fill: color, stroke: INK, 'stroke-width': 3, 'stroke-linejoin': 'round' };
              const drips = [], drops = [];
              const dripCount = 1 + Math.floor(Math.random() * 3);
              for (let j = 0; j < dripCount; j++) {
                const w = R * (0.16 + Math.random() * 0.12);
                const len = R * (1.0 + Math.random() * 1.4);
                const dx = (Math.random() - 0.5) * R * 1.2;
                const drip = el('rect', Object.assign({ x: dx - w / 2, y: R * 0.1, width: w, height: len, rx: w / 2 }, paint));
                drip.style.transformBox = 'fill-box';
                drip.style.transformOrigin = '50% 0%';
                svg.appendChild(drip);
                drips.push(drip);
              }
              const dropCount = 6 + Math.floor(Math.random() * 5);
              for (let i = 0; i < dropCount; i++) {
                const a = Math.random() * Math.PI * 2;
                const dist = R * (1.35 + Math.random() * 1.4);
                const r = R * (0.07 + Math.random() * 0.17);
                const drop = el('circle', Object.assign({ cx: 0, cy: 0, r: r }, paint));
                drop.dataset.dx = Math.cos(a) * dist;
                drop.dataset.dy = Math.sin(a) * dist;
                svg.appendChild(drop);
                drops.push(drop);
              }
              const main = el('path', Object.assign({ d: blobPath(R) }, paint));
              svg.appendChild(main);
              svg.appendChild(el('ellipse', { cx: -R * 0.25, cy: -R * 0.32, rx: R * 0.3, ry: R * 0.14, fill: '#FFFFFF', opacity: 0.35 }));
              root.appendChild(svg);

              if (reduce) {
                drops.forEach((drop) => {
                  drop.setAttribute('cx', drop.dataset.dx);
                  drop.setAttribute('cy', drop.dataset.dy);
                });
              } else {
                main.animate([
                  { transform: 'scale(0.15)', opacity: 0.4 },
                  { transform: 'scale(1.15)', opacity: 1, offset: 0.6 },
                  { transform: 'scale(1)', opacity: 1 }
                ], { duration: 520, easing: 'cubic-bezier(.2,.9,.3,1.2)', fill: 'both' });
                drops.forEach((drop) => {
                  drop.animate([
                    { transform: 'translate(0px,0px) scale(0)' },
                    { transform: 'translate(' + drop.dataset.dx + 'px,' + drop.dataset.dy + 'px) scale(1)' }
                  ], { duration: 380 + Math.random() * 300, delay: 30, easing: 'cubic-bezier(.1,.8,.3,1)', fill: 'both' });
                });
                drips.forEach((drip) => {
                  drip.animate([{ transform: 'scaleY(0)' }, { transform: 'scaleY(1)' }],
                    { duration: 1100 + Math.random() * 900, delay: 250, easing: 'cubic-bezier(.3,.6,.4,1)', fill: 'both' });
                });
              }
              const fade = svg.animate([{ opacity: 1 }, { opacity: 0 }],
                { duration: 1000, delay: reduce ? 1600 : 3200, fill: 'forwards' });
              fade.onfinish = () => svg.remove();
            }
            root.addEventListener('pointerdown', (e) => {
              if (e.target.closest('input, button, a, label, vaadin-button, .ac-auth-card')) { return; }
              const color = colors[Math.floor(Math.random() * colors.length)];
              splat(e.clientX, e.clientY, color, 80 + Math.random() * 70);
            });
            root.querySelectorAll('.ac-dot').forEach((dot) => {
              dot.addEventListener('click', () => {
                const r = dot.getBoundingClientRect();
                const color = dot.dataset.color;
                const cx = r.left + r.width / 2, cy = r.top + r.height / 2;
                splat(cx, cy - 30, color, 130);
                for (let i = 0; i < 3; i++) {
                  splat(cx + (Math.random() - 0.5) * 220, cy + (Math.random() - 0.5) * 160, color, 50 + Math.random() * 50);
                }
              });
            });
            const text = root.querySelector('.ac-idea-text');
            let index = Math.floor(Math.random() * ideas.length);
            function show(next) {
              index = next === undefined ? (index + 1) % ideas.length : next;
              text.classList.remove('ac-idea-in');
              void text.offsetWidth;
              text.textContent = ideas[index];
              text.classList.add('ac-idea-in');
            }
            show(index);
            root.querySelector('.ac-idea-btn').addEventListener('click', () => {
              let next = Math.floor(Math.random() * ideas.length);
              if (next === index) { next = (next + 1) % ideas.length; }
              show(next);
            });
            const timer = setInterval(() => {
              if (!root.isConnected) { clearInterval(timer); return; }
              show();
            }, 7000);
            """;

    private AuthShell() {
    }

    /** Membungkus kartu formulir dengan panel sambutan. */
    static Main wrap(Component card, String headline, String lead) {
        Main shell = new Main();
        shell.addClassName("ac-auth");

        for (int i = 1; i <= 5; i++) {
            Span blob = new Span();
            blob.addClassNames("ac-blob", "ac-blob-" + i);
            blob.getElement().setAttribute("aria-hidden", "true");
            shell.add(blob);
        }

        Image logo = new Image("icons/logo.svg", "");
        logo.addClassName("ac-auth-logo");
        logo.getElement().setAttribute("aria-hidden", "true");
        Span brand = new Span("Art Challenge");
        brand.addClassName("ac-brand");
        brand.addClassName("ac-auth-brand");
        Div brandRow = new Div(logo, brand);
        brandRow.addClassName("ac-auth-brandrow");

        H1 heading = new H1(headline);
        heading.addClassName("ac-auth-headline");
        Paragraph sub = new Paragraph(lead);
        sub.addClassName("ac-auth-lead");

        Span ideaLabel = new Span("Ide gambar untukmu");
        ideaLabel.addClassName("ac-field-label");
        Span ideaText = new Span();
        ideaText.addClassName("ac-idea-text");
        ideaText.getElement().setAttribute("aria-live", "polite");
        Button next = new Button("Acak ide", VaadinIcon.RANDOM.create());
        next.addClassName("ac-idea-btn");
        next.getElement().setAttribute("type", "button");
        Div idea = new Div(ideaLabel, ideaText, next);
        idea.addClassName("ac-idea");

        Div dots = new Div();
        dots.addClassName("ac-dots");
        for (String hex : DOTS) {
            Span dot = new Span();
            dot.addClassName("ac-dot");
            dot.getElement().setAttribute("data-color", hex);
            dot.getElement().setAttribute("role", "img");
            dot.getElement().setAttribute("aria-label", "Warna " + hex);
            dot.getStyle().set("background", hex);
            dots.add(dot);
        }
        Paragraph dotsHint = new Paragraph("Klik warnanya, atau klik di mana saja untuk menumpahkan cat.");
        dotsHint.addClassName("ac-hint");

        Div hero = new Div(brandRow, heading, sub, idea, dots, dotsHint);
        hero.addClassName("ac-auth-hero");

        Div cardWrap = new Div(card);
        cardWrap.addClassName("ac-auth-cardwrap");
        card.getElement().getClassList().add("ac-auth-card");

        shell.add(hero, cardWrap);
        shell.addAttachListener(event -> shell.getElement().executeJs(SCRIPT,
                String.join("|", IDEAS), String.join("|", DOTS)));
        return shell;
    }
}
