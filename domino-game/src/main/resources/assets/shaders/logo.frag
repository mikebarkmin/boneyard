// logo.frag - the title logo: a brass glint runs over the letters every few seconds.
void main() {
  vec4 c = texture(costume, uv);
  float sweep = fract(time * 0.25);
  float band = smoothstep(0.06, 0.0, abs(uv.x + uv.y * 0.3 - sweep * 1.6 + 0.2));
  c.rgb += band * 0.55 * vec3(1.0, 0.92, 0.7) * c.a;
  color = c;
}
