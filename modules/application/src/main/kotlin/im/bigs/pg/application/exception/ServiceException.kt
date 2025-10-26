package im.bigs.pg.application.exception

import im.bigs.pg.common.exception.BusinessException
import im.bigs.pg.common.exception.ErrorCode

class PartnerNotFoundException(partnerId: Long)
    : BusinessException(ErrorCode.PARTNER_NOT_FOUND, "Partner not found: $partnerId")

class PartnerInactiveException(partnerId: Long)
    : BusinessException(ErrorCode.PARTNER_INACTIVE, "Partner is inactive: $partnerId")

class FeePolicyNotFoundException(partnerId: Long)
    : BusinessException(ErrorCode.FEE_POLICY_NOT_FOUND, "Fee policy not found: $partnerId")