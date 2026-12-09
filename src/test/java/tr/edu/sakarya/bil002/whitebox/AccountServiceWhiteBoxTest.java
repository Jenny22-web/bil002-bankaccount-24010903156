package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.AccountNotFoundException;
import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Beyaz kutu testleri: kaynak kodu inceleyerek dal kapsama (branch coverage) hedefleyin.
 * Her if-else dalı için en az bir test olmalı. Kapsama raporu: mvn test → target/site/jacoco/index.html
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceWhiteBoxTest {

    private static final double TOLERANS = 0.001; // G-2

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    private String yeniHesap(String tur, double bakiye) {
        return accountService.createAccount("Test Kullanici", tur, bakiye).getAccountNumber();
    }

    private double bakiye(String hesapNo) {
        return accountService.getAccount(hesapNo).getBalance();
    }

    // ===================== calculateInterest — PREMIUM ? 5 : 3 dalı =====================

    // WB-01 | calculateInterest, STANDARD dalı | R-8.3: 1000 × 0,03 / 12 = 2,50. Rapor: H-10
    @Tag("hata")
    @Test
    void calculateInterest_standartHesap_dogruFaiz() {
        String no = yeniHesap("STANDARD", 1000.0);
        accountService.calculateInterest(no);
        assertEquals(1002.50, bakiye(no), TOLERANS);
    }

    // WB-02 | calculateInterest, PREMIUM dalı | R-8.3: 1000 × 0,05 / 12 = 4,17 (kuruşa yuvarlanır). Rapor: H-10
    @Tag("hata")
    @Test
    void calculateInterest_premiumHesap_dogruFaiz() {
        String no = yeniHesap("PREMIUM", 1000.0);
        accountService.calculateInterest(no);
        assertEquals(1004.17, bakiye(no), TOLERANS);
    }

    // WB-03 | calculateInterest, kuruşlu bakiye | R-8.3 örneği: 2500,50 PREMIUM → 2510,92. Rapor: H-10
    @Tag("hata")
    @Test
    void calculateInterest_kurusluBakiye_dogruYuvarlama() {
        String no = yeniHesap("PREMIUM", 2500.50);
        accountService.calculateInterest(no);
        assertEquals(2510.92, bakiye(no), TOLERANS);
    }

    // WB-04 | calculateInterest → requireActive dalı (FROZEN) | R-8.1
    @Test
    void calculateInterest_dondurulmusHesap_reddedilmeli() {
        String no = yeniHesap("STANDARD", 1000.0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.calculateInterest(no));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    // WB-05 | calculateInterest, bakiye 0 | R-8.3 örneği: 0 → 0
    @Test
    void calculateInterest_sifirBakiye_faizSifir() {
        String no = yeniHesap("STANDARD", 0.0);
        accountService.calculateInterest(no);
        assertEquals(0.0, bakiye(no), TOLERANS);
    }

    // ===================== checkDailyWithdrawalLimit — PREMIUM / STANDARD dalları =====================

    // WB-06 | STANDARD dalı | Bölüm 3 + G-6: önceki günün çekimi bugünkü limite sayılmaz. Rapor: H-11
    @Tag("hata")
    @Test
    void withdraw_gunlukLimitKontrol_standart() {
        String no = yeniHesap("STANDARD", 10_000.0);
        Transaction dun = new Transaction(no, TransactionType.WITHDRAWAL, 4_000.0, 6_000.0,
                "Dünkü çekim", TransactionStatus.SUCCESS);
        dun.setTimestamp(LocalDateTime.now().minusDays(1));
        transactionRepository.save(dun);

        accountService.withdraw(no, 2_000.0); // bugün toplam 2.000 <= 5.000 → kabul edilmeli
        assertEquals(8_000.0, bakiye(no), TOLERANS);
    }

    // WB-07 | PREMIUM dalı: aynı gün birikimli toplam limiti aşınca reddedilir
    @Test
    void withdraw_gunlukLimitKontrol_premium() {
        String no = yeniHesap("PREMIUM", 30_000.0);
        accountService.withdraw(no, 15_000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 6_000.0));
        assertEquals(15_000.0, bakiye(no), TOLERANS);
    }

    // WB-08 | STANDARD dalı: aynı gün birikimli toplam limiti aşınca reddedilir
    @Test
    void withdraw_gunlukLimitBirikimli_standart() {
        String no = yeniHesap("STANDARD", 10_000.0);
        accountService.withdraw(no, 3_000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 2_500.0));
        assertEquals(7_000.0, bakiye(no), TOLERANS);
    }

    // WB-09 | Bölüm 3: transferler günlük çekim limitine dahil edilmez (R-4.8)
    @Test
    void withdraw_transferGunlukLimiteSayilmaz() {
        String no = yeniHesap("STANDARD", 10_000.0);
        String hedef = yeniHesap("STANDARD", 0.0);
        accountService.transfer(no, hedef, 4_000.0);
        accountService.withdraw(no, 4_000.0);
        assertEquals(2_000.0, bakiye(no), TOLERANS);
    }

    // ===================== İşlem kaydı (Transaction) — Bölüm 6 =====================

    // WB-10 | R-2.6: başarılı yatırma → DEPOSIT / SUCCESS kaydı, balanceAfter = yeni bakiye
    @Test
    void deposit_basarili_islemKaydiOlusur() {
        String no = yeniHesap("STANDARD", 100.0);
        accountService.deposit(no, 50.0);
        List<Transaction> gecmis = accountService.getTransactionHistory(no);
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(0).getType());
        assertEquals(TransactionStatus.SUCCESS, gecmis.get(0).getStatus());
        assertEquals(150.0, gecmis.get(0).getBalanceAfter(), TOLERANS);
    }

    // WB-11 | R-2.7: reddedilen yatırma → DEPOSIT / FAILED kaydı oluşmalı. Rapor: H-12
    @Tag("hata")
    @Test
    void deposit_reddedilen_failedKaydiOlusmali() {
        String no = yeniHesap("STANDARD", 100.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 10_000.01));
        List<Transaction> gecmis = accountService.getTransactionHistory(no);
        assertEquals(1, gecmis.size());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(0).getType());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
        assertEquals(100.0, gecmis.get(0).getBalanceAfter(), TOLERANS);
    }

    // WB-12 | R-3.8: reddedilen çekme → WITHDRAWAL / FAILED kaydı oluşmalı. Rapor: H-12
    @Tag("hata")
    @Test
    void withdraw_reddedilen_failedKaydiOlusmali() {
        String no = yeniHesap("STANDARD", 100.0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(no, 500.0));
        List<Transaction> gecmis = accountService.getTransactionHistory(no);
        assertEquals(1, gecmis.size());
        assertEquals(TransactionStatus.FAILED, gecmis.get(0).getStatus());
    }

    // WB-13 | R-4.7: başarılı transfer → her iki hesap için TRANSFER / SUCCESS kaydı
    @Test
    void transfer_basarili_ikiHesabaKayit() {
        String kaynak = yeniHesap("STANDARD", 500.0);
        String hedef = yeniHesap("STANDARD", 0.0);
        accountService.transfer(kaynak, hedef, 200.0);
        assertEquals(TransactionType.TRANSFER, accountService.getTransactionHistory(kaynak).get(0).getType());
        assertEquals(TransactionType.TRANSFER, accountService.getTransactionHistory(hedef).get(0).getType());
    }

    // WB-14 | R-1.7: hesap açılışında işlem kaydı oluşmaz, R-9.4: boş liste döner
    @Test
    void createAccount_islemKaydiOlusmaz() {
        String no = yeniHesap("STANDARD", 100.0);
        assertTrue(accountService.getTransactionHistory(no).isEmpty());
    }

    // WB-15 | R-9.3: işlem geçmişi en yeni işlem ilk sırada
    @Test
    void islemGecmisi_enYeniIlkSirada() {
        String no = yeniHesap("STANDARD", 1_000.0);
        accountService.deposit(no, 100.0);
        accountService.withdraw(no, 50.0);
        List<Transaction> gecmis = accountService.getTransactionHistory(no);
        assertEquals(TransactionType.WITHDRAWAL, gecmis.get(0).getType());
        assertEquals(TransactionType.DEPOSIT, gecmis.get(1).getType());
    }

    // ===================== createAccount dalları =====================

    // WB-16 | ownerName == null dalı | R-1.1
    @Test
    void createAccount_nullAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class, () -> accountService.createAccount(null, "STANDARD", 10.0));
    }

    // WB-17 | initialBalance == null dalı | R-1.3: bakiye 0.0 kabul edilir
    @Test
    void createAccount_nullBakiye_sifirKabul() {
        Account hesap = accountService.createAccount("Ayse", "PREMIUM", null);
        assertEquals(0.0, hesap.getBalance(), TOLERANS);
    }

    // WB-18 | generateAccountNumber | R-1.5 + veri modeli: 10 hane, yalnızca rakam, ilk hane 0 değil
    @Test
    void createAccount_hesapNumarasiFormati() {
        String no = yeniHesap("STANDARD", 0.0);
        assertTrue(no.matches("[1-9][0-9]{9}"), "Geçersiz hesap numarası: " + no);
    }

    // ===================== Tutar kontrol dalları (amount == null / <= 0) =====================

    // WB-19 | deposit: amount == null dalı
    @Test
    void deposit_nullTutar_reddedilmeli() {
        String no = yeniHesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, null));
    }

    // WB-20 | withdraw: amount == null ve amount <= 0 dalları
    @Test
    void withdraw_nullVeNegatifTutar_reddedilmeli() {
        String no = yeniHesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, null));
        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(no, -1.0));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }

    // WB-21 | transfer: amount == null ve amount <= 0 dalları | R-4.1
    @Test
    void transfer_nullVeSifirTutar_reddedilmeli() {
        String kaynak = yeniHesap("STANDARD", 100.0);
        String hedef = yeniHesap("STANDARD", 0.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(kaynak, hedef, null));
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(kaynak, hedef, 0.0));
    }

    // ===================== Hesap bulma dalları =====================

    // WB-22 | getAccount → orElseThrow dalı | R-2.1, R-10.2
    @Test
    void getAccount_olmayanHesap_bulunamadi() {
        assertThrows(AccountNotFoundException.class, () -> accountService.getAccount("0000000000"));
        assertTrue(accountService.findAccount("0000000000").isEmpty());
    }

    // WB-23 | transfer: hedef hesap yok | R-4.2
    @Test
    void transfer_olmayanHedef_bulunamadi() {
        String kaynak = yeniHesap("STANDARD", 100.0);
        assertThrows(AccountNotFoundException.class, () -> accountService.transfer(kaynak, "0000000000", 10.0));
        assertEquals(100.0, bakiye(kaynak), TOLERANS);
    }

    // WB-24 | getAllAccounts: yeni hesap listede görünür
    @Test
    void getAllAccounts_yeniHesapListede() {
        String no = yeniHesap("STANDARD", 0.0);
        assertTrue(accountService.getAllAccounts().stream().anyMatch(a -> a.getAccountNumber().equals(no)));
    }
}