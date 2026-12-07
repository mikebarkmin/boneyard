// stone.frag - polished domino stones and their inlay materials.
//
//   inlay   0 none, 1 gold, 2 rotten, 3 iron, 4 wild, 5 ember, 6 lucky, 7 wake (same order as Inlay.java)
//   light   where the light comes from, -1..1 (follows the mouse): moves the sheen
//   hover   0..1, the stone is under the pointer or selected
//   glow    0..1, flashes while the stone is being scored
//   marked  0..1, the stone is marked to be knocked away (red)
//   ghost   0..1, a preview of where the stone would go (translucent)
//   wakePreview  0..1, a spent stone highlighted as a Wake target
//   spent  0..1, a stone placed on an earlier play (muted and desaturated)
//   broken  0..1, that preview would break a joint (the numbers do not match): it turns red
//   ghostA, ghostB  ghost pips of the picture's top and bottom half: bit gy*3+gx of the 3 x 3 pip
//           grid (the spots at x, y = 4, 9, 14 of a 20 x 20 half, two by two texels)
uniform int inlay;
uniform vec2 light;
uniform float hover;
uniform float glow;
uniform float marked;
uniform float ghost;
uniform float broken;
uniform float spent;
uniform float wakePreview;
uniform int ghostA;
uniform int ghostB;

float hash(vec2 p) {
  return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

vec3 hueShift(vec3 c, float a) {
  const vec3 k = vec3(0.57735);
  float ca = cos(a);
  return c * ca + cross(k, c) * sin(a) + k * dot(k, c) * (1.0 - ca);
}

void main() {
  vec4 c = texture(costume, uv);
  if (c.a <= 0.0) {
    color = c;
    return;
  }
  vec3 rgb = c.rgb;
  float lum = dot(rgb, vec3(0.299, 0.587, 0.114));

  // a diagonal band of light that slides with the light direction
  float band = uv.x * 0.6 + uv.y * 0.4 - 0.5 - light.x * 0.35;
  // a hard-edged band: pixel art has no soft gradients
  float sheen = step(abs(band), 0.05) * (0.08 + 0.14 * hover);

  if (inlay == 1) {            // gold: warm metal and a moving glint
    rgb = mix(rgb, vec3(1.0, 0.78, 0.30) * (0.55 + lum * 0.65), 0.75);
    float glint = smoothstep(0.05, 0.0, abs(fract(uv.x * 0.7 + uv.y * 0.3 - time * 0.35) - 0.5));
    rgb += glint * 0.35 * vec3(1.0, 0.95, 0.7);
  } else if (inlay == 2) {     // rotten: grey-green rot in patches, dark blotches, cracks, drifting spores
    vec2 px = floor(uv * resolution * 0.5);              // two texels per patch: stays pixel art
    float rot = hash(floor(px / 3.0)) * 0.6 + hash(px) * 0.4;
    vec3 sick = vec3(0.55, 0.60, 0.38) * (0.45 + lum * 0.6);
    rgb = mix(rgb, sick, 0.55 + step(0.62, rot) * 0.25);
    rgb *= 1.0 - step(0.86, rot) * 0.25;                 // dark blotches (lighter than pips)
    rgb *= 1.0 - step(0.97, hash(px + 7.0)) * 0.35;      // crack pixels
    float spore = step(0.985, hash(vec2(px.x, floor(px.y + time * 6.0))));
    rgb += spore * vec3(0.35, 0.45, 0.2);
    sheen *= 0.3;                                        // rot does not shine
  } else if (inlay == 3) {     // iron: brushed steel
    float brush = hash(vec2(floor(uv.y * resolution.y * 0.5), 1.0)) * 0.08;
    rgb = mix(rgb, vec3(lum * 0.75 + 0.12 + brush), 0.8) * vec3(0.92, 0.96, 1.05);
  } else if (inlay == 4) {     // wild: colours slowly running around the wheel
    rgb = mix(rgb, hueShift(vec3(1.0, 0.35, 0.35), time * 1.2 + uv.y * 4.0) * (0.4 + lum * 0.8), 0.55);
  } else if (inlay == 5) {     // ember: glowing heat from the edges, flickering
    float edge = max(abs(uv.x - 0.5) * 2.0, abs(uv.y - 0.5) * 2.0);
    float flicker = 0.75 + 0.25 * sin(time * 9.0 + uv.y * 12.0);
    rgb = mix(rgb, rgb * vec3(1.15, 0.75, 0.55), 0.5) + smoothstep(0.7, 1.0, edge) * flicker * vec3(1.0, 0.45, 0.1);
  } else if (inlay == 6) {     // lucky: green shimmer and twinkling sparkles
    rgb = mix(rgb, rgb * vec3(0.75, 1.15, 0.8), 0.6);
    vec2 cell = floor(uv * vec2(6.0, 12.0));
    float tw = step(0.93, hash(cell + floor(time * 2.0))) * smoothstep(0.35, 0.0, length(fract(uv * vec2(6.0, 12.0)) - 0.5));
    rgb += tw * vec3(0.7, 1.0, 0.6);
  } else if (inlay == 7) {     // wake: a seam of teal light between the halves
    float seam = step(abs(uv.y - 0.5), 0.05);
    vec3 soul = vec3(0.32, 0.9, 0.77);
    rgb = mix(rgb, rgb * soul, 0.42);
    rgb = mix(rgb, soul, seam * (0.8 + 0.2 * sin(time * 4.0)));
  }

  // ghost pips: shimmering soul-teal dots in free pip spots, each pulsing in its own time
  vec2 tx = floor(uv * vec2(20.0, 40.0));
  int halfIndex = tx.y < 20.0 ? 0 : 1;
  int mask = halfIndex == 0 ? ghostA : ghostB;
  if (mask != 0) {
    vec2 hp = vec2(tx.x, tx.y - 20.0 * float(halfIndex));
    for (int gy = 0; gy < 3; gy++) {
      for (int gx = 0; gx < 3; gx++) {
        int bit = gy * 3 + gx;
        vec2 spot = vec2(4.0 + 5.0 * float(gx), 4.0 + 5.0 * float(gy));
        if (((mask >> bit) & 1) == 1 && hp.x >= spot.x && hp.x <= spot.x + 1.0 && hp.y >= spot.y
            && hp.y <= spot.y + 1.0) {
          float pulse = 0.55 + 0.45 * sin(time * 3.0 + float(bit) * 1.7 + float(halfIndex) * 2.3);
          vec3 soul = vec3(0.45, 0.95, 0.82);
          rgb = mix(rgb * 0.6, soul, 0.55 + 0.45 * pulse);
          // a one-texel glint on the top-left of the dot
          rgb += step(hp.x, spot.x) * step(hp.y, spot.y) * pulse * 0.35;
        }
      }
    }
  }

  rgb += sheen * (1.0 - spent);
  float grey = dot(clamp(rgb, 0.0, 1.0), vec3(0.299, 0.587, 0.114));
  rgb = mix(rgb, vec3(grey * 0.68), spent);
  rgb = mix(rgb, vec3(grey) * vec3(0.52, 1.0, 0.87), wakePreview);
  rgb += glow * vec3(0.45, 0.38, 0.18);
  rgb = mix(rgb, rgb * vec3(1.0, 0.45, 0.45) + vec3(0.25, 0.0, 0.0), marked * 0.7);
  float a = c.a * mix(1.0, 0.55, ghost);
  rgb = mix(rgb, rgb * vec3(0.85, 0.95, 1.1) + 0.08, ghost);
  rgb = mix(rgb, rgb * vec3(1.0, 0.35, 0.35) + vec3(0.3, 0.0, 0.02), broken * 0.75);
  color = vec4(rgb, a);
}
