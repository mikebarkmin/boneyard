// soulfire.frag - ghostly flames around the points x Mult chips, when a play is big.
//
// The costume is an empty 112 x 72 canvas; the shader paints pixel-art flames on it, in steps
// of whole art pixels and with a stepped clock, so they flicker like hand-drawn frames.
//
//   heat   0 nothing … 1 the play beats the score line on its own … 3 and more: roaring
uniform float heat;

const vec2 SIZE = vec2(112.0, 72.0);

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
  if (heat <= 0.001) {
    color = vec4(0.0);
    return;
  }
  vec2 px = floor(uv * SIZE);
  float x = (px.x + 0.5) / SIZE.x;
  float h = 1.0 - (px.y + 0.5) / SIZE.y;            // 0 at the bottom
  float t = floor(time * 12.0) / 12.0;
  float n = noise(vec2(x * 9.0, h * 5.0 - t * 3.2)) * 0.6
          + noise(vec2(x * 19.0 + 3.0, h * 11.0 - t * 5.5)) * 0.4;
  // the flames stand on the chip row, as wide as the chips, and grow taller with the heat
  float width = 1.0 - smoothstep(0.36, 0.5, abs(x - 0.5));
  float tall = 0.3 + 0.32 * clamp(heat, 0.0, 1.6) / 1.6;   // up to the score, not over it
  float f = width * (1.0 - h / tall) + (n - 0.5) * 0.9;
  f *= smoothstep(0.0, 0.12, h + 0.06);
  vec3 dark = vec3(0.114, 0.353, 0.298);    // the palette's teals, then bone white
  vec3 mid = vec3(0.275, 0.635, 0.478);
  vec3 light = vec3(0.561, 0.820, 0.620);
  vec3 core = vec3(1.0, 0.965, 0.878);
  // a hotter fire turns from soul green to pale blue
  float blue = clamp(heat - 1.5, 0.0, 1.0);
  dark = mix(dark, vec3(0.110, 0.165, 0.361), blue);
  mid = mix(mid, vec3(0.290, 0.565, 0.851), blue);
  light = mix(light, vec3(0.561, 0.827, 1.0), blue);
  vec3 rgb;
  float a = 1.0;
  if (f > 0.62) {
    rgb = core;
  } else if (f > 0.42) {
    rgb = light;
  } else if (f > 0.26) {
    rgb = mid;
  } else if (f > 0.14) {
    rgb = dark;
    a = 0.85;
  } else {
    rgb = vec3(0.0);
    a = 0.0;
  }
  float fade = clamp(heat * 3.0, 0.0, 1.0);
  color = vec4(rgb, a * fade);
}
