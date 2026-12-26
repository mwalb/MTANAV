package tz.mtanav.withdrawal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tz.mtanav.earning.EarnService;
import tz.mtanav.earning.EarningLedger;
import tz.mtanav.earning.EarningLedgerRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
public class WithdrawalService {

    private static final Set<String> ALLOWED_PROVIDERS = Set.of(
            "M_PESA", "MIXX_BY_YAS", "TIGO_PESA", "AIRTEL_MONEY", "HALOPESA", "BANK"
    );

    private final WithdrawalDestinationRepository destinationRepository;
    private final WithdrawalRequestRepository requestRepository;
    private final EarnService earnService;
    private final EarningLedgerRepository earningLedgerRepository;

    public WithdrawalService(
            WithdrawalDestinationRepository destinationRepository,
            WithdrawalRequestRepository requestRepository,
            EarnService earnService,
            EarningLedgerRepository earningLedgerRepository
    ) {
        this.destinationRepository = destinationRepository;
        this.requestRepository = requestRepository;
        this.earnService = earnService;
        this.earningLedgerRepository = earningLedgerRepository;
    }

    public List<WithdrawalDestination> getDestinations(Long userId) {
        return destinationRepository.findByUserId(userId);
    }

    @Transactional
    public WithdrawalDestination addDestination(Long userId, String providerName, String accountNumber, String accountHolderName) {
        String provider = providerName != null ? providerName.trim().toUpperCase().replace(" ", "_") : "M_PESA";
        if (!ALLOWED_PROVIDERS.contains(provider)) {
            throw new IllegalArgumentException("Unsupported provider: " + providerName);
        }
        if (accountNumber == null || accountNumber.isBlank()) {
            throw new IllegalArgumentException("Phone / account number is required");
        }
        WithdrawalDestination d = new WithdrawalDestination();
        d.setUserId(userId);
        d.setProviderName(provider);
        d.setAccountNumber(accountNumber.trim());
        d.setAccountHolderName(accountHolderName != null ? accountHolderName.trim() : "");
        d.setIsDefault(destinationRepository.findByUserId(userId).isEmpty());
        return destinationRepository.save(d);
    }

    public List<WithdrawalRequest> getRequests(Long userId) {
        return requestRepository.findByUserId(userId);
    }

    @Transactional
    public WithdrawalRequest requestWithdrawal(Long userId, Long destinationId, BigDecimal amount) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Withdrawal amount must be greater than zero");
        }
        WithdrawalDestination dest = destinationRepository.findById(destinationId)
                .orElseThrow(() -> new IllegalArgumentException("Withdrawal destination not found"));
        if (!dest.getUserId().equals(userId)) {
            throw new IllegalArgumentException("Invalid withdrawal destination");
        }

        BigDecimal available = earnService.getAvailableBalance(userId);
        if (amount.compareTo(available) > 0) {
            throw new IllegalArgumentException("Insufficient available balance (TSh " + available.toPlainString() + ")");
        }

        String txnRef = "TXN-" + System.currentTimeMillis();
        WithdrawalRequest req = new WithdrawalRequest();
        req.setUserId(userId);
        req.setDestinationId(destinationId);
        req.setAmount(amount);
        BigDecimal fee = amount.multiply(new BigDecimal("0.01")); // 1% provider fee
        req.setFee(fee);
        req.setNetAmount(amount.subtract(fee));
        req.setStatus("REQUESTED");
        req.setTransactionReference(txnRef);
        WithdrawalRequest saved = requestRepository.save(req);

        EarningLedger debit = new EarningLedger();
        debit.setUserId(userId);
        debit.setAmount(amount);
        debit.setCurrency("TZS");
        debit.setEntryType("DEBIT");
        debit.setDescription("Withdrawal to " + dest.getProviderName() + " (" + dest.getAccountNumber() + ")");
        debit.setReferenceId(txnRef);
        earningLedgerRepository.save(debit);

        return saved;
    }
}
