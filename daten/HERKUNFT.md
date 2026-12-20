# Herkunft der Rohdaten

Beide Dateien sind unveränderte Antworten der Indicators API der Weltbank.
Sie sind die Grundlage für die Länder, Aggregate und Jahreswerte der
Anwendung.

## Dateien

| Datei | Inhalt | Abruf |
|---|---|---|
| `weltbank_EN.GHG.CO2.MT.CE.AR5_2026-12-14.json` | CO2-Emissionen aller Länder und Aggregate, 1960 bis 2025 | `https://api.worldbank.org/v2/country/all/indicator/EN.GHG.CO2.MT.CE.AR5?source=2&format=json&per_page=20000&date=1960:2025` |
| `weltbank_laenderliste_2026-12-14.json` | Länderliste mit Region und Einkommensgruppe | `https://api.worldbank.org/v2/country?format=json&per_page=400` |

Abgerufen am 14.12.2026 ohne API-Schlüssel.

## Indikator

- Kennung: EN.GHG.CO2.MT.CE.AR5
- Bezeichnung: Carbon dioxide (CO2) emissions (total) excluding LULUCF (Mt CO2e)
- Quelle: World Development Indicators (Quelle 2), Stand der Weltbank 11.11.2026
- Einheit: Megatonnen CO2-Äquivalent
- Umfang: 17.556 Datensätze, davon 13.805 mit Wert

## Prüfwerte beim Abruf

| Prüfung | Wert |
|---|---|
| Welt 2024 | 39632,6642185422 Mt |
| Deutschland 2024 | 579,9356 Mt |
| Einträge in der Länderliste | 296 |
| SHA-256 Indikator | `96b42bdba40e028c349e65b0ed1abc65521de636e21738e8820ff5be88ab5f36` |
| SHA-256 Länderliste | `c9acf3932785191a649cbc04c3056af4cf64a236e5c3b49d49be25ddb0440bce` |

## Lizenz

World Bank, World Development Indicators, CC BY 4.0
(https://creativecommons.org/licenses/by/4.0/).
