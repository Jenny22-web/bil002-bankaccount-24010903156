package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.junit.jupiter.SpringExtension;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;


/**
 * Kara kutu testleri: yalnızca docs/GEREKSINIMLER.md belgesine bakarak yazılmalıdır.
 * Kaynak kodu okumadan, girdi/çıktı davranışını test edin.
 */
@ExtendWith(SpringExtension.class)
@SpringBootTest
class AccountServiceBlackBoxTest {

    @Autowired
    private AccountService accountService;


    private static final double TOLERANS = 0.001; // G-2

    private String yeniHesap(String tur, double bakiye) {
        return accountService.createAccount("Test Kullanici", tur, bakiye).getAccountNumber();
    }

    private double bakiye(String hesapNo) {
        return accountService.getAccount(hesapNo).getBalance();
    }

    private AccountStatus durum(String hesapNo) {
        return accountService.getAccount(hesapNo).getStatus();
    }

    // ===================== EP TESTLERİ — Denklik Sınıfı Bölümleme =====================
    // EP-01 | R-2.5: geçerli sınıf (0 < amount <= limit)
    @Test
    void deposit_gecerliMiktar_basarili() {
        String no = yeniHesap("STANDARD", 100.0);
        accountService.deposit(no, 500.0);
        assertEquals(600.0, bakiye(no), TOLERANS);
    }
    // EP-02 | R-2.2: amount <= 0 reddedilir (sıfır). Rapor: H-02
    @Tag("hata")
    @Test
    void deposit_sifirMiktar_reddedilmeli() {
        String no = yeniHesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, 0.0));
        assertEquals(100.0, bakiye(no), TOLERANS); // G-4
    }
    // EP-03 | R-2.2: geçersiz sınıf (negatif)
    @Test
    void deposit_negatifMiktar_reddedilmeli() {
        String no = yeniHesap("STANDARD", 100.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, -50.0));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }
    // EP-04 | R-2.3: FROZEN hesaba yatırma reddedilir (409)
    @Test
    void deposit_dondurulmusHesap_reddedilmeli() {
        String no = yeniHesap("STANDARD", 100.0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(no, 50.0));
        assertEquals(100.0, bakiye(no), TOLERANS);
    }
    // EP-05 | R-2.3: CLOSED hesaba yatırma reddedilir (409)
    @Test
    void deposit_kapaliHesap_reddedilmeli() {
        String no = yeniHesap("STANDARD", 0.0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.deposit(no, 50.0));
    }

    // EP-06 | R-1.4: negatif başlangıç bakiyesi reddedilir. Rapor: H-01
    @Tag("hata")
    @Test
    void createAccount_negatifBaslangicBakiyesi_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ayse", "STANDARD", -50.0));
    }

    // EP-07 | R-1.2: geçersiz hesap türü reddedilir
    @Test
    void createAccount_gecersizTur_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ayse", "GOLD", 100.0));
    }

    // EP-08 | R-1.1: boş ad reddedilir
    @Test
    void createAccount_bosAd_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("   ", "STANDARD", 100.0));
    }

    // EP-09 | R-3.3: FROZEN hesaptan para çekme reddedilir (409). Rapor: H-04
    @Tag("hata")
    @Test
    void withdraw_dondurulmusHesap_reddedilmeli() {
        String no = yeniHesap("STANDARD", 1000.0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.withdraw(no, 100.0));
        assertEquals(1000.0, bakiye(no), TOLERANS);
    }

    // ===================== BVA TESTLERİ — Sınır Değer Analizi =====================

    @Test
    void deposit_sifirTL_sinirDegeri() {
        // TODO
    }

    @Test
    void deposit_birKurus_minimumGecerli() {
        // TODO
    }

    @Test
    void deposit_standartMaksimum_10000TL() {
        // TODO
    }

    @Test
    void deposit_standartMaksimumuAsan_10001TL() {
        // TODO
    }

    @Test
    void withdraw_tamBakiye_cekilebilmeli() {
        // TODO
    }

    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        // TODO
    }

    // ===================== DURUM GEÇİŞ TESTLERİ =====================

    @Test
    void hesap_aktiftenDonduruldu() {
        // TODO
    }

    @Test
    void hesap_donduruldutanAktife() {
        // TODO
    }

    @Test
    void hesap_aktiftenKapali() {
        // TODO
    }

    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        // TODO
    }

    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        // TODO
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================

    @Test
    void transfer_ikisiDeAktif_basarili() {
        // TODO
    }

    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        // TODO
    }

    @Test
    void transfer_hedefDondurulmus_reddedilmeli() {
        // TODO
    }

    @Test
    void transfer_ayniHesap_reddedilmeli() {
        // TODO
    }
}
