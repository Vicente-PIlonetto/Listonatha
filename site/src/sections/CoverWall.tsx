import { asset } from '../asset'

const ROWS = [
  [1, 2, 3, 4, 5, 6, 7, 8],
  [9, 10, 11, 12, 13, 14, 15, 16],
  [17, 18, 19, 20, 21, 22, 23, 24],
]

/**
 * Faint anime covers behind the top of the page, three rows drifting slowly in turns.
 * Each row is drawn four times so the loop has no seam even on wide screens. Decoration only.
 */
export function CoverWall({ away }: { away: boolean }) {
  return (
    <div className={away ? 'cover-wall cover-wall--away' : 'cover-wall'} aria-hidden="true">
      <div className="cover-wall__fade">
        {ROWS.map((row, r) => (
          <div key={r} className={`cover-wall__row cover-wall__row--${r % 2 ? 'right' : 'left'}`}>
            {[...row, ...row, ...row, ...row].map((n, i) => (
              <img key={i} src={asset(`img/wall/w${n}.webp`)} width={120} height={180} alt="" loading="lazy" decoding="async" draggable={false} />
            ))}
          </div>
        ))}
      </div>
    </div>
  )
}
