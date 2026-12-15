package dev.viko.listaanimes.data.api

import org.junit.Assert.assertEquals
import org.junit.Test

class ApiErrorsTest {
    @Test fun notFoundStatus() = assertEquals(ApiErrorKind.NOT_FOUND, ApiErrors.kind(404, "Not Found."))
    @Test fun authStillWins() = assertEquals(ApiErrorKind.AUTH, ApiErrors.kind(400, "Invalid token"))
    @Test fun rateLimit() = assertEquals(ApiErrorKind.RATE_LIMIT, ApiErrors.kind(429, ""))
    @Test fun server() = assertEquals(ApiErrorKind.SERVER, ApiErrors.kind(502, ""))
    @Test fun otherIsRejected() = assertEquals(ApiErrorKind.REJECTED, ApiErrors.kind(400, "validation"))
    @Test fun unknownStatusIsRejected() = assertEquals(ApiErrorKind.REJECTED, ApiErrors.kind(null, "x"))

    /** Alteração recusada ou de algo que não existe mais sai da fila; o resto tenta de novo depois. */
    @Test fun permanentFailures() {
        assertEquals(true, ApiErrors.isPermanent(ApiErrorKind.REJECTED))
        assertEquals(true, ApiErrors.isPermanent(ApiErrorKind.NOT_FOUND))
        assertEquals(false, ApiErrors.isPermanent(ApiErrorKind.NETWORK))
        assertEquals(false, ApiErrors.isPermanent(ApiErrorKind.RATE_LIMIT))
    }
}
