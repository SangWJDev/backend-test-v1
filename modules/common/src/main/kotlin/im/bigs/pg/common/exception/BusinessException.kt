package im.bigs.pg.common.exception

open class BusinessException(
    val code: ErrorCode,
    override val message: String? = code.message,
    open val upstreamStatus: Int? = null
) : RuntimeException(message)


enum class ErrorCode(val message: String) {
    PARTNER_NOT_FOUND("제휴사를 찾을 수 없습니다."),
    PARTNER_INACTIVE("비활성화된 제휴사입니다."),
    FEE_POLICY_NOT_FOUND("수수료 정책을 찾을 수 없습니다."),
    PAYMENT_APPROVAL_FAILED("결제 승인에 실패했습니다."),
    PG_CLIENT_ERROR("PG 연동 오류가 발생했습니다."),
}