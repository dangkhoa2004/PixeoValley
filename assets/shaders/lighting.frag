// Ghép cuối cùng của thế giới chính: cảnh x ánh sáng, bloom, chỉnh màu kiểu phim, vignette và dithering.
//
// Light map lưu ánh sáng chia đôi (0.5 nghĩa là sáng bình thường) để có khoảng vượt sáng đến 2 lần:
// phần vượt quá 1 được dùng làm bloom quanh đèn lồng.
#ifdef GL_ES
precision mediump float;
#endif

varying vec4 v_color;
varying vec2 v_texCoords;

uniform sampler2D u_texture;   // cảnh đã vẽ (bản đồ, nhân vật, quái)
uniform sampler2D u_light;     // light map
uniform vec2 u_resolution;

uniform float u_bloom;         // độ mạnh bloom quanh nguồn sáng
uniform float u_saturation;    // 1 = giữ nguyên, nhỏ hơn 1 = nhạt màu
uniform float u_toneStrength;  // độ mạnh nhuộm màu vùng tối / vùng sáng
uniform float u_lift;          // nâng vùng đen (không đen tuyền)
uniform vec3 u_shadowTint;
uniform vec3 u_highlightTint;

uniform float u_vignetteStrength;
uniform float u_vignetteRadius;
uniform float u_vignetteSoftness;

const vec3 LUMA = vec3(0.2126, 0.7152, 0.0722);

void main() {
    vec3 scene = texture2D(u_texture, v_texCoords).rgb;
    vec3 light = texture2D(u_light, v_texCoords).rgb * 2.0;

    // Ánh sáng: phần đến 1 chiếu sáng cảnh; phần vượt quá 1 vừa làm sáng thêm vừa tỏa quầng (bloom).
    vec3 lit = scene * min(light, vec3(1.0));
    vec3 over = max(light - 1.0, vec3(0.0));
    lit += scene * over * 0.35;
    lit += over * over * u_bloom;

    // Chỉnh màu: giảm bão hòa, vùng tối ngả màu bóng, vùng sáng ngả màu nắng ấm, nâng nhẹ vùng đen.
    float l = dot(lit, LUMA);
    vec3 color = mix(vec3(l), lit, u_saturation);
    color = mix(color, color * u_shadowTint * 2.0, u_toneStrength * (1.0 - smoothstep(0.0, 0.55, l)));
    color = mix(color, color * u_highlightTint * 1.15, u_toneStrength * smoothstep(0.45, 1.0, l));
    color = u_lift * u_shadowTint + color * (1.0 - u_lift);

    // Vignette tròn theo nửa chiều cao màn hình.
    vec2 p = (gl_FragCoord.xy - 0.5 * u_resolution) / (0.5 * u_resolution.y);
    float edge = smoothstep(u_vignetteRadius, u_vignetteRadius + u_vignetteSoftness, length(p) * 0.75);
    color *= 1.0 - u_vignetteStrength * edge;

    // Dithering: nhiễu nhỏ hơn một bậc màu để vùng tối chuyển mượt, không thành vệt.
    float noise = fract(sin(dot(gl_FragCoord.xy, vec2(12.9898, 78.233))) * 43758.5453);
    color += (noise - 0.5) / 255.0;

    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
