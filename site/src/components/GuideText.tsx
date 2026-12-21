export interface Part {
  text: string
  path: boolean
}

/** Splits "Open *Settings > Notifications*." into plain text and app paths. */
export function splitPaths(text: string): Part[] {
  return text
    .split('*')
    .map((t, i) => ({ text: t, path: i % 2 === 1 }))
    .filter((p) => p.text !== '')
}

export function GuideText({ text }: { text: string }) {
  return (
    <>
      {splitPaths(text).map((p, i) =>
        p.path ? (
          <span key={i} className="path">
            {p.text}
          </span>
        ) : (
          p.text
        ),
      )}
    </>
  )
}
