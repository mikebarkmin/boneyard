// cell.frag - grid cells that feel alive: good cells glow, bad cells seethe.
//
//   kind   0 normal, 1 bonus, 2 double pip, 3 gold, 4 echo, 5 dice, 6 wall, 7 curse, 8 minus,
//          9 cracked (an open grave), 10 fog (same order as CellType.java, fog last)
//   hot    0..1, the cell is a place where the selected stone can go
//   pulse  0..1, flashes when the cell is scored
//   seed   a different random phase per cell, so cells do not pulse in sync
uniform int kind;
uniform float hot;
uniform float pulse;
uniform float seed;

float hash(vec2 p) {
  return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  vec2 u = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

void main() {
  float t = time + seed * 6.28;
  vec2 p = uv;
  if (kind == 7) {             // curse: an oily ripple bends the picture
    p += vec2(sin(uv.y * 14.0 + t * 2.0), cos(uv.x * 12.0 + t * 1.6)) * 0.012;
  }
  vec4 c = texture(costume, p);
  vec3 rgb = c.rgb;
  float r = length(uv - 0.5);

  if (kind == 1) {             // bonus: breathing glow
    rgb += (0.08 + 0.06 * sin(t * 2.0)) * vec3(1.0, 0.85, 0.4);
  } else if (kind == 3) {      // a wisp (souls): it flickers like a will-o'-the-wisp
    rgb += step(0.6, sin(t * 5.0) * sin(t * 1.3)) * 0.25 * vec3(0.6, 1.0, 0.7) * c.a;
  } else if (kind == 4) {      // echo: rings run outwards
    float ring = smoothstep(0.03, 0.0, abs(fract(r * 3.0 - t * 0.8) - 0.5) - 0.18);
    rgb += ring * 0.25 * vec3(0.5, 0.95, 1.0) * c.a;
  } else if (kind == 5) {      // dice: the colour keeps shifting
    rgb = mix(rgb, rgb.gbr, 0.25 + 0.25 * sin(t * 1.5));
  } else if (kind == 7) {      // curse: dark pulse
    rgb *= 0.85 + 0.15 * sin(t * 3.0);
    rgb += vec3(0.15, 0.0, 0.2) * noise(uv * 6.0 + t);
  } else if (kind == 8) {      // minus: slow red heartbeat
    rgb += vec3(0.25, 0.0, 0.02) * pow(max(0.0, sin(t * 2.2)), 6.0);
  } else if (kind == 9) {      // open grave: its rim glows like embers
    float cracks = step(0.6, c.r) * step(c.b, 0.4);
    rgb += cracks * (0.25 + 0.25 * sin(t * 4.0)) * vec3(1.0, 0.5, 0.1);
  } else if (kind == 10) {     // fog: drifting mist
    float m = noise(uv * 4.0 + vec2(t * 0.25, t * 0.1));
    rgb = mix(rgb, vec3(0.85, 0.88, 0.95), m * 0.35);
  }

  // places the selected stone can go: a warm outline pulse
  float edge = smoothstep(0.36, 0.48, max(abs(uv.x - 0.5), abs(uv.y - 0.5)));
  rgb += hot * (0.18 + 0.12 * sin(time * 5.0)) * vec3(1.0, 0.85, 0.45);
  float a = max(c.a, hot * edge * 0.85);
  rgb += pulse * vec3(0.6, 0.5, 0.2);
  color = vec4(rgb, a);
}
