import assert from 'node:assert/strict';
import test from 'node:test';
import type {AudioTrack, Hymn, HymnVersion} from '../src/core/types';
import {
  formatAudioStorageSize,
  formatDurationSec,
  getAllPlayableTracksForHymn,
  getAudioTrackKey,
  getOtherAudioVersions,
  getTracksForHymnVersion,
  hymnHasPlayableAudio,
  isAllowedAudioUrl,
  isPlayableAudioTrack,
  resolveAudioVariantI18nKey,
} from '../src/services/audioService';

function makeTrack(overrides: Partial<AudioTrack> = {}): AudioTrack {
  return {
    id: 'track-1',
    url: 'https://audio.lnk-studio.com/cantiques/lesson-12/track-1.mp3',
    source_type: 'hosted_audio',
    ...overrides,
  };
}

function makeVersion(overrides: Partial<HymnVersion> = {}): HymnVersion {
  return {
    id: 'v-fr',
    language: {code: 'fr', label: 'Français'},
    title: 'Cantique test',
    content: [],
    ...overrides,
  };
}

test('isAllowedAudioUrl permits HTTPS and localhost HTTP while rejecting unsafe protocols', () => {
  assert.equal(isAllowedAudioUrl('https://audio.lnk-studio.com/cantiques/test.mp3'), true);
  assert.equal(isAllowedAudioUrl('  https://cdn.example.com/audio.m4a  '), true);
  assert.equal(isAllowedAudioUrl('http://localhost:3000/sample.mp3'), true);
  assert.equal(isAllowedAudioUrl('http://127.0.0.1:8787/sample.mp3'), true);

  assert.equal(isAllowedAudioUrl('http://example.com/sample.mp3'), false);
  assert.equal(isAllowedAudioUrl('javascript:alert(1)'), false);
  assert.equal(isAllowedAudioUrl('file:///sdcard/music.mp3'), false);
  assert.equal(isAllowedAudioUrl(''), false);
  assert.equal(isAllowedAudioUrl('not-a-valid-url'), false);
});

test('isPlayableAudioTrack excludes youtube_ref and invalid URLs', () => {
  assert.equal(isPlayableAudioTrack(null), false);
  assert.equal(isPlayableAudioTrack(undefined), false);
  assert.equal(
    isPlayableAudioTrack(
      makeTrack({
        source_type: 'youtube_ref',
        url: 'https://www.youtube.com/watch?v=abc123',
      }),
    ),
    false,
  );
  assert.equal(
    isPlayableAudioTrack(makeTrack({url: 'http://insecure.example.com/test.mp3'})),
    false,
  );
  assert.equal(isPlayableAudioTrack(makeTrack({source_type: 'hosted_audio'})), true);
  assert.equal(
    isPlayableAudioTrack(
      makeTrack({source_type: 'local_ref', url: 'https://audio.lnk-studio.com/test.aac'}),
    ),
    true,
  );
});

test('getAudioTrackKey prefers trimmed id and falls back to trimmed url', () => {
  assert.equal(getAudioTrackKey({id: ' aud-1 ', url: 'https://audio.lnk-studio.com/a.mp3'}), 'aud-1');
  assert.equal(getAudioTrackKey({id: '  ', url: ' https://audio.lnk-studio.com/a.mp3 '}), 'https://audio.lnk-studio.com/a.mp3');
});

test('getTracksForHymnVersion merges version and matching hymn tracks cleanly without duplicates', () => {
  const frTrack = makeTrack({id: 'aud-fr', language_code: 'fr'});
  const sharedTrack = makeTrack({
    id: 'aud-shared',
    url: 'https://audio.lnk-studio.com/cantiques/shared.mp3',
  });
  const swTrack = makeTrack({
    id: 'aud-sw',
    language_code: 'sw',
    url: 'https://audio.lnk-studio.com/cantiques/sw.mp3',
  });
  const ytTrack = makeTrack({
    id: 'aud-yt',
    source_type: 'youtube_ref',
    url: 'https://youtu.be/xyz',
  });

  const vFr = makeVersion({
    id: 'v-fr',
    language: {code: 'fr', label: 'Français'},
    audio: [frTrack, ytTrack],
  });
  const vSw = makeVersion({
    id: 'v-sw',
    language: {code: 'sw', label: 'Swahili'},
    audio: [],
  });

  const hymn: Hymn = {
    id: 'h-1',
    title: 'Hymne 1',
    versions: [vFr, vSw],
    audio: [
      makeTrack({id: 'aud-fr', language_code: 'fr'}), // duplicate ID of version track
      sharedTrack,
      swTrack,
    ],
  };

  const frTracks = getTracksForHymnVersion(hymn, vFr);
  assert.deepEqual(
    frTracks.map((t) => t.id),
    ['aud-fr', 'aud-shared'],
  );

  const swTracks = getTracksForHymnVersion(hymn, vSw);
  assert.deepEqual(
    swTracks.map((t) => t.id),
    ['aud-shared', 'aud-sw'],
  );

  assert.deepEqual(
    getAllPlayableTracksForHymn(hymn).map((t) => t.id),
    ['aud-fr', 'aud-shared', 'aud-sw'],
  );
});

test('getOtherAudioVersions and hymnHasPlayableAudio detect audio across language versions', () => {
  const vFr = makeVersion({id: 'v-fr', language: {code: 'fr', label: 'Français'}, audio: []});
  const vSw = makeVersion({
    id: 'v-sw',
    language: {code: 'sw', label: 'Swahili'},
    audio: [makeTrack({id: 'aud-sw', language_code: 'sw'})],
  });
  const vLn = makeVersion({
    id: 'v-ln',
    language: {code: 'ln', label: 'Lingala'},
    audio: [makeTrack({id: 'aud-yt', source_type: 'youtube_ref', url: 'https://youtu.be/abc'})],
  });

  const hymn: Hymn = {
    id: 'h-multi',
    title: 'Multi',
    versions: [vFr, vSw, vLn],
  };

  assert.equal(hymnHasPlayableAudio(hymn), true);
  const othersFromFr = getOtherAudioVersions(hymn, vFr);
  assert.equal(othersFromFr.length, 1);
  assert.equal(othersFromFr[0]?.index, 1);
  assert.equal(othersFromFr[0]?.version.id, 'v-sw');

  const noAudioHymn: Hymn = {
    id: 'h-none',
    title: 'Sans audio',
    versions: [vFr, vLn],
  };
  assert.equal(hymnHasPlayableAudio(noAudioHymn), false);
});

test('resolveAudioVariantI18nKey maps known variants and falls back to other', () => {
  assert.equal(resolveAudioVariantI18nKey('vocal'), 'audio.variantVocal');
  assert.equal(resolveAudioVariantI18nKey('instrumental'), 'audio.variantInstrumental');
  assert.equal(resolveAudioVariantI18nKey('choir'), 'audio.variantChoir');
  assert.equal(resolveAudioVariantI18nKey('accompaniment'), 'audio.variantAccompaniment');
  assert.equal(resolveAudioVariantI18nKey('other'), 'audio.variantOther');
  assert.equal(resolveAudioVariantI18nKey(undefined), 'audio.variantOther');
});

test('formatDurationSec and formatAudioStorageSize format edge cases accurately', () => {
  assert.equal(formatDurationSec(0), '00:00');
  assert.equal(formatDurationSec(225), '03:45');
  assert.equal(formatDurationSec(3665), '1:01:05');
  assert.equal(formatDurationSec(-5), '00:00');
  assert.equal(formatDurationSec(Number.NaN), '00:00');

  assert.equal(formatAudioStorageSize(0), '0 Mo');
  assert.equal(formatAudioStorageSize(-100), '0 Mo');
  assert.equal(formatAudioStorageSize(Number.NaN), '0 Mo');
  assert.equal(formatAudioStorageSize(512), '1 Ko');
  assert.equal(formatAudioStorageSize(10_123_579), '9.7 Mo');
});
