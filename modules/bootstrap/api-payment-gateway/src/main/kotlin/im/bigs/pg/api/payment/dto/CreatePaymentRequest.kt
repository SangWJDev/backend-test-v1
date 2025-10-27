package im.bigs.pg.api.payment.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Min
import jakarta.validation.constraints.NotBlank
import java.math.BigDecimal

@Schema(description = "결제 생성 요청")
data class CreatePaymentRequest(
    @Schema(description = "제휴사 ID", example = "101")
    val partnerId: Long,

    @field:Min(1)
    @Schema(description = "결제 금액 (KRW, 소수 가능)", example = "12500.00")
    val amount: BigDecimal,

    @Schema(description = "카드 BIN(앞 6자리). 암호화 토큰 사용 시 선택 입력", example = "411111", nullable = true)
    val cardBin: String? = null,

    @Schema(description = "카드 끝 4자리", example = "1111", nullable = true)
    val cardLast4: String? = null,

    @Schema(description = "상품명", example = "프리미엄 구독 1개월", nullable = true)
    val productName: String? = null,

    @field:NotBlank
    @Schema(description = "PG 암호화 토큰", example = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...")
    val pgEncToken: String
)

