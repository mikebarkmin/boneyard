// post.frag - a stage shader over the whole board: shockwave, colour split and flash.
//
//   shockCenter  where the shockwave starts, in uv
//   shock        0..1 the shockwave's progress (0 = none)
//   aberration   0..1 strength of the red/blue colour split (big Mult hits)
//   flash        0..1 a white flash (crossing the score line)
uniform vec2 shockCenter;
uniform float shock;
uniform float aberration;
uniform float flash;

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
  c.rgb += flash * 0.35;
  color = c;
}
