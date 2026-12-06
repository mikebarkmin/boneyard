// wipe.frag - the "falling dominoes" transition between stages.
// A row of domino-shaped tiles tips over from left to right; each fallen tile shows the new stage.
// Transition shaders get: from, to (the two pictures), progress (0..1), uv and color.
void main() {
  float columns = 16.0;
  float col = floor(uv.x * columns);
  // every column starts a little later than the one to its left
  float local = clamp(progress * 1.6 - col / columns * 0.6, 0.0, 1.0);
  // the falling tile: its top edge sweeps down the column
  float fallen = step(1.0 - local, 1.0 - uv.y);
  float edge = smoothstep(0.035, 0.0, abs((1.0 - uv.y) - (1.0 - local))) * step(0.001, local) * step(local, 0.999);
  float gap = smoothstep(0.0, 0.08, fract(uv.x * columns)) * smoothstep(1.0, 0.92, fract(uv.x * columns));
  vec4 a = texture(from, uv);
  vec4 b = texture(to, uv);
  vec4 c = mix(a, b, fallen);
  // an ivory domino edge with a dark gap between the tiles
  c.rgb = mix(c.rgb, vec3(0.95, 0.91, 0.82), edge * gap);
  c.rgb *= mix(0.6, 1.0, gap * (1.0 - edge) + edge);
  color = c;
}
