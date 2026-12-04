package com.bitmeds.app;

/**
 * Port of render() and the 6 widget animation styles in app/pixelart.js — keep the two in step
 * (PixelParityTest-style check: android/tools/parity.sh renders both and compares every pixel).
 * Pure Java (no Android classes) so it can be tested on a plain JVM. Pixels are 0xRRGGBB.
 */
final class Pixel {
    static final int G = 52;
    static final String[] STYLES = {"ring", "battery", "hourglass", "heart", "tank", "hop", "rocket"};
    static final String DEFAULT_COLOR = "#34d399", DEFAULT_BG = "#101428";
    private static final int[] WHITE = {255, 255, 255}, BLACK = {0, 0, 0}, OUT = {7, 7, 15}, RED = {255, 93, 93}, YEL = {250, 204, 21};

    // ---- colour helpers ----
    static boolean validHex(String c) { return c != null && c.matches("#[0-9a-fA-F]{6}"); }

    static int[] hex(String c) {
        return new int[]{Integer.parseInt(c.substring(1, 3), 16), Integer.parseInt(c.substring(3, 5), 16), Integer.parseInt(c.substring(5, 7), 16)};
    }

    static int[] mix(int[] c, int[] d, double t) {
        return new int[]{(int) Math.round(c[0] + (d[0] - c[0]) * t), (int) Math.round(c[1] + (d[1] - c[1]) * t), (int) Math.round(c[2] + (d[2] - c[2]) * t)};
    }

    static int pack(int[] c) { return (c[0] << 16) | (c[1] << 8) | c[2]; }

    static int[] unpack(int p) { return new int[]{p >> 16 & 255, p >> 8 & 255, p & 255}; }

    static int[][] shades(int[] c) { return new int[][]{c, mix(c, WHITE, 0.45), mix(c, BLACK, 0.45)}; }

    // ---- icons ----
    static String[] iconRows(String icon, int k) {
        if ("syringe".equals(icon)) return syringeRows(6, new int[]{0, 1, 2, 3}[k & 3]);
        String[] r = SpriteData.G.get(icon);
        return r != null ? r : SpriteData.G.get("cross");
    }

    static String[] syringeRows(int f, int drip) {
        char[][] g = new char[16][16];
        for (char[] r : g) java.util.Arrays.fill(r, '.');
        for (int x = 4; x <= 11; x++) { s(g, x, 4, 'o'); s(g, x, 9, 'o'); }
        for (int y = 4; y <= 9; y++) { s(g, 4, y, 'o'); s(g, 11, y, 'o'); }
        s(g, 3, 3, 'o'); s(g, 4, 3, 'o'); s(g, 3, 10, 'o'); s(g, 4, 10, 'o');
        for (int x = 5; x <= 10; x++) for (int y = 5; y <= 8; y++) {
            boolean full = x >= 11 - f;
            s(g, x, y, full ? (y == 5 ? 'W' : y == 8 ? 'a' : 'A') : (y == 5 ? 'k' : 'q'));
        }
        for (int x = 6; x <= 10; x += 2) s(g, x, 5, x >= 11 - f ? 'L' : 's');
        int stop = 10 - f;
        if (stop >= 5) for (int y = 5; y <= 8; y++) s(g, stop, y, 'o');
        int plate = Math.max(0, Math.min(3, stop - 4));
        for (int y = 4; y <= 9; y++) s(g, plate, y, 'o');
        for (int x = plate + 1; x < Math.max(stop, 5); x++) { if (x == 4) continue; s(g, x, 6, 'k'); s(g, x, 7, 's'); }
        s(g, 12, 6, 'o'); s(g, 12, 7, 'o'); s(g, 12, 8, 'o');
        for (int x = 13; x <= 15; x++) s(g, x, 7, 'k');
        if (drip == 1) s(g, 15, 8, 'A');
        if (drip == 2) { s(g, 15, 8, 'A'); s(g, 15, 9, 'A'); }
        if (drip == 3) s(g, 15, 11, 'A');
        String[] out = new String[16];
        for (int y = 0; y < 16; y++) out[y] = new String(g[y]);
        return out;
    }

    private static void s(char[][] g, int x, int y, char c) { if (x >= 0 && x < 16 && y >= 0 && y < 16) g[y][x] = c; }

    private static int[] charColor(char ch, int[][] ac) {
        if (ch == 'A') return ac[0];
        if (ch == 'a') return ac[2];
        if (ch == 'L') return ac[1];
        int p = SpriteData.pal(ch);
        return p < 0 ? null : unpack(p);
    }

    // ---- renderer ----
    private static final class C {
        int[] px; int k, st, wob, bob; double frac; int[][] T, TR, DIM, ac; String icon;
    }

    /** @param state 0 = ok, 1 = soon, 2 = due;  k = animation frame 0..3 */
    static int[] render(String style, String icon, String accent, String bg, double frac, int state, int k) {
        int[] b = hex(validHex(bg) ? bg : DEFAULT_BG);
        int[] px = new int[G * G];
        java.util.Arrays.fill(px, pack(b));
        C c = new C();
        c.px = px;
        c.ac = shades(hex(validHex(accent) ? accent : DEFAULT_COLOR));
        c.st = state;
        c.k = k & 3;
        c.frac = Math.max(0, Math.min(1, frac));
        c.T = state == 2 ? shades(RED) : state == 1 ? shades(YEL) : c.ac;
        c.TR = new int[][]{mix(b, WHITE, 0.10), mix(b, WHITE, 0.18), mix(b, BLACK, 0.35)};
        c.DIM = new int[][]{mix(c.T[0], b, 0.72), mix(c.T[0], b, 0.6), mix(c.T[0], BLACK, 0.72)};
        c.icon = icon == null ? "syringe" : icon;
        c.wob = state == 2 ? ((c.k & 1) == 1 ? 1 : -1) : 0;
        c.bob = state != 2 && !"syringe".equals(icon) && (c.k & 1) == 1 ? -1 : 0;
        switch (style == null ? "ring" : style) {
            case "battery": battery(c); break;
            case "hourglass": hourglass(c); break;
            case "heart": heart(c); break;
            case "tank": tank(c); break;
            case "hop": hop(c); break;
            case "rocket": rocket(c); break;
            default: ring(c);
        }
        return px;
    }

    private static void put(int[] px, int x, int y, int[] col) { if (x >= 0 && x < G && y >= 0 && y < G) px[y * G + x] = pack(col); }

    private static void icon(C c, int ox, int oy, int scale) {
        String[] rows = iconRows(c.icon, c.k);
        for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
            int[] col = charColor(rows[y].charAt(x), c.ac);
            if (col == null) continue;
            for (int a = 0; a < scale; a++) for (int b = 0; b < scale; b++) put(c.px, ox + x * scale + b, oy + y * scale + a, col);
        }
    }

    private static int fmod(int a, int n) { return ((a % n) + n) % n; }

    // 1. RING
    private static void ring(C c) {
        final int N = 36;
        double c0 = (G - 1) / 2.0, rOut = 25.0, rIn = 20.0;
        int filled = (int) Math.floor(c.frac * N), chase = c.k * 9;
        boolean blink = (c.k & 1) == 0;
        boolean[] mask = new boolean[G * G];
        int[][] col = new int[G * G][];
        for (int y = 0; y < G; y++) for (int x = 0; x < G; x++) {
            double dx = x - c0, dy = y - c0, d = Math.sqrt(dx * dx + dy * dy);
            if (d < rIn || d > rOut) continue;
            double t = (Math.atan2(dy, dx) + Math.PI / 2) / (Math.PI * 2);
            t = (t + 1) % 1;
            int seg = (int) Math.floor(t * N);
            if ((t * N) % 1 > 0.74) continue;
            int[][] pal = c.TR;
            if (c.st == 2) pal = fmod(seg - chase, N) < 9 ? c.T : c.DIM;
            else if (seg < filled) pal = c.T;
            else if (seg == filled) pal = blink ? c.T : c.TR;
            int shade = d > rOut - 1.2 ? 1 : d < rIn + 1.2 ? 2 : 0;
            mask[y * G + x] = true;
            col[y * G + x] = pal[shade];
        }
        for (int y = 0; y < G - 1; y++) for (int x = 0; x < G - 1; x++)
            if (mask[y * G + x] && !mask[(y + 1) * G + x + 1]) put(c.px, x + 1, y + 1, OUT);
        for (int i = 0; i < G * G; i++) if (mask[i]) c.px[i] = pack(col[i]);
        if (c.st != 2) {
            double a = -Math.PI / 2 + c.k / 4.0 * Math.PI * 2 + c.frac * Math.PI * 2;
            int sx = (int) Math.round(c0 + Math.cos(a) * 17.5), sy = (int) Math.round(c0 + Math.sin(a) * 17.5);
            put(c.px, sx, sy, c.T[1]); put(c.px, sx + 1, sy, c.T[1]); put(c.px, sx, sy + 1, c.T[1]); put(c.px, sx + 1, sy + 1, c.T[1]);
        }
        icon(c, 10 + c.wob, 10 + c.bob, 2);
    }

    // 2. BATTERY
    private static void battery(C c) {
        for (int x = 4; x <= 45; x++) for (int y = 20; y <= 43; y++)
            put(c.px, x + c.wob, y, (x < 6 || x > 43 || y < 22 || y > 41) ? OUT : c.TR[2]);
        for (int x = 46; x <= 48; x++) for (int y = 27; y <= 36; y++) put(c.px, x + c.wob, y, (x < 48 && y > 28 && y < 35) ? c.TR[1] : OUT);
        int filled = (int) Math.floor(c.frac * 9), glint = filled > 0 ? (c.k * 2) % filled : -1;
        for (int i = 0; i < 9; i++) {
            int[][] pal = null;
            if (c.st == 2) pal = (i + c.k) % 2 == 0 ? c.T : c.DIM;
            else if (i < filled) pal = c.T;
            else if (i == filled && (c.k & 1) == 0) pal = c.T;
            if (pal == null) continue;
            int x0 = 7 + i * 4;
            for (int x = x0; x <= x0 + 2; x++) for (int y = 23; y <= 40; y++)
                put(c.px, x + c.wob, y, y == 23 ? pal[1] : y == 40 ? pal[2] : (c.st != 2 && i == glint && x == x0 + 1) ? pal[1] : pal[0]);
        }
        icon(c, 18 + c.wob, 2 + c.bob, 1);
    }

    // 3. HOURGLASS
    private static void hourglass(C c) {
        int cx = 19 + c.wob;
        for (int x = 6; x <= 32; x++) for (int y = 3; y <= 5; y++) {
            put(c.px, x + c.wob, y, y == 3 ? c.T[1] : c.T[2]);
            put(c.px, x + c.wob, y + 43, y == 3 ? c.T[1] : c.T[2]);
        }
        for (int y = 6; y <= 45; y++) { put(c.px, 7 + c.wob, y, c.T[2]); put(c.px, 31 + c.wob, y, c.T[2]); }
        int hTop = (int) Math.round((1 - c.frac) * 15), hBot = (int) Math.round(c.frac * 15);
        for (int y = 7; y <= 44; y++) {
            double d = Math.abs(y - 25.5);
            int w = Math.min(10, (int) Math.floor(d * 0.75) + 1);
            boolean edge = y == 7 || y == 44;
            for (int x = cx - w - 1; x <= cx + w + 1; x++) {
                boolean outline = edge || x == cx - w - 1 || x == cx + w + 1;
                int[] col = outline ? c.TR[1] : c.TR[2];
                if (!outline) {
                    if (y <= 25 && 25 - y < hTop) col = (25 - y == hTop - 1) ? c.T[1] : c.T[0];
                    if (y >= 26 && y > 43 - hBot) col = (y == 44 - hBot) ? c.T[1] : c.T[0];
                }
                put(c.px, x, y, col);
            }
        }
        if (c.st != 2 && hTop > 0) for (int y = 26; y <= 43 - hBot; y++) if ((y + c.k * 2) % 4 < 2) put(c.px, cx, y, c.T[1]);
        icon(c, 35, 18 + c.bob, 1);
    }

    // 4. HEART
    private static void heart(C c) {
        double s = c.st == 2 ? new double[]{1, 1.09, 0.98, 1.09}[c.k] : new double[]{1, 1.07, 1, 0.96}[c.k];
        double R = 19 * s, cy = 27.75;
        boolean[] m = new boolean[G * G];
        int minY = G, maxY = -1;
        for (int y = 0; y < G; y++) for (int x = 0; x < G; x++) {
            double nx = (x - 25.5) / R, ny = (cy - y) / R, a = nx * nx + ny * ny - 1;
            if (a * a * a - nx * nx * ny * ny * ny <= 0) { m[y * G + x] = true; if (y < minY) minY = y; if (y > maxY) maxY = y; }
        }
        double level = maxY - c.frac * (maxY - minY);
        int surf = (int) Math.ceil(level);
        for (int y = 0; y < G; y++) for (int x = 0; x < G; x++) {
            if (!m[y * G + x]) continue;
            boolean edge = x == 0 || y == 0 || x == G - 1 || y == G - 1 || !m[y * G + x - 1] || !m[y * G + x + 1] || !m[(y - 1) * G + x] || !m[(y + 1) * G + x];
            if (edge) { put(c.px, x, y, OUT); continue; }
            boolean full = y >= level;
            double nx2 = (x - 25.5) / R, ny2 = (cy - y) / R;
            boolean shine = nx2 < -0.42 && nx2 > -0.66 && ny2 > 0.5 && ny2 < 0.7 && !(nx2 < -0.58 && ny2 > 0.62);
            put(c.px, x, y, full ? (shine || y == surf ? c.T[1] : c.T[0]) : (shine ? c.TR[1] : c.TR[0]));
        }
        icon(c, 18 + c.wob, 17 + c.bob, 1);
    }

    // 5. TANK
    private static void tank(C c) {
        final int[] WAVE = {0, 0, 1, 1, 0, 0, -1, -1};
        for (int x = 7; x <= 44; x++) for (int y = 5; y <= 47; y++)
            put(c.px, x, y, (x < 9 || x > 42 || y < 7 || y > 45) ? OUT : c.TR[2]);
        for (int y = 9; y < 45; y += 6) { put(c.px, 40, y, c.TR[1]); put(c.px, 41, y, c.TR[1]); }
        int h = (int) Math.round(c.frac * 39), sy = 46 - h;
        if (h > 0) for (int x = 9; x <= 42; x++) {
            int top = h >= 39 ? 7 : Math.max(7, sy + WAVE[(x + c.k * 2) % 8]);
            for (int y = top; y <= 45; y++)
                put(c.px, x, y, y == top ? ((c.st == 2 && (c.k & 1) == 1) ? c.T[0] : c.T[1]) : y >= 44 ? c.T[2] : x == 11 ? c.T[1] : c.T[0]);
        }
        if (h > 8) for (int i = 0; i < 3; i++) {
            int bx = 15 + i * 9, by = 45 - ((c.k * 3 + i * 7) % (h - 4));
            if (by - 1 > sy + 1) { put(c.px, bx, by, c.T[1]); put(c.px, bx + 1, by, c.T[1]); put(c.px, bx, by - 1, c.T[1]); put(c.px, bx + 1, by - 1, c.T[1]); }
        }
        int iy = Math.max(1, Math.min(30, sy - 15 + ((c.k & 1) == 1 ? 1 : 0)));
        icon(c, 18 + c.wob, iy, 1);
    }

    // 6. HOP
    private static void hop(C c) {
        int[] JUMP = c.st == 2 ? new int[]{-6, 0, -6, 0} : new int[]{0, -3, -5, -3};
        int filled = (int) Math.floor(c.frac * 8);
        for (int i = 0; i < 8; i++) {
            int x0 = 2 + i * 6;
            int[][] pal = i < filled || (c.st == 2) ? c.T : (i == filled && (c.k & 1) == 0) ? c.T : null;
            if (c.st == 2 && (i + c.k) % 2 == 1) pal = c.DIM;
            for (int x = x0; x <= x0 + 4; x++) for (int y = 40; y <= 44; y++) {
                int[] col = pal != null ? (y == 40 ? pal[1] : y == 44 ? pal[2] : pal[0]) : (y == 40 ? c.TR[1] : c.TR[0]);
                put(c.px, x, y, col);
            }
            if (pal != null) put(c.px, x0 + 2, 42, pal[2]);
            for (int x = x0; x <= x0 + 4; x++) put(c.px, x + 1, 45, OUT);
        }
        for (int x = 0; x < G; x++) { put(c.px, x, 46, c.TR[2]); put(c.px, x, 47, c.TR[2]); }
        int ix = 1 + (int) Math.round(c.frac * 18), jump = JUMP[c.k], iy = 10 + jump;
        int sw = 10 + jump;
        for (int x = ix + 16 - (sw >> 1); x < ix + 16 + (sw >> 1); x++) put(c.px, x, 39, c.TR[2]);
        if (c.st != 2 && c.frac > 0) for (int i = 0; i < 3; i++) put(c.px, ix - 2 - i * 3, iy + 18 + ((c.k + i) % 3) * 3, c.T[1]);
        icon(c, ix, iy, 2);
        if (c.st == 2) {
            int ex = Math.min(ix + 33, 48);
            for (int y = 4; y <= 9; y++) { put(c.px, ex, y, c.T[0]); put(c.px, ex + 1, y, c.T[0]); }
            put(c.px, ex, 11, c.T[0]); put(c.px, ex + 1, 11, c.T[0]);
        }
    }

    // 7. ROCKET
    private static void rocket(C c) {
        int[][] ST = {{4, 6}, {13, 3}, {26, 8}, {47, 24}, {33, 30}, {45, 40}, {7, 38}, {29, 44}, {16, 18}, {49, 4}, {3, 26}, {36, 18}};
        for (int i = 0; i < ST.length; i++) if ((i + c.k) % 3 != 0) put(c.px, ST[i][0], ST[i][1], c.TR[1]);
        int[][] moon = c.st == 2 ? c.T : new int[][]{{201, 198, 224}, {244, 241, 255}, {120, 117, 150}};
        for (int y = 2; y <= 18; y++) for (int x = 33; x <= 49; x++) {
            int dx = x - 41, dy = y - 10, d = dx * dx + dy * dy;
            if (d > 49) continue;
            int[] col = d >= 37 ? moon[2] : (dx < -1 && dy < -1 && d < 26) ? moon[1] : moon[0];
            if ((x == 43 && y == 8) || (x == 39 && y == 12) || (x == 44 && y == 13) || (x == 40 && y == 7)) col = moon[2];
            put(c.px, x, y, col);
        }
        for (int x = 0; x < G; x++) for (int y = 48; y < G; y++) put(c.px, x, y, y == 48 ? c.TR[1] : c.TR[2]);
        for (int x = 12; x <= 31; x++) put(c.px, x, 47, c.TR[1]);
        int iy = 20 - (int) Math.round(c.frac * 22) + (c.st == 2 ? 0 : (c.k & 1) == 1 ? -1 : 0), ix = 6 + c.wob;
        for (int y = iy + 30; y < 47; y += 3) put(c.px, 22, y, y < iy + 38 ? c.T[1] : c.T[2]);
        if (c.st != 2 && c.frac < 1) {
            int len = new int[]{3, 5, 4, 6}[c.k];
            int[][] FL = {{250, 204, 21}, {255, 159, 28}, {255, 93, 93}};
            for (int y = 0; y < len; y++) for (int x = 20; x <= 23; x++) {
                if ((x == 20 || x == 23) && y > len - 3) continue;
                put(c.px, x, iy + 25 + y, FL[Math.min(2, y / 2)]);
            }
        }
        icon(c, ix, iy, 2);
        if (c.st == 2 && (c.k & 1) == 0) {
            for (int y = 22; y <= 27; y++) { put(c.px, 44, y, c.T[0]); put(c.px, 45, y, c.T[0]); }
            put(c.px, 44, 29, c.T[0]); put(c.px, 45, 29, c.T[0]);
        }
    }

    // SYRINGE GAUGE widget layout: port of gauge() in app/pixelart.js. 24 x 60 grid, 0xRRGGBB pixels.
    static final int GW = 24, GH = 60;

    static int[] gauge(String accent, String bg, double frac, int state, int k) {
        int[] b = hex(validHex(bg) ? bg : DEFAULT_BG);
        int[] px = new int[GW * GH];
        java.util.Arrays.fill(px, pack(b));
        k &= 3;
        frac = Math.max(0, Math.min(1, frac));
        int[][] ac = shades(hex(validHex(accent) ? accent : DEFAULT_COLOR));
        int[][] T = state == 2 ? shades(RED) : state == 1 ? shades(YEL) : ac;
        int[][] TR = {mix(b, WHITE, 0.10), mix(b, WHITE, 0.18), mix(b, BLACK, 0.35)};
        int[] K = unpack(SpriteData.pal('k')), S = unpack(SpriteData.pal('s')), W = unpack(SpriteData.pal('W'));
        int top = 11, bot = 47, inner = bot - top - 1;
        int lvl = (int) Math.round(frac * inner), surf = bot - lvl;
        int stop = Math.max(top + 1, surf - 2);
        for (int x = 4; x <= 19; x++) { gp(px, x, 0, OUT); gp(px, x, 2, OUT); gp(px, x, 1, x == 4 || x == 19 ? OUT : K); }
        for (int x = 1; x <= 22; x++) { gp(px, x, 9, OUT); gp(px, x, 10, x == 1 || x == 22 ? OUT : S); }
        for (int y = top; y <= bot; y++) { gp(px, 4, y, OUT); gp(px, 19, y, OUT); }
        for (int x = 4; x <= 19; x++) gp(px, x, bot, OUT);
        for (int y = top + 1; y < bot; y++) for (int x = 5; x <= 18; x++) {
            int[] c = TR[2];
            if (y >= surf) c = y == surf ? T[1] : (x == 6 ? T[1] : y >= bot - 2 ? T[2] : T[0]);
            if (y == surf && ((x + k * 2) % 6 < 2)) c = T[0];
            gp(px, x, y, c);
        }
        for (int y = stop; y < Math.min(stop + 2, surf); y++) for (int x = 5; x <= 18; x++) gp(px, x, y, OUT);
        for (int y = top + 3; y < bot; y += 4) {
            gp(px, 16, y, y < surf ? S : T[1]); gp(px, 17, y, y < surf ? S : T[1]);
            if ((y - top) % 8 == 3) gp(px, 15, y, y < surf ? S : T[1]);
        }
        for (int y = top + 2; y < bot - 1; y++) if (y < surf - 2 || y > surf) gp(px, 7, y, y < surf ? TR[1] : W);
        for (int y = 3; y < stop; y++) { gp(px, 10, y, OUT); gp(px, 13, y, OUT); gp(px, 11, y, K); gp(px, 12, y, S); }
        if (lvl > 6) for (int i = 0; i < 2; i++) {
            int bx = 9 + i * 5, by = bot - 2 - ((k * 3 + i * 5) % Math.max(1, lvl - 3));
            if (by > surf + 1) gp(px, bx, by, T[1]);
        }
        for (int y = bot + 1; y <= bot + 3; y++) for (int x = 9; x <= 14; x++) gp(px, x, y, x == 9 || x == 14 ? OUT : K);
        for (int y = bot + 4; y < GH - 2; y++) { gp(px, 11, y, K); gp(px, 12, y, S); }
        if (state == 2 || frac >= 0.85) {
            int dy = new int[]{0, 1, 2, -1}[k];
            if (dy >= 0) { gp(px, 11, GH - 2 + Math.min(dy, 1), T[0]); gp(px, 12, GH - 2 + Math.min(dy, 1), T[0]); }
        }
        return px;
    }

    private static void gp(int[] px, int x, int y, int[] c) { if (x >= 0 && x < GW && y >= 0 && y < GH) px[y * GW + x] = pack(c); }

    // ---- SCENES: port of scene() in app/pixelart.js (128 x 64 backgrounds for the picture-behind-text widget)
    static final int SW = 128, SH = 64;
    static final String[] SCENES = {"night", "sunset", "space", "city", "day", "aurora"};

    static int hsh(int n) {
        n = (n ^ (n >>> 16)) * 0x45d9f3b; n = (n ^ (n >>> 16)) * 0x45d9f3b; n = n ^ (n >>> 16);
        return n & 0x7fffffff;
    }

    static int tri(int x, int p) { int m = ((x % p) + p) % p; return Math.abs(m * 2 - p); }

    private static final class Sc { int[] px = new int[SW * SH]; int k; int[][] ac;
        void P(int x, int y, int[] c) { if (x >= 0 && x < SW && y >= 0 && y < SH) px[y * SW + x] = pack(c); } }

    private static int[] H(String c) { return hex(c); }

    private static void sky(Sc s, String[] stops, int y0, int y1) {
        int n = stops.length - 1, span = y1 - y0;
        int[][] st = new int[stops.length][];
        for (int i = 0; i < stops.length; i++) st[i] = H(stops[i]);
        for (int y = y0; y < y1; y++) {
            int q = (y - y0) * n * 4 / span, si = Math.min(n - 1, q >> 2);
            double f = (q & 3) / 4.0;
            int[] col = mix(st[si], st[si + 1], si == n - 1 && q >= n * 4 ? 1 : f);
            for (int x = 0; x < SW; x++) s.P(x, y, col);
        }
    }

    private static void stars(Sc s, int n, int maxY, int seed) {
        int[] W1 = {255, 255, 255}, K1 = {201, 198, 224}, D1 = {120, 117, 150};
        for (int i = 0; i < n; i++) {
            int sx = hsh(seed + i * 3) % SW, sy = hsh(seed + i * 3 + 1) % maxY, b = hsh(seed + i * 3 + 2) % 5;
            if ((i + s.k) % 5 == 0) continue;
            s.P(sx, sy, b == 0 ? W1 : K1);
            if (b == 0 && (i & 1) == s.k) { s.P(sx - 1, sy, D1); s.P(sx + 1, sy, D1); s.P(sx, sy - 1, D1); s.P(sx, sy + 1, D1); }
        }
    }

    private static void disc(Sc s, int cx, int cy, int r, int[] col, int[] shade) {
        for (int y = cy - r; y <= cy + r; y++) for (int x = cx - r; x <= cx + r; x++) {
            int dx = x - cx, dy = y - cy, d = dx * dx + dy * dy;
            if (d > r * r) continue;
            s.P(x, y, shade != null && dx + dy > r / 2.0 ? shade : col);
        }
    }

    private static void ridge(Sc s, int base, int a, int pa, int b, int pb, int off, int[] col, int[] cap) {
        for (int x = 0; x < SW; x++) {
            int h = base - tri(x + off, pa) * a / 100 - tri(x + off * 3, pb) * b / 100;
            for (int y = Math.max(0, h); y < SH; y++) s.P(x, y, cap != null && y < h + 3 && h < base - 13 ? cap : col);
        }
    }

    private static void pines(Sc s, int y0, int step, int[] col, int[] col2, int seed) {
        for (int tx = 2; tx < SW; tx += step) {
            int th = 6 + hsh(seed + tx) % 6;
            for (int r = 0; r < th; r++) { int hw = r * 2 / 5; for (int x = tx - hw; x <= tx + hw; x++) s.P(x, y0 - th + r, x == tx - hw ? col2 : col); }
            s.P(tx, y0, col); s.P(tx, y0 + 1, col);
        }
    }

    private static void cloud(Sc s, int cx, int cy, int w, int[] col, int[] shadow) {
        for (int y = 0; y < 5; y++) for (int x = 0; x < w; x++) {
            boolean mid = y == 0 && x > w / 2.0 - 2 && x < w / 2.0 + 3;   // JS: A || B || (mid ? false : D)
            boolean edge = (y == 0 && (x < 3 || x >= w - 3)) || (y == 1 && (x < 1 || x >= w - 1)) || (!mid && y == 0 && (x < w / 3.0 || x > w * 2 / 3.0));
            if (edge) continue;
            s.P(cx + x, cy + y, y == 4 ? shadow : col);
        }
    }

    static int[] scene(String name, String accent, String icon, int k) {
        Sc s = new Sc();
        s.k = k & 1;
        s.ac = shades(hex(validHex(accent) ? accent : DEFAULT_COLOR));
        int[][] ac = s.ac;
        k = s.k;
        if (name == null) name = "night";
        switch (name) {
            case "sunset": {
                sky(s, new String[]{"#2b1055", "#7b2f7a", "#d9486b", "#ff8f4d", "#ffc46b"}, 0, 40);
                for (int y = 26; y < 40; y++) for (int x = 50; x <= 78; x++) {
                    int dx = x - 64, dy = y - 40;
                    if (dx * dx + dy * dy <= 196 && !(y == 31 || y == 34 || y == 36 || y == 38)) s.P(x, y, y < 33 ? new int[]{255, 226, 122} : new int[]{255, 184, 107});
                }
                cloud(s, 12 + k, 12, 18, new int[]{255, 159, 176}, new int[]{217, 72, 107});
                cloud(s, 92 - k, 18, 22, new int[]{255, 159, 176}, new int[]{217, 72, 107});
                sky(s, new String[]{"#5a2a7a", "#2a1650", "#140b30"}, 40, 64);
                for (int y = 41; y < SH; y += 2) { int w = 14 - (y - 40) / 3; for (int x = 64 - w; x <= 64 + w; x++) if ((x + y + k) % 4 < 2) s.P(x, y, new int[]{255, 184, 107}); }
                for (int y = 43; y < SH; y += 4) for (int x = (y * 7) % 11; x < SW; x += 13) { s.P(x, y, new int[]{122, 74, 160}); s.P(x + 1, y, new int[]{122, 74, 160}); }
                int[][] birds = {{30, 22}, {36, 20}, {100, 9}};
                for (int j = 0; j < 3; j++) { int bx = birds[j][0] + (j == 2 ? -k : k), by = birds[j][1]; int[] bc = {43, 16, 85}; s.P(bx - 1, by - 1, bc); s.P(bx, by, bc); s.P(bx + 1, by - 1, bc); }
                break;
            }
            case "space": {
                int[][] NEB = {{28, 44, 24}, {58, 14, 18}, {12, 10, 12}};
                int[] dark = {5, 5, 15};
                for (int y = 0; y < SH; y++) for (int x = 0; x < SW; x++) {
                    int best = 99;
                    for (int[] nb : NEB) { int nx = x - nb[0], ny = (y - nb[1]) * 2, rr = nb[2]; best = Math.min(best, (nx * nx + ny * ny) * 10 / (rr * rr)); }
                    int[] neb = best <= 3 ? mix(ac[0], dark, 0.5) : best <= 6 ? ((x + y) % 2 == 0 ? mix(ac[0], dark, 0.6) : mix(ac[0], dark, 0.78))
                            : best <= 10 && (x + y) % 2 == 0 && (x & 2) == 0 ? mix(ac[0], dark, 0.8) : dark;
                    s.P(x, y, neb);
                }
                stars(s, 70, SH, 7);
                disc(s, 30, 15, 4, new int[]{154, 151, 184}, new int[]{90, 88, 120});
                for (int y = 18; y < 62; y++) for (int x = 66; x < 126; x++) {
                    int px2 = x - 96, py2 = y - 40;
                    boolean inP = px2 * px2 + py2 * py2 <= 256;
                    int ring = px2 * px2 * 25 + py2 * py2 * 676;
                    boolean onRing = ring >= 17000 && ring <= 22000 && !(inP && py2 < 0);
                    if (inP) s.P(x, y, px2 + py2 < -8 ? ac[1] : px2 + py2 > 8 ? ac[2] : ((y >> 2) & 1) == 1 ? ac[0] : mix(ac[0], ac[1], 0.35));
                    if (onRing) s.P(x, y, (x & 1) == k ? new int[]{244, 241, 255} : new int[]{201, 198, 224});
                }
                break;
            }
            case "city": {
                sky(s, new String[]{"#0b0b2a", "#1f1a4a", "#3a2a6b"}, 0, SH);
                stars(s, 25, 24, 3);
                disc(s, 20, 12, 6, new int[]{244, 241, 255}, new int[]{201, 198, 224});
                for (int pass = 0; pass < 2; pass++) {
                    for (int bx = pass * 3 - 2; bx < SW; ) {
                        int bw = 7 + hsh(bx * 5 + pass * 99) % 9, bh = (pass == 1 ? 16 : 26) + hsh(bx * 7 + pass) % (pass == 1 ? 22 : 18), top = SH - 4 - bh;
                        for (int y = top; y < SH - 4; y++) for (int x = bx; x < bx + bw; x++) {
                            boolean win = (x - bx) % 3 == 1 && (y - top) % 3 == 1 && x < bx + bw - 1 && y > top;
                            boolean lit = win && hsh(x * 13 + y * 7 + pass) % (pass == 1 ? 3 : 5) == 0;
                            if (lit && pass == 1 && hsh(x * 31 + y) % 9 == k * 4) lit = false;
                            s.P(x, y, lit ? (pass == 1 ? new int[]{255, 211, 107} : new int[]{90, 80, 150}) : pass == 1 ? new int[]{14, 12, 36} : new int[]{26, 24, 64});
                        }
                        if (pass == 1 && bw > 10) { int[] t = {14, 12, 36}; s.P(bx + (bw >> 1), top - 1, t); s.P(bx + (bw >> 1), top - 2, t); s.P(bx + (bw >> 1), top - 3, k == 1 ? new int[]{255, 93, 93} : new int[]{120, 30, 40}); }
                        bx += bw + (pass == 1 ? 1 : 0);
                    }
                }
                for (int x = 0; x < SW; x++) { for (int y = SH - 4; y < SH; y++) s.P(x, y, new int[]{11, 11, 22}); if (x % 8 < 4) s.P(x, SH - 2, ac[0]); }
                break;
            }
            case "day": {
                sky(s, new String[]{"#3a8ee6", "#6ab3ff", "#a8d8ff"}, 0, 44);
                disc(s, 108, 12, 7, new int[]{255, 226, 122}, new int[]{255, 196, 84});
                int[] RX = {0, 1, 1, 1, 0, -1, -1, -1}, RY = {-1, -1, 0, 1, 1, 1, 0, -1};
                for (int i = 0; i < 8; i++) s.P(108 + RX[i] * (10 + k), 12 + RY[i] * (10 + k), new int[]{255, 226, 122});
                cloud(s, 14 + k, 8, 20, new int[]{255, 255, 255}, new int[]{200, 220, 245});
                cloud(s, 56 - k, 16, 26, new int[]{255, 255, 255}, new int[]{200, 220, 245});
                ridge(s, 40, 30, 64, 15, 22, 0, new int[]{79, 179, 106}, null);
                ridge(s, 50, 25, 40, 10, 18, 30, new int[]{47, 143, 78}, null);
                int[][] FL = {{255, 255, 255}, {255, 211, 107}, {244, 114, 182}};
                for (int i = 0; i < 40; i++) { int fx = hsh(i * 5 + 11) % SW, fy = 52 + hsh(i * 5 + 12) % 11; s.P(fx, fy, FL[i % 3]); }
                pines(s, 57, 17, new int[]{24, 92, 52}, new int[]{35, 112, 64}, 5);
                break;
            }
            case "aurora": {
                sky(s, new String[]{"#050a1a", "#0b1530", "#12204a"}, 0, SH);
                stars(s, 45, 40, 11);
                int[] skyc = {11, 21, 48}, wh = {255, 255, 255};
                for (int x = 0; x < SW; x++) {
                    int yc = 12 + tri(x + k * 4, 40) * 30 / 100 + tri(x + 9, 23) * 15 / 100;
                    for (int y = yc - 3; y < yc + 14; y++) {
                        int dd = y < yc ? (yc - y) * 3 : (y - yc);
                        if (dd > 13) continue;
                        int[] col = mix(ac[1], skyc, Math.min(1, dd / 14.0));
                        if (x % 3 == 0 && dd < 10) col = mix(col, wh, 0.15);
                        if ((x + y) % 2 == 0 || dd < 7) s.P(x, y, col);
                    }
                }
                ridge(s, 48, 40, 56, 20, 20, 7, new int[]{159, 176, 216}, new int[]{232, 238, 255});
                ridge(s, 56, 15, 34, 8, 14, 21, new int[]{223, 231, 255}, null);
                pines(s, 60, 11, new int[]{11, 21, 48}, new int[]{20, 40, 80}, 9);
                break;
            }
            default: {
                sky(s, new String[]{"#0b0b2a", "#1a1650", "#3b2a78", "#6a3f8f"}, 0, 46);
                stars(s, 45, 32, 1);
                disc(s, 104, 13, 7, new int[]{244, 241, 255}, new int[]{201, 198, 224});
                int[] cr = {201, 198, 224};
                s.P(102, 11, cr); s.P(106, 15, cr); s.P(101, 15, cr);
                ridge(s, 40, 36, 48, 24, 22, 0, new int[]{42, 35, 80}, new int[]{201, 198, 224});
                ridge(s, 50, 20, 36, 10, 16, 11, new int[]{22, 18, 48}, null);
                pines(s, 60, 9, new int[]{13, 31, 23}, new int[]{18, 53, 38}, 3);
                for (int x = 0; x < SW; x++) for (int y = 61; y < SH; y++) s.P(x, y, new int[]{11, 20, 16});
            }
        }
        if (icon != null && !icon.isEmpty()) {
            String[] rows = iconRows(icon, k);
            for (int y = 0; y < 16; y++) for (int x = 0; x < 16; x++) {
                int[] cc = charColor(rows[y].charAt(x), ac);
                if (cc != null) s.P(108 + x, 44 + y - k, cc);
            }
        }
        return s.px;
    }
}
