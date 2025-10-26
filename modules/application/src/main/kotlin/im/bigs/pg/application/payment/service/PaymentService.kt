package im.bigs.pg.application.payment.service

import im.bigs.pg.application.exception.FeePolicyNotFoundException
import im.bigs.pg.application.exception.PartnerInactiveException
import im.bigs.pg.application.exception.PartnerNotFoundException
import im.bigs.pg.application.partner.port.out.FeePolicyOutPort
import im.bigs.pg.application.partner.port.out.PartnerOutPort
import im.bigs.pg.application.payment.port.`in`.PaymentUseCase
import im.bigs.pg.application.payment.port.`in`.PaymentCommand
import im.bigs.pg.application.payment.port.out.PaymentOutPort
import im.bigs.pg.application.pg.port.out.PgApproveRequest
import im.bigs.pg.application.pg.port.out.PgClientOutPort
import im.bigs.pg.common.exception.BusinessException
import im.bigs.pg.common.exception.ErrorCode
import im.bigs.pg.domain.calculation.FeeCalculator
import im.bigs.pg.domain.payment.Payment
import im.bigs.pg.domain.payment.PaymentStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * 결제 생성 유스케이스 구현체.
 * - 입력(REST 등) → 도메인/외부PG/영속성 포트를 순차적으로 호출하는 흐름을 담당합니다.
 * - 수수료 정책 조회 및 적용(계산)은 도메인 유틸리티를 통해 수행합니다.
 */
@Service
class PaymentService(
    private val partnerRepository: PartnerOutPort,
    private val feePolicyRepository: FeePolicyOutPort,
    private val paymentRepository: PaymentOutPort,
    private val pgClients: List<PgClientOutPort>,
) : PaymentUseCase {

    @Transactional
    override fun pay(command: PaymentCommand): Payment {
        val partner = partnerRepository.findById(command.partnerId)
            ?: throw PartnerNotFoundException(command.partnerId)

        if (!partner.active) throw PartnerInactiveException(command.partnerId)

        val pgClient = pgClients.firstOrNull { it.supports(partner.id) }
            ?: throw throw BusinessException(ErrorCode.PG_CLIENT_ERROR, "No PG client for partner ${partner.id}")

        val approve = pgClient.approve(
            PgApproveRequest(
                partnerId = partner.id,
                amount = command.amount,
                cardBin = command.cardBin,
                cardLast4 = command.cardLast4,
                productName = command.productName,
                pgEncToken = command.pgEncToken
            ),
        )

        val feePolicy = feePolicyRepository.findEffectivePolicy(command.partnerId)
            ?: throw FeePolicyNotFoundException(command.partnerId)

        val percentage = feePolicy.percentage
        val fixedFee = feePolicy.fixedFee
        val (fee, net) = FeeCalculator.calculateFee(command.amount, percentage, fixedFee)

        val payment = Payment(
            partnerId = partner.id,
            amount = command.amount,
            appliedFeeRate = percentage,
            feeAmount = fee,
            netAmount = net,
            cardBin = command.cardBin,
            cardLast4 = command.cardLast4,
            approvalCode = approve.approvalCode,
            approvedAt = approve.approvedAt,
            status = PaymentStatus.APPROVED,
        )

        return paymentRepository.save(payment)
    }
}
