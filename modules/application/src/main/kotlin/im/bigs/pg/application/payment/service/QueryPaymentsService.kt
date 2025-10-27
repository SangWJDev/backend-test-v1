package im.bigs.pg.application.payment.service

import im.bigs.pg.application.payment.port.`in`.*
import im.bigs.pg.application.payment.port.out.PaymentOutPort
import im.bigs.pg.application.payment.port.out.PaymentPage
import im.bigs.pg.application.payment.port.out.PaymentQuery
import im.bigs.pg.application.payment.port.out.PaymentSummaryFilter
import im.bigs.pg.domain.payment.PaymentStatus
import im.bigs.pg.domain.payment.PaymentSummary
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.Instant
import java.time.ZoneOffset
import java.util.Base64

/**
 * 결제 이력 조회 유스케이스 구현체.
 * - 커서 토큰은 createdAt/id를 안전하게 인코딩해 전달/복원합니다.
 * - 통계는 조회 조건과 동일한 집합을 대상으로 계산됩니다.
 */
@Service
class QueryPaymentsService(
    private val paymentRepository: PaymentOutPort,
) : QueryPaymentsUseCase {
    /**
     * 필터를 기반으로 결제 내역을 조회합니다.
     *
     * @param filter 파트너/상태/기간/커서/페이지 크기
     * @return 조회 결과(목록/통계/커서)
     */
    @Transactional(readOnly = true)
    override fun query(filter: QueryFilter): QueryResult {

        val pageSize = normalizeLimit(filter.limit)
        val statusEnum = PaymentStatus.from(filter.status)
        val (cursorAt, cursorId) = decodeCursor(filter.cursor)
        val cursorAtLdt = cursorAt?.atOffset(ZoneOffset.UTC)?.toLocalDateTime()

        val query = PaymentQuery(
            partnerId = filter.partnerId,
            status = statusEnum,
            from = filter.from,
            to = filter.to,
            limit = pageSize + 1,
            cursorCreatedAt = cursorAtLdt,
            cursorId = cursorId
        )

        val page: PaymentPage = paymentRepository.findBy(query)
        val hasNext = page.items.size > pageSize
        val items = if (hasNext) page.items.take(pageSize) else page.items

        val last = items.lastOrNull()
        val lastCreatedAtInstant = last?.createdAt?.toInstant(ZoneOffset.UTC)
        val nextCursor = if (hasNext && last != null) {
            encodeCursor(lastCreatedAtInstant, last.id)
        } else null

        val projection = paymentRepository.summary(
            PaymentSummaryFilter(
                partnerId = filter.partnerId,
                status = statusEnum,
                from = filter.from,
                to = filter.to
            )
        )

        val summary = PaymentSummary(
            count = projection.count ?: 0,
            totalAmount = projection.totalAmount ?: BigDecimal.ZERO,
            totalNetAmount = projection.totalNetAmount ?: BigDecimal.ZERO
        )

        return QueryResult(
            items = items,
            summary = summary,
            nextCursor = nextCursor,
            hasNext = hasNext
        )
    }

    /** 다음 페이지 이동을 위한 커서 인코딩. */
    private fun encodeCursor(createdAt: Instant?, id: Long?): String? {
        if (createdAt == null || id == null) return null
        val raw = "${createdAt.toEpochMilli()}:$id"
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.toByteArray())
    }

    /** 요청으로 전달된 커서 복원. 유효하지 않으면 null 커서로 간주합니다. */
    private fun decodeCursor(cursor: String?): Pair<Instant?, Long?> {
        if (cursor.isNullOrBlank()) return null to null
        return try {
            val raw = String(Base64.getUrlDecoder().decode(cursor))
            val parts = raw.split(":")
            val ts = parts[0].toLong()
            val id = parts[1].toLong()
            Instant.ofEpochMilli(ts) to id
        } catch (e: Exception) {
            null to null
        }
    }

    private fun normalizeLimit(size: Int?, min: Int = 1, max: Int = 200): Int {
        val s = size ?: 20
        return when {
            s < min -> min
            s > max -> max
            else -> s
        }
    }
}
