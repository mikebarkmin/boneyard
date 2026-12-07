// shine.frag - a rare charm or a boss relic: a band of light sweeps over the icon every few seconds,
// in the rarity's colour, on the picture's own pixels only. It moves in whole art pixels.
//
//   shineColor  the colour of the shine, rgb 0..1
//   offset      0..1, so that several icons do not shine all at once
uniform vec4 shineColor; // not "tint": the library declares that one itself
uniform float offset;

void main() {
  vec4 c = texture(costume, uv);
  vec2 texel = floor(uv * 32.0) / 32.0;            // the icons are 32 x 32: stay on their grid
  float cycle = fract(time / 3.5 + offset);       // one sweep every 3.5 s, then a rest
  float sweep = cycle * 3.0 - 0.6;                 // the band crosses during the first third
  float band = step(abs(texel.x + texel.y * 0.5 - sweep), 0.09);
  c.rgb = mix(c.rgb, c.rgb + shineColor.rgb * 0.6, band * c.a);
  color = c;
}
