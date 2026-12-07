// post.frag - a stage shader over the whole board: shockwave, colour split, flash, and the aura of
// the boss relic the player carries.
//
//   shockCenter  where the shockwave starts, in uv
//   shock        0..1 the shockwave's progress (0 = none)
//   aberration   0..1 strength of the red/blue colour split (big Mult hits)
//   flash        0..1 a white flash (crossing the score line)
//   relicTint    the colour of the boss the relic came from, rgb 0..1
//   relicAura    0..1 how strongly the aura shows (0 = no relic)
//   relicMotif   what drifts along the edges, the boss's weather (BoardStyle.WEATHER_*)
//
// The aura is drawn per ART pixel (320 x 180) in hard steps, like the room shader, so it looks
// like part of the pixel art: a glow that breathes along the screen's edges and the boss's own
// weather drifting through that glow (snow, embers, glints, rubble ...).
uniform vec2 shockCenter;
uniform float shock;
uniform float aberration;
uniform float flash;
uniform vec4 relicTint;
uniform float relicAura;
uniform int relicMotif;

const vec2 ART = vec2(320.0, 180.0);

float hash(vec2 p) {
  return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
  vec2 i = floor(p);
  vec2 f = fract(p);
  vec2 u = f * f * (3.0 - 2.0 * f);
  return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float steps(float v, float n) {
  return floor(v * n + 0.5) / n;
}

/** 1 where a particle is (see room.frag): boxes of `size` art pixels, moving with `vel`. */
float particles(vec2 p, vec2 vel, float size, float density, float seed) {
  vec2 q = p - vel * time;
  vec2 id = floor(q / size);
  if (hash(id + seed) > density) {
    return 0.0;
  }
  vec2 at = floor(vec2(hash(id + seed + 3.1), hash(id + seed + 7.7)) * (size - 1.0));
  vec2 f = floor(q - id * size);
  return all(equal(f, at)) ? 1.0 : 0.0;
}

/** The relic's aura over the colour c at art pixel p. */
vec3 aura(vec3 c, vec2 p) {
  // how close to the edge: 1 at the edge, 0 from 34 art pixels in; wavering a little
  float edge = min(min(p.x, ART.x - 1.0 - p.x), min(p.y, ART.y - 1.0 - p.y));
  edge += (noise(p * 0.08 + vec2(time * 0.3, 0.0)) - 0.5) * 8.0;
  float band = steps(clamp(1.0 - edge / 34.0, 0.0, 1.0), 4.0);
  if (band <= 0.0) {
    return c;
  }
  float breathe = 0.75 + 0.25 * sin(time * 1.4);
  vec3 tint = relicTint.rgb;
  c = mix(c, c * 0.6 + tint * 0.5, band * band * 0.55 * relicAura);
  c += tint * band * breathe * 0.12 * relicAura;
  // the boss's weather, only inside the glow
  float m = 0.0;
  vec3 mc = tint;
  if (relicMotif == 3) {                       // snow
    m = particles(p + vec2(sin(time * 0.6 + p.y * 0.03) * 4.0, 0.0), vec2(4.0, 16.0), 9.0, 0.45, 3.0);
    mc = vec3(0.95, 0.97, 1.0);
  } else if (relicMotif == 4) {                // embers rising
    m = particles(p + vec2(sin(time + p.y * 0.1) * 2.0, 0.0), vec2(1.0, -14.0), 10.0, 0.35, 5.0);
    mc = mix(vec3(1.0, 0.85, 0.4), vec3(0.95, 0.3, 0.2), hash(floor(p / 4.0)));
  } else if (relicMotif == 6 || relicMotif == 5) {   // glints, light
    m = step(0.95, hash(floor(p))) * step(0.6, sin(time * 2.5 + hash(floor(p) + 1.0) * 6.28));
    mc = mix(vec3(1.0, 0.9, 0.5), tint, 0.4) + 0.3;
  } else if (relicMotif == 8) {                // royal sparks
    m = particles(p, vec2(0.0, -6.0), 11.0, 0.3, 8.0);
    mc = vec3(0.8, 0.5, 1.0);
  } else if (relicMotif == 9 || relicMotif == 2) {   // rubble, dust
    m = particles(p, vec2(1.0, relicMotif == 9 ? 24.0 : 5.0), 10.0, 0.3, 9.0);
    mc = tint * 0.9;
  } else {                                     // mist, smoke: slow wisps of the colour
    m = particles(p + vec2(sin(time * 0.7 + p.y * 0.05) * 3.0, 0.0), vec2(2.0, -4.0), 12.0, 0.3, 1.0);
  }
  c = mix(c, mc, m * band * relicAura);
  return c;
}

void main() {
  vec2 aspect = vec2(resolution.x / resolution.y, 1.0);
  vec2 p = uv;
  if (shock > 0.0 && shock < 1.0) {
    vec2 d = (uv - shockCenter) * aspect;
    float dist = length(d);
    float radius = shock * 1.4;
    float ring = smoothstep(0.09, 0.0, abs(dist - radius));
    p -= normalize(d + 1e-5) / aspect * ring * 0.025 * (1.0 - shock);
  }
  vec4 c;
  if (aberration > 0.001) {
    vec2 off = (uv - 0.5) * aberration * 0.012;
    c = vec4(texture(costume, p + off).r, texture(costume, p).g, texture(costume, p - off).b, texture(costume, p).a);
  } else {
    c = texture(costume, p);
  }
  if (relicAura > 0.001) {
    c.rgb = aura(c.rgb, floor(uv * ART));
  }
  c.rgb += flash * 0.35;
  color = c;
}
