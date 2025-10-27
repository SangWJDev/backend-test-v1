package im.bigs.pg.api.payment.dto

import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal

@Schema(description = "결제 목록 + 통계 + 커서")
data class QueryResponse(
    @Schema(description = "결제 목록")
    val items: List<PaymentResponse>,

    @Schema(description = "합계/통계 요약")
    val summary: Summary,

    @Schema(description = "다음 페이지 커서(null이면 마지막 페이지)", example = "eyJvZmZzZXQiOjE3MzA2MjM1MDB9", nullable = true)
    val nextCursor: String?,

    @Schema(description = "다음 페이지 존재 여부", example = "true")
    val hasNext: Boolean,
)

@Schema(description = "합계/통계 요약")
data class Summary(
    @Schema(description = "조회된 결제 건수", example = "20")
    val count: Long,

    @Schema(description = "총 결제 금액 합계", example = "250000.00")
    val totalAmount: BigDecimal,

    @Schema(description = "총 정산 금액 합계", example = "240000.00")
    val totalNetAmount: BigDecimal,
)