# -*- coding: utf-8 -*-
"""
INVERSEUR CMOS DEMONTABLE (type LEGO) - Blender 4.x / 5.x
VERSION v2 (KAN-81) : maquette x3 en plan, x2 en hauteur, ruban WS2812 loge dans le haut des puits.
Base : script v1 de Yahn (texte du fichier demo_cmos.blend). Les modifications v2 sont marquees "v2".

Chaque couche est une piece separee. Les pieces s'emboitent par des tenons carres
(peg) qui entrent dans des mortaises (sockets) percees dans la piece voisine :
  plaque -> puits -> zones actives + poly -> contacts -> metal 1 -> vias -> metal 2
Les plaques (substrat et puits) font PLAQUE_T / PUITS_T mm (12 par defaut, 30 pour 3 cm).

UTILISATION
  Blender > Scripting > Text > Open (pas de copier-coller : il casse l'indentation) > Run Script (Alt+P)
  1 unite Blender = 1 mm (reglez Scene > Units si besoin).
"""
import bpy
import math
import os

# ------------------------------ REGLAGES (en mm) ------------------------------
SCALE = 12.0           # v2 : 1 unite = 12 mm (v1 : 4 mm), soit x3 en plan
W = 6.4                # largeur de grille du transistor (le nombre de contacts s'adapte)
L = 1.2                # longueur de grille

PLAQUE_T = 24.0        # epaisseur de la plaque substrat (mettez 30 pour 3 cm)
PUITS_T = 24.0         # epaisseur des puits N / P
ACTIF_T = 16.0         # zones actives N+ / P+ et poly
CONTACT_T = 20.0       # contacts (colonnes)
M1_T = 16.0            # metal 1
VIA_T = 16.0           # vias
M2_T = 16.0            # metal 2

PEG_MAX = 8.0          # cote maximal d'un tenon
PEG_MIN = 2.0          # cote minimal d'un tenon
PEG_H = 4.0            # hauteur d'un tenon (profondeur de mortaise = PEG_H + 0.4)
JEU = 0.2              # jeu autour du tenon (0.2 = emboitement serre mais demontable sur FDM)
MUR_MIN = 1.2          # epaisseur minimale de matiere autour d'une mortaise
PAS = 40.0             # un tenon tous les ~20 mm sur les grandes pieces

EXPLODE_GAP = 0.0      # 0 = assemble, 15 a 30 = vue eclatee (ecart entre niveaux)
CLEAR_SCENE = True     # efface la scene avant de generer
LEDS_ON_TOP = False    # LED 5050 posees dessus (cadre de positionnement, aucun trou)
LED_SIZE, LED_H, LED_CLEAR = 5.0, 1.6, 0.2
RING_WALL, RING_H = 0.8, 1.0
EXPORT_STL = False     # True : un fichier STL par niveau dans OUT_DIR
OUT_DIR = os.path.join(os.path.expanduser('~'), 'cmos_demontable_v2')

# v2 : ruban WS2812 (60 LED/m) loge sous les zones actives, en PETG translucide
LED_STRIP = True       # 10 segments de 5 LED : un sous S1, G1, D, G2, S2 de chaque transistor
STRIP_N = 5            # LED par segment
STRIP_PITCH = 1000.0 / 60.0   # 16,67 mm entre deux LED
STRIP_W = 10.0         # largeur du ruban
STRIP_JEU = 0.5        # jeu autour du ruban dans le logement
POCKET_D = 4.0         # profondeur du logement (ruban 1,6 + LED 1,6 + marge)
WIRE_HOLE = 7.0        # trou carre pour les fils, a une extremite de chaque segment (puits + plaque)
WIRE_GROOVE_W, WIRE_GROOVE_D = 9.0, 5.0   # rainure sous la plaque pour sortir les fils
TRANSLUCENT = ('nplus', 'pplus', 'poly')  # couche 3 imprimee en PETG translucide
SPLIT_PLATE = True     # v2 : plaque coupee en deux (NMOS / PMOS), chaque moitie tient sur un plateau de 256 mm
SPLIT_GAP = 0.2
# -----------------------------------------------------------------------------
# ======================================================================
#  GEOMETRIE DE L'INVERSEUR (en unites de base "u") - partage par les deux versions
#  Axes : X = Source -> Drain, Y = PMOS (y>0, vers VDD) / NMOS (y<0, vers VSS), Z = hauteur
# ======================================================================
def layout(W=6.4, L=1.2, cs=1.0, cp=1.9, enc=0.8, gc=8.0, tg=1.4, mx=1.0, marks=True, pm=False):
    """Retourne (boxes, texts, info).
    boxes : liste de dicts {name, part, layer, mat, b=(x0,x1,y0,y1,z0,z1)}
    texts : liste de dicts {text, loc, rot, size, mat, layer}
    info  : dimensions utiles (plaque, colonnes, positions des contacts...)
    W  = largeur de grille (Y)    L = longueur de grille (X)
    cs = cote d'un contact        cp = pas entre contacts
    marks = contacts qui depassent du Metal 1 (look de la video)
    pm = mode impression 3D (couches plus epaisses, pieces qui se touchent sans se chevaucher)
    """
    # nombre de contacts par colonne, deduit de W
    NC = int((W - 2 * enc - cs) / cp + 1e-6) + 1
    Ya = (NC - 1) * cp + cs + 2 * enc        # largeur reelle (W arrondi a la grille de contacts)
    wa = cs + 2 * enc                        # largeur d'une zone S / D / prise (X)
    Yw = Ya + 0.8                            # longueur du puits (Y)

    # ---- hauteurs (z) ----
    Z = dict(
        plate=(0.0, 1.0),
        well=(1.0, 2.2),
        tile=(2.08, 2.24),
        poly=(2.2, 2.4),
        cont=(2.24, 3.98 if marks else 3.5),     # marks : le contact depasse du Metal 1 (carres sombres comme la video)
        pcont=(2.4, 3.98 if marks else 3.5),
        m1=(3.5, 3.95),
        via=(3.95, 4.7),
        m2=(4.7, 5.2),
        pad=(5.2, 5.24),
    )

    if pm:
        Z.update(tile=(2.2, 2.55), poly=(2.2, 2.5), cont=(2.55, 3.5), pcont=(2.5, 3.5))

    # ---- colonnes en X (centrees autour de x = 0) ----
    x = 0.0
    col = {}
    col['S1'] = (x, x + wa); x += wa
    col['G1'] = (x, x + L);  x += L
    col['D'] = (x, x + wa);  x += wa
    col['G2'] = (x, x + L);  x += L
    col['S2'] = (x, x + wa); x += wa
    x += tg
    col['TAP'] = (x, x + wa); x += wa
    xc = x / 2.0
    col = {k: (v[0] - xc, v[1] - xc) for k, v in col.items()}
    cx = {k: (v[0] + v[1]) / 2.0 for k, v in col.items()}
    wx = (-xc - mx, xc + mx)                 # etendue X des puits

    boxes, texts = [], []

    def B(name, part, layer, mat, x0, x1, y0, y1, z0, z1):
        boxes.append(dict(name=name, part=part, layer=layer, mat=mat,
                          b=(x0, x1, y0, y1, z0, z1)))

    def T(text, loc, rot, size, mat, layer):
        texts.append(dict(text=text, loc=loc, rot=rot, size=size, mat=mat, layer=layer))

    yi = gc / 2.0                            # bord interne des puits
    yo = yi + Yw                             # bord externe
    pcy = yi - 1.8                           # position Y du contact de poly (cote +)
    m1w = cs + 1.0                           # largeur des barres Metal 1
    leds = []                                # positions des LED (version impression)

    for sgn, tag, wellmat, sdmat, tapmat, rail in (
            (+1, 'PMOS', 'nwell', 'pplus', 'nplus', 'VDD'),
            (-1, 'NMOS', 'pwell', 'nplus', 'pplus', 'VSS')):

        def Y(a, b):
            return (min(sgn * a, sgn * b), max(sgn * a, sgn * b))

        wpart = 'well_N' if sgn > 0 else 'well_P'
        # --- puits ---
        B('Puits_' + tag, wpart, 1, wellmat, wx[0], wx[1], *Y(yi, yo), *Z['well'])
        # --- zones actives (source, drain, source, prise de substrat) ---
        for k in ('S1', 'D', 'S2', 'TAP'):
            m = tapmat if k == 'TAP' else sdmat
            B('Active_%s_%s' % (tag, k), 'tiles_' + m, 2, m, col[k][0], col[k][1],
              *Y(yi, yo), *Z['tile'])
        # --- poly : 2 doigts de grille + barre de liaison dans l'espace central ---
        for g in ('G1', 'G2'):
            B('Poly_%s_%s' % (tag, g), 'poly', 3, 'poly', col[g][0], col[g][1],
              *Y(yi - 0.8, yo - 0.4), *Z['poly'])
        B('Poly_%s_liaison' % tag, 'poly', 3, 'poly', col['G1'][0], col['G2'][1],
          *Y(yi - 2.8, yi - 0.8), *Z['poly'])
        # support d'oxyde de champ sous la liaison (utile pour l'impression 3D)
        B('FOX_%s' % tag, 'fox', 3, 'fox', col['G1'][0], col['G2'][1],
          *Y(yi - 2.8, yi), Z['plate'][1], Z['poly'][0])
        # --- contacts S / D / prise ---
        cyc = [yi + 0.8 + enc + cs / 2.0 + i * cp for i in range(NC)]
        for k in ('S1', 'D', 'S2', 'TAP'):
            for i, c in enumerate(cyc):
                B('Contact_%s_%s_%d' % (tag, k, i), 'm1', 4, 'cont',
                  cx[k] - cs / 2, cx[k] + cs / 2, *Y(c - cs / 2, c + cs / 2), *Z['cont'])
        # --- contacts de grille (sur la barre de poly) ---
        for g in ('G1', 'G2'):
            B('ContactPoly_%s_%s' % (tag, g), 'm1', 4, 'polycont',
              cx[g] - cs / 2, cx[g] + cs / 2, *Y(pcy - cs / 2, pcy + cs / 2), *Z['pcont'])
        # --- Metal 1 + Via 1 ---
        vy = cyc[-1] + cp                    # position du via source/prise (vers le rail)
        for k in ('S1', 'S2', 'TAP'):
            B('M1_%s_%s' % (tag, k), 'm1', 5, 'm1', cx[k] - m1w / 2, cx[k] + m1w / 2,
              *Y(cyc[0] - cs / 2 - 0.4, vy + cs / 2 + 0.4), *Z['m1'])
            B('Via1_%s_%s' % (tag, k), 'm2', 6, 'via', cx[k] - cs / 2, cx[k] + cs / 2,
              *Y(vy - cs / 2, vy + cs / 2), *Z['via'])
            B('Pad_%s_%s' % (tag, k), 'pads', 7, 'pad', cx[k] - 0.4, cx[k] + 0.4,
              *Y(vy - 0.4, vy + 0.4), *Z['pad'])
        B('M1_%s_D' % tag, 'm1', 5, 'm1', cx['D'] - m1w / 2, cx['D'] + m1w / 2,
          *Y(cyc[0] - cs / 2 - 0.4, cyc[-1] + cs / 2 + 0.4), *Z['m1'])
        B('Via1_%s_D' % tag, 'm2', 6, 'via', cx['D'] - cs / 2, cx['D'] + cs / 2,
          *Y(cyc[-1] - cs / 2, cyc[-1] + cs / 2), *Z['via'])
        B('Pad_%s_D' % tag, 'pads', 7, 'pad', cx['D'] - 0.4, cx['D'] + 0.4,
          *Y(cyc[-1] - 0.4, cyc[-1] + 0.4), *Z['pad'])
        # --- Metal 2 : rail d'alimentation ---
        B('M2_' + rail, 'm2', 7, 'm2', cx['S1'] - 1.2, cx['TAP'] + 1.2,
          *Y(vy - 1.0, vy + 1.0), *Z['m2'])

        # --- LED (centres des cavites) : 5 colonnes x NC rangees sous la zone active ---
        for kk in ('S1', 'G1', 'D', 'G2', 'S2'):
            for i, c in enumerate(cyc):
                leds.append(dict(name='%s_%s_r%d' % (tag, kk, i), tr=tag, col=kk, row=i,
                                 x=cx[kk], y=sgn * c))

        # --- etiquettes ---
        top_m2 = Z['m2'][1] + 0.02
        T(rail, (-3.9, sgn * vy, top_m2), (0, 0, 0), 0.9, 'textc', 7)
        T('Metal 2', (cx['TAP'] - 0.3, sgn * (vy + 1.0), (Z['m2'][0] + Z['m2'][1]) / 2),
          (90, 0, 0 if sgn < 0 else 180), 0.4, 'text', 7)
        T('N Well' if sgn > 0 else 'P Well', (cx['TAP'] - 0.2, sgn * yi, (Z['well'][0] + Z['well'][1]) / 2),
          (90, 0, 0 if sgn > 0 else 180), 0.5, 'text', 1)
        T('P +' if sdmat == 'pplus' else 'N +', (cx['S1'], sgn * (yi + 0.8), Z['tile'][1] + 0.01),
          (0, 0, 0), 0.5, 'text', 2)
        T('N +' if tapmat == 'nplus' else 'P +', (cx['TAP'], sgn * (yi + 0.8), Z['tile'][1] + 0.01),
          (0, 0, 0), 0.5, 'text', 2)

    # ---- Metal 2 : sortie OUT (relie les deux drains) ----
    ye = cyc[-1] + cs / 2 + 0.1
    B('M2_OUT', 'm2', 7, 'm2', cx['D'] - 1.0, cx['D'] + 1.0, -ye, ye, *Z['m2'])
    T('OUT', (cx['D'], 0.0, Z['m2'][1] + 0.02), (0, 0, 90), 0.9, 'textc', 7)

    # ---- Metal 1 : entree IN (en "C", relie les deux grilles) ----
    xin0 = cx['G1'] - 2.3
    B('M1_IN_barre', 'm1', 5, 'm1', xin0, xin0 + 2.0, -(pcy + 1.0), pcy + 1.0, *Z['m1'])
    for s, t in ((+1, 'PMOS'), (-1, 'NMOS')):
        B('M1_IN_bras_' + t, 'm1', 5, 'm1', xin0, cx['G2'] + 1.0,
          min(s * (pcy - 1.0), s * (pcy + 1.0)), max(s * (pcy - 1.0), s * (pcy + 1.0)), *Z['m1'])
    T('IN', (xin0 + 1.0, 0.0, Z['m1'][1] + 0.02), (0, 0, 90), 0.8, 'textc', 5)

    # ---- plaque (substrat) ----
    px = max(abs(wx[0]), abs(cx['S1'] - 1.2), abs(xin0)) + 1.8
    py = (vy + 1.0) + 1.5
    B('Plaque', 'plate', 0, 'plate', -px, px, -py, py, *Z['plate'])
    T('INVERTER', (-px + 0.9, 0.0, Z['plate'][1] + 0.02), (0, 0, 90), 0.9, 'text', 0)

    info = dict(NC=NC, Ya=Ya, wa=wa, Yw=Yw, cx=cx, col=col, wx=wx, yi=yi, yo=yo,
                px=px, py=py, Z=Z, cp=cp, cs=cs, L=L, leds=leds, cyc0=cyc[0])
    return boxes, texts, info

# ======================================================================
#  CONSTRUCTION
# ======================================================================
S = SCALE
LEVEL_NAMES = ['1 - Plaque substrat', '2 - Puits (plaques)', '3 - Zones actives + poly', '4 - Contacts',
               '5 - Metal 1', '6 - Vias', '7 - Metal 2']
THK = [PLAQUE_T, PUITS_T, ACTIF_T, CONTACT_T, M1_T, VIA_T, M2_T]
BASE = [0.0]
for _t in THK:
    BASE.append(BASE[-1] + _t)


def srgb(r, g, b):
    f = lambda c: c / 12.92 if c <= 0.04045 else ((c + 0.055) / 1.055) ** 2.4
    return (f(r), f(g), f(b))


COLORS = {
    'plate': (0.53, 0.75, 0.96), 'pwell': (0.40, 0.60, 0.85), 'nwell': (0.85, 0.85, 0.25),
    'nplus': (0.56, 0.85, 0.45), 'pplus': (0.82, 0.18, 0.20), 'poly': (0.13, 0.10, 0.90),
    'cont': (0.25, 0.04, 0.07), 'polycont': (0.45, 0.72, 0.40), 'm1': (0.88, 0.74, 0.64),
    'via': (0.50, 0.42, 0.72), 'm2': (0.85, 0.52, 0.60), 'fox': (0.70, 0.70, 0.70),
    'led': (0.97, 0.97, 0.90), 'ledring': (0.20, 0.22, 0.26), 'strip': (0.95, 0.95, 0.93),
}


def level_of(bx):
    m, p = bx['mat'], bx['part']
    if m == 'plate': return 0
    if p == 'fox' or m in ('nwell', 'pwell'): return 1
    if m in ('nplus', 'pplus', 'poly'): return 2
    if m in ('cont', 'polycont'): return 3
    if m == 'm1': return 4
    if m == 'via': return 5
    if m == 'm2': return 6
    return None                      # pastilles decoratives : ignorees


def clean_scene():
    if bpy.context.object and bpy.context.object.mode != 'OBJECT':
        bpy.ops.object.mode_set(mode='OBJECT')
    for ob in list(bpy.data.objects):
        bpy.data.objects.remove(ob, do_unlink=True)
    for c in list(bpy.data.collections):
        bpy.data.collections.remove(c)
    for datablocks in (bpy.data.meshes, bpy.data.curves, bpy.data.materials, bpy.data.cameras, bpy.data.lights):
        for d in list(datablocks):
            if d.users == 0:
                datablocks.remove(d)


def make_mat(key):
    rgb = COLORS[key]
    m = bpy.data.materials.new('CMOS_' + key)
    m.use_nodes = True
    bsdf = m.node_tree.nodes.get('Principled BSDF')
    if bsdf:
        bsdf.inputs['Base Color'].default_value = (*srgb(*rgb), 1)
        bsdf.inputs['Roughness'].default_value = 0.35
    m.diffuse_color = (*srgb(*rgb), 1)
    if LED_STRIP and key in TRANSLUCENT:      # v2 : PETG translucide (apercu)
        m.diffuse_color = (*srgb(*rgb), 0.55)
        if bsdf:
            bsdf.inputs['Alpha'].default_value = 0.55
            try:
                bsdf.inputs['Transmission Weight'].default_value = 0.6
            except KeyError:
                pass
    return m


FACES = [(0, 3, 2, 1), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)]


def boxes_mesh(name, boxes):
    """boxes : liste de (x0, x1, y0, y1, z0, z1) disjoints -> un seul maillage."""
    verts, faces = [], []
    for (x0, x1, y0, y1, z0, z1) in boxes:
        n = len(verts)
        verts += [(x0, y0, z0), (x1, y0, z0), (x1, y1, z0), (x0, y1, z0),
                  (x0, y0, z1), (x1, y0, z1), (x1, y1, z1), (x0, y1, z1)]
        faces += [tuple(i + n for i in f) for f in FACES]
    me = bpy.data.meshes.new(name)
    me.from_pydata(verts, [], faces)
    me.update()
    return me


# ---------------------------- 1. pieces (en mm) ----------------------------
boxes, texts, info = layout(W=W, L=L)
raw = []
for bx in boxes:
    lv = level_of(bx)
    if lv is None:
        continue
    x0, x1, y0, y1 = [c * S for c in bx['b'][:4]]
    if SPLIT_PLATE and lv == 0:
        raw.append(dict(name=bx['name'] + '_NMOS', lv=lv, mat=bx['mat'], rect=(x0, x1, y0, -SPLIT_GAP / 2)))
        raw.append(dict(name=bx['name'] + '_PMOS', lv=lv, mat=bx['mat'], rect=(x0, x1, SPLIT_GAP / 2, y1)))
        continue
    raw.append(dict(name=bx['name'], lv=lv, mat=bx['mat'], rect=(x0, x1, y0, y1)))


def touching(a, b):
    ox = min(a[1], b[1]) - max(a[0], b[0])
    oy = min(a[3], b[3]) - max(a[2], b[2])
    return (ox > 1e-6 and oy > -1e-6) or (oy > 1e-6 and ox > -1e-6)


# les pieces d'un meme niveau et meme matiere qui se touchent ne font qu'une seule piece (ex. le C de l'entree IN)
grp = list(range(len(raw)))


def find(i):
    while grp[i] != i:
        grp[i] = grp[grp[i]]
        i = grp[i]
    return i


for i in range(len(raw)):
    for j in range(i + 1, len(raw)):
        a, b = raw[i], raw[j]
        if a['lv'] == b['lv'] and a['mat'] == b['mat'] and touching(a['rect'], b['rect']):
            grp[find(j)] = find(i)
groups = {}
for i, r in enumerate(raw):
    groups.setdefault(find(i), []).append(r)
parts = []
for g in groups.values():
    lv = g[0]['lv']
    parts.append(dict(name=g[0]['name'] + ('' if len(g) == 1 else '_x%d' % len(g)), lv=lv, mat=g[0]['mat'],
                      rects=[r['rect'] for r in g], z0=BASE[lv], z1=BASE[lv + 1], adds=[], cuts=[]))

# ----------------------- v2 : logements du ruban ---------------------------
strips, keepout, wire_holes = [], [], []
if LED_STRIP:
    led_idx = 0
    for tag, sgn in (('NMOS', -1), ('PMOS', +1)):
        yc = sgn * (info['yi'] + info['yo']) / 2.0 * S
        for ci, kk in enumerate(('S1', 'G1', 'D', 'G2', 'S2')):
            xc = info['cx'][kk] * S
            half_l = STRIP_N * STRIP_PITCH / 2.0
            hw = STRIP_W / 2.0 + STRIP_JEU
            pocket = (xc - hw, xc + hw, yc - half_l - STRIP_JEU, yc + half_l + STRIP_JEU)
            # serpentin : un segment sur deux dans l'autre sens ; le trou des fils est cote "entree" du segment
            up = (ci % 2 == 0)
            ys = [yc - half_l + (r + 0.5) * STRIP_PITCH for r in range(STRIP_N)]
            if not up:
                ys = ys[::-1]
            y_in = yc - half_l if up else yc + half_l
            hh = WIRE_HOLE / 2.0
            hy = y_in + (hh if up else -hh)
            hole = (xc - hh, xc + hh, hy - hh, hy + hh)
            strips.append(dict(tag=tag, col=kk, pocket=pocket, leds=[(led_idx + i, xc, y) for i, y in enumerate(ys)], hole=hole))
            led_idx += STRIP_N
            keepout.append(pocket)
            wire_holes.append(hole)


def clear_of_keepout(c, half):
    for k in keepout:
        if c[0] + half > k[0] and c[0] - half < k[1] and c[1] + half > k[2] and c[1] - half < k[3]:
            return False
    return True


# ----------------------- 2. tenons et mortaises ----------------------------
def host_wall(c, half, r):
    return min(c[0] - half - r[0], r[1] - (c[0] + half), c[1] - half - r[2], r[3] - (c[1] + half))


n_peg = 0
unsupported, unpegged = [], []
for u in parts:
    if u['lv'] == 0:
        continue
    had_support = False
    had_peg = False
    for lw in parts:
        if lw['lv'] != u['lv'] - 1:
            continue
        for ur in u['rects']:
            for lr in lw['rects']:
                ox0, ox1 = max(ur[0], lr[0]), min(ur[1], lr[1])
                oy0, oy1 = max(ur[2], lr[2]), min(ur[3], lr[3])
                ow, oh = ox1 - ox0, oy1 - oy0
                if ow < PEG_MIN or oh < PEG_MIN:
                    continue
                had_support = True
                nx, ny = max(1, int(ow // PAS)), max(1, int(oh // PAS))
                centers = [(ox0 + ow * (i + 0.5) / nx, oy0 + oh * (j + 0.5) / ny) for i in range(nx) for j in range(ny)]
                if LED_STRIP and keepout and u['lv'] in (1, 2):
                    # v2 : aucun tenon ni mortaise dans un logement de ruban -> on decale vers la place libre la plus proche
                    marge = PEG_MIN / 2 + JEU + MUR_MIN   # le tenon retrecit ensuite pour tenir dans la place libre
                    grid = [(ox0 + a * 2.0, oy0 + b * 2.0) for a in range(int(ow // 2.0) + 1) for b in range(int(oh // 2.0) + 1)]
                    free = [g for g in grid if clear_of_keepout(g, marge)
                            and ox0 + marge <= g[0] <= ox1 - marge and oy0 + marge <= g[1] <= oy1 - marge]
                    moved = []
                    for c0 in centers:
                        if clear_of_keepout(c0, marge):
                            moved.append(c0)
                        elif free:
                            moved.append(min(free, key=lambda g: (g[0] - c0[0]) ** 2 + (g[1] - c0[1]) ** 2))
                    centers = list(dict.fromkeys(moved))
                for c in centers:
                    if True:
                        ps = min(PEG_MAX, ow / nx - 0.2, oh / ny - 0.2)
                        mode = None
                        while ps >= PEG_MIN - 1e-9:
                            half = ps / 2 + JEU
                            if LED_STRIP and u['lv'] in (1, 2) and not clear_of_keepout(c, half + MUR_MIN):
                                ps -= 0.2; continue
                            if host_wall(c, half, lr) >= MUR_MIN - 1e-9:
                                mode = 'A'; break      # tenon sous la piece haute, mortaise dans la piece basse
                            if host_wall(c, half, ur) >= MUR_MIN - 1e-9:
                                mode = 'B'; break      # tenon sur la piece basse, mortaise dans la piece haute
                            ps -= 0.2
                        if mode is None:
                            continue
                        h, d = ps / 2, ps / 2 + JEU
                        if mode == 'A':
                            u['adds'].append((c[0] - h, c[0] + h, c[1] - h, c[1] + h, u['z0'] - PEG_H, u['z0'] + 0.5))
                            lw['cuts'].append((c[0] - d, c[0] + d, c[1] - d, c[1] + d, lw['z1'] - PEG_H - 0.4, lw['z1'] + 0.5))
                        else:
                            lw['adds'].append((c[0] - h, c[0] + h, c[1] - h, c[1] + h, lw['z1'] - 0.5, lw['z1'] + PEG_H))
                            u['cuts'].append((c[0] - d, c[0] + d, c[1] - d, c[1] + d, u['z0'] - 0.5, u['z0'] + PEG_H + 0.4))
                        n_peg += 1
                        had_peg = True
    if not had_support:
        unsupported.append(u['name'])
    elif not had_peg:
        unpegged.append(u['name'])

# v2 : logements dans le haut des puits, trous des fils dans les puits et la plaque, rainures sous la plaque
if LED_STRIP:
    for p in parts:
        for r in p['rects']:
            for st in strips:
                k, h = st['pocket'], st['hole']
                if p['lv'] == 1 and k[0] < r[1] and k[1] > r[0] and k[2] < r[3] and k[3] > r[2]:
                    p['cuts'].append((k[0], k[1], k[2], k[3], p['z1'] - POCKET_D, p['z1'] + 0.5))
                if p['lv'] in (0, 1) and h[0] < r[1] and h[1] > r[0] and h[2] < r[3] and h[3] > r[2]:
                    p['cuts'].append((h[0], h[1], h[2], h[3], p['z0'] - 0.5, p['z1'] + 0.5))
        if p['lv'] == 0:
            r = p['rects'][0]
            for tag in ('NMOS', 'PMOS'):
                if SPLIT_PLATE and not p['name'].endswith(tag):
                    continue
                hs = [st['hole'] for st in strips if st['tag'] == tag]
                yg = (hs[0][2] + hs[0][3]) / 2.0
                # une rainure par rangee de trous, vers le bord gauche de la plaque (cote connecteur)
                for yrow in sorted(set(round((h[2] + h[3]) / 2.0, 3) for h in hs)):
                    xs = [h for h in hs if abs((h[2] + h[3]) / 2.0 - yrow) < 1e-3]
                    xmax = max(h[1] for h in xs)
                    p['cuts'].append((r[0] - 1.0, xmax, yrow - WIRE_GROOVE_W / 2, yrow + WIRE_GROOVE_W / 2, p['z0'] - 0.5, p['z0'] + WIRE_GROOVE_D))
                # liaison entre les deux rangees (serpentin)
                ys = sorted(set(round((h[2] + h[3]) / 2.0, 3) for h in hs))
                xl = min(h[0] for h in hs)
                p['cuts'].append((xl, xl + WIRE_GROOVE_W, ys[0] - WIRE_GROOVE_W / 2, ys[-1] + WIRE_GROOVE_W / 2, p['z0'] - 0.5, p['z0'] + WIRE_GROOVE_D))

# ------------------------- 3. objets Blender -------------------------------
scene = bpy.context.scene
if CLEAR_SCENE:
    clean_scene()
cols = []
for n in LEVEL_NAMES + ['8 - LED (posees dessus)']:
    c = bpy.data.collections.new(n)
    scene.collection.children.link(c)
    cols.append(c)
mats = {k: make_mat(k) for k in COLORS}


def boolean(ob, cutter, op):
    md = ob.modifiers.new('b', 'BOOLEAN')
    md.operation = op
    md.solver = 'EXACT'
    md.object = cutter


made = []
for idx, p in enumerate(parts):
    r0 = p['rects'][0]
    me = boxes_mesh(p['name'], [(r0[0], r0[1], r0[2], r0[3], p['z0'], p['z1'])])
    ob = bpy.data.objects.new(p['name'], me)
    scene.collection.objects.link(ob)
    tmp = []
    extra = [(r[0], r[1], r[2], r[3], p['z0'], p['z1']) for r in p['rects'][1:]]
    steps = [('UNION', [e]) for e in extra] + [('UNION', p['adds'])]
    # v2 : une decoupe par operation (des decoupes qui se chevauchent dans un meme objet font echouer le booleen exact)
    steps += [('DIFFERENCE', [c_]) for c_ in p['cuts']] if LED_STRIP else [('DIFFERENCE', p['cuts'])]
    for kind, lst in steps:
        if lst:
            cm = boxes_mesh('c_' + kind, lst)
            co = bpy.data.objects.new('c_' + kind, cm)
            scene.collection.objects.link(co)
            tmp.append(co)
            boolean(ob, co, kind)
    if tmp:
        dg = bpy.context.evaluated_depsgraph_get()
        ev = ob.evaluated_get(dg)
        me2 = bpy.data.meshes.new_from_object(ev)
        ob.modifiers.clear()
        ob.data = me2
        for co in tmp:
            bpy.data.objects.remove(co, do_unlink=True)
    ob.data.materials.clear()
    ob.data.materials.append(mats[p['mat']])
    ob.name = '%d_%s_%02d' % (p['lv'] + 1, p['name'], idx)
    ob.location.z = p['lv'] * EXPLODE_GAP
    scene.collection.objects.unlink(ob)
    cols[p['lv']].objects.link(ob)
    made.append(ob)

# ------------------------- 4. LED posees dessus ----------------------------
if LEDS_ON_TOP:
    def solid(name, x0, x1, y0, y1, z0, z1, mat):
        me = boxes_mesh(name, [(x0, x1, y0, y1, z0, z1)])
        me.materials.append(mats[mat])
        ob = bpy.data.objects.new(name, me)
        cols[7].objects.link(ob)

    def top_z(x, y):
        zs = [p['z1'] for p in parts for r in p['rects'] if r[0] <= x <= r[1] and r[2] <= y <= r[3]]
        return max(zs) if zs else 0.0

    pts = [(d['x'] * S, d['y'] * S, d['name']) for d in info['leds']]
    pts += [(5.8 * S, 2.0 * S, 'STATUT_PMOS'), (5.8 * S, -2.0 * S, 'STATUT_NMOS')]
    half = LED_SIZE / 2.0
    for X, Y, name in pts:
        Z0 = top_z(X, Y)
        i_ = half + LED_CLEAR
        o = i_ + RING_WALL
        zr = Z0 + RING_H
        solid('Cadre_%s_N' % name, X - o, X + o, Y + i_, Y + o, Z0, zr, 'ledring')
        solid('Cadre_%s_S' % name, X - o, X + o, Y - o, Y - i_, Z0, zr, 'ledring')
        solid('Cadre_%s_E' % name, X + i_, X + o, Y - i_, Y + i_, Z0, zr, 'ledring')
        solid('Cadre_%s_O' % name, X - o, X - i_, Y - i_, Y + i_, Z0, zr, 'ledring')
        solid('LED_%s' % name, X - half, X + half, Y - half, Y + half, Z0, Z0 + LED_H, 'led')

# --------------------- v2 : ruban dans les logements -----------------------
if LED_STRIP:
    def solid8(name, x0, x1, y0, y1, z0, z1, mat):
        me = boxes_mesh(name, [(x0, x1, y0, y1, z0, z1)])
        me.materials.append(mats[mat])
        ob = bpy.data.objects.new(name, me)
        ob.location.z = 1 * EXPLODE_GAP
        cols[7].objects.link(ob)
    zf = BASE[2] - POCKET_D           # fond des logements (haut des puits - profondeur)
    for st in strips:
        k = st['pocket']
        solid8('Ruban_%s_%s' % (st['tag'], st['col']), k[0] + STRIP_JEU, k[1] - STRIP_JEU, k[2] + STRIP_JEU, k[3] - STRIP_JEU,
               zf, zf + 1.6, 'strip')
        for i, x, y in st['leds']:
            solid8('LED_%02d_%s_%s' % (i, st['tag'], st['col']), x - 2.5, x + 2.5, y - 2.5, y + 2.5, zf + 1.6, zf + 3.2, 'led')
    print('Ruban : %d segments, %d LED' % (len(strips), sum(len(s_['leds']) for s_ in strips)))

# --------------------------- 5. camera + export ----------------------------
tgt = bpy.data.objects.new('Cible_camera', None)
tgt.location = (0, 0, BASE[-1] / 2)
cols[0].objects.link(tgt)
cam_data = bpy.data.cameras.new('Camera_inverseur')
cam_data.lens = 40
cam_data.clip_end = 5000
cam = bpy.data.objects.new('Camera_inverseur', cam_data)
cam.location = (-90 * S / 4, -170 * S / 4, BASE[-1] + 90 * S / 4)
trk = cam.constraints.new('TRACK_TO')
trk.target = tgt
trk.track_axis = 'TRACK_NEGATIVE_Z'
trk.up_axis = 'UP_Y'
cols[0].objects.link(cam)
scene.camera = cam
sun = bpy.data.objects.new('Soleil', bpy.data.lights.new('Soleil', 'SUN'))
sun.data.energy = 3.0
sun.rotation_euler = (math.radians(50), math.radians(10), math.radians(25))
cols[0].objects.link(sun)

if EXPORT_STL:
    os.makedirs(OUT_DIR, exist_ok=True)
    for lv in range(7):
        for ob in bpy.context.view_layer.objects:
            ob.select_set(False)
        sel = [ob for ob in cols[lv].objects if ob.type == 'MESH']
        if not sel:
            continue
        for ob in sel:
            ob.select_set(True)
        bpy.context.view_layer.objects.active = sel[0]
        fn = os.path.join(OUT_DIR, 'niveau_%d_%s.stl' % (lv + 1, LEVEL_NAMES[lv].split(' - ')[1].replace(' ', '_').replace('+', 'et')))
        bpy.ops.wm.stl_export(filepath=fn, export_selected_objects=True)
    print('STL ecrits dans', OUT_DIR)

_mini = 2 * (PEG_H + 0.4) + 1.2
for _n, _x in zip(LEVEL_NAMES, THK):
    if 0 < THK.index(_x) and _x < _mini and _n[0] not in '4':
        print('ATTENTION : %s fait %.0f mm, il en faut au moins %.1f avec PEG_H=%.1f (tenons dessus/dessous qui se croisent)' % (_n, _x, _mini, PEG_H))
print('Inverseur demontable : %d pieces, %d tenons/mortaises, hauteur totale %.0f mm' % (len(parts), n_peg, BASE[-1]))
if unsupported:
    print('ATTENTION pieces sans appui (a coller) :', unsupported)
if unpegged:
    print('Pieces tenues par leurs voisines (sans tenon propre) :', unpegged)