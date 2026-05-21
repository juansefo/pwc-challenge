# Countries API — Business Context

## Source

**URL:** `https://raw.githubusercontent.com/mledoze/countries/master/countries.json`  
**Format:** JSON array — one object per country/territory  
**Total entries:** 250  
**Cache policy:** Fetched once at startup and held in memory for the lifetime of the application (`Mono.cache()`).

---

## What We Currently Use

The application reads two fields per entry to build the routing graph:

| Field | Type | Description |
|---|---|---|
| `cca3` | `String` | ISO 3166-1 alpha-3 country code — used as the node identifier (e.g. `"DEU"`, `"FRA"`) |
| `borders` | `List<String>` | List of `cca3` codes for countries that share a land border — used as the adjacency list (edges) |

From these two fields we build a `CountryGraph` of **250 nodes** and roughly **600 directed edges** (border relationships are bidirectional in the data, so each land border appears in both countries' lists).

---

## Full Data Available from the API

Every entry exposes the following fields. None of these are currently used by the application but all are available for future features.

### Identity & Classification

| Field | Example | Description |
|---|---|---|
| `cca2` | `"DE"` | ISO 3166-1 alpha-2 code (2-letter) |
| `cca3` | `"DEU"` | ISO 3166-1 alpha-3 code (3-letter) — **used by this app** |
| `ccn3` | `"276"` | ISO 3166-1 numeric code |
| `cioc` | `"GER"` | International Olympic Committee code |
| `tld` | `[".de"]` | Top-level internet domains |
| `altSpellings` | `["DE", "Federal Republic of Germany"]` | Alternative name variants |
| `flag` | `"🇩🇪"` | Unicode emoji flag |
| `status` | `"officially-assigned"` | Assignment status: `officially-assigned` or `user-assigned` |

### Name

```json
"name": {
  "common": "Germany",
  "official": "Federal Republic of Germany",
  "native": {
    "deu": { "official": "Bundesrepublik Deutschland", "common": "Deutschland" }
  }
}
```

| Sub-field | Description |
|---|---|
| `name.common` | Common English name |
| `name.official` | Full official English name |
| `name.native` | Official and common names in each native language (keyed by ISO 639-3 language code) |

### Geography

| Field | Example | Description |
|---|---|---|
| `region` | `"Europe"` | One of: Africa, Americas, Antarctic, Asia, Europe, Oceania |
| `subregion` | `"Western Europe"` | 24 subregions (e.g. Central Asia, Caribbean, Southern Europe) |
| `latlng` | `[51.0, 9.0]` | Geographic center — latitude and longitude |
| `landlocked` | `false` | Whether the country has no coastline |
| `borders` | `["AUT","BEL","CZE",...]` | Neighboring countries by land — **used by this app** |
| `area` | `357114` | Surface area in km² |
| `capital` | `["Berlin"]` | Capital city or cities (some countries have multiple) |

### Political

| Field | Example | Description |
|---|---|---|
| `independent` | `true` | Whether recognized as a sovereign state |
| `unMember` | `true` | Whether a UN member state |
| `unRegionalGroup` | `"Western European and Others Group"` | UN regional bloc membership |

### Economy & Contact

| Field | Example | Description |
|---|---|---|
| `currencies` | `{ "EUR": { "name": "Euro", "symbol": "€" } }` | All accepted currencies with name and symbol |
| `idd` | `{ "root": "+4", "suffixes": ["9"] }` | International dialing code (root + suffix = +49) |

### Language & Culture

| Field | Example | Description |
|---|---|---|
| `languages` | `{ "deu": "German" }` | Official languages (keyed by ISO 639-3 code) |
| `translations` | `{ "spa": { "official": "...", "common": "Alemania" }, ... }` | Country name translated into ~30 languages |
| `demonyms` | `{ "eng": { "f": "German", "m": "German" } }` | How to refer to citizens in English and French |

---

## Dataset Statistics

| Metric | Count |
|---|---|
| Total entries | 250 |
| Countries with at least one land border | 165 |
| Countries/territories with no land borders (islands, enclaves) | 85 |
| Landlocked countries | 45 |
| UN member states | 194 |
| Independent sovereign states | 194 |
| Unique currencies | 162 |
| Unique official languages | 155 |
| Geographic regions | 6 |
| Subregions | 24 |
| Country with most borders | China (`CHN`) — 16 neighbors |

---

## Routing Constraints

The current routing feature derives directly from the `borders` field:

- **No route possible** for the 85 entries that have an empty or absent `borders` list (islands, overseas territories, city-states with no land neighbors). Examples: Australia (`AUS`), Japan (`JPN`), United Kingdom (`GBR`), New Zealand (`NZL`).
- **Landlocked countries** (`landlocked: true`) can still be routed through — they have borders, they just have no coast. Examples: Switzerland (`CHE`), Hungary (`HUN`), Bolivia (`BOL`).
- **Non-independent territories** (e.g. Aruba `ABW`, Gibraltar `GIB`) are present in the graph as nodes but generally have no land borders.

---

## Potential Future Features

The unexploited fields open several natural extensions:

| Feature | Fields needed |
|---|---|
| Return country name alongside cca3 in the route response | `name.common` |
| Filter routes by region or subregion | `region`, `subregion` |
| Estimate travel distance between capitals | `latlng`, `capital` |
| Display dialing codes or currencies for each stop on a route | `idd`, `currencies` |
| Multilingual route response (localized country names) | `translations` |
| Flag emoji per country in the route | `flag` |
| Exclude non-UN or non-independent territories from routing | `unMember`, `independent` |
