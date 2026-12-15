Shader obrazu
=============
Plik post.frag zastępuje wbudowany shader końcowego obrazu (poświata, barwienie, winieta, ziarno,
połysk mokrego asfaltu). Jeśli pliku nie ma, gra używa shadera wbudowanego w kod.

Dostępne uniformy:
  sampler2D u_texture   obraz scen 3D
  vec2  u_texel         1/szerokość, 1/wysokość (do próbkowania sąsiadów)
  vec3  u_tint          barwienie pod porę dnia
  float u_bloom         siła poświaty
  float u_vignette      siła winiety
  float u_grain         ziarno
  float u_wet           ile pada (0–1)
  float u_time          czas w sekundach
Wejścia z vertex shadera: varying vec2 v_texCoords; varying vec4 v_color;
Musi zaczynać się od:  #ifdef GL_ES  precision mediump float;  #endif

Dodatkowy shader sceny
======================
post.frag jest opcjonalnym shaderem GLSL ES 1.00. Wbudowany odpowiednik działa, jeśli pliku
nie ma. Shader końcowy nie tworzy geometrii cieni: prawdziwe cienie rzuca DirectionalShadowLight
w przejściu 3D. Post-process dodaje tylko delikatny bloom, lokalny kontrast, grading jesienny
i winietę. Screen-space local contrast jest subtelnym przybliżeniem kontaktowego przyciemnienia,
nie pełnym SSAO.
