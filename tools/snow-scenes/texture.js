const { sin, cos, PI } = Math,
  T = PI * 2,
  rnd = (i) => Math.abs(sin(i * 434.7 + 9) * 3177) % 1,
  cl = (x) => Math.max(0, Math.min(1, x));

const texture = document.createElement("canvas");
texture.width = texture.height = 460;
{
  let p = texture.getContext("2d");
  p.translate(230, 230);
  function grain(x, y, r, f) {
    p.fillStyle = f;
    p.beginPath();
    p.arc(x, y, r, 0, T);
    p.fill();
  }
  function shade(x, y) {
    let z = cl(0.48 + (x + y) / 600);
    return z < 0.47 ? "#fbfeff" : z < 0.68 ? "#e2eff8" : "#b6cfe5";
  }
  for (let i = 0; i < 650; i++) {
    let b = i * 2.4,
      R = 182 + rnd(i) * 16,
      x = R * cos(b),
      y = R * sin(b);
    grain(x, y, 2 + 12 * rnd(i + 10), shade(x, y));
  }
  let g = p.createRadialGradient(-72, -91, 8, -30, -35, 246);
  ["#ffffff", "#f8fcff", "#e0edf7", "#aac6df", "#7698bc"].forEach((f, i) =>
    g.addColorStop([0, 0.39, 0.66, 0.89, 1][i], f),
  );
  grain(0, 0, 192, g);
  for (let i = 0; i < 11500; i++) {
    let b = i * 2.4,
      R = 197 * Math.sqrt(rnd(i)),
      x = R * cos(b),
      y = R * sin(b),
      r = 0.5 + 5 * rnd(i + 11) ** 4;
    grain(x + 1, y + 2, r, "#54779822");
    grain(x, y, r, i % 3 ? "#ffffff77" : "#ffffff33");
  }
}
