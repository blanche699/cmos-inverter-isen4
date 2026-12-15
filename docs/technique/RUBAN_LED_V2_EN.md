# LED strip and scale model v2 (KAN-81, KAN-34)

*Version 0.2, 15/12/2026, Yahn. Chosen by Yahn; approved by Donald when he merges pull request #19, then presented to Mr Marietti. v0.2: scale model v2 modelled.*

Full drawings of model v2 (exploded view, numbered top view, cross-section): `21_EmbeddedSystems_CMOS_DossierArchitecture_v0.1.html`, in this folder (in French).

## 1. Why v1 is too small

The WS2812 strip we ordered has 120 LEDs over 2 m, i.e. **one LED every 16.7 mm**. On scale model v1 (79.2 × 114.4 × 102 mm):

- a gate finger is 4.8 × 28.8 mm: only one LED fits, so the channel cannot light up gradually;
- source to drain is only 15 mm: less than the LED pitch, so the carriers cannot be shown moving.

## 2. What v2 will use

| Item | Choice |
| --- | --- |
| Scale | v1 × 3 in length and width (343.2 × 237.6 mm), × 2 in height |
| Layer 3 (active areas + poly) | printed in **translucent PETG** (already on the purchase list) |
| Base plate | split into two halves of 237.6 × 171.5 mm (NMOS / PMOS) to fit a 256 mm print bed |
| Pockets | 11 × 84.3 mm, 4 mm deep, in the top of the wells; a 7 mm wire hole at the input end of each segment, through the well and the plate; 9 × 5 mm grooves under the plate up to the edge |
| Strip | 10 segments of 5 LEDs, set into the top of the wells, LEDs facing up, one segment under each S1, G1, D, G2, S2 of each transistor |
| LEDs used | 50 of 120 (70 spare) |
| Wiring | a single data line from PA8 (D6), through the SN74AHCT125N and 330 Ω, laid out as a serpentine |
| Status LEDs | 4: NMOS state, PMOS state (on the taps), IN (metal 1 bar), OUT (metal 2) |

## 3. LED order on the data line (for the firmware)

| LED | Transistor | Area | Effect |
| --- | --- | --- | --- |
| 0–4 | NMOS | source S1 | carriers |
| 5–9 | NMOS | gate G1 | channel + carriers |
| 10–14 | NMOS | drain D | carriers |
| 15–19 | NMOS | gate G2 | channel + carriers |
| 20–24 | NMOS | source S2 | carriers |
| 25–49 | PMOS | same order (S1, G1, D, G2, S2) | same |

Every other segment is mounted the other way round (serpentine): LEDs 0 to 4 run one way, 5 to 9 the other way, and so on.

## 4. Effect rules

| Effect | Proposed rule |
| --- | --- |
| 2 · Channel | on each gate, 0 to 5 LEDs lit: one more every 0.52 V above Vth (0.70 / 1.22 / 1.74 / 2.26 / 2.78 V), the same thresholds as the gauge in the apps |
| 3 · Carriers | on each of the 5 rows, a dot moves source → gate → drain; blue (electrons) on the NMOS, red (holes) on the PMOS; speed proportional to Id, stopped when Id = 0 |
| 4 · State | one LED per transistor: red = off, orange = linear, green = saturated (to match the apps' colours) |
| IN / OUT | brightness proportional to Vin and Vout |

## 5. Power

- 50 LEDs at full white: about 3 A, more than the 2 A fuse.
- Limit to set in the firmware: **40 % brightness**, about 1.2 A in the worst case. In normal use only a few coloured LEDs are lit.

## 6. Status LEDs: two options

The four 5 mm RGB LEDs we ordered need 3 outputs each (12 pins). A simpler option: cut 4 more LEDs from the strip (LEDs 50 to 53, on the same data line) and keep the 5 mm LEDs as spares. To be decided with Adel (KAN-34, KAN-26).

## 7. Model v2 (done on 15/12/2026)

- Script: `3d/blender/cmos_v2_ruban.py`, based on the v1 script (SCALE = 12 instead of 4, thicknesses doubled, `LED_STRIP` and `SPLIT_PLATE` options).
- Blender file: `3d/blender/demo_cmos_v2.blend` ("8 – LED" collection now holds the strip).
- STL: `3d/stl/v2/`, one file per layer; 64 parts, 112 pegs and sockets, all parts closed. Pegs are moved so that none falls into a pocket.
- Total height: 132 mm. Longest part: metal 2 OUT, 252 mm.

## 8. Next steps

- Yahn (KAN-81): check v2 in Blender, then print a test piece (one well + one active area) to check the fit and the light through the PETG.
- Adel (KAN-34): strip driver using the LED order above and the brightness limit.
- KAN-26: add the strip, the SN74AHCT125N and the status LEDs to the circuit diagram.
