// room.frag - the place behind the board: a pixel-art scene (or plain felt), a lamp, weather.
//
// Scratch for Java adds the header (costume, resolution, time, uv, color). Uniforms of our own:
//   useArt     1 = show the scene picture (costume, 320 x 180), 0 = draw procedural felt
//   weather    what drifts through the room (BoardStyle.WEATHER_*): 0 none, 1 mist, 2 dust,
//              3 snow, 4 embers, 5 light rays, 6 glints, 7 smoke, 8 royal fog, 9 falling rubble
//   roomTint   colour the room shifts to (a boss colour), rgb 0..1
//   tintAmount how strongly the tint is applied, 0..1
//   lampPos    centre of the light pool in uv (0..1, top left is 0,0)
//   pulse      a short flash of light when something good happens, 0..1
//   quality    0 low, 1 medium, 2 high: medium and high draw the weather
//
// Everything is computed per ART pixel (320 x 180, each 2 x 2 stage pixels), and light comes in
// a few hard steps, so the shader looks like the pixel art it lights.
uniform float useArt;
uniform int weather;
uniform vec4 roomTint;
uniform float tintAmount;
uniform vec2 lampPos;
uniform float pulse;
uniform float quality;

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

float fbm(vec2 p) {
  float v = 0.0;
  float a = 0.5;
  for (int i = 0; i < 4; i++) {
    v += a * noise(p);
    p *= 2.03;
    a *= 0.5;
  }
  return v;
}

/** Rounds to a few hard steps: pixel art has no soft gradients. */
float steps(float v, float n) {
  return floor(v * n + 0.5) / n;
}

/**
 * 1 where a particle is: the room is cut into boxes of `size` art pixels, a `density` share of
 * them hold one particle, and everything moves with `vel` (art pixels per second).
 */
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

/** 0..1 drifting fog, in steps. */
float mist(vec2 p, vec2 drift, float scale) {
  float m = fbm(p / scale + drift * time);
  return steps(smoothstep(0.45, 0.85, m), 3.0);
}

vec3 weatherOver(vec3 c, vec2 p, float light) {
  float low = smoothstep(60.0, 180.0, p.y);   // 0 at the top, 1 at the bottom of the room
  if (weather == 1) {          // mist creeping over the graves, fireflies
    c = mix(c, vec3(0.55, 0.70, 0.66), mist(p, vec2(0.05, 0.0), 40.0) * 0.22 * (0.4 + low));
    float fly = particles(p + vec2(sin(time * 0.8 + p.y * 0.05) * 3.0, 0.0), vec2(2.0, -3.0), 22.0, 0.25, 1.0);
    c += fly * step(0.5, sin(time * 3.0 + p.x)) * vec3(0.7, 0.9, 0.4);
  } else if (weather == 2) {   // dust in the lamp light
    c += particles(p, vec2(3.0, 2.0), 14.0, 0.35, 2.0) * light * vec3(0.55, 0.48, 0.36);
  } else if (weather == 3) {   // snow, two layers
    vec2 sway = vec2(sin(time * 0.6 + p.y * 0.03) * 4.0, 0.0);
    c = mix(c, vec3(0.95, 0.97, 1.0), particles(p + sway, vec2(4.0, 18.0), 12.0, 0.45, 3.0));
    c = mix(c, vec3(0.70, 0.82, 0.95), particles(p - sway, vec2(2.0, 9.0), 9.0, 0.35, 4.0) * 0.8);
  } else if (weather == 4) {   // embers rising from the sand
    float e = particles(p + vec2(sin(time + p.y * 0.1) * 2.0, 0.0), vec2(1.0, -14.0), 16.0, 0.3, 5.0);
    c = mix(c, mix(vec3(1.0, 0.85, 0.4), vec3(0.95, 0.3, 0.2), hash(floor(p / 4.0))), e * (0.4 + 0.6 * low));
  } else if (weather == 5) {   // cold light falling through tall windows
    float band = step(0.82, fract((p.x - p.y * 0.6) / 70.0 + time * 0.01));
    c += band * (1.0 - low) * 0.07 * vec3(0.85, 0.92, 1.0);
    c += particles(p, vec2(1.0, 2.0), 18.0, 0.25, 6.0) * band * vec3(0.4);
  } else if (weather == 6) {   // glints twinkling on gold or glass
    float g = step(0.996, hash(floor(p))) * step(0.92, sin(time * 2.5 + hash(floor(p) + 1.0) * 6.28));
    c += g * mix(vec3(1.0, 0.9, 0.5), vec3(0.8, 0.85, 1.0), roomTint.b) * 0.9;
  } else if (weather == 7) {   // smoke curling up under the lamp
    c = mix(c, vec3(0.50, 0.55, 0.50), mist(p, vec2(0.02, 0.06), 30.0) * 0.18 * light);
  } else if (weather == 8) {   // royal purple fog with sparks
    c = mix(c, vec3(0.45, 0.25, 0.60), mist(p, vec2(-0.04, 0.01), 36.0) * 0.28 * (0.3 + low));
    c += particles(p, vec2(0.0, -6.0), 20.0, 0.2, 8.0) * vec3(0.7, 0.4, 1.0);
  } else if (weather == 9) {   // rubble and dust falling from the ceiling
    c = mix(c, vec3(0.30, 0.25, 0.20), particles(p, vec2(0.0, 40.0), 24.0, 0.15, 9.0));
    c += particles(p, vec2(2.0, 6.0), 12.0, 0.3, 10.0) * light * vec3(0.4, 0.35, 0.3);
  }
  return c;
}

void main() {
  vec2 p = floor(uv * ART);            // the art pixel
  vec2 q = (p + 0.5) / ART;            // its centre in uv
  vec2 aspect = vec2(resolution.x / resolution.y, 1.0);
  vec3 base;
  if (useArt > 0.5) {
    base = texture(costume, q).rgb;
  } else {
    // woven felt: fine noise plus a slow cloudy variation
    float fibre = hash(p) * 0.05;
    float cloud = steps(fbm(q * aspect * 3.0), 6.0) * 0.12;
    base = vec3(0.06, 0.23, 0.20) + fibre + cloud * vec3(0.3, 0.6, 0.5);
  }
  // the lamp: a pool of warm light in a few steps, breathing very slowly
  float d = length((q - lampPos) * aspect);
  float breathe = 0.96 + 0.04 * sin(time * 0.7);
  float light = steps(smoothstep(1.15, 0.0, d) * breathe, 6.0);
  vec3 warm = vec3(1.08, 0.98, 0.84);
  float dark = useArt > 0.5 ? 0.55 : 0.38;    // a scene is darker already
  vec3 c = base * mix(dark, 1.1, light) * mix(vec3(1.0), warm, light * 0.5);
  if (quality > 0.5) {
    c = weatherOver(c, p, light);
  }
  // boss rooms shift towards the boss colour and get darker at the edges
  c = mix(c, c * roomTint.rgb * 1.5, tintAmount * 0.5);
  float vignette = steps(smoothstep(1.25, 0.35, length((q - 0.5) * aspect * vec2(0.9, 1.1))), 5.0);
  c *= mix(0.5, 1.0, vignette);
  c += pulse * 0.12 * warm * light;
  color = vec4(c, 1.0);
}
