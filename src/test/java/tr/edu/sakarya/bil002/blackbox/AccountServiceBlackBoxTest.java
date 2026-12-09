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

    // BVA-01 | R-2.2: sınır 0 → reddedilmeli. Rapor: H-02
    @Tag("hata")
    @Test
    void deposit_sifirTL_sinirDegeri() {
        String no = yeniHesap("STANDARD", 0.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(no, 0.00));
    }
    // BVA-02 | R-2.2 + G-1: sınırın hemen üstü 0,01 → kabul
    @Test
    void deposit_birKurus_minimumGecerli() {
        String no = yeniHesap("STANDARD", 0.0);
        accountService.deposit(no, 0.01);
        assertEquals(0.01, bakiye(no), TOLERANS);
    }
    // BVA-03 | Bölüm 3: STANDARD tek seferde tam 10.000,00 → kabul (dahil)
    @Test
    void deposit_standartMaksimum_10000TL() {
        String no = yeniHesap("STANDARD", 0.0);
        accountService.deposit(no, 10_000.00);
        assertEquals(10_000.00, bakiye(no), TOLERANS);
    }
    // BVA-04 | Bölüm 3: STANDARD 10.000,01 → reddedilir (422)
    @Test
    void deposit_standartMaksimumuAsan_10001TL() {
        String no = yeniHesap("STANDARD", 0.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 10_000.01));
        assertEquals(0.0, bakiye(no), TOLERANS);
    }
    // BVA-07 | R-3.4: bakiyenin tamamı çekilebilir (sonra bakiye 0). Rapor: H-03
    @Tag("hata")
    @Test
    void withdraw_tamBakiye_cekilebilmeli() {
        String no = yeniHesap("STANDARD", 300.0);
        accountService.withdraw(no, 300.0);
        assertEquals(0.0, bakiye(no), TOLERANS);
    }
    // BVA-08 | R-3.4: bakiye + 0,01 → reddedilir (422)
    @Test
    void withdraw_bakiyedenFazla_reddedilmeli() {
        String no = yeniHesap("STANDARD", 300.0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.withdraw(no, 300.01));
        assertEquals(300.0, bakiye(no), TOLERANS);
    }

    // BVA-05 | Bölüm 3: PREMIUM tam 50.000,00 → kabul
    @Test
    void deposit_premiumMaksimum_50000TL() {
        String no = yeniHesap("PREMIUM", 0.0);
        accountService.deposit(no, 50_000.00);
        assertEquals(50_000.00, bakiye(no), TOLERANS);
    }

    // BVA-06 | Bölüm 3: PREMIUM 50.000,01 → reddedilir (422)
    @Test
    void deposit_premiumMaksimumuAsan_50000TL01() {
        String no = yeniHesap("PREMIUM", 0.0);
        assertThrows(LimitExceededException.class, () -> accountService.deposit(no, 50_000.01));
    }

    // BVA-09 | Bölüm 3: STANDARD günlük toplam tam 5.000,00 → kabul
    @Test
    void withdraw_standartGunlukLimit_5000TL_kabul() {
        String no = yeniHesap("STANDARD", 10_000.0);
        accountService.withdraw(no, 5_000.00);
        assertEquals(5_000.00, bakiye(no), TOLERANS);
    }

    // BVA-10 | Bölüm 3: STANDARD günlük toplam 5.000,01 → reddedilir (422)
    @Test
    void withdraw_standartGunlukLimitiAsan_5000TL01_reddedilmeli() {
        String no = yeniHesap("STANDARD", 10_000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 5_000.01));
    }

    // BVA-11 | Bölüm 3: PREMIUM günlük toplam tam 20.000,00 → kabul (dahil). Rapor: H-05
    @Tag("hata")
    @Test
    void withdraw_premiumGunlukLimit_20000TL_kabul() {
        String no = yeniHesap("PREMIUM", 30_000.0);
        accountService.withdraw(no, 20_000.00);
        assertEquals(10_000.00, bakiye(no), TOLERANS);
    }

    // BVA-12 | Bölüm 3: PREMIUM 20.000,01 → reddedilir (422)
    @Test
    void withdraw_premiumGunlukLimitiAsan_20000TL01_reddedilmeli() {
        String no = yeniHesap("PREMIUM", 30_000.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(no, 20_000.01));
    }

    // BVA-13 | R-1.4: başlangıç bakiyesi tam 0 → kabul
    @Test
    void createAccount_sifirBaslangicBakiyesi_kabul() {
        Account hesap = accountService.createAccount("Ayse", "STANDARD", 0.0);
        assertEquals(0.0, hesap.getBalance(), TOLERANS);
        assertEquals(AccountStatus.ACTIVE, hesap.getStatus()); // R-1.6
    }

    // BVA-14 | R-1.4: başlangıç bakiyesi -0,01 → reddedilir. Rapor: H-01
    @Tag("hata")
    @Test
    void createAccount_eksiBirKurus_reddedilmeli() {
        assertThrows(IllegalArgumentException.class,
                () -> accountService.createAccount("Ayse", "STANDARD", -0.01));
    }

    // ===================== DURUM GEÇİŞ TESTLERİ =====================

    // ST-01 | ACTIVE --freeze--> FROZEN
    @Test
    void hesap_aktiftenDonduruldu() {
        String no = yeniHesap("STANDARD", 100.0);
        accountService.freezeAccount(no);
        assertEquals(AccountStatus.FROZEN, durum(no));
        assertEquals(100.0, bakiye(no), TOLERANS); // R-5.2
    }
    // ST-06 | FROZEN --unfreeze--> ACTIVE
    @Test
    void hesap_donduruldutanAktife() {
        String no = yeniHesap("STANDARD", 100.0);
        accountService.freezeAccount(no);
        accountService.unfreezeAccount(no);
        assertEquals(AccountStatus.ACTIVE, durum(no));
        assertEquals(100.0, bakiye(no), TOLERANS); // R-6.2
    }
    // ST-03 | ACTIVE --close [bakiye = 0]--> CLOSED
    @Test
    void hesap_aktiftenKapali() {
        String no = yeniHesap("STANDARD", 0.0);
        accountService.closeAccount(no);
        assertEquals(AccountStatus.CLOSED, durum(no));
    }
    // ST-10 | CLOSED --unfreeze--> reddedilir (kapalı hesap tekrar açılamaz)
    @Test
    void hesap_kapaliHesapYenidenAcilamaz() {
        String no = yeniHesap("STANDARD", 0.0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no));
        assertEquals(AccountStatus.CLOSED, durum(no));
    }
    // ST-07 | FROZEN --close [bakiye = 0]--> CLOSED
    @Test
    void hesap_dondurulmusHesapKapatma_bakiyeSifirsa() {
        String no = yeniHesap("STANDARD", 0.0);
        accountService.freezeAccount(no);
        accountService.closeAccount(no);
        assertEquals(AccountStatus.CLOSED, durum(no));
    }

    // ST-02 | ACTIVE --unfreeze--> reddedilir
    @Test
    void hesap_aktifHesapCozulemez() {
        String no = yeniHesap("STANDARD", 100.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.unfreezeAccount(no));
        assertEquals(AccountStatus.ACTIVE, durum(no));
    }

    // ST-04 | ACTIVE --close [bakiye != 0]--> reddedilir. Rapor: H-09
    @Tag("hata")
    @Test
    void hesap_bakiyeliAktifHesapKapatilamaz() {
        String no = yeniHesap("STANDARD", 100.0);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertEquals(AccountStatus.ACTIVE, durum(no));
    }

    // ST-05 | FROZEN --freeze--> reddedilir (zaten dondurulmuş). Rapor: H-08
    @Tag("hata")
    @Test
    void hesap_dondurulmusHesapTekrarDondurulamaz() {
        String no = yeniHesap("STANDARD", 100.0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no));
    }

    // ST-08 | FROZEN --close [bakiye != 0]--> reddedilir. Rapor: H-09
    @Tag("hata")
    @Test
    void hesap_bakiyeliDondurulmusHesapKapatilamaz() {
        String no = yeniHesap("STANDARD", 100.0);
        accountService.freezeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
        assertEquals(AccountStatus.FROZEN, durum(no));
    }

    // ST-09 | CLOSED --freeze--> reddedilir
    @Test
    void hesap_kapaliHesapDondurulamaz() {
        String no = yeniHesap("STANDARD", 0.0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.freezeAccount(no));
    }

    // ST-11 | CLOSED --close--> reddedilir (zaten kapalı)
    @Test
    void hesap_kapaliHesapTekrarKapatilamaz() {
        String no = yeniHesap("STANDARD", 0.0);
        accountService.closeAccount(no);
        assertThrows(InvalidAccountStateException.class, () -> accountService.closeAccount(no));
    }

    // ===================== KARAR TABLOSU — Transfer kuralları =====================

    // KT-K1 | kaynak ACTIVE, hedef ACTIVE, farklı hesap, bakiye yeterli → başarılı
    @Test
    void transfer_ikisiDeAktif_basarili() {
        String kaynak = yeniHesap("STANDARD", 500.0);
        String hedef = yeniHesap("STANDARD", 100.0);
        accountService.transfer(kaynak, hedef, 200.0);
        assertEquals(300.0, bakiye(kaynak), TOLERANS);
        assertEquals(300.0, bakiye(hedef), TOLERANS);
    }
    // KT-K2 | kaynak FROZEN → reddedilir (409)
    @Test
    void transfer_kaynakDondurulmus_reddedilmeli() {
        String kaynak = yeniHesap("STANDARD", 500.0);
        String hedef = yeniHesap("STANDARD", 100.0);
        accountService.freezeAccount(kaynak);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 200.0));
        assertEquals(500.0, bakiye(kaynak), TOLERANS);
        assertEquals(100.0, bakiye(hedef), TOLERANS);
    }
    // KT-K3 | hedef FROZEN → reddedilir (409). Rapor: H-06
    @Tag("hata")
    @Test
    void transfer_hedefDondurulmus_reddedilmeli() {
        String kaynak = yeniHesap("STANDARD", 500.0);
        String hedef = yeniHesap("STANDARD", 100.0);
        accountService.freezeAccount(hedef);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 200.0));
        assertEquals(500.0, bakiye(kaynak), TOLERANS);
    }
    // KT-K5 | aynı hesap → reddedilir (400). Rapor: H-07
    @Tag("hata")
    @Test
    void transfer_ayniHesap_reddedilmeli() {
        String no = yeniHesap("STANDARD", 500.0);
        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(no, no, 100.0));
    }


    // KT-K4 | hedef CLOSED → reddedilir (409). Rapor: H-06
    @Tag("hata")
    @Test
    void transfer_hedefKapali_reddedilmeli() {
        String kaynak = yeniHesap("STANDARD", 500.0);
        String hedef = yeniHesap("STANDARD", 0.0);
        accountService.closeAccount(hedef);
        assertThrows(InvalidAccountStateException.class, () -> accountService.transfer(kaynak, hedef, 200.0));
        assertEquals(500.0, bakiye(kaynak), TOLERANS);
    }

    // KT-K6 | bakiye yetersiz → reddedilir (422)
    @Test
    void transfer_yetersizBakiye_reddedilmeli() {
        String kaynak = yeniHesap("STANDARD", 100.0);
        String hedef = yeniHesap("STANDARD", 0.0);
        assertThrows(InsufficientBalanceException.class, () -> accountService.transfer(kaynak, hedef, 100.01));
        assertEquals(100.0, bakiye(kaynak), TOLERANS);
        assertEquals(0.0, bakiye(hedef), TOLERANS);
    }

    // KT-K7 | bakiyenin tamamı transfer edilebilir (R-4.5)
    @Test
    void transfer_tamBakiye_basarili() {
        String kaynak = yeniHesap("STANDARD", 100.0);
        String hedef = yeniHesap("STANDARD", 0.0);
        accountService.transfer(kaynak, hedef, 100.0);
        assertEquals(0.0, bakiye(kaynak), TOLERANS);
        assertEquals(100.0, bakiye(hedef), TOLERANS);
    }
}
