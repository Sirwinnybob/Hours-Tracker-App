const colors = [
  "#54ecff",
  "#63ffac",
  "#ff677e",
  "#a9c9e0",
  "#ffcc66",
  "#c0c0ff",
];
const yarn = document.createElement("canvas");
yarn.width = 640;
yarn.height = 960;
{
  const p = yarn.getContext("2d");
  p.scale(2, 2);
  p.fillStyle = "#64152a";
  p.fillRect(0, 0, 320, 480);
  p.lineCap = "round";
  for (let j = 0; j < 96; j++)
    for (let i = 0; i < 64; i++) {
      let y = Math.min(j, 95 - j),
        x = i % 12,
        d = Math.abs(x - 6),
        f = "#ab2238";
      if (y < 9 || (y > 18 && y < 26)) f = "#15513f";
      if (
        [2, 7, 10, 17, 20, 25].includes(y) ||
        (y < 7 && y > 2 && (x % 4 == 0 || (y == 5 && x % 2 == 1))) ||
        Math.abs(y - 13) + d == 3 ||
        (y == 13 && d == 0) ||
        (y == 22 && x % 3 == 0)
      )
        f = "#ffe9bd";
      if (y > 26 && (i + Math.floor(j / 6) * 4) % 8 == 0 && j % 6 == 0)
        f = "#ffbc8a";
      p.globalAlpha = 0.72 + 0.28 * rnd(i + j * 64);
      p.strokeStyle = f;
      p.lineWidth = 2.1;
      p.beginPath();
      p.moveTo(i * 5 + 0.6, j * 5);
      p.lineTo(i * 5 + 2.5, j * 5 + 3.5);
      p.lineTo(i * 5 + 4.4, j * 5);
      p.stroke();
    }
}
function draw(c, k, t) {
  let a = colors[k],
    ice = "#efffff",
    d = t - 3.8,
    u = cl(t / 3.8),
    rush = cl(1 + d / 0.52) ** 3;
  c.setTransform(1, 0, 0, 1, 0, 0);
  c.globalAlpha = 1;
  function rect(x, y, w, h, f, r = 0) {
    c.fillStyle = f;
    c.beginPath();
    c.roundRect(x, y, w, h, r);
    c.fill();
  }
  function dot(x, y, r, f) {
    c.fillStyle = f;
    c.beginPath();
    c.arc(x, y, r, 0, T);
    c.fill();
  }
  function line(x, y, X, Y, f, w) {
    c.strokeStyle = f;
    c.lineWidth = w;
    c.beginPath();
    c.moveTo(x, y);
    c.lineTo(X, Y);
    c.stroke();
  }
  function glow(x, y, r, f) {
    let g = c.createRadialGradient(x, y, 0, x, y, r);
    g.addColorStop(0, f);
    g.addColorStop(1, f.slice(0, 7) + "00");
    dot(x, y, r, g);
  }
  function label(s, x, y, z, f) {
    c.font = "600 " + z + "px Segoe UI, sans-serif";
    c.fillStyle = f;
    c.fillText(s, x, y);
  }
  c.clearRect(0, 0, 320, 480);
  c.save();
  c.translate(160, 239 + 550 * cl((d - 2.15) / 0.92) ** 2);

  const palette = ["#ff9966", "#cc99cc", "#9999ff", "#ffcc66"];
  function snow(x, y, r, angle = 0) {
    if (d >= 0) return;
    c.save();
    c.translate(x, y);
    c.rotate(angle);
    c.drawImage(texture, -r * 1.15, -r * 1.15, r * 2.3, r * 2.3);
    c.restore();
  }
  function arc(r, start, len, color, w) {
    c.beginPath();
    c.arc(0, 0, r, start, start + len);
    c.strokeStyle = color;
    c.lineWidth = w;
    c.stroke();
  }
  function bit(x, y, r, i) {
    if (i % 3 === 0) {
      snow(x, y, r, i);
      return;
    }
    if (k == 0 || k == 3) {
      dot(x, y, r, a + "99");
      dot(x - r * 0.28, y - r * 0.35, r * 0.32, ice);
    }
    if (k == 1) label(i % 2, x, y, 2 * r, a);
    if (k == 2) {
      c.save();
      c.translate(x, y);
      c.rotate(i + t * 5);
      rect(-r, -r * 0.45, r * 2, r, ice, 2);
      rect(-r * 0.4, -r * 0.45, r * 0.8, r, a);
      c.restore();
    }
    if (k == 4) rect(x, y, 2 * r, r, palette[i % 4], r / 2);
    if (k == 5) rect(x, y, r * 1.6, r * 1.6, i % 2 ? ice : "#9999ff");
  }

  const charge = cl((t - 1.32) / 2.1),
    shot = cl((t - 3.42) / 0.38),
    enter = 1 - (1 - cl(t / 1.37)) ** 3;
  function oval(x, y, w, h, f) {
    c.fillStyle = f;
    c.beginPath();
    c.ellipse(x, y, w, h, 0, 0, T);
    c.fill();
  }
  function grad(y, Y, ...cols) {
    let g = c.createLinearGradient(0, y, 0, Y);
    cols.forEach((f, i) => g.addColorStop(i / (cols.length - 1), f));
    return g;
  }
  function path(p, f) {
    c.fillStyle = f;
    c.fill(new Path2D(p));
  }
  function win(x, y, w, title) {
    rect(x + 4, y + 5, w, 78, "#00000066");
    rect(x, y, w, 78, ice);
    rect(x + 2, y + 2, w - 2, 76, "#808080");
    rect(x + 2, y + 2, w - 5, 73, "#c0c0c0");
    rect(x + 4, y + 4, w - 9, 20, "#000080");
    label(title, x + 9, y + 19, 12, ice);
    rect(x + w - 23, y + 7, 14, 14, "#cccccc");
    label("×", x + w - 20, y + 18, 12, "black");
  }
  function ocean() {
    for (let i = 0; i < 44; i++) {
      let x = rnd(i) * 320 - 160 + 8 * sin(t * 3 + i),
        y = 230 - ((rnd(i + 50) * 480 + t * 64) % 480),
        r = 2 + 5 * rnd(i + 9);
      dot(x, y, r, "#50eaff42");
      dot(x - r * 0.34, y - r * 0.3, r * 0.26, ice);
    }
    let open = cl((t - 0.65) / 1.25);
    c.save();
    c.translate(0, 44);
    c.scale(1, 0.14 + 0.86 * open);
    for (let i = -5; i <= 5; i++) {
      c.save();
      c.rotate(i * 0.255);
      let h = 144 - i * i * 1.6;
      oval(
        0,
        -h / 2,
        22,
        h / 2,
        grad(-h, 0, "#dbffff", "#33d5e2", "#176398", "#142950"),
      );
      oval(
        -3,
        -h / 2,
        14,
        h / 2 - 4,
        grad(-h, 0, "#f3d1ff", "#897cda", "#344487", "#092d56"),
      );
      oval(-9, -h * 0.66, 2, h * 0.23, "#ffffff77");
      c.restore();
    }
    c.restore();
    oval(0, 49, 114, 34, "#59e3ee");
    oval(0, 46, 110, 29, "#123455");
    for (let i = -5; i <= 5; i++) {
      c.save();
      c.translate(i * 18, 67 - Math.abs(i) ** 2 * 0.91);
      c.rotate(-i * 0.15);
      oval(0, 0, 22, 15, grad(-15, 15, "#dbffff", "#4cb4cc", "#13345d"));
      c.restore();
    }
    for (let i = 0; i < 3; i++) {
      c.save();
      c.translate(0, 16);
      c.scale(1, 0.36);
      arc(76 + 10 * i, t * 3 + i * 2, 1.9, a, 4);
      c.restore();
    }
    glow(0, 0, 68, a);
    let r = 5 + charge * 29;
    dot(0, 0, r, grad(-r, r, "#fff", "#bfffff", "#64bbf5", "#dbaef2"));
    dot(-r * 0.32, -r * 0.42, r * 0.21, ice);
  }
  function hacker() {
    for (let i = 0; i < 19; i++)
      for (let j = 0; j < 11; j++) {
        let y = ((t * (70 + 70 * rnd(i)) + rnd(i) * 500) % 550) - 240 - j * 14;
        c.globalAlpha = 1 - j / 11;
        label(
          (i + j + Math.floor(t * 7)) % 2,
          i * 18 - 160,
          y,
          12,
          j ? a : ice,
        );
      }
    c.globalAlpha = 1;
    rect(-116, -116, 232, 200, a, 9);
    rect(-114, -114, 228, 196, "#021a16", 8);
    label("> frost.sh", -101, -94, 13, a);
    label(Math.floor(100 * charge) + "%", 65, -94, 13, a);
    line(-115, -84, 115, -84, "#23604e", 1);
    let rows = [
      "00111111100",
      "01111111110",
      "11111111111",
      "10001110001",
      "10001110001",
      "11110101111",
      "01111111110",
      "00100000100",
      "00101010100",
    ];
    c.save();
    c.translate(0, -19 - 16 * charge);
    rows.forEach((row, j) =>
      [...row].forEach((v, i) => {
        if (+v && t > 0.6 + rnd(j * 11 + i) * 1.2)
          rect(
            (i - 5.5) * 10 + (j == 3 ? 4 * sin(32 * t) : 0),
            (j - 4) * 10 + (j > 6 ? charge * 28 : 0),
            9.6,
            9.6,
            j < 3 ? ice : a,
          );
      }),
    );
    c.restore();
    for (let i = 0; i < 11; i++)
      if (i / 11 < charge) rect(-97 + i * 18, 61, 14, 6, a);
    for (let i = 0; i < 3; i++)
      rect(-114, ((t * 110 + i * 60) % 190) - 110, 228, 2, "#64ffa633");
    glow(0, 0, 35 * charge + 1, a);
  }
  function mint() {
    let gold = grad(-90, 90, "#fff3ad", "#cf8733", "#ffdc83", "#9a5129");
    for (let j of [-1, 1]) {
      c.save();
      c.translate(j * 93, 25);
      c.rotate(j * (t + charge * charge * 8));
      for (let i = 0; i < 12; i++) {
        c.rotate(T / 12);
        rect(-6, -40, 12, 16, gold, 2);
      }
      dot(0, 0, 33, gold);
      dot(0, 0, 26, "#871931");
      dot(0, 0, 18, gold);
      dot(0, 0, 7, "#56243c");
      c.restore();
    }
    c.save();
    c.rotate(t * 0.65 + charge ** 3 * 10);
    dot(0, 0, 92, gold);
    dot(0, 0, 85, "#fff7df");
    for (let j = 0; j < 12; j++) {
      c.rotate(T / 12);
      path("M0 0 Q43 -19 85 0 A85 85 0 0 1 82 22 Q54 0 0 0", "#d61e42");
      dot(0, -88, 2, ice);
    }
    c.restore();
    arc(81, 3.6, 1.6, "#ffffff88", 5);
    dot(0, 0, 54, gold);
    dot(0, 0, 45, "#57142e");
    dot(0, 0, 37, "#270b25");
    for (let i = 0; i < 6; i++) {
      c.save();
      c.rotate((i * T) / 6);
      c.translate(0, -charge * 28);
      path("M-17 -30 L18 -30 L0 1 Z", i % 2 ? "#ef3850" : "#ffdeca");
      c.restore();
    }
    glow(0, 0, 45 * charge + 1, "#ffb492");
  }
  function rain() {
    let load = cl((t - 0.85) / 2.28),
      snap = cl((t - 3.13) / 0.29),
      bend =
        load * load * 65 -
        65 * snap * snap -
        30 * sin(shot * PI * 1.5) * (1 - shot);
    c.save();
    c.beginPath();
    c.rect(-160, -240, 320, 480);
    c.clip();
    rect(
      -160,
      -240,
      320,
      480,
      grad(-240, 240, "#17384977", "#9ec4cda3", "#102d39ed"),
    );
    for (let j = 0; j < 3; j++) {
      for (let i = 0; i < 16; i++) {
        let x = i * 24 - 180 + rnd(i + 42 * j) * 18,
          y = 215 + j * 16,
          h = 110 + 145 * rnd(i + 20 * j) - j * 24;
        c.save();
        c.translate(x, y);
        c.scale(h / 185, h / 185);
        let ink = ["#52777d", "#2e5961", "#103c43"][j];
        rect(-1, -184, 3, 190, ink);
        for (let m = 0; m < 15; m++) {
          let w = (m + 2) * 1.7,
            Y = m * 11 - 185;
          c.fillStyle = ink;
          c.beginPath();
          c.moveTo(0, Y);
          c.lineTo(-w, Y + 21);
          c.lineTo(0, Y + 16);
          c.lineTo(w, Y + 22);
          c.fill();
        }
        c.restore();
      }
      for (let m = 0; m < 5; m++) {
        c.save();
        c.translate(125 * sin(m * 8 + t * 0.23), 64 + j * 60 + 17 * sin(m));
        c.scale(1, 0.23);
        glow(0, 0, 145, "#d3efef66");
        c.restore();
      }
    }
    for (let i = 0; i < 100; i++) {
      let y = ((rnd(i) * 530 + t * 350) % 530) - 265,
        x = rnd(i + 99) * 420 - 210 - y * 0.15;
      line(x, y, x - 3, y + 17, "#dcebff60", 1);
    }
    function point(f) {
      return [-177 + 298 * f, 84 - 116 * f + 34 * f * f + (bend * f) / 0.594];
    }
    for (let i = 0; i < 60; i++) {
      let p = point(i / 60),
        q = point((i + 1) / 60);
      line(...p, ...q, "#281e1d", 15 - i * 0.21);
      line(p[0], p[1] - 3, q[0], q[1] - 3, "#906751", 5 - i * 0.08);
    }
    for (let i = 0; i < 30; i++) {
      let f = i / 31,
        p = point(f),
        L = 28 + 36 * rnd(i + 2),
        angle = (i % 2 ? 1 : -1) * (0.46 + rnd(i) * 0.75) + bend * 0.004 - 0.25;
      c.save();
      c.translate(...p);
      c.rotate(angle);
      line(0, 0, L, 0, "#594632", 2);
      for (let j = 0; j < 24; j++) {
        let x = (j * L) / 24,
          l = (6 + 12 * rnd(j + i)) * (1 - j / 38);
        line(
          x,
          0,
          x + l,
          (j % 2 ? 1 : -1) * l,
          ["#082f29", "#145747", "#37816b", "#75b295"][j % 4],
          1.8,
        );
      }
      if (i % 3 == 0) {
        oval(L, 4, 2.7, 4.5, "#a9dce8");
        dot(L - 1, 3, 1, ice);
      }
      c.restore();
    }
    for (let i = 0; i < 38; i++) {
      let f = rnd(i + 22),
        p = point(f);
      snow(p[0], p[1] - 7, 1 + load * (3 + 7 * rnd(i + 5)), i);
    }
    let p = point(0.594),
      r = 5 + load * 29;
    if (!shot) {
      glow(p[0], p[1] - r, 1 + r * 2, "#d3ffff88");
      snow(p[0], p[1] - r, r, -0.3 * load);
    }
    for (let i = 0; i < 36; i++) {
      let f = rnd(i + 14),
        q = point(f),
        v = (t * 0.68 + rnd(i)) % 1;
      if (snap > 0) {
        let z = snap + shot;
        dot(
          q[0] + z * (rnd(i) * 115 - 55),
          q[1] - z * 100 * rnd(i) + shot * shot * 128,
          1 + 3 * rnd(i + 40),
          ice,
        );
      } else if (i % 3 == 0) {
        oval(q[0], q[1] + v * v * 135, 1.7, 3.8, "#c7efffcc");
      }
    }
    c.restore();
  }
  function lcars() {
    for (let i = 0; i < 102; i++) {
      let b = i * 2.4,
        r = 15 + ((rnd(i) * 285 + t * 32) % 285);
      line(
        r * cos(b),
        r * sin(b),
        (r + 2 + shot * 32) * cos(b),
        (r + 2 + shot * 32) * sin(b),
        i % 3 ? "#a5caff88" : ice,
        1,
      );
    }
    let bank = (1 - cl(t / 2.3)) ** 2;
    c.save();
    c.translate(-90 * bank, -88 * bank);
    c.rotate(-0.68 * bank + 0.025 * sin(t * 2));
    c.scale(1, 0.95 + 0.05 * charge);
    const hull = grad(-40, 39, "#faf6df", "#adb5d0", "#455070", "#171b39"),
      steel = grad(-84, -12, "#fff9ee", "#929cbc", "#283350", "#111731");
    for (let j of [-1, 1]) {
      c.save();
      c.scale(j, 1);
      glow(104, -67, 52, "#9174ff");
      path("M20 7 L88 -38 L96 -65 L110 -57 L99 -15 L48 27 Z", steel);
      path("M49 0 L94 -36 L88 -22 L53 8 Z", "#9999ff");
      path(
        "M82 -46 L93 -85 Q104 -100 117 -84 L127 -44 Q125 -26 103 -24 Q81 -27 82 -46",
        steel,
      );
      oval(104, -47, 22, 18, "#17152b");
      oval(104, -47, 18, 14, "#ff9866");
      oval(104, -47, 14, 11, "#ad352e");
      glow(104, -47, 17, "#ffb256");
      oval(104, -49, 10, 4, "#fff6b1");
      for (let i = 0; i < 4; i++)
        rect(92 + i * 2, -68 - i * 4, 24 - i * 4, 2, "#b8beff");
      path("M0 -24 Q81 -37 137 4 L116 19 L29 33 L0 21 Z", hull);
      path("M23 -17 Q82 -23 133 4 L113 10 L53 2 Z", "#647393");
      path("M47 -11 L104 -3 L118 3 L74 -2 Z", "#cfd8ea");
      path("M40 13 L133 4 L114 19 L40 30 Z", "#21263e");
      for (let i = 0; i < 14; i++)
        rect(49 + 5 * i, 17 - i * 0.62, 3, 2, i % 4 ? ice : a);
      dot(134, 4, 2, j < 0 ? "#ff635e" : "#51ffc0");
      glow(134, 4, 7, j < 0 ? "#ff635e" : "#51ffc0");
      c.restore();
    }
    oval(0, -26, 30, 12, hull);
    oval(0, -31, 17, 6, "#9fafff");
    oval(0, -32, 13, 3, ice);
    path("M-62 0 Q-49 -34 0 -29 Q49 -34 62 0 L31 39 Q0 66 -31 39 Z", hull);
    oval(0, 7, 52, 28, "#242b46");
    oval(0, 3, 50, 26, hull);
    for (let i = -7; i <= 7; i++)
      rect(i * 6 - 2, -16 + i * i * 0.17, 4, 2, i % 3 ? a : ice);
    for (let i = 0; i < 4; i++)
      arc(31, (i * PI) / 2 + 0.1, 1.33, palette[i], 3);
    dot(0, 0, 25, "#15172c");
    dot(0, 0, 19, "#494568");
    dot(0, 0, 16, "#0a1128");
    for (let i = 0; i < 8; i++) {
      let b = (i * PI) / 4 + t * charge;
      arc(12 + 8 * (1 - charge), b, 0.48, palette[i % 4], 3);
    }
    glow(0, 0, 12 + 46 * charge, "#90cbff");
    dot(0, 0, 3 + 11 * charge, ice);
    c.restore();
  }
  if (k == 6) {
    const red = "#ce293c",
      green = "#14543e",
      cream = "#ffedcc",
      ink = "#352039",
      gold = "#ffbf42";
    function stitch(x, y, r, f) {
      dot(x, y, r + 2, "#551627");
      dot(x, y, r, f);
      for (let i = 0; i < 36; i++) {
        let b = (i * T) / 36;
        line(
          x + (r - 4) * cos(b),
          y + (r - 4) * sin(b),
          x + (r + 1) * cos(b + 0.04),
          y + (r + 1) * sin(b + 0.04),
          "#63312988",
          1.5,
        );
      }
    }
    function flake(x, y, r, f) {
      c.save();
      c.translate(x, y);
      for (let i = 0; i < 6; i++) {
        c.rotate(T / 6);
        line(0, 0, 0, r, f, 2);
        line(-r * 0.3, r * 0.5, 0, r * 0.72, f, 2);
        line(r * 0.3, r * 0.5, 0, r * 0.72, f, 2);
      }
      c.restore();
    }
    if (d < 0) {
      c.save();
      c.translate(0, -480 * (1 - enter));
      c.drawImage(yarn, -160, -240, 320, 480);
      for (let j of [-1, 1]) {
        flake(j * 117, -74, 17, cream);
        flake(j * 123, 88, 12, cream);
        flake(j * 84, -93, 8, gold);
      }
      // Seconds, hip shift, dip, lean, elbow, mitten, guiding hand, wrist rotation.
      const poses = [
        [0, 0, 0, 0, 77, 53, 66, 11, -92, 4, -0.25],
        [1.26, 0, 0, 0, 77, 53, 66, 11, -92, 4, -0.25],
        [1.72, -4, 6, -0.05, 67, 58, 31, 21, -29, 21, -0.5],
        [2.05, -2, 1, -0.02, 77, 44, 56, -1, -54, 7, -0.2],
        [2.55, 9, 8, 0.13, 111, 36, 119, -16, -95, -3, 0.32],
        [2.88, 12, 12, 0.19, 126, 18, 116, -44, -99, -23, 0.52],
        [3.01, 8, 9, 0.12, 123, 5, 117, -52, -94, -22, 0.42],
        [3.15, -4, 0, -0.065, 88, -3, 106, -69, -75, 9, 0.12],
        [3.26, -11, -3, -0.15, 47, 14, 49, -30, -56, 38, -0.48],
        [3.4, -15, 5, -0.22, 16, 48, -39, 28, -80, 60, -1.18],
        [3.55, -11, 9, -0.17, 12, 63, -49, 58, -91, 54, -1.4],
        [3.8, -6, 4, -0.07, 32, 57, -14, 65, -90, 31, -1.05],
      ];
      let n = Math.max(
          1,
          poses.findIndex((p) => p[0] > t),
        ),
        A = poses[n - 1],
        B = poses[n],
        P = poses[Math.max(0, n - 2)],
        Q = poses[Math.min(n + 1, poses.length - 1)],
        f = (t - A[0]) / (B[0] - A[0]);
      let [, dx, dy, lean, ex, ey, x, y, gx, gy, wrist] = A.map(
        (v, i) =>
          v +
          0.5 *
            f *
            (B[i] -
              P[i] +
              f *
                (2 * P[i] -
                  5 * v +
                  4 * B[i] -
                  Q[i] +
                  f * (3 * (v - B[i]) + Q[i] - P[i]))),
      );
      let release = cl((t - 3.26) / 0.54);
      function arm(ax, ay, bx, by, hx, hy) {
        c.save();
        c.lineCap = "round";
        line(ax, ay, bx, by, ink, 11);
        line(bx, by, hx, hy, ink, 10);
        line(bx, by - 2, hx, hy - 2, "#875044", 3);
        c.restore();
      }
      function glove(hx, hy, size, rot, flip) {
        c.save();
        c.translate(hx, hy);
        c.rotate(rot);
        c.scale(flip * size, size);
        rect(-16, 10, 32, 17, red, 4);
        rect(-16, 18, 32, 4, cream);
        stitch(0, 0, 19, green);
        dot(-16, 4, 9, green);
        flake(0, -1, 11, gold);
        c.restore();
      }
      arm(dx - 35, dy + 34, gx - 2, gy + 34, gx, gy);
      c.save();
      c.translate(dx, 88 + dy);
      c.rotate(lean);
      c.translate(0, -88);
      stitch(0, 52, 64, cream);
      stitch(0, -32, 49, cream);
      for (let y of [39, 66, 93]) {
        dot(0, y, 8, ink);
        line(-3, y - 2, 3, y + 2, cream, 2);
        line(3, y - 2, -3, y + 2, cream, 2);
      }
      rect(-49, 4, 98, 21, green, 9);
      rect(-38, 18, 20, 48, green, 5);
      for (let i = 0; i < 6; i++) rect(-41 + 15 * i, 5, 6, 19, gold, 2);
      for (let i = 0; i < 3; i++) rect(-38, 30 + 12 * i, 20, 4, gold);
      for (let j of [-1, 1]) {
        dot(17 * j, -36, 5, ink);
        dot(17 * j - 1, -38, 1.6, ice);
      }
      for (let i = -2; i <= 2; i++) dot(i * 7, -10 - i * i * 1.3, 2.3, ink);
      path("M-3 -32 L27 -23 L-3 -21 Z", "#ed7725");
      path("M-43 -58 Q-27 -128 44 -94 L55 -70 Q28 -81 34 -56 Z", green);
      stitch(52, -75, 12, cream);
      rect(-47, -69, 91, 16, red, 7);
      for (let i = -38; i < 43; i += 9) line(i, -67, i + 2, -55, cream, 3);
      c.restore();
      glove(gx, gy, 0.97, 0.4, -1);
      let size = 1 + 0.32 * Math.exp(-(((t - 3.29) / 0.14) ** 2));
      arm(dx + 39 + 48 * sin(lean), dy + 37, ex, ey, x, y);
      glove(x, y, size, wrist, 1);
      let bx = x + 12 * sin(wrist),
        by = y - 12 * cos(wrist);
      if (!release) snow(bx, by, 22 + 7 * cl((t - 2.85) / 0.41), wrist);
      c.restore();
      if (release) {
        let q = 1 - (1 - release) ** 2,
          r = 29 + 30 * release + 248 * release ** 4,
          X = 43.46 * (1 - q),
          Y = -40.64 * (1 - q) - 20 * sin(PI * release);
        for (let i = 0; i < 29; i++) {
          let b = i * 2.4,
            h = 26 + release * (68 + 98 * rnd(i));
          snow(
            43 + h * cos(b),
            -40 + h * sin(b) + 85 * release ** 2,
            1 + 4 * rnd(i + 2),
            i,
          );
        }
        snow(X, Y, r, -0.48 + release * 1.9);
      }
    } else {
      let v = 1 - (1 - cl(d * 3.5)) ** 4;
      c.scale(0.2 + 0.8 * v, 0.2 + 0.8 * v);

      flake(0, 0, 40, red);
      for (let j of [-1, 1])
        for (let i = -7; i <= 7; i++) {
          let x = i * 10,
            y = j * 55;
          line(x - 5, y - 5, x, y + 3, green, 4);
          line(x, y + 3, x + 5, y - 5, green, 4);
        }
    }
  } else if (d < 0) {
    c.save();
    if (k == 5) {
      // Compose moves the pixel ball against the real screen edges.
      if (shot === 0) {
        win(-92, 133, 184, "Incoming snowball");
        rect(-80, 165, 156, 18, "#888888");
        for (let i = 0; i < 16 * cl(t / 3.42); i++)
          rect(-78 + i * 9.5, 167, 7, 14, "#000080");
      }
      const pos = { x: 115, y: -194 };
      if (shot > 0) {
        let q = 1 - (1 - shot) ** 2,
          X = pos.x * (1 - q),
          Y = pos.y * (1 - q),
          R = 18 + 46 * shot + 225 * shot ** 3;
        glow(pos.x, pos.y, 95 * (1 - shot) + 1, "#67faff");
        for (let i = 0; i < 24; i++) {
          let b = i * 2.4;
          rect(
            pos.x + shot * 170 * cos(b),
            pos.y + shot * 170 * sin(b),
            6,
            6,
            i % 2 ? ice : "#53f3ff",
          );
        }
        glow(X, Y, R * 1.45, "#89dcff");
        snow(X, Y, R, shot);
      }
    } else {
      let z = (0.26 + 0.74 * enter) * (1 - 0.22 * sin(shot * PI));
      c.translate(
        [65, -40, -82, 0, 0][k] * (1 - enter),
        [154, -110, 68, 0, 80][k] * (1 - enter),
      );
      if (k != 3) c.scale(z, z);
      c.globalAlpha = enter;
      [ocean, hacker, mint, rain, lcars][k]();
    }
    c.restore();
    if (k != 5) {
      if (k != 3)
        for (let i = 0; i < 48; i++) {
          let h = (rnd(i) + t * 0.82) % 1,
            b = i * 2.4 + t * 0.63,
            R = shot ? 30 + shot * 310 * rnd(i) : 18 + h * 160;
          c.globalAlpha = charge * h * (1 - h) * 4;
          bit(R * cos(b), R * sin(b), 2 + 4 * rnd(i + 4), i);
        }
      c.globalAlpha = 1;
      if (k != 3 && charge > 0.7) {
        let r = cl((charge - 0.7) / 0.3);
        glow(0, 0, 60 * r + 1, ice);
        snow(0, 0, 22 * r, 0);
      }
      if (shot) {
        let r = (k == 3 ? 34 : 22) + 37 * shot + 244 * shot ** 3;
        if (k != 3) arc(32 + shot * 240, 0, T, a, 4 * (1 - shot));
        glow(0, 0, r * 1.7, a);
        snow(0, 0, r, shot * 0.8);
      }
    }
  } else {
    let v = 1 - (1 - cl(d * 3.5)) ** 4;
    if (k == 5) {
      for (let i = 0; i <= Math.min(6, d * 12); i++) {
        let x = -139 + i * 13,
          y = -105 + i * 21;
        win(x, y, 202, "Snowball.exe");
        dot(x + 23, y + 48, 12, "#c92c32");
        label("×", x + 17, y + 54, 19, ice);
        label("Direct hit!", x + 45, y + 54, 16, "#000080");
      }
    } else {
      if (k == 3)
        for (let i = 0; i < 16; i++) {
          let x = i * 13 - 98,
            h = 65 + rnd(i) * d * 90;
          rect(x, 0, 9, h, "#c7dfea", 5);
          dot(x + 4, h, 5, ice);
        }
      if (k == 4)
        for (let i = 0; i < 16; i++)
          arc(133 * v, (i * T) / 16, 0.31, palette[i % 4], 9);

      c.scale(0.2 + 0.8 * v, 0.2 + 0.8 * v);

      if (k == 1) label("> HIT_", -36, 7, 21, "#007453");
      if (k == 2)
        for (let i = 0; i < 9; i++) {
          c.rotate(T / 9);
          line(15, 0, 50, 12, "#cf2846", 3);
          line(50, 12, 89, -6, "#cf2846", 5);
        }
      if (k == 0)
        for (let i = 0; i < 32; i++)
          bit(rnd(i) * 130 - 65, rnd(i + 30) * 130 - 65, 6, i);
    }
  }
  c.restore();
}
