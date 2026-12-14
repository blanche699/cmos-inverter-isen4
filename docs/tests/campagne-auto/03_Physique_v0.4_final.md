## Tableau PC-01 (tolérances : Vout ±0,02 V, Id ±1 µA, régimes identiques)

| Vin (V) | Vout att. | Id att. (µA) | Régimes att. | pc: Vout / Id / N,P | android: Vout / Id / N,P | web: Vout / Id / N,P | Verdict |
|---|---|---|---|---|---|---|---|
| 0 | 3.30 | 0.0 | off,lin | 3.300 / 0.00 / off,lin | 3.300 / 0.00 / off,lin | 3.300 / 0.00 / off,lin | OK |
| 0.5 | 3.30 | 0.0 | off,lin | 3.300 / 0.00 / off,lin | 3.300 / 0.00 / off,lin | 3.300 / 0.00 / off,lin | OK |
| 1 | 3.27 | 10.5 | sat,lin | 3.267 / 10.47 / sat,lin | 3.267 / 10.47 / sat,lin | 3.267 / 10.47 / sat,lin | OK |
| 1.3 | 3.13 | 41.6 | sat,lin | 3.130 / 41.63 / sat,lin | 3.130 / 41.63 / sat,lin | 3.130 / 41.63 / sat,lin | OK |
| 1.5 | 2.90 | 73.3 | sat,lin | 2.901 / 73.28 / sat,lin | 2.901 / 73.28 / sat,lin | 2.901 / 73.28 / sat,lin | OK |
| 1.65 | 1.65 | 97.7 | sat,sat | 1.650 / 97.70 / sat,sat | 1.650 / 97.70 / sat,sat | 1.650 / 97.70 / sat,sat | OK |
| 1.8 | 0.40 | 73.3 | lin,sat | 0.399 / 73.28 / lin,sat | 0.399 / 73.28 / lin,sat | 0.399 / 73.28 / lin,sat | OK |
| 2 | 0.17 | 41.6 | lin,sat | 0.170 / 41.63 / lin,sat | 0.170 / 41.63 / lin,sat | 0.170 / 41.63 / lin,sat | OK |
| 2.3 | 0.03 | 10.5 | lin,sat | 0.033 / 10.47 / lin,sat | 0.033 / 10.47 / lin,sat | 0.033 / 10.47 / lin,sat | OK |
| 3.3 | 0.00 | 0.0 | lin,off | 0.000 / 0.00 / lin,off | 0.000 / 0.00 / lin,off | 0.000 / 0.00 / lin,off | OK |

## Seuil de basculement VM (tolérance ±0,01 V)

| Cas | Attendu | pc | android | web | Verdict |
|---|---|---|---|---|---|
| Vdd/2 (PC-03) | 1.65 | 1.6500 | 1.6500 | 1.6500 | OK |
| kp=80 (PC-14) | 1.44 | 1.4405 | 1.4405 | 1.4405 | OK |
| kn=80 (PC-15) | 1.86 | 1.8595 | 1.8595 | 1.8595 | OK |
| Vth=1,0 (PC-16) | 1.65 | 1.6500 | 1.6500 | 1.6500 | OK |

## Symétrie kn = kp (Id(1,65−d) = Id(1,65+d) et Vout(1,65−d) + Vout(1,65+d) = Vdd)

| d (V) | pc: ΔId (A) / ΣVout−3,3 (V) | android: ΔId (A) / ΣVout−3,3 (V) | web: ΔId (A) / ΣVout−3,3 (V) | Verdict |
|---|---|---|---|---|
| 0.35 | 6.8e-20 / -4.4e-16 | 6.8e-20 / -4.4e-16 | 6.8e-20 / -4.4e-16 | OK |
| 0.65 | 5.8e-20 / 4.4e-16 | 5.8e-20 / 4.4e-16 | 5.8e-20 / 4.4e-16 | OK |
| 0.15 | 5.4e-20 / -4.4e-16 | 5.4e-20 / -4.4e-16 | 5.4e-20 / -4.4e-16 | OK |
| 0.05 | 1.4e-20 / 0.0e+00 | 1.4e-20 / 0.0e+00 | 1.4e-20 / 0.0e+00 | OK |

## Comparaison croisée PC / Android / web (tous les cas « solve » et « vm »)

| Cas | Entrée | pc | android | web | Écart max |
|---|---|---|---|---|---|
| PC01_0 | 0 | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| PC01_0.5 | 0.5 | Vin=0.500 Vout=3.3000 Id=0.000µA off,lin | Vin=0.500 Vout=3.3000 Id=0.000µA off,lin | Vin=0.500 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| PC01_1 | 1 | Vin=1.000 Vout=3.2670 Id=10.470µA sat,lin | Vin=1.000 Vout=3.2670 Id=10.470µA sat,lin | Vin=1.000 Vout=3.2670 Id=10.470µA sat,lin | 0.00e+00 |
| PC01_1.3 | 1.3 | Vin=1.300 Vout=3.1301 Id=41.634µA sat,lin | Vin=1.300 Vout=3.1301 Id=41.634µA sat,lin | Vin=1.300 Vout=3.1301 Id=41.634µA sat,lin | 0.00e+00 |
| PC01_1.5 | 1.5 | Vin=1.500 Vout=2.9011 Id=73.283µA sat,lin | Vin=1.500 Vout=2.9011 Id=73.283µA sat,lin | Vin=1.500 Vout=2.9011 Id=73.283µA sat,lin | 0.00e+00 |
| PC01_1.65 | 1.65 | Vin=1.650 Vout=1.6500 Id=97.696µA sat,sat | Vin=1.650 Vout=1.6500 Id=97.696µA sat,sat | Vin=1.650 Vout=1.6500 Id=97.696µA sat,sat | 0.00e+00 |
| PC01_1.8 | 1.8 | Vin=1.800 Vout=0.3989 Id=73.283µA lin,sat | Vin=1.800 Vout=0.3989 Id=73.283µA lin,sat | Vin=1.800 Vout=0.3989 Id=73.283µA lin,sat | 0.00e+00 |
| PC01_2 | 2 | Vin=2.000 Vout=0.1699 Id=41.634µA lin,sat | Vin=2.000 Vout=0.1699 Id=41.634µA lin,sat | Vin=2.000 Vout=0.1699 Id=41.634µA lin,sat | 0.00e+00 |
| PC01_2.3 | 2.3 | Vin=2.300 Vout=0.0330 Id=10.470µA lin,sat | Vin=2.300 Vout=0.0330 Id=10.470µA lin,sat | Vin=2.300 Vout=0.0330 Id=10.470µA lin,sat | 0.00e+00 |
| PC01_3.3 | 3.3 | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | 0.00e+00 |
| X_0.7 | 0.7 | Vin=0.700 Vout=3.3000 Id=0.000µA off,lin | Vin=0.700 Vout=3.3000 Id=0.000µA off,lin | Vin=0.700 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| X_2.6 | 2.6 | Vin=2.600 Vout=0.0000 Id=0.000µA lin,off | Vin=2.600 Vout=0.0000 Id=0.000µA lin,off | Vin=2.600 Vout=0.0000 Id=0.000µA lin,off | 0.00e+00 |
| X_1.646 | 1.646 | Vin=1.646 Vout=1.8323 Id=97.690µA sat,sat | Vin=1.646 Vout=1.8323 Id=97.690µA sat,sat | Vin=1.646 Vout=1.8323 Id=97.690µA sat,sat | 0.00e+00 |
| X_1.6 | 1.6 | Vin=1.600 Vout=2.6357 Id=91.675µA sat,lin | Vin=1.600 Vout=2.6357 Id=91.675µA sat,lin | Vin=1.600 Vout=2.6357 Id=91.675µA sat,lin | 0.00e+00 |
| X_1.7 | 1.7 | Vin=1.700 Vout=0.6643 Id=91.675µA lin,sat | Vin=1.700 Vout=0.6643 Id=91.675µA lin,sat | Vin=1.700 Vout=0.6643 Id=91.675µA lin,sat | 0.00e+00 |
| X_0.69 | 0.69 | Vin=0.690 Vout=3.3000 Id=0.000µA off,lin | Vin=0.690 Vout=3.3000 Id=0.000µA off,lin | Vin=0.690 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| X_0.71 | 0.71 | Vin=0.710 Vout=3.3000 Id=0.012µA sat,lin | Vin=0.710 Vout=3.3000 Id=0.012µA sat,lin | Vin=0.710 Vout=3.3000 Id=0.012µA sat,lin | 0.00e+00 |
| SYM_m0.35 | 1.3 | Vin=1.300 Vout=3.1301 Id=41.634µA sat,lin | Vin=1.300 Vout=3.1301 Id=41.634µA sat,lin | Vin=1.300 Vout=3.1301 Id=41.634µA sat,lin | 0.00e+00 |
| SYM_p0.35 | 2.0 | Vin=2.000 Vout=0.1699 Id=41.634µA lin,sat | Vin=2.000 Vout=0.1699 Id=41.634µA lin,sat | Vin=2.000 Vout=0.1699 Id=41.634µA lin,sat | 0.00e+00 |
| SYM_m0.65 | 1.0 | Vin=1.000 Vout=3.2670 Id=10.470µA sat,lin | Vin=1.000 Vout=3.2670 Id=10.470µA sat,lin | Vin=1.000 Vout=3.2670 Id=10.470µA sat,lin | 0.00e+00 |
| SYM_p0.65 | 2.3 | Vin=2.300 Vout=0.0330 Id=10.470µA lin,sat | Vin=2.300 Vout=0.0330 Id=10.470µA lin,sat | Vin=2.300 Vout=0.0330 Id=10.470µA lin,sat | 0.00e+00 |
| SYM_m0.15 | 1.5 | Vin=1.500 Vout=2.9011 Id=73.283µA sat,lin | Vin=1.500 Vout=2.9011 Id=73.283µA sat,lin | Vin=1.500 Vout=2.9011 Id=73.283µA sat,lin | 0.00e+00 |
| SYM_p0.15 | 1.8 | Vin=1.800 Vout=0.3989 Id=73.283µA lin,sat | Vin=1.800 Vout=0.3989 Id=73.283µA lin,sat | Vin=1.800 Vout=0.3989 Id=73.283µA lin,sat | 0.00e+00 |
| SYM_m0.05 | 1.6 | Vin=1.600 Vout=2.6357 Id=91.675µA sat,lin | Vin=1.600 Vout=2.6357 Id=91.675µA sat,lin | Vin=1.600 Vout=2.6357 Id=91.675µA sat,lin | 0.00e+00 |
| SYM_p0.05 | 1.7 | Vin=1.700 Vout=0.6643 Id=91.675µA lin,sat | Vin=1.700 Vout=0.6643 Id=91.675µA lin,sat | Vin=1.700 Vout=0.6643 Id=91.675µA lin,sat | 0.00e+00 |
| VM_def |  | VM=1.6500 | VM=1.6500 | VM=1.6500 | 0.00e+00 |
| VM_kp80 |  | VM=1.4405 | VM=1.4405 | VM=1.4405 | 0.00e+00 |
| VM_kn80 |  | VM=1.8595 | VM=1.8595 | VM=1.8595 | 0.00e+00 |
| VM_vth1 |  | VM=1.6500 | VM=1.6500 | VM=1.6500 | 0.00e+00 |
| VTH1_0.9 | 0.9 | Vin=0.900 Vout=3.3000 Id=0.000µA off,lin | Vin=0.900 Vout=3.3000 Id=0.000µA off,lin | Vin=0.900 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| VTH1_0.99 | 0.99 | Vin=0.990 Vout=3.3000 Id=0.000µA off,lin | Vin=0.990 Vout=3.3000 Id=0.000µA off,lin | Vin=0.990 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| VTH1_1.0 | 1.0 | Vin=1.000 Vout=3.3000 Id=0.000µA off,lin | Vin=1.000 Vout=3.3000 Id=0.000µA off,lin | Vin=1.000 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| VTH1_1.65 | 1.65 | Vin=1.650 Vout=1.6500 Id=45.736µA sat,sat | Vin=1.650 Vout=1.6500 Id=45.736µA sat,sat | Vin=1.650 Vout=1.6500 Id=45.736µA sat,sat | 0.00e+00 |
| KP80_1.65 | 1.65 | Vin=1.650 Vout=0.2489 Id=41.607µA lin,sat | Vin=1.650 Vout=0.2489 Id=41.607µA lin,sat | Vin=1.650 Vout=0.2489 Id=41.607µA lin,sat | 0.00e+00 |
| KP80_1.44 | 1.44 | Vin=1.440 Vout=1.4634 Id=58.767µA sat,sat | Vin=1.440 Vout=1.4634 Id=58.767µA sat,sat | Vin=1.440 Vout=1.4634 Id=58.767µA sat,sat | 0.00e+00 |
| EDGE_vth_vdd2_1.65 | 1.65 | Vin=1.650 Vout=1.6500 Id=0.000µA off,off | Vin=1.650 Vout=1.6500 Id=0.000µA off,off | Vin=1.650 Vout=1.6500 Id=0.000µA off,off | 0.00e+00 |
| EDGE_vth_vdd2_vm |  | VM=1.6500 | VM=1.6500 | VM=1.6500 | 0.00e+00 |
| EDGE_vth2_1.65 | 1.65 | Vin=1.650 Vout=1.6500 Id=0.000µA off,off | Vin=1.650 Vout=1.6500 Id=0.000µA off,off | Vin=1.650 Vout=1.6500 Id=0.000µA off,off | 0.00e+00 |
| EDGE_vth2_1.0 | 1.0 | Vin=1.000 Vout=3.3000 Id=0.000µA off,lin | Vin=1.000 Vout=3.3000 Id=0.000µA off,lin | Vin=1.000 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| EDGE_vth2_vm |  | VM=1.6500 | VM=1.6500 | VM=1.6500 | 0.00e+00 |
| EDGE_vth0_0 | 0 | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| EDGE_vth0_3.3 | 3.3 | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | 0.00e+00 |
| EDGE_vth0_1.65 | 1.65 | Vin=1.650 Vout=1.6500 Id=294.711µA sat,lin | Vin=1.650 Vout=1.6500 Id=294.711µA sat,lin | Vin=1.650 Vout=1.6500 Id=294.711µA sat,lin | 0.00e+00 |
| EDGE_vth0_vm |  | VM=1.6500 | VM=1.6500 | VM=1.6500 | 0.00e+00 |
| EDGE_kn_tiny_1.65 | 1.65 | Vin=1.650 Vout=3.3000 Id=0.000µA sat,lin | Vin=1.650 Vout=3.3000 Id=0.000µA sat,lin | Vin=1.650 Vout=3.3000 Id=0.000µA sat,lin | 0.00e+00 |
| EDGE_kn_tiny_vm |  | VM=2.6000 | VM=2.6000 | VM=2.6000 | 0.00e+00 |
| EDGE_kp_tiny_1.65 | 1.65 | Vin=1.650 Vout=0.0000 Id=0.000µA lin,sat | Vin=1.650 Vout=0.0000 Id=0.000µA lin,sat | Vin=1.650 Vout=0.0000 Id=0.000µA lin,sat | 0.00e+00 |
| EDGE_kn0_1.65 | 1.65 | Vin=1.650 Vout=3.3000 Id=0.000µA sat,lin | Vin=1.650 Vout=3.3000 Id=0.000µA sat,lin | Vin=1.650 Vout=3.3000 Id=0.000µA sat,lin | 0.00e+00 |
| EDGE_kn0_vm |  | VM=2.6000 | VM=2.6000 | VM=2.6000 | 0.00e+00 |
| EDGE_lam0_1.65 | 1.65 | Vin=1.650 Vout=2.3500 Id=90.250µA sat,lin | Vin=1.650 Vout=2.3500 Id=90.250µA sat,lin | Vin=1.650 Vout=2.3500 Id=90.250µA sat,lin | 0.00e+00 |
| EDGE_vin_neg | -1 | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | 0.00e+00 |
| EDGE_vin_over | 5 | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | 0.00e+00 |
| EDGE_vin_NaN | NaN | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | Vin=0.000 Vout=3.3000 Id=0.000µA off,lin | Vin=NaN Vout=3.3000 Id=NaNµA sat,sat | 0.00e+00 |
| EDGE_vin_inf | Infinity | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | Vin=3.300 Vout=0.0000 Id=0.000µA lin,off | 0.00e+00 |
| EDGE_vdd5_vm |  | VM=2.5000 | VM=2.5000 | VM=2.5000 | 0.00e+00 |

## Monotonie (pas 1 mV) et convergence de la bissection

| Cas | pc | android | web |
|---|---|---|---|
| MONO_def | hausse max 0.0e+00 V ; saut max 0.046 V à 1.651 V ; 16 ms | hausse max 0.0e+00 V ; saut max 0.046 V à 1.651 V ; 18 ms | hausse max 0.0e+00 V ; saut max 0.046 V à 1.651 V ; 30 ms |
| MONO_kp80 | hausse max 0.0e+00 V ; saut max 0.048 V à 1.428 V ; 7 ms | hausse max 0.0e+00 V ; saut max 0.048 V à 1.428 V ; 6 ms | hausse max 0.0e+00 V ; saut max 0.048 V à 1.428 V ; 16 ms |
| MONO_vth0 | hausse max 0.0e+00 V ; saut max 0.024 V à 1.651 V ; 8 ms | hausse max 0.0e+00 V ; saut max 0.024 V à 1.651 V ; 8 ms | hausse max 0.0e+00 V ; saut max 0.024 V à 1.651 V ; 25 ms |
| RES_def | résidu relatif max 6.2e-10 (à 0.701 V, 7.2e-20 A) | résidu relatif max 6.2e-10 (à 0.701 V, 7.2e-20 A) | résidu relatif max 6.2e-10 (à 0.701 V, 7.2e-20 A) |
| RES_kp80 | résidu relatif max 2.5e-10 (à 0.701 V, 2.9e-20 A) | résidu relatif max 2.5e-10 (à 0.701 V, 2.9e-20 A) | résidu relatif max 2.5e-10 (à 0.701 V, 2.9e-20 A) |
| RES_kntiny | résidu relatif max 4.9e-05 (à 2.027 V, 5.1e-20 A) | résidu relatif max 4.9e-05 (à 2.027 V, 5.1e-20 A) | résidu relatif max 4.9e-05 (à 2.027 V, 5.1e-20 A) |

## parse() (PC et Android)

| Cas | Entrée | PC | Android |
|---|---|---|---|
| P_ok | `CMOS,1650,1712` | [1.65, 1.712] | [1.65, 1.712] |
| P_vinonly | `CMOS,1650` | [1.65, "NaN"] | [1.65, "NaN"] |
| P_abc | `CMOS,abc` | null | null |
| P_empty | `<empty>` | null | null |
| P_cmos_only | `CMOS,` | null | null |
| P_commas | `CMOS,,,` | null | null |
| P_partial | `CMOS,16` | [0.016, "NaN"] | [0.016, "NaN"] |
| P_trailing_comma | `CMOS,1650,` | [1.65, "NaN"] | [1.65, "NaN"] |
| P_vout_abc | `CMOS,1650,abc` | null | null |
| P_nan | `CMOS,NaN` | null | null |
| P_inf | `CMOS,Infinity` | null | null |
| P_hex | `CMOS,0x10` | null | null |
| P_neg | `CMOS,-500,99999` | null | null |
| P_space | `CMOS, 1650 , 1700` | null | null |
| P_lower | `cmos,1650` | null | null |
| P_two_lines | `CMOS,1650\nCMOS,1700` | null | null |
| P_exp | `CMOS,1e400` | null | null |
| P_null | `<null>` | null | null |
| P_suffix_d | `CMOS,1650d` | null | null |

**Vérifications attendues en échec : aucune**
