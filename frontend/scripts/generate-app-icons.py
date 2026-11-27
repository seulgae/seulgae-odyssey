"""
앱 설치 아이콘 생성기 (나침반 = 로그인 화면 auth-brand-mark 와 같은 모양)

실행 : python frontend/scripts/generate-app-icons.py   (Pillow 필요: pip install pillow)
결과 : frontend/public/icons/ 아래 PNG·SVG

나침반 모양은 MUI ExploreRounded 아이콘(24×24 격자)과 같은 좌표로 그린다.
  - 원        : 중심 (12, 12), 반지름 10
  - 바늘(구멍) : (14.19, 14.19) → (6, 18) → (9.81, 9.81) → (18, 6)
  - 가운데 점  : 중심 (12, 12), 반지름 1.1
색은 로그인 화면 브랜드 마크(초록 바탕 + 연한 테두리 + #DEF6D7 아이콘)를 불투명하게 옮긴 값이다.
"""
from pathlib import Path

from PIL import Image, ImageDraw

OUT = Path(__file__).resolve().parent.parent / 'public' / 'icons'
SS = 8  # 슈퍼샘플링 배율 (크게 그린 뒤 줄여서 가장자리를 부드럽게)

TOP = (0x5A, 0x9A, 0x80)     # 바탕 그라데이션 위
BOTTOM = (0x3E, 0x75, 0x61)  # 바탕 그라데이션 아래
RING = (0x82, 0xAE, 0x96)    # 테두리
GLYPH = (0xDE, 0xF6, 0xD7)   # 나침반
CORNER = 15 / 46             # 로그인 마크: 46px 상자에 15px 모서리


def gradient(size):
    img = Image.new('RGB', (size, size))
    draw = ImageDraw.Draw(img)
    for y in range(size):
        t = y / (size - 1)
        draw.line([(0, y), (size, y)], fill=tuple(round(a + (b - a) * t) for a, b in zip(TOP, BOTTOM)))
    return img


def compass_mask(size, box):
    """size×size 캔버스 가운데 box 크기로 나침반 모양 마스크(L)를 만든다."""
    mask = Image.new('L', (size, size), 0)
    draw = ImageDraw.Draw(mask)
    unit = box / 24
    off = (size - box) / 2

    def p(x, y):
        return (off + x * unit, off + y * unit)

    def circle(cx, cy, r, fill):
        draw.ellipse([p(cx - r, cy - r), p(cx + r, cy + r)], fill=fill)

    circle(12, 12, 10, 255)
    draw.polygon([p(14.19, 14.19), p(6, 18), p(9.81, 9.81), p(18, 6)], fill=0)
    circle(12, 12, 1.1, 255)
    return mask


def render(px, *, rounded, ring, glyph_ratio):
    """px 크기 아이콘. rounded=True 면 모서리가 둥근 투명 배경, False 면 꽉 찬 정사각형(OS 가 모양을 잘라 줌)."""
    m = px * SS
    tile = gradient(m).convert('RGBA')

    if ring:
        width = max(SS, round(m * 1.4 / 46))
        ImageDraw.Draw(tile).rounded_rectangle([width / 2, width / 2, m - width / 2, m - width / 2],
                                               radius=m * CORNER, outline=RING + (255,), width=width)

    glyph = Image.new('RGBA', (m, m), GLYPH + (255,))
    tile.paste(glyph, (0, 0), compass_mask(m, m * glyph_ratio))

    if rounded:
        shape = Image.new('L', (m, m), 0)
        ImageDraw.Draw(shape).rounded_rectangle([0, 0, m - 1, m - 1], radius=m * CORNER, fill=255)
        tile.putalpha(shape)

    return tile.resize((px, px), Image.LANCZOS)


SVG = f'''<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 46 46">
  <defs>
    <linearGradient id="bg" x1="0" y1="0" x2="0" y2="1">
      <stop offset="0" stop-color="#{''.join(f'{c:02X}' for c in TOP)}"/>
      <stop offset="1" stop-color="#{''.join(f'{c:02X}' for c in BOTTOM)}"/>
    </linearGradient>
  </defs>
  <rect x="0.7" y="0.7" width="44.6" height="44.6" rx="14.3" fill="url(#bg)" stroke="#{''.join(f'{c:02X}' for c in RING)}" stroke-width="1.4"/>
  <g transform="translate(8.5 8.5) scale(1.2083)" fill="#{''.join(f'{c:02X}' for c in GLYPH)}">
    <path d="M12 10.9c-.61 0-1.1.49-1.1 1.1s.49 1.1 1.1 1.1 1.1-.49 1.1-1.1-.49-1.1-1.1-1.1M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2m2.19 12.19L6 18l3.81-8.19L18 6z"/>
  </g>
</svg>
'''

if __name__ == '__main__':
    OUT.mkdir(parents=True, exist_ok=True)
    # 일반 아이콘: 로그인 마크와 같은 둥근 타일 (안드로이드 설치·바탕화면·탭)
    render(192, rounded=True, ring=True, glyph_ratio=0.63).save(OUT / 'icon-192.png', optimize=True)
    render(512, rounded=True, ring=True, glyph_ratio=0.63).save(OUT / 'icon-512.png', optimize=True)
    render(32, rounded=True, ring=False, glyph_ratio=0.72).save(OUT / 'favicon-32.png', optimize=True)
    # maskable: 안드로이드가 원·둥근 사각형 등으로 잘라 쓰므로 꽉 채우고, 나침반은 안전 영역(가운데 80%) 안에
    render(512, rounded=False, ring=False, glyph_ratio=0.50).save(OUT / 'icon-maskable-512.png', optimize=True)
    # iOS 홈 화면: iOS 가 모서리를 직접 둥글게 자르므로 꽉 찬 정사각형
    render(180, rounded=False, ring=False, glyph_ratio=0.58).save(OUT / 'apple-touch-icon.png', optimize=True)
    (OUT / 'icon.svg').write_text(SVG, encoding='utf-8')
    for f in sorted(OUT.iterdir()):
        print(f'{f.name:28} {f.stat().st_size:>7,} bytes')
