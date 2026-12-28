package dev.viko.listaanimes.domain

import dev.viko.listaanimes.domain.score.ScoreFormatOffer
import dev.viko.listaanimes.domain.score.ScoreSystem
import org.junit.Assert.assertEquals
import org.junit.Test

class ScoreFormatOfferTest {
    @Test fun differentFormatIsOffered() = assertEquals(ScoreSystem.STARS_5, ScoreFormatOffer.offer(ScoreSystem.STARS_5, app = ScoreSystem.SMILEY_3, answered = null))
    @Test fun sameFormatIsNotOffered() = assertEquals(null, ScoreFormatOffer.offer(ScoreSystem.STARS_5, app = ScoreSystem.STARS_5, answered = null))
    @Test fun unknownAccountFormatIsNotOffered() = assertEquals(null, ScoreFormatOffer.offer(null, app = ScoreSystem.LETTERS, answered = null))
    @Test fun answeredFormatIsNotAskedAgain() = assertEquals(null, ScoreFormatOffer.offer(ScoreSystem.POINT_100, app = ScoreSystem.LETTERS, answered = ScoreSystem.POINT_100))
    @Test fun changingAgainOnAniListAsksAgain() = assertEquals(ScoreSystem.STARS_5, ScoreFormatOffer.offer(ScoreSystem.STARS_5, app = ScoreSystem.LETTERS, answered = ScoreSystem.POINT_100))
}
