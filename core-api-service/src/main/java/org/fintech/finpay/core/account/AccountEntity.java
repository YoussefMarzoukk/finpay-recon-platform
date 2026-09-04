package org.fintech.finpay.core.account;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import org.fintech.finpay.core.common.ApiException;
import org.fintech.finpay.core.common.MoneyRules;
import org.fintech.finpay.core.user.UserEntity;
import org.springframework.http.HttpStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class AccountEntity {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private UserEntity user;

    @Column(name = "account_number", nullable = false, unique = true, length = 40)
    private String accountNumber;

    @Column(nullable = false, length = 3)
    private String currency;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(name = "available_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal availableBalance;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private AccountStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false, length = 30)
    private AccountType accountType;

    @Version
    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected AccountEntity() {
    }

    public AccountEntity(
            UUID id,
            UserEntity user,
            String accountNumber,
            String currency,
            AccountType accountType,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.user = user;
        this.accountNumber = accountNumber;
        this.currency = currency;
        this.balance = MoneyRules.ZERO;
        this.availableBalance = MoneyRules.ZERO;
        this.status = AccountStatus.ACTIVE;
        this.accountType = accountType;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void deposit(BigDecimal amount, String currency, Instant now) {
        BigDecimal normalizedAmount = MoneyRules.requirePositiveAmount(amount);
        MoneyRules.requireCurrencyMatch(this.currency, MoneyRules.requireSupportedCurrency(currency));
        requireActive();

        this.balance = MoneyRules.normalizeBalance(this.balance.add(normalizedAmount));
        this.availableBalance = MoneyRules.normalizeBalance(this.availableBalance.add(normalizedAmount));
        this.updatedAt = now;
    }

    public void debit(BigDecimal amount, Instant now) {
        BigDecimal normalizedAmount = MoneyRules.requirePositiveAmount(amount);
        requireActive();

        if (this.availableBalance.compareTo(normalizedAmount) < 0) {
            throw new ApiException(HttpStatus.CONFLICT, "INSUFFICIENT_FUNDS", "Source account has insufficient available balance");
        }

        this.balance = MoneyRules.normalizeBalance(this.balance.subtract(normalizedAmount));
        this.availableBalance = MoneyRules.normalizeBalance(this.availableBalance.subtract(normalizedAmount));
        this.updatedAt = now;
    }

    public void credit(BigDecimal amount, Instant now) {
        BigDecimal normalizedAmount = MoneyRules.requirePositiveAmount(amount);
        requireActive();

        this.balance = MoneyRules.normalizeBalance(this.balance.add(normalizedAmount));
        this.availableBalance = MoneyRules.normalizeBalance(this.availableBalance.add(normalizedAmount));
        this.updatedAt = now;
    }

    public boolean hasCurrency(String currency) {
        return this.currency.equals(currency);
    }

    public boolean isActive() {
        return status == AccountStatus.ACTIVE;
    }

    public boolean isOwnedBy(UUID userId) {
        return this.user.getId().equals(userId);
    }

    private void requireActive() {
        if (status != AccountStatus.ACTIVE) {
            throw new ApiException(HttpStatus.CONFLICT, "ACCOUNT_NOT_ACTIVE", "Account must be active");
        }
    }

    public UUID getId() {
        return id;
    }

    public UserEntity getUser() {
        return user;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getCurrency() {
        return currency;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public BigDecimal getAvailableBalance() {
        return availableBalance;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
