/**
 * Scene timeline for the hero phone. Odd scenes move the finger to its next target,
 * the even scene after it is the tap and what it changes.
 */
export const SCENE = {
  idle: 0,
  toPlus: 1,
  tapPlus: 2,
  toScore: 3,
  tapScore: 4,
  toTab: 5,
  tapTab: 6,
} as const

export const SCENE_MS = [1800, 750, 1400, 750, 1900, 750, 4200]

export interface HomeCard {
  cover: string
  title: string
  done: number
  total: number
  /** Letter score, or null for "Rate". */
  score: string | null
  airing?: boolean
  /** Episodes out that you haven't watched yet (the badge on the cover). */
  behind?: number
}

/** The Watching section of the full anime list, as it is in the app (Dec 2026). */
export const HOME_CARDS: HomeCard[] = [
  { cover: 'c7', title: 'Sekai Saikyou no Majo, Hajimemashita', done: 11, total: 12, score: 'C+', airing: true },
  { cover: 'c3', title: 'Takopii no Genzai', done: 1, total: 6, score: null },
  { cover: 'c5', title: 'Seitokai ni mo Ana wa Aru!', done: 10, total: 12, score: 'B−−' },
  { cover: 'c1', title: 'Tsuihou Sareta Cheat Fuyo Majutsushi', done: 0, total: 12, score: null, behind: 11 },
  { cover: 'c2', title: 'FX Senshi Kurumi-chan', done: 1, total: 12, score: null },
  { cover: 'c4', title: 'Shinja Zero no Megami-sama to Hajimeru', done: 10, total: 12, score: 'C', airing: true },
]

/** The card the demo interacts with. */
export const TARGET = 1

export interface ScheduleRow {
  time: string
  cover: string
  title: string
  ep: number
  /** Hours until it airs; 0 = already out. */
  inHours: number
}

export const SCHEDULE_ROWS: ScheduleRow[] = [
  { time: '12:00', cover: 'c1', title: 'Tsuihou Sareta Cheat Fuyo Majutsushi', ep: 11, inHours: 0 },
  { time: '13:45', cover: 'c6', title: 'Mezametara Saikyou Soubi to Uchuusen-mochi', ep: 13, inHours: 2 },
  { time: '17:30', cover: 'c5', title: 'Seitokai ni mo Ana wa Aru!', ep: 11, inHours: 5 },
  { time: '20:00', cover: 'c4', title: 'Shinja Zero no Megami-sama to Hajimeru', ep: 11, inHours: 8 },
  { time: '23:00', cover: 'c3', title: 'Takopii no Genzai', ep: 1, inHours: 11 },
]

/** Episodes airing each day of December 2026, as in the app's calendar (index 0 = day 1). */
export const CAL_COUNTS = [12, 10, 13, 21, 30, 25, 7, 12, 11, 15, 20, 29, 23, 7, 12, 12, 14, 18, 29, 22, 7, 11, 9, 14, 11, 20, 20, 3, 5, 5, 4]
/** December 1, 2026 is a Tuesday (Sunday-first week). */
export const CAL_OFFSET = 2
export const CAL_TODAY = 15

export const SEASON = [
  { img: 'season0', title: 'MASHLE: Sanma Taisou Shinkakusha-hen' },
  { img: 'season1', title: 'Shangri-La Frontier 3rd Season', next: true },
  { img: 'season2', title: 'Ki ni Natteru Hito ga Otoko ja Nakatta' },
]

/** Accent colors the palette button cycles through on the You page. */
export const ACCENTS = ['#b79cff', '#e8857a', '#6fd0b8', '#f0c75e']
