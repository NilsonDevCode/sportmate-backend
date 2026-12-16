# SportMate — Geography data

## Sources and attribution

- Instituto Nacional de Estadística (INE), *Relación de municipios y sus códigos a 1 de enero de 2026*, `relacion_municipios(1).zip`, specifically `DATOS/diccionario26.xlsx` and `DATOS/26codmun.xlsx`. Source: https://www.ine.es/dyngs/INEbase/es/operacion.htm?c=Estadistica_C&cid=1254736177031&idp=1254734710990
- Instituto Nacional de Estadística (INE), *Nomenclátor: Población por unidad poblacional, 1 de enero de 2025*, `Nacional_2025.zip`, specifically `Nomdef2025_sex.txt`. Source: https://www.ine.es/dyngs/INEbase/operacion.htm?c=Estadistica_C&cid=1254736177010&idp=1254735572981
- Instituto Nacional de Estadística (INE), *Relación de provincias por comunidades autónomas y sus códigos*. Source: https://www.ine.es/daco/daco42/codmun/cod_ccaa_provincia.htm
- GeoNames, *Postal Code dataset — Spain*, `ES.zip`, supplied snapshot, `ES.txt`. Source: https://download.geonames.org/export/zip/ES.zip and https://www.geonames.org/
- Ayuntamiento de Elche, local names and variants (El Altet / L'Altet, Els Bassars / Balsares, etc.): https://www.elche.es/pedanias/laltet/ and https://www.elche.es/servicios-sociales/directorio-de-centros/ and https://www.elche.es/movilidad/autobus-a-pedanias/

INE general reuse license for statistical data: Creative Commons Attribution 4.0 (CC BY 4.0), unless otherwise stated. https://www.ine.es/aviso_legal/
GeoNames dataset license: CC BY 4.0 as stated in the supplied archive's `readme.txt` and the official postal dataset documentation at https://download.geonames.org/export/zip/readme.txt. License: https://creativecommons.org/licenses/by/4.0/

This catalogue is derived and modified by SportMate; it is not an official product of INE, GeoNames or any municipality. Original names and INE codes are retained for municipalities and localities. Display names, search names, postal links and duplicate suppression are SportMate transformations. Postal information is incomplete and is not an official Correos postcode validation service. Preserve these attributions in the repository and display appropriate attribution in the clients.

## Initial migrations

`V1__create_geography_tables.sql` creates the six tables. `V2__seed_administrative_geography.sql`, `V3__seed_localities.sql` and `V4__seed_postal_codes.sql` contain deterministic data generated from the original archives. The numeric IDs derive from source codes (except country and postal association IDs); source codes remain text to preserve leading zeroes. Ceuta and Melilla are represented using the INE's statistical province codes 51 and 52; they are autonomous cities, not provinces.

Localities retain collective entities, singular entities and distinct named population nuclei. A same-name nucleus is suppressed only if it duplicates its own singular parent; municipal totals and dispersed-population statistical records are excluded. `parent_id` and `kind` reflect the INE statistical hierarchy, not the administrative or service-area boundaries of a town hall. They are for disambiguation; do not infer permissions or aggregate event scopes from them without an explicit business rule. Different places with the same name retain separate IDs.

Postal matches require the same known municipality and a unique normalized name match, optionally after removing trailing qualifiers that repeat the municipality or describe a generic settlement type. A small explicit set of local aliases is included. No fuzzy similarity or coordinates are used. If a municipality/postcode pair has no reliable locality match and no detected contradictory municipality name, a municipality-only association is retained with `locality_id = NULL`. Do not return this as a precise locality match. Rows missing an INE municipality code or with a conflicting postal prefix are excluded for review, even though some cross-province postal associations may be legitimate. A municipality fallback is also suppressed where an unmatched source place name coincides with another municipality in that province and no direct locality match exists for that pair. Even unique matches and fallback records remain GeoNames-derived, not individually certified by Correos.

## Reproducing the initial import

Python is an offline generation tool only; it is not a backend runtime dependency. From the repository root, with Python 3 and openpyxl installed:

```powershell
py -m pip install openpyxl
py .\scripts\geography\generate_geography.py `
    --municipalities "C:\path\relacion_municipios(1).zip" `
    --localities "C:\path\Nacional_2025.zip" `
    --postals "C:\path\ES.zip" `
    --output "C:\path\generated-geography"
```

Compare the source SHA-256 values and counts in `geography_import_report.json`. `unresolved_postal_rows.csv` lists source rows requiring review; it is not imported. The schema migration V1 is maintained separately and is not overwritten by the generator. Once a Flyway version is applied, do not edit or regenerate it in place. Future data updates require new versioned migrations and must preserve referenced IDs.


## Client attribution and licensing scope

The Android and Compose Desktop applications must preserve appropriate attribution to INE and GeoNames, identify SportMate's transformations and provide the applicable source and license links.

The catalogue is not endorsed by INE, GeoNames, Correos or any municipality.

Municipal websites are used as references for geographical names and variants. Their inclusion does not imply a general license to redistribute website content, images or institutional branding.

The geographical data licenses apply to the relevant third-party data. They do not establish a license for the SportMate application source code.
