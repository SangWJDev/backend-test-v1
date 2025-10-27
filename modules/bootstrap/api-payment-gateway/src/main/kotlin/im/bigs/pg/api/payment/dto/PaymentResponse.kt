package im.bigs.pg.api.payment.dto

import com.fasterxml.jackson.annotation.JsonFormat
import im.bigs.pg.domain.payment.Payment
import im.bigs.pg.domain.payment.PaymentStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.math.BigDecimal
import java.time.LocalDateTime

@Schema(description = "결제 응답")
data class PaymentResponse(
    @Schema(description = "결제 ID", example = "987654321", nullable = true)
    val id: Long?,

    @Schema(description = "제휴사 ID", example = "101")
    val partnerId: Long,

    @Schema(description = "총 결제 금액", example = "12500.00")
    val amount: BigDecimal,

    @Schema(description = "적용 수수료율(비율 값). 예: 3.5% = 0.035000", example = "0.035000")
    val appliedFeeRate: BigDecimal,

    @Schema(description = "수수료 금액", example = "437.50")
    val feeAmount: BigDecimal,

    @Schema(description = "정산 대상 금액(수수료 차감 후)", example = "12062.50")
    val netAmount: BigDecimal,

    @Schema(description = "카드 끝 4자리", example = "1111", nullable = true)
    val cardLast4: String?,

    @Schema(description = "승인 코드", example = "A1B2C3D4")
    val approvalCode: String,

    @get:JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "승인 시각(서버 로컬)", example = "2025-10-08 12:31:34", format = "date-time")
    val approvedAt: LocalDateTime,

    @Schema(description = "결제 상태", implementation = PaymentStatus::class, example = "APPROVED")
    val status: PaymentStatus,

    @get:JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    @Schema(description = "생성 시각(서버 로컬)", example = "2025-10-08 12:30:10", format = "date-time")
    val createdAt: LocalDateTime,
) {
    companion object {
        fun from(p: Payment) = PaymentResponse(
            id = p.id,
            partnerId = p.partnerId,
            amount = p.amount,
            appliedFeeRate = p.appliedFeeRate,
            feeAmount = p.feeAmount,
            netAmount = p.netAmount,
            cardLast4 = p.cardLast4,
            approvalCode = p.approvalCode,
            approvedAt = p.approvedAt,
            status = p.status,
            createdAt = p.createdAt,
        )
    }
}