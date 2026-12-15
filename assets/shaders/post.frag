#ifdef GL_ES
precision mediump float;
#endif
varying vec4 v_color;
varying vec2 v_texCoords;
uniform sampler2D u_texture;
uniform vec2 u_texel;
uniform vec3 u_tint;
uniform float u_bloom;
uniform float u_vignette;
uniform float u_grain;
uniform float u_wet;
uniform float u_autumn;
uniform float u_time;

float luminance(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

void main() {
    vec2 uv = v_texCoords;
    vec3 base = texture2D(u_texture, uv).rgb;

    // Mały, tani bloom z czterech próbek. Nie rozmywa całej sceny.
    vec2 o = u_texel * 2.0;
    vec3 glow = vec3(0.0);
    glow += max(texture2D(u_texture, uv + vec2( o.x,  o.y)).rgb - 0.72, 0.0);
    glow += max(texture2D(u_texture, uv + vec2(-o.x,  o.y)).rgb - 0.72, 0.0);
    glow += max(texture2D(u_texture, uv + vec2( o.x, -o.y)).rgb - 0.72, 0.0);
    glow += max(texture2D(u_texture, uv + vec2(-o.x, -o.y)).rgb - 0.72, 0.0);
    glow *= 0.25 * u_bloom;

    // Lekki lokalny kontrast przy krawędziach daje subtelne kontaktowe przyciemnienie.
    // To efekt obrazu, nie zamiennik cieni rzucanych przez geometrię.
    vec3 n = texture2D(u_texture, uv + vec2(0.0, u_texel.y)).rgb;
    vec3 s = texture2D(u_texture, uv - vec2(0.0, u_texel.y)).rgb;
    vec3 e = texture2D(u_texture, uv + vec2(u_texel.x, 0.0)).rgb;
    vec3 w = texture2D(u_texture, uv - vec2(u_texel.x, 0.0)).rgb;
    float edge = abs(luminance(n) - luminance(s)) + abs(luminance(e) - luminance(w));
    float contact = 1.0 - clamp(edge * 0.12, 0.0, 0.055);

    vec3 c = (base + glow) * contact;
    float l = luminance(c);
    c = mix(vec3(l), c, 1.06 + 0.12 * u_wet);
    c *= u_tint;
    c.r += u_autumn * 0.035 * (1.0 - l);
    c.g -= u_autumn * 0.008;
    c.b -= u_autumn * 0.025;
    c = (c - 0.5) * (1.04 + 0.08 * u_wet) + 0.5;
    c = pow(max(c, 0.0), vec3(0.97));

    vec2 d = uv - 0.5;
    c *= clamp(1.0 - u_vignette * dot(d, d) * 1.7, 0.0, 1.0);
    if (u_grain > 0.001) {
        float noise = fract(sin(dot(uv * 1024.0 + u_time, vec2(12.9898, 78.233))) * 43758.5453);
        c += (noise - 0.5) * u_grain;
    }
    gl_FragColor = vec4(clamp(c, 0.0, 1.0), 1.0) * v_color;
}
