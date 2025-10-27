package im.bigs.pg.api.config

import im.bigs.pg.domain.payment.PaymentStatus
import im.bigs.pg.infra.persistence.partner.entity.FeePolicyEntity
import im.bigs.pg.infra.persistence.partner.entity.PartnerEntity
import im.bigs.pg.infra.persistence.partner.repository.FeePolicyJpaRepository
import im.bigs.pg.infra.persistence.partner.repository.PartnerJpaRepository
import im.bigs.pg.infra.persistence.payment.entity.PaymentEntity
import im.bigs.pg.infra.persistence.payment.repository.PaymentJpaRepository
import org.slf4j.LoggerFactory
import org.springframework.boot.CommandLineRunner
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.Instant

/**
 * 로컬/데모 환경에서 빠른 실행을 위한 간단한 시드 데이터.
 * - 운영 환경에서는 제거하거나 마이그레이션 도구로 대체합니다.
 */
@Configuration
class DataInitializer {
    private val log = LoggerFactory.getLogger(javaClass)

    @Bean
    fun seed(
        partnerRepo: PartnerJpaRepository,
        feeRepo: FeePolicyJpaRepository,
        paymentRepo: PaymentJpaRepository,
    ) = CommandLineRunner {
        if (partnerRepo.count() == 0L) {
            val p1 = partnerRepo.save(PartnerEntity(code = "MOCK1", name = "Mock Partner 1", active = true))
            val p2 = partnerRepo.save(PartnerEntity(code = "TESTPAY1", name = "TestPay Partner 1", active = true))
            feeRepo.save(
                FeePolicyEntity(
                    partnerId = p1.id!!,
                    effectiveFrom = Instant.parse("2020-01-01T00:00:00Z"),
                    percentage = BigDecimal("0.0235"),
                    fixedFee = BigDecimal.ZERO,
                ),
            )
            feeRepo.save(
                FeePolicyEntity(
                    partnerId = p2.id!!,
                    effectiveFrom = Instant.parse("2020-01-01T00:00:00Z"),
                    percentage = BigDecimal("0.0300"),
                    fixedFee = BigDecimal("100"),
                ),
            )
            log.info("Seeded partners: {} and {}", p1.id, p2.id)
        }

        // 2) 결제 시드 (커서 페이지네이션 테스트용)
        if (paymentRepo.count() == 0L) {
            val partners = partnerRepo.findAll().associateBy { it.code }
            val p1 = partners["MOCK1"] ?: return@CommandLineRunner
            val p2 = partners["TESTPAY1"] ?: return@CommandLineRunner

            val base = Instant.parse("2025-01-01T00:00:00Z")

            fun calcNet(amount: BigDecimal, percentage: BigDecimal, fixed: BigDecimal): BigDecimal {
                val fee = amount.multiply(percentage).setScale(0, java.math.RoundingMode.HALF_UP)
                return amount.subtract(fee).subtract(fixed)
            }

            val p1Pct = BigDecimal("0.0235")
            val p1Fix = BigDecimal.ZERO
            val p2Pct = BigDecimal("0.0300")
            val p2Fix = BigDecimal("100")

            val items = mutableListOf<PaymentEntity>()

            repeat(30) { i ->
                val amount = BigDecimal(10_000 + (i * 137))
                val createdAt = base.plusSeconds((i * 60).toLong())
                val status = when {
                    i % 7 == 0 -> PaymentStatus.DECLINED
                    i % 5 == 0 -> PaymentStatus.FAILED
                    else -> PaymentStatus.APPROVED
                }
                items += PaymentEntity(
                    partnerId = p1.id!!,
                    amount = amount,
                    appliedFeeRate = p1Pct,
                    feeAmount = amount.multiply(p1Pct)
                        .setScale(0, RoundingMode.HALF_UP),
                    netAmount = calcNet(amount, p1Pct, p1Fix),
                    approvalCode = "APPROVAL-${1000 + i}",
                    approvedAt = createdAt,
                    status = status.name,
                    createdAt = createdAt,
                    updatedAt = createdAt
                )
            }

            repeat(30) { i ->
                val amount = BigDecimal(20_000 + (i * 251))
                val createdAt = base.plusSeconds((i * 45).toLong())
                val status = when {
                    i % 8 == 0 -> PaymentStatus.DECLINED
                    i % 6 == 0 -> PaymentStatus.FAILED
                    else -> PaymentStatus.APPROVED
                }
                items += PaymentEntity(
                    partnerId = p2.id!!,
                    amount = amount,
                    appliedFeeRate = p2Pct,
                    feeAmount = amount.multiply(p2Pct)
                        .setScale(0, RoundingMode.HALF_UP)
                        .add(p2Fix),
                    netAmount = calcNet(amount, p2Pct, p2Fix),
                    approvalCode = "APPROVAL-${2000 + i}",
                    approvedAt = createdAt,
                    status = status.name,
                    createdAt = createdAt,
                    updatedAt = createdAt
                )
            }

            paymentRepo.saveAll(items)

            log.info("Seeded payments: total={}", paymentRepo.count())
        }
    }
}
