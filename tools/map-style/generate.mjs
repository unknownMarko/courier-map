import { mkdirSync, writeFileSync } from 'node:fs';
import { layers, namedFlavor } from '@protomaps/basemaps';

const SOURCE = 'protomaps';
const MAP_URL = '@MAP_URL@';
const out = new URL('../../app/src/main/assets/map/', import.meta.url);

const countryBorder = (dark) => ({
  id: 'country-border',
  type: 'line',
  source: SOURCE,
  'source-layer': 'boundaries',
  filter: ['==', ['get', 'kind'], 'country'],
  layout: { 'line-cap': 'round', 'line-join': 'round' },
  paint: {
    'line-color': dark ? '#8c8c8c' : '#5c5c5c',
    'line-opacity': 0.75,
    'line-width': ['interpolate', ['linear'], ['zoom'], 5, 1.2, 8, 2, 12, 3, 16, 4],
  },
});

mkdirSync(out, { recursive: true });
for (const flavor of ['light', 'black']) {
  const style = {
    version: 8,
    glyphs: `${MAP_URL}/map-assets/fonts/{fontstack}/{range}.pbf`,
    sprite: `${MAP_URL}/map-assets/sprites/v4/${flavor === 'black' ? 'dark' : flavor}`,
    sources: {
      [SOURCE]: {
        type: 'vector',
        url: `pmtiles://${MAP_URL}/basemap/slovakia.pmtiles`,
        attribution: '<a href="https://openstreetmap.org/copyright">© OpenStreetMap</a>',
      },
    },
    layers: [...layers(SOURCE, namedFlavor(flavor), { lang: 'sk' }), countryBorder(flavor === 'black')],
  };
  writeFileSync(new URL(`style-${flavor}.json`, out), `${JSON.stringify(style)}\n`);
  console.log(`style-${flavor}.json: ${style.layers.length} layers`);
}
