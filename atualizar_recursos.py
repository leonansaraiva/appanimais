import asyncio
import os
import edge_tts
from PIL import Image, ImageOps, ImageDraw, ImageFont

# Caminhos do projeto
BASE_DIR = r"C:\Projetos\AppAnimais"
RES_DIR = os.path.join(BASE_DIR, "app", "src", "main", "res")
DRAWABLE_DIR = os.path.join(RES_DIR, "drawable")
RAW_DIR = os.path.join(RES_DIR, "raw")
MIPMAP_DIR = os.path.join(RES_DIR, "mipmap")
MIPMAP_ANYDPI_DIR = os.path.join(RES_DIR, "mipmap-anydpi-v26")
JAVA_PKG_DIR = os.path.join(BASE_DIR, "app", "src", "main", "java", "com", "leonan", "animais")

NOMES_BONITOS = {
    "cavalosmarinho": "Cavalo-marinho",
    "hipopotamo": "Hipopótamo",
    "jacare": "Jacaré",
    "leao": "Leão",
    "pavao": "Pavão",
    "tamandua": "Tamanduá",
    "tubarao": "Tubarão",
}

def carregar_fonte_negrito(tamanho):
    caminhos = [
        r"C:\Windows\Fonts\arialbd.ttf",
        r"C:\Windows\Fonts\segoeuib.ttf",
        r"C:\Windows\Fonts\calibrib.ttf",
    ]
    for c in caminhos:
        if os.path.exists(c):
            return ImageFont.truetype(c, tamanho)
    return ImageFont.load_default()

def desenhar_arte_icone(origem_img, tamanho_total, escala_conteudo=1.0):
    # Fundo gradiente azul vibrante
    base = Image.new("RGBA", (tamanho_total, tamanho_total), (14, 165, 233, 255))
    draw = ImageDraw.Draw(base)
    for y in range(tamanho_total):
        t = y / tamanho_total
        r = int(56 * (1 - t) + 2 * t)
        g = int(189 * (1 - t) + 132 * t)
        b = int(248 * (1 - t) + 199 * t)
        draw.line([(0, y), (tamanho_total, y)], fill=(r, g, b, 255))

    # Abre a imagem do animal e remove fundo branco quase puro para integrar no ícone
    img = Image.open(origem_img).convert("RGBA")
    dados = img.getdata()
    novos_dados = []
    for item in dados:
        if item[0] > 235 and item[1] > 235 and item[2] > 235:
            novos_dados.append((255, 255, 255, 0))
        else:
            novos_dados.append(item)
    img.putdata(novos_dados)

    bbox = img.getbbox()
    if bbox:
        img = img.crop(bbox)

    # Área segura (para não cortar na máscara redonda do Android 13)
    area = int(tamanho_total * escala_conteudo)
    offset = (tamanho_total - area) // 2

    # Redimensiona o tubarão para ocupar a parte superior/central
    altura_bicho = int(area * 0.68)
    largura_bicho = int(area * 0.88)
    bicho = ImageOps.contain(img, (largura_bicho, altura_bicho), method=Image.Resampling.LANCZOS)
    pos_x = offset + (area - bicho.width) // 2
    pos_y = offset + int(area * 0.04)
    base.paste(bicho, (pos_x, pos_y), bicho)

    # Faixa amarela arredondada na parte inferior com o nome "ANIMAIS"
    faixa_w = int(area * 0.88)
    faixa_h = int(area * 0.25)
    faixa_x1 = offset + (area - faixa_w) // 2
    faixa_y1 = offset + int(area * 0.70)
    faixa_x2 = faixa_x1 + faixa_w
    faixa_y2 = faixa_y1 + faixa_h

    draw.rounded_rectangle(
        [faixa_x1, faixa_y1, faixa_x2, faixa_y2],
        radius=int(faixa_h * 0.45),
        fill=(250, 204, 21, 255),
        outline=(255, 255, 255, 255),
        width=max(2, int(tamanho_total * 0.012))
    )

    # Texto "ANIMAIS" centralizado na faixa
    texto = "ANIMAIS"
    fonte = carregar_fonte_negrito(int(faixa_h * 0.56))
    tb = draw.textbbox((0, 0), texto, font=fonte)
    tw = tb[2] - tb[0]
    th = tb[3] - tb[1]
    tx = faixa_x1 + (faixa_w - tw) // 2
    ty = faixa_y1 + (faixa_h - th) // 2 - tb[1]

    draw.text(
        (tx, ty),
        texto,
        font=fonte,
        fill=(30, 41, 59, 255),
        stroke_width=max(1, int(tamanho_total * 0.004)),
        stroke_fill=(255, 255, 255, 255)
    )

    return base

def gerar_icone_grande(origem_img):
    os.makedirs(MIPMAP_DIR, exist_ok=True)
    os.makedirs(MIPMAP_ANYDPI_DIR, exist_ok=True)

    jpg_antigo = os.path.join(MIPMAP_DIR, "ic_launcher.jpg")
    if os.path.exists(jpg_antigo):
        os.remove(jpg_antigo)

    # 1. Ícone legado (Android 6 / E-Smart) - 192x192
    icone_legado = desenhar_arte_icone(origem_img, 192, escala_conteudo=0.94)
    icone_legado.save(os.path.join(MIPMAP_DIR, "ic_launcher.png"), "PNG")

    # 2. Camada adaptativa (Android 13) - 432x432 respeitando a zona segura de 66%
    fg = desenhar_arte_icone(origem_img, 432, escala_conteudo=0.68)
    fg.save(os.path.join(MIPMAP_DIR, "ic_launcher_foreground.png"), "PNG")

    xml_adaptativo = """<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@color/ic_launcher_bg" />
    <foreground android:drawable="@mipmap/ic_launcher_foreground" />
</adaptive-icon>"""
    with open(os.path.join(MIPMAP_ANYDPI_DIR, "ic_launcher.xml"), "w", encoding="utf-8") as f:
        f.write(xml_adaptativo)

    values_dir = os.path.join(RES_DIR, "values")
    os.makedirs(values_dir, exist_ok=True)
    xml_cor = """<?xml version="1.0" encoding="utf-8"?>
<resources>
    <color name="ic_launcher_bg">#0284C7</color>
</resources>"""
    with open(os.path.join(values_dir, "colors.xml"), "w", encoding="utf-8") as f:
        f.write(xml_cor)

    print(f"Ícone personalizado com tubarão e placa 'ANIMAIS' gerado com sucesso!")

async def sincronizar():
    os.makedirs(DRAWABLE_DIR, exist_ok=True)
    os.makedirs(RAW_DIR, exist_ok=True)
    os.makedirs(JAVA_PKG_DIR, exist_ok=True)

    extensoes = (".jpg", ".jpeg", ".png", ".webp")
    arquivos = sorted([f for f in os.listdir(DRAWABLE_DIR) if f.lower().endswith(extensoes)])

    if not arquivos:
        print("Nenhuma imagem encontrada em res/drawable!")
        return

    animais = []
    novos_audios = 0

    for arq in arquivos:
        slug = os.path.splitext(arq)[0].lower()
        nome_exibicao = NOMES_BONITOS.get(slug, slug.replace("_", " ").capitalize())
        animais.append((nome_exibicao, slug))

        mp3_path = os.path.join(RAW_DIR, f"{slug}.mp3")
        if not os.path.exists(mp3_path):
            print(f" -> Baixando áudio novo: {nome_exibicao} ({slug}.mp3)...")
            comunicador = edge_tts.Communicate(f"{nome_exibicao}!", "pt-BR-ThalitaNeural", pitch="+28Hz", rate="-5%")
            await comunicador.save(mp3_path)
            novos_audios += 1

    print(f"Áudios verificados! ({novos_audios} novos baixados).")

    origem_icone = os.path.join(DRAWABLE_DIR, "tubarao.jpg")
    if not os.path.exists(origem_icone):
        origem_icone = os.path.join(DRAWABLE_DIR, arquivos[0])
    gerar_icone_grande(origem_icone)

    java_path = os.path.join(JAVA_PKG_DIR, "ListaAnimais.java")
    linhas_java = [
        "package com.leonan.animais;",
        "",
        "public class ListaAnimais {",
        "    public static final String[][] DADOS = {"
    ]
    for nome, slug in animais:
        linhas_java.append(f'        {{"{nome}", "{slug}"}},')
    linhas_java.append("    };")
    linhas_java.append("}")

    with open(java_path, "w", encoding="utf-8") as f:
        f.write("\n".join(linhas_java))

    print(f"ListaAnimais.java atualizado com {len(animais)} animais!")

if __name__ == "__main__":
    asyncio.run(sincronizar())