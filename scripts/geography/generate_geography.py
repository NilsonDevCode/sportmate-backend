"""Generate immutable initial SportMate geography seed migrations from the supplied snapshots.
Run with Python 3 and openpyxl. Do not regenerate applied Flyway versions for later updates.
"""
import argparse
import csv
import hashlib
import io
import json
import re
import unicodedata
from collections import Counter, defaultdict
from pathlib import Path
from zipfile import ZipFile

from openpyxl import load_workbook

# INE: https://www.ine.es/daco/daco42/codmun/cod_ccaa_provincia.htm
# Ceuta and Melilla are statistical province equivalents, not administrative provinces.
TERRITORIES = {
    '01': ('Andalucía', {'04': 'Almería', '11': 'Cádiz', '14': 'Córdoba', '18': 'Granada', '21': 'Huelva', '23': 'Jaén', '29': 'Málaga', '41': 'Sevilla'}),
    '02': ('Aragón', {'22': 'Huesca', '44': 'Teruel', '50': 'Zaragoza'}),
    '03': ('Principado de Asturias', {'33': 'Asturias'}),
    '04': ('Illes Balears', {'07': 'Illes Balears'}),
    '05': ('Canarias', {'35': 'Las Palmas', '38': 'Santa Cruz de Tenerife'}),
    '06': ('Cantabria', {'39': 'Cantabria'}),
    '07': ('Castilla y León', {'05': 'Ávila', '09': 'Burgos', '24': 'León', '34': 'Palencia', '37': 'Salamanca', '40': 'Segovia', '42': 'Soria', '47': 'Valladolid', '49': 'Zamora'}),
    '08': ('Castilla-La Mancha', {'02': 'Albacete', '13': 'Ciudad Real', '16': 'Cuenca', '19': 'Guadalajara', '45': 'Toledo'}),
    '09': ('Cataluña', {'08': 'Barcelona', '17': 'Girona', '25': 'Lleida', '43': 'Tarragona'}),
    '10': ('Comunitat Valenciana', {'03': 'Alicante/Alacant', '12': 'Castellón/Castelló', '46': 'Valencia/València'}),
    '11': ('Extremadura', {'06': 'Badajoz', '10': 'Cáceres'}),
    '12': ('Galicia', {'15': 'A Coruña', '27': 'Lugo', '32': 'Ourense', '36': 'Pontevedra'}),
    '13': ('Comunidad de Madrid', {'28': 'Madrid'}),
    '14': ('Región de Murcia', {'30': 'Murcia'}),
    '15': ('Comunidad Foral de Navarra', {'31': 'Navarra'}),
    '16': ('País Vasco', {'01': 'Araba/Álava', '48': 'Bizkaia', '20': 'Gipuzkoa'}),
    '17': ('La Rioja', {'26': 'La Rioja'}),
    '18': ('Ceuta', {'51': 'Ceuta'}),
    '19': ('Melilla', {'52': 'Melilla'}),
}
ARTICLES = {'el', 'la', 'los', 'las', 'els', 'les', 'es', 'sa', 'ses', 'sos', 'a', 'o', 'as', 'os', 'l', "l'", "s'"}
LOWER_WORDS = ARTICLES | {'de', 'del', 'dels', 'da', 'do', 'das', 'dos', 'en', 'y', 'i', 'e', 'and', 'd'}
# Explicit local variants supported by Ayuntamiento de Elche sources, not fuzzy matches.
# https://www.elche.es/pedanias/laltet/
# https://www.elche.es/servicios-sociales/directorio-de-centros/
LOCAL_ALIASES = {
    '03065000400': ('El Altet', "L'Altet"),
    '03065000402': ('Balsares', 'Los Balsares', 'Balsares, Los (Altet)', 'Els Bassars'),
    '03065000700': ('Las Bayas',),
    '03065001100': ('Elche', 'Elx'),
    '03065001600': ('La Marina',),
    '03065002100': ('Valverde',),
    '03065002200': ('Arenales del Sol', 'Los Arenales del Sol', 'Els Arenals del Sol'),
}
BATCH_SIZE = 1000
POSTAL_GENERIC_SUFFIXES = {'partida', 'casco urbano', 'pueblo', 'entidad de poblacion', 'nucleo de poblacion'}


def normalize(value):
    value = unicodedata.normalize('NFKD', value.casefold())
    value = ''.join(c for c in value if not unicodedata.combining(c))
    return ' '.join(re.sub(r'[^a-z0-9]+', ' ', value).split())


def natural_name(value):
    match = re.fullmatch(r'(.+?)\s*\(([^()]+)\)', value.strip())
    if match and match[2].casefold() in ARTICLES:
        article = match[2]
        return article + ('' if article.endswith("'") else ' ') + match[1]
    match = re.fullmatch(r'(.+?),\s*([^,]+)', value.strip())
    if match and match[2].casefold() in ARTICLES:
        return match[2] + ' ' + match[1]
    return value.strip()


def display_name(value):
    value = '/'.join(natural_name(part) for part in value.split('/'))
    if value.isupper():
        parts = re.split(r'([ /-])', value.title())
        for i, part in enumerate(parts):
            if i > 0 and parts[i - 1] == ' ' and part.casefold() in LOWER_WORDS:
                parts[i] = part.lower()
        value = ''.join(parts)
    return value


def name_keys(value):
    result = set()
    for variant in [value, *value.split('/')]:
        variant = natural_name(variant)
        key = normalize(variant)
        if key:
            result.add(key)
    return result


def search_name(value, aliases=()):
    return ' | '.join(sorted(set().union(name_keys(value), *(name_keys(alias) for alias in aliases))))


def read_municipalities(path):
    with ZipFile(path) as archive:
        workbook = load_workbook(io.BytesIO(archive.read('DATOS/diccionario26.xlsx')), read_only=True, data_only=True)
        rows = list(workbook.active.values)[2:]
        workbook.close()
        checkbook = load_workbook(io.BytesIO(archive.read('DATOS/26codmun.xlsx')), read_only=True, data_only=True)
        check = {}
        for sheet in checkbook:
            for province, municipality, digit, name in list(sheet.values)[3:]:
                if province and municipality and digit is not None and name:
                    code = str(province).zfill(2) + str(municipality).zfill(3)
                    assert code not in check, code
                    check[code] = (str(digit), name)
        checkbook.close()
    result = {}
    for community, province, municipality, digit, name in rows:
        if community is None:
            continue
        community, province, municipality = str(community).zfill(2), str(province).zfill(2), str(municipality).zfill(3)
        code = province + municipality
        assert province in TERRITORIES[community][1], code
        assert code not in result, code
        assert check[code] == (str(digit), name), code
        result[code] = (int(code), int(province), code, str(digit), name, display_name(name), search_name(name))
    assert set(check) == set(result)
    return result


def read_localities(path, municipalities):
    with ZipFile(path) as archive:
        lines = archive.read('Nomdef2025_sex.txt').decode('utf-8-sig').splitlines()
    raw = {}
    types = Counter()
    municipal_codes = set()
    for line in lines:
        # The supplied fixed-width snapshot has 11 code chars, 72 name chars, 21 population chars.
        assert len(line) == 104, repr(line)
        code, name = line[:11], line[11:-21].strip()
        assert re.fullmatch(r'\d{11}', code) and name and code not in raw, code
        raw[code] = name
        assert code[:5] in municipalities, code
        if code[5:] == '000000':
            municipal_codes.add(code[:5])
            types['municipal_totals'] += 1
        elif code[-2:] == '99':
            types['dispersed'] += 1
        elif code[7:] == '0000':
            types['collective'] += 1
        elif code[-2:] == '00':
            types['singular'] += 1
        else:
            types['nuclei'] += 1
    assert municipal_codes == set(municipalities)
    selected = {}
    suppressed = 0
    for code, official_name in sorted(raw.items()):
        if code[5:] == '000000' or code[-2:] == '99':
            continue
        # Keep collective entities (e.g. parishes) and singular entities; suppress only
        # a nucleus whose normalized name is identical to its own singular parent.
        if code[-2:] != '00':
            parent = raw[code[:9] + '00']
            if name_keys(parent) == name_keys(official_name):
                suppressed += 1
                continue
        aliases = LOCAL_ALIASES.get(code, ())
        if code[7:] == '0000':
            kind, parent_id = 'COLLECTIVE', None
        elif code[-2:] == '00':
            kind = 'SINGULAR'
            parent_code = code[:7] + '0000'
            parent_id = int(parent_code) if code[5:7] != '00' else None
            assert parent_id is None or parent_code in selected, code
        else:
            kind, parent_id = 'NUCLEUS', int(code[:9] + '00')
            assert code[:9] + '00' in selected, code
        name = 'Els Bassars / Balsares' if code == '03065000402' else display_name(official_name)
        selected[code] = (int(code), int(code[:5]), code, parent_id, kind, official_name, name, search_name(official_name, aliases))
    return selected, types, suppressed


def postal_name_keys(place, municipality_row, municipality_name):
    # Remove only trailing qualifiers that repeat the known municipality or
    # describe a generic settlement type. Preserve other qualifiers (e.g. parish names).
    original_keys = name_keys(place)
    allowed_suffixes = set(municipality_row[6].split(' | ')) | name_keys(municipality_name) | POSTAL_GENERIC_SUFFIXES
    cleaned = place.strip()
    while True:
        match = re.fullmatch(r'(.+?)\s*\(([^()]*)\)', cleaned)
        if not match or normalize(match[2]) not in allowed_suffixes:
            break
        cleaned = match[1].strip()
    return original_keys, name_keys(cleaned)


def read_postal_codes(path, municipalities, localities):
    index = defaultdict(set)
    for code, row in localities.items():
        for key in row[7].split(' | '):
            index[code[:5], key].add(code)
    matched, municipality_pairs, disputed_pairs = set(), set(), set()
    municipality_names = defaultdict(set)
    for code, row in municipalities.items():
        for key in row[6].split(' | '):
            municipality_names[code[:2], key].add(code)
    outcomes = Counter()
    unresolved = []
    all_postal_codes = set()
    with ZipFile(path) as archive:
        lines = archive.read('ES.txt').decode('utf-8-sig').splitlines()
    for line in lines:
        fields = line.split('\t')
        country, postal, place, _, _, _, _, municipality_name, municipality, *_ = fields
        assert country == 'ES' and re.fullmatch(r'\d{5}', postal), line
        all_postal_codes.add(postal)
        if municipality not in municipalities:
            status = 'missing_municipality' if not municipality else 'unknown_municipality'
            outcomes[status] += 1
            unresolved.append((status, postal, municipality, municipality_name, place))
            continue
        # Cross-province postal delivery can exist, but this snapshot alone cannot
        # distinguish valid exceptions from administrative-code errors.
        if postal[:2] != municipality[:2]:
            outcomes['province_mismatch'] += 1
            unresolved.append(('province_mismatch', postal, municipality, municipality_name, place))
            continue
        municipality_pairs.add((municipality, postal))
        original_keys, cleaned_keys = postal_name_keys(place, municipalities[municipality], municipality_name)
        candidates = set().union(*(index[municipality, key] for key in original_keys))
        if not candidates:
            candidates = set().union(*(index[municipality, key] for key in cleaned_keys))
        if not candidates:
            other_municipalities = set().union(*(municipality_names[municipality[:2], key] for key in original_keys))
            if other_municipalities and municipality not in other_municipalities:
                disputed_pairs.add((municipality, postal))
        if len(candidates) == 1:
            locality = next(iter(candidates))
            matched.add((municipality, locality, postal))
            outcomes['unique_name_match'] += 1
        else:
            status = 'ambiguous_name' if candidates else 'unmatched_name'
            outcomes[status] += 1
            unresolved.append((status, postal, municipality, municipality_name, place))
    # Keep municipality-level fallback only when no locality could be matched for that
    # municipality/postcode pair. Do not promote the fallback to all its localities.
    matched_pairs = {(municipality, postal) for municipality, _, postal in matched}
    fallback = municipality_pairs - matched_pairs - disputed_pairs
    rows = [(int(municipality), int(locality), postal) for municipality, locality, postal in matched]
    rows += [(int(municipality), None, postal) for municipality, postal in fallback]
    rows.sort(key=lambda row: (row[0], row[2], row[1] or 0))
    assert len(rows) == len(set(rows))
    return rows, outcomes, unresolved, all_postal_codes, len(matched), len(fallback), len(disputed_pairs - matched_pairs)


def sql_value(value):
    if value is None:
        return 'NULL'
    if isinstance(value, int):
        return str(value)
    return "'" + value.replace("'", "''") + "'"


def write_inserts(stream, table, columns, rows):
    rows = list(rows)
    for start in range(0, len(rows), BATCH_SIZE):
        batch = rows[start:start + BATCH_SIZE]
        stream.write(f'INSERT INTO {table} ({", ".join(columns)}) VALUES\n')
        stream.write(',\n'.join('    (' + ', '.join(map(sql_value, row)) + ')' for row in batch))
        stream.write(';\n\n')


def write_migrations(output, municipalities, localities, postals):
    with (output / 'V2__seed_administrative_geography.sql').open('w', encoding='utf-8', newline='\n') as stream:
        stream.write('-- Source: INE, municipal codes 01/01/2026, CC BY 4.0.\n\n')
        write_inserts(stream, 'countries', ('id', 'code', 'name'), [(1, 'ES', 'España')])
        write_inserts(stream, 'autonomous_communities', ('id', 'country_id', 'ine_code', 'name'), [(int(code), 1, code, name) for code, (name, _) in TERRITORIES.items()])
        provinces = [(int(province), int(code), province, province_name) for code, (_, items) in TERRITORIES.items() for province, province_name in items.items()]
        write_inserts(stream, 'provinces', ('id', 'autonomous_community_id', 'ine_code', 'name'), sorted(provinces))
        write_inserts(stream, 'municipalities', ('id', 'province_id', 'ine_code', 'control_digit', 'official_name', 'name', 'search_name'), (row for _, row in sorted(municipalities.items())))
    with (output / 'V3__seed_localities.sql').open('w', encoding='utf-8', newline='\n') as stream:
        stream.write('-- Source: INE, Nomenclator 01/01/2025, CC BY 4.0.\n-- Display names normalized; original names preserved.\n\n')
        write_inserts(stream, 'localities', ('id', 'municipality_id', 'ine_code', 'parent_id', 'kind', 'official_name', 'name', 'search_name'), (row for _, row in sorted(localities.items())))
    with (output / 'V4__seed_postal_codes.sql').open('w', encoding='utf-8', newline='\n') as stream:
        stream.write('-- Source: GeoNames (https://www.geonames.org/), CC BY 4.0.\n-- Matched to INE. Municipality-only fallback has NULL locality_id.\n\n')
        write_inserts(stream, 'locality_postal_codes', ('municipality_id', 'locality_id', 'postal_code'), postals)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--municipalities', type=Path, required=True)
    parser.add_argument('--localities', type=Path, required=True)
    parser.add_argument('--postals', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    output = args.output
    output.mkdir(parents=True, exist_ok=True)
    municipalities = read_municipalities(args.municipalities)
    localities, types, suppressed = read_localities(args.localities, municipalities)
    postals, outcomes, unresolved, source_codes, matched, fallback, disputed = read_postal_codes(args.postals, municipalities, localities)
    write_migrations(output, municipalities, localities, postals)
    report = {
        'source_sha256': {path.name: hashlib.sha256(path.read_bytes()).hexdigest() for path in (args.municipalities, args.localities, args.postals)},
        'countries': 1,
        'autonomous_communities': len(TERRITORIES),
        'provinces_and_statistical_equivalents': sum(len(items) for _, items in TERRITORIES.values()),
        'municipalities': len(municipalities),
        'nomenclator_record_types': dict(types),
        'suppressed_same_name_nuclei': suppressed,
        'localities': len(localities),
        'postal_input_rows': sum(outcomes.values()),
        'postal_matching_outcomes': dict(outcomes),
        'postal_locality_associations': matched,
        'postal_municipality_only_associations': fallback,
        'postal_disputed_municipality_pairs_omitted': disputed,
        'postal_total_associations': len(postals),
        'postal_distinct_source_codes': len(source_codes),
        'postal_distinct_imported_codes': len({row[2] for row in postals}),
        'postal_distinct_locality_matched_codes': len({row[2] for row in postals if row[1] is not None}),
    }
    (output / 'geography_import_report.json').write_text(json.dumps(report, ensure_ascii=False, indent=2) + '\n', encoding='utf-8')
    with (output / 'unresolved_postal_rows.csv').open('w', encoding='utf-8-sig', newline='') as stream:
        writer = csv.writer(stream)
        writer.writerow(['reason', 'postal_code', 'municipality_ine_code', 'municipality_name', 'geonames_place_name'])
        writer.writerows(unresolved)
    print(json.dumps(report, ensure_ascii=False, indent=2))


if __name__ == '__main__':
    main()
