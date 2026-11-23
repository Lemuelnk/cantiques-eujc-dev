import {buildHighlightedSegments} from '../core/text';

export function HighlightText({text, query}: {text: string; query: string}) {
  if (!query.trim()) {
    return <>{text}</>;
  }
  const segments = buildHighlightedSegments(text, query);
  return (
    <>
      {segments.map((seg, idx) =>
        seg.match ? (
          <mark
            key={idx}
            className="rounded-sm bg-[var(--accent-brass-soft)] px-0.5 font-semibold text-[var(--accent-brass)]"
          >
            {seg.text}
          </mark>
        ) : (
          <span key={idx}>{seg.text}</span>
        ),
      )}
    </>
  );
}
