const colors = [
  "#98eaff",
  "#acbaff",
  "#ff854d",
  "#ffd362",
  "#e5a2ff",
  "#65fadc",
  "#ffcb59",
  "#ff6461",
];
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
  function star(x, y, r, f) {
    c.save();
    c.translate(x, y);
    c.scale(r, r);
    path("M0 -1 L.21 -.2 L.8 0 L.21 .2 L0 1 L-.21 .2 L-.8 0 L-.21 -.2 Z", f);
    c.restore();
  }
  function ease(q) {
    q = cl(q);
    return q * q * (3 - 2 * q);
  }
  const q = ease((t - 1) / 2.15),
    fire = cl((t - 3.22) / 0.58),
    enter = ease(t / 0.88),
    gold = "#ffcc54",
    ink = "#281632",
    mint = "#1bbf91";
  let X = 0,
    Y = 0,
    R = 18;
  function night() {
    c.translate(0, 0);
    c.rotate(0.095 * sin(19 * t) * q * (1 - fire));
    dot(0, -13, 119, grad(-130, 100, "#245a95", "#122c5b", "#92dcf7"));
    c.save();
    c.beginPath();
    c.arc(0, -13, 116, 0, T);
    c.clip();
    dot(46, -77, 19, "#ffefa9");
    glow(46, -77, 42, "#ffefa966");
    path(
      "M-130 0L-72 -65L-44 -33L-20 -58L60 5L92 -32L128 8V90H-130Z",
      "#4775a4",
    );
    oval(0, 87, 156, 65, "#cedfff");
    for (let i of [-1, 1])
      for (let j = 0; j < 3; j++) {
        c.save();
        c.translate(i * (67 + j * 16), 33 + j * 6);
        c.scale(0.8, j % 2 ? 0.7 : 1);
        path(
          "M0 -90L-17 -52H-9L-23 -25H-13L-28 0H28L13 -25H23L9 -52H17Z",
          "#0d4752",
        );
        path("M0 -90L-17 -52L0 -64L17 -52Z", ice);
        c.restore();
      }
    for (let j of [-1, 1, 0]) {
      c.save();
      c.translate(j * 49, 42 + Math.abs(j) * 10);
      c.scale(j ? 0.76 : 1, j ? 0.76 : 1.2);
      rect(-23, -41, 46, 43, j ? "#af4851" : "#694171");
      path("M-31 -39L0 -71L31 -39Z", ice);
      path("M-23 -40L0 -61L23 -40Z", "#9a5366");
      for (let x of [-15, 15]) {
        rect(x - 4, -30, 8, 12, gold);
        glow(x, -24, 15, "#ffbb5855");
      }
      rect(-6, -21, 12, 23, "#472945", 3);
      dot(0, -48, 4, gold);
      c.restore();
    }
    oval(4, 86, 122, 33, ice);
    for (let i = 0; i < 100; i++) {
      let b = i * 2.4 + t * q * 4,
        h = 110 * rnd(i);
      dot(h * cos(b), h * sin(b) - 13, 1 + 2 * rnd(i + 9), ice);
    }
    c.restore();
    c.save();
    c.translate(0, -13);
    arc(117, 0, T, "#d6fcff", 3);
    arc(107, 3.48, 0.78, "#ffffffaa", 7);
    arc(109, 0.08, 0.57, "#ffffff99", 3);
    c.restore();
    rect(-89, 77, 178, 39, grad(77, 116, "#efbb73", "#7a3042", "#32162b"), 10);
    rect(-97, 110, 194, 9, gold, 4);
    for (let i = -3; i <= 3; i++) star(i * 22, 95, 7, gold);
    if (t > 2.77)
      for (let i = 0; i < 7; i++) {
        c.rotate(T / 7);
        let h = cl((t - 2.77) * 3) * 107;
        line(0, 0, h * 0.52, 10, ice, 2);
        line(h * 0.52, 10, h, -6, ice, 1.4);
      }
  }
  function moon() {
    let b = 2.1 + Math.min(t, 3.22) * 2.4 + q * 3.1,
      h = 112 - 72 * q;
    X = h * cos(b);
    Y = h * sin(b);
    for (let i = 0; i < 88; i++) {
      let w = i * 2.4 + t * 0.32,
        H = (65 + rnd(i) * 180) * (1 - q * 0.91);
      star(
        H * cos(w) + X * q,
        H * sin(w) + Y * q,
        1 + 4 * rnd(i + 7),
        i % 3 ? ice : gold,
      );
    }
    c.save();
    c.rotate(-0.35 + 0.18 * sin(t * 2));
    glow(-36, 0, 147, "#7294ff77");
    path(
      "M41 -99 A107 107 0 1 0 83 67 C-34 95 -77 -43 41 -99",
      grad(-103, 106, "#fffbd2", "#ffe395", "#d38750"),
    );
    for (let [x, y, r] of [
      [-60, 26, 12],
      [-64, -15, 6],
      [-31, 69, 8],
    ])
      dot(x, y, r, "#ad692e44");
    c.restore();
    for (let i = 0; i < 54; i++) {
      let w = b - i * 0.023;
      dot(h * cos(w), h * sin(w), 5 - i * 0.09, "#e8faff88");
    }
    glow(X, Y, 45, "#bfe7ff");
    snow(X, Y, 6 + q * 14);
  }
  function volcano() {
    glow(0, -30, 190, "#ff6d3366");
    dot(44, -35, 84, grad(-120, 38, "#ffe483", "#ff6141"));
    for (let j = 0; j < 5; j++) rect(-50, -45 + j * 15, 190, 2 + j, "#932e40");
    path("M-160 77L-111 29L-45 78L58 46L101 9L160 67V153H-160Z", "#692744");
    for (let i = 0; i < 45; i++) {
      let v = (t * 0.54 + rnd(i)) % 1;
      dot((rnd(i + 5) - 0.5) * v * 178, -10 - v * 147, 6 + v * 26, "#54233d77");
    }
    path("M-178 136L-65 37L-31 -8H31L71 48L175 136Z", "#2c1e39");
    path(
      "M-31 -8H31L60 34L25 10L66 96L3 28L-19 62L-11 16L-72 73Z",
      grad(-8, 87, "#ffda55", "#ff4923", "#942332"),
    );
    oval(0, -7, 33, 9, gold);
    glow(0, -8, 30 + q * 66, "#ff6d17");
    for (let i = 0; i < 88; i++) {
      let v = (rnd(i) + t * 0.8) % 1;
      dot(
        (rnd(i + 50) - 0.5) * v * 212,
        -8 - (40 + q * 107) * sin(v * PI) + v * 50,
        1 + 3 * rnd(i + 3),
        i % 2 ? gold : a,
      );
    }
    Y = -10;
  }
  function sun() {
    let inhale = ease((t - 1.7) / 1.32),
      sneeze = ease((t - 3) / 0.22),
      puff = inhale - sneeze;
    Y = 98 * (1 - enter) - 22 * puff + 17 * sneeze;
    c.translate(0, Y);
    c.scale(1 + puff * 0.12, 1 - puff * 0.08);
    glow(0, 0, 150, "#ff912966");
    for (let i = 0; i < 16; i++) {
      c.rotate(T / 16);
      let h = 102 + 16 * sin(t * 4 + i) + puff * 18;
      line(0, 70, 0, h, gold, 9);
    }
    dot(0, 0, 77, grad(-77, 77, "#fff08c", "#ffb737", "#ff8133"));
    for (let j of [-1, 1]) {
      oval(j * 48, 12, 15, 9, "#fa695b");
      if (inhale > 0.48) {
        line(j * 40, -25, j * 20, -16, ink, 5);
        line(j * 20, -16, j * 40, -9, ink, 5);
      } else {
        oval(j * 31, -16, 6, 11, ink);
        dot(j * 31 - 2, -19, 2, ice);
      }
    }
    oval(0, 24, 9 + 14 * puff + 12 * sneeze, 7 + 20 * inhale, ink);
    oval(0, 29 + 13 * inhale, 6 + 9 * inhale, 5, "#ef6578");
    for (let j of [-1, 1])
      for (let i = 0; i < 4; i++)
        dot(j * (88 + i * 22), 76 + 9 * sin(i * 4), 24 + i * 3, "#ffedcd");
    Y += 24;
  }
  function butterfly() {
    for (let i = 0; i < 80; i++) {
      let b = i * 2.4 + t * 0.62,
        h = 50 + 154 * rnd(i);
      star(h * cos(b), h * sin(b), 1 + 5 * rnd(i + 4), i % 3 ? a : ice);
    }
    for (let j = 0; j < 6; j++)
      glow(90 * sin(j * 18 + t), 70 * cos(j + t), 107, "#b65aff44");
    Y = 14 * sin(t * 4) * (1 - q);
    c.translate(0, Y);
    let flap = 0.18 + 0.82 * Math.abs(cos((3.22 - t) * (5 + 6 * q)));
    for (let j of [-1, 1]) {
      c.save();
      c.scale(j * flap, 1);
      path(
        "M0 1C20 -81 151 -136 128 -56Q119 -4 65 12C124 59 62 135 24 84Q4 60 0 1",
        grad(-94, 96, "#ffc1f9", "#9f63f8", "#472692", "#e97ccc"),
      );
      for (let i = 0; i < 6; i++) {
        line(4, 4, 111 - i * 12, -64 + i * 7, "#42166277", 2);
        line(5, 8, 32 + i * 7, 76 - i * 8, "#52197677", 2);
      }
      for (let [x, y, r] of [
        [87, -47, 21],
        [50, 48, 16],
      ]) {
        dot(x, y, r, ink);
        dot(x, y, r * 0.74, "#54c8f4");
        dot(x, y, r * 0.46, "#45248f");
        star(x, y, r * 0.43, ice);
      }
      for (let i = 0; i < 7; i++) dot(121 - i * 9, -65 + i * 12, 3, ice);
      c.restore();
      line(0, -20, j * 19, -50, ink, 3);
      dot(j * 19, -50, 4, gold);
    }
    oval(0, 4, 9, 41, ink);
    glow(0, 0, 48, a);
    for (let i = 0; i < 40; i++) {
      let b = i * 2.4 + t * 3,
        h = (1 - q) * 80 + 14;
      star(h * cos(b), h * sin(b), 4, ice);
    }
  }
  function palm() {
    dot(-69, -66, 49, "#ffce75");
    glow(-69, -66, 87, "#ffdc7d66");
    rect(-160, 36, 320, 128, grad(36, 164, "#1daeb5", "#0a5068", "#0c304b"));
    for (let i = 0; i < 32; i++)
      rect(
        rnd(i) * 300 - 160 + sin(t * 3 + i) * 8,
        42 + 100 * rnd(i + 3),
        15 + 24 * rnd(i + 5),
        2,
        "#b9f6ecaa",
      );
    oval(0, 136, 146, 29, "#ffe199");
    oval(10, 145, 139, 20, "#dfac63");
    let bend = ease((t - 0.91) / 2.02) - ease((t - 2.93) / 0.29);
    X = 24 - 114 * bend;
    Y = -58 + 73 * bend;
    for (let i = 0; i <= 28; i++) {
      let v = i / 28;
      let x = 35 + (X - 35) * v * v + 28 * sin(v * PI),
        y = 121 + (Y - 121) * v;
      dot(x, y, 13 - 6 * v, "#7b432c");
      oval(x, y - 2, 12 - 6 * v, 5, "#ce8d47");
    }
    c.save();
    c.translate(X, Y);
    c.rotate(-0.7 * bend);
    for (let j = 0; j < 7; j++) {
      c.save();
      c.rotate(-2.89 + j * 0.74);
      path("M0 0 Q47 -53 110 3 Q62 -7 0 0", j % 2 ? "#23c896" : "#0e906d");
      line(0, 0, 61, -13, "#8bec8a", 2);
      c.restore();
    }
    dot(20, 10, 13, "#69432b");
    dot(-16, 11, 12, "#a56737");
    c.restore();
    Y += 25;
    dot(X, Y, 23, "#78432d");
    dot(X - 8, Y + 6, 3, ink);
    dot(X + 4, Y + 10, 3, ink);
    for (let i = -3; i <= 3; i++) snow(X + i * 6, Y - 11 + i * i * 0.8, 9);
  }
  function clockwork() {
    const brass = grad(-108, 91, "#fff2af", "#ffbd37", "#995218", "#ffdc73");
    c.rotate(0.077 * q * sin(t * 48));
    for (let j of [-1, 1]) {
      line(j * 41, 66, j * 65, 107, gold, 14);
      line(j * 42, -53, j * 70, -89, gold, 7);
      c.save();
      c.translate(j * 68, -79);
      c.rotate(j * 0.63 + q * 0.24 * sin(t * 48));
      dot(0, -35, 7, gold);
      path("M-41 1 A41 36 0 0 1 41 1Z", brass);
      rect(-44, -4, 88, 9, ink, 4);
      c.restore();
      if (q > 0.4) {
        c.save();
        c.translate(j * 72, -79);
        c.rotate(j > 0 ? 0 : PI);
        arc(52, -0.6, 1.2, a, 3);
        arc(63, -0.45, 0.9, ice, 2);
        c.restore();
      }
    }
    line(0, -75, 17 * sin(t * 47) * q, -115, gold, 6);
    dot(17 * sin(t * 47) * q, -115, 10, ink);
    dot(0, 0, 94, brass);
    dot(0, 0, 81, ink);
    dot(0, 0, 76, "#fff3cd");
    for (let i = 0; i < 60; i++) {
      c.rotate(T / 60);
      line(0, -70, 0, i % 5 ? -66 : -59, ink, i % 5 ? 1 : 4);
    }
    c.save();
    c.rotate(q * PI * 2);
    line(0, 0, 0, -54, ink, 5);
    c.restore();
    line(0, 0, -24, 32, ink, 8);
    dot(0, 0, 8, "#af2926");
    let h = 54 * ease((t - 2.85) / 0.37);
    dot(0, 0, h, ink);
    if (h > 2) arc(h, 0, T, gold, 4);
  }
  function plunger() {
    let press = ease((t - 1.73) / 0.34);
    rect(-110, -93 + press * 64, 13, 112, "#bbc2d4");
    rect(
      -146,
      -105 + press * 64,
      86,
      21,
      grad(-105 + press * 64, -84 + press * 64, "#ffb056", "#b23022"),
      7,
    );
    rect(-144, -22, 86, 91, "#8d2b28", 6);
    rect(-140, -17, 78, 79, grad(-17, 62, "#f76448", "#ae1b2a"), 4);
    for (let i = 0; i < 4; i++)
      dot(-133 + 64 * (i % 2), -9 + 62 * Math.floor(i / 2), 3, ink);
    path("M-99 -6L-120 25H-104L-110 52L-83 16H-100L-90 -6", gold);
    let burn = cl((t - 2.07) / 1.15);
    for (let i = 0; i <= 95; i++) {
      let v = i / 95,
        x = -61 + 132 * v,
        y = 49 + 69 * sin(v * PI) - 47 * v;
      dot(x, y, 4, v < burn ? "#351526" : "#dcad74");
      if (t >= 2.07 && i === Math.floor(burn * 95)) {
        glow(x, y, 28, "#ffbf37");
        for (let z = 0; z < 12; z++) {
          let b = z * 2.4 + t * 14;
          line(x, y, x + 22 * cos(b), y + 22 * sin(b), ice, 2);
        }
      }
    }
    c.translate(68, -15);
    c.rotate(0.17);
    for (let i = -2; i <= 2; i++) {
      let x = i * 24,
        y = Math.abs(i) * 9;
      rect(
        x - 13,
        y - 71,
        26,
        129,
        grad(y - 71, y + 58, "#ff6544", "#bd1727", "#71132d"),
        9,
      );
      oval(x, y - 65, 12, 7, "#ffab7a");
      rect(x - 9, y - 55, 3, 96, "#ff826677");
    }
    for (let y of [-32, 25]) rect(-62, y, 124, 16, ink, 3);
    rect(-33, -15, 66, 36, gold, 5);
    label("BOOM", -28, 9, 18, ink);
    X = 68;
    Y = -15;
  }
  c.lineCap = "round";
  if (d < 0) {
    c.save();
    c.globalAlpha = enter;
    c.translate(0, 75 * (1 - enter));
    c.scale(0.56 + 0.44 * enter, 0.56 + 0.44 * enter);
    [night, moon, volcano, sun, butterfly, palm, clockwork, plunger][k]();
    c.restore();
    let r = R + fire * 31 + fire ** 3 * 241,
      x = X * (1 - fire) ** 2,
      y =
        Y * (1 - fire) ** 2 -
        [0, 47, 107, 10, 20, 70, 0, 46][k] * sin(PI * fire);
    if (fire > 0) {
      for (let i = 0; i < 61; i++) {
        let b = i * 2.4,
          h = fire * (78 + 220 * rnd(i)),
          xx = X + h * cos(b),
          yy = Y + h * sin(b);
        if (k == 2 || k == 7)
          line(xx, yy, xx + 22 * cos(b), yy + 22 * sin(b), i % 2 ? gold : a, 4);
        else if (k == 0) {
          c.save();
          c.translate(xx, yy);
          c.rotate(b + t * 5);
          path("M-6 -9L7 0L0 14Z", "#d4faffbb");
          c.restore();
        } else star(xx, yy, 3 + 9 * rnd(i + 2), i % 3 ? a : ice);
      }
      glow(x, y, r * 1.65, a);
      snow(x, y, r, fire * 1.5);
    } else if (k != 1 && k != 5 && t > 3.04) {
      snow(X, Y, R * ease((t - 3.04) / 0.18));
    }
  } else {
    let v = 1 - (1 - cl(d * 3.7)) ** 4;
    c.scale(0.15 + 0.85 * v, 0.15 + 0.85 * v);

    c.globalAlpha = 0.7;
    if (k === 6) {
      arc(60, 0, T, "#bb7922", 4);
      line(0, 0, 0, -44, ink, 5);
      line(0, 0, -25, 19, ink, 5);
    } else if (k === 7) label("POW!", -52, 14, 40, "#cf192b");
    else if (k === 3) {
      for (let j of [-1, 1]) dot(j * 27, -15, 6, "#ed9036");
      arc(36, 0.3, 2.54, "#ed9036", 5);
    } else
      for (let i = 0; i < 15; i++)
        star(
          69 * cos(i * 2.4),
          60 * sin(i * 2.4),
          5 + (i % 3) * 3,
          ["#4697bc", "#6669c8", "#ff6731", gold, "#b054ca", "#199d87"][k],
        );
  }
  c.restore();
}
