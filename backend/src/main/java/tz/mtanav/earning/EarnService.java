package tz.mtanav.earning;

import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class EarnService {

    private final ReferralLinkRepository referralLinkRepository;
    private final CommissionRepository commissionRepository;
    private final EarningLedgerRepository earningLedgerRepository;

    public EarnService(
            ReferralLinkRepository referralLinkRepository,
            CommissionRepository commissionRepository,
            EarningLedgerRepository earningLedgerRepository
    ) {
        this.referralLinkRepository = referralLinkRepository;
        this.commissionRepository = commissionRepository;
        this.earningLedgerRepository = earningLedgerRepository;
    }

    public List<ReferralLink> getReferralLinks(Long userId) {
        return referralLinkRepository.findByUserId(userId);
    }

    public ReferralLink createReferralLink(Long userId, String targetType, Long targetId) {
        ReferralLink link = new ReferralLink();
        link.setUserId(userId);
        link.setCode("MTN-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        link.setTargetType(targetType != null ? targetType : "GENERAL");
        link.setTargetId(targetId);
        link.setClicksCount(0);
        link.setConversionsCount(0);
        return referralLinkRepository.save(link);
    }

    public List<Commission> getCommissions(Long userId) {
        return commissionRepository.findByUserId(userId);
    }

    public BigDecimal getAvailableBalance(Long userId) {
        BigDecimal credits = commissionRepository.findByUserIdAndStatus(userId, "AVAILABLE").stream()
                .map(Commission::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal ledgerCredits = earningLedgerRepository.findByUserId(userId).stream()
                .filter(e -> "CREDIT".equalsIgnoreCase(e.getEntryType()))
                .map(EarningLedger::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal ledgerDebits = earningLedgerRepository.findByUserId(userId).stream()
                .filter(e -> "DEBIT".equalsIgnoreCase(e.getEntryType()))
                .map(EarningLedger::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal total = credits.add(ledgerCredits).subtract(ledgerDebits);
        return total.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : total;
    }

    public BigDecimal getPendingEarnings(Long userId) {
        return commissionRepository.findByUserIdAndStatus(userId, "PENDING").stream()
                .map(Commission::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getReversedEarnings(Long userId) {
        return commissionRepository.findByUserIdAndStatus(userId, "REVERSED").stream()
                .map(Commission::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
