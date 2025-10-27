package im.bigs.pg.api.payment

import im.bigs.pg.application.payment.port.`in`.PaymentUseCase
import im.bigs.pg.application.payment.port.`in`.PaymentCommand
import im.bigs.pg.application.payment.port.`in`.*
import im.bigs.pg.api.payment.dto.CreatePaymentRequest
import im.bigs.pg.api.payment.dto.PaymentResponse
import im.bigs.pg.api.payment.dto.QueryResponse
import im.bigs.pg.api.payment.dto.Summary
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import jakarta.validation.Valid
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.http.ResponseEntity
import org.springframework.validation.annotation.Validated
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.LocalDateTime

/**
 * 결제 API 진입점.
 * - POST: 결제 생성
 * - GET: 결제 조회(커서 페이지네이션 + 통계)
 */
@RestController
@RequestMapping("/api/v1/payments")
@Validated
class PaymentController(
    private val paymentUseCase: PaymentUseCase,
    private val queryPaymentsUseCase: QueryPaymentsUseCase,
) {

    /** 결제 생성 요청 페이로드(간소화된 필드). */
    

    /** API 응답을 위한 변환용 DTO. 도메인 모델을 그대로 노출하지 않습니다. */
    

    /**
     * 결제 생성.
     *
     * @param req 결제 요청 본문
     * @return 생성된 결제 요약 응답
     */
    @Operation(
        summary = "결제 생성",
        description = "PG 암호화 토큰(pgEncToken)을 포함한 결제 생성 요청입니다.",
        requestBody = io.swagger.v3.oas.annotations.parameters.RequestBody(
            required = true,
            content = [Content(
                mediaType = "application/json",
                examples = [
                    ExampleObject(
                        name = "성공 토큰 예시",
                        summary = "Enc 암호화 성공 케이스",
                        value = """{
                        "partnerId": 1,
                        "amount": 12500.00,
                        "cardBin": "123456",
                        "cardLast4": "7890",
                        "pgEncToken": "FnKTvoBHP8Sh-3o0eHqFrW381Bn0n6DoaWtWWo6L6-cAry8ZgEPDeMjVLY82m1kMow4sRiSi1GBJBt-dt8HwR1gcvWdfXuCQ2U-PQzyq8LER2NnvkQSGMq-kVmcN4dDXrU5mpRv6nta1g_1kYHYmw-zH2GSfKeEAjmWzDpfcFDUh1j_f4NcydOnlIg"
                    }"""
                    ),
                    ExampleObject(
                        name = "실패 토큰 예시",
                        summary = "Enc 암호화 실패 케이스",
                        value = """{
                        "partnerId": 1,
                        "amount": 12500.00,
                        "cardBin": "123456",
                        "cardLast4": "7890",
                        "pgEncToken": "FnKTvMFFLNKLwGI7f23VtXf-xxr3nL_0amhVRZKI6OQfsywag1PNXuLXb8QmhkM8qj4oEHugzHFSDtaUtsHwVUU0sU8aBrKc00bEC2Wq-6MB3snxrAaISO73B2AD4MeC-BwgthP4kO2ng7ADLyNq1qOSjTvbO-sQsHX-YE5_ty8HSLincqMvzj4ksPCouA"
                    }"""
                    )
                ]
            )]
        )
    )
    @PostMapping
    fun create(@Valid @RequestBody req: CreatePaymentRequest): ResponseEntity<PaymentResponse> {
        val saved = paymentUseCase.pay(
            PaymentCommand(
                partnerId = req.partnerId,
                amount = req.amount,
                cardBin = req.cardBin,
                cardLast4 = req.cardLast4,
                productName = req.productName,
                pgEncToken = req.pgEncToken
            ),
        )
        return ResponseEntity.ok(PaymentResponse.from(saved))
    }

    /** 목록 + 통계를 포함한 조회 응답. */
    

    /**
     * 결제 조회(커서 기반 페이지네이션 + 통계).
     *
     * @param partnerId 제휴사 필터
     * @param status 상태 필터
     * @param from 조회 시작 시각(ISO-8601)
     * @param to 조회 종료 시각(ISO-8601)
     * @param cursor 다음 페이지 커서
     * @param limit 페이지 크기(기본 20)
     * @return 목록/통계/커서 정보
     */
    @Operation(
        summary = "결제 조회(커서 페이지네이션 + 통계)",
        description = "partnerId, status, from, to, cursor, limit 기준으로 결제 목록을 조회하고 합계 통계를 함께 반환합니다."
    )
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "조회 성공",
                content = [Content(schema = Schema(implementation = QueryResponse::class))])
        ]
    )
    @GetMapping
    fun query(
        @Parameter(description = "제휴사 ID", example = "1")
        @RequestParam(required = false) partnerId: Long?,

        @Parameter(description = "상태(예: APPROVED, DECLINED, FAILED)", example = "APPROVED")
        @RequestParam(required = false) status: String?,

        @Parameter(description = "조회 시작 시각 (로컬, 패턴: yyyy-MM-dd HH:mm:ss)")
        @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") from: LocalDateTime?,

        @Parameter(description = "조회 종료 시각 (로컬, 패턴: yyyy-MM-dd HH:mm:ss)")
        @RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss") to: LocalDateTime?,

        @Parameter(description = "다음 페이지 커서")
        @RequestParam(required = false) cursor: String?,

        @Parameter(description = "페이지 크기(기본 20, 최대 100)")
        @RequestParam(defaultValue = "20") limit: Int,
    ): ResponseEntity<QueryResponse> {
        val res = queryPaymentsUseCase.query(
            QueryFilter(partnerId, status, from, to, cursor, limit),
        )
        return ResponseEntity.ok(
            QueryResponse(
                items = res.items.map { PaymentResponse.from(it) },
                summary = Summary(res.summary.count, res.summary.totalAmount, res.summary.totalNetAmount),
                nextCursor = res.nextCursor,
                hasNext = res.hasNext,
            ),
        )
    }
}
