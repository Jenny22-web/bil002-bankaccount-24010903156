package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.springframework.beans.factory.annotation.Autowired;

import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Para çekme, transfer, hesap durumu, faiz ve hesap açma senaryolarının adım tanımları.
 * Her senaryo kendi yeni hesabını açar.
 */
public class BankaHesabiAdimlari {

    @Autowired
    private AccountService accountService;

    private String hesapNo;
    private String hedefNo;
    private double oncekiBakiye;
    private double oncekiHedefBakiye;
    private Exception hata;

    private double bakiyesi(String no) {
        return accountService.getAccount(no).getBalance();
    }

    private void dene(Runnable islem) {
        oncekiBakiye = hesapNo != null ? bakiyesi(hesapNo) : 0.0;
        oncekiHedefBakiye = hedefNo != null ? bakiyesi(hedefNo) : 0.0;
        hata = null;
        try {
            islem.run();
        } catch (RuntimeException e) {
            hata = e;
        }
    }

    // ---------- Given ----------

    @Given("{word} türünde, bakiyesi {double} TL olan aktif bir hesap var")
    public void hesapVar(String tur, double bakiye) {
        hesapNo = accountService.createAccount("BDD Musteri", tur, bakiye).getAccountNumber();
    }

    @Given("bakiyesi {double} TL olan ikinci bir aktif hesap var")
    public void ikinciHesapVar(double bakiye) {
        hedefNo = accountService.createAccount("BDD Alici", "STANDARD", bakiye).getAccountNumber();
    }

    @Given("hesap dondurulmuş")
    public void hesapDondurulmus() {
        accountService.freezeAccount(hesapNo);
    }

    @Given("hesap kapatılmış")
    public void hesapKapatilmis() {
        accountService.closeAccount(hesapNo);
    }

    @Given("hedef hesap dondurulmuş")
    public void hedefHesapDondurulmus() {
        accountService.freezeAccount(hedefNo);
    }

    @Given("hedef hesap kapatılmış")
    public void hedefHesapKapatilmis() {
        accountService.closeAccount(hedefNo);
    }

    // ---------- When ----------

    @When("hesaptan {double} TL çekilmeye çalışılır")
    public void paraCekilmeyeCalisilir(double tutar) {
        dene(() -> accountService.withdraw(hesapNo, tutar));
    }

    @When("hesaptan hedef hesaba {double} TL transfer edilmeye çalışılır")
    public void transferEdilmeyeCalisilir(double tutar) {
        dene(() -> accountService.transfer(hesapNo, hedefNo, tutar));
    }

    @When("hesaptan kendisine {double} TL transfer edilmeye çalışılır")
    public void kendisineTransferEdilmeyeCalisilir(double tutar) {
        dene(() -> accountService.transfer(hesapNo, hesapNo, tutar));
    }

    @When("hesap dondurulmaya çalışılır")
    public void hesapDondurulmayaCalisilir() {
        dene(() -> accountService.freezeAccount(hesapNo));
    }

    @When("hesabın dondurması kaldırılmaya çalışılır")
    public void dondurmaKaldirilmayaCalisilir() {
        dene(() -> accountService.unfreezeAccount(hesapNo));
    }

    @When("hesap kapatılmaya çalışılır")
    public void hesapKapatilmayaCalisilir() {
        dene(() -> accountService.closeAccount(hesapNo));
    }

    @When("hesaba aylık faiz uygulanmaya çalışılır")
    public void faizUygulanmayaCalisilir() {
        dene(() -> accountService.calculateInterest(hesapNo));
    }

    @When("{string} adına {word} türünde {double} TL başlangıç bakiyesiyle hesap açılmaya çalışılır")
    public void hesapAcilmayaCalisilir(String ad, String tur, double bakiye) {
        hesapNo = null;
        hata = null;
        try {
            hesapNo = accountService.createAccount(ad, tur, bakiye).getAccountNumber();
        } catch (RuntimeException e) {
            hata = e;
        }
    }

    // ---------- Then ----------

    @Then("işlem başarılı olmalı")
    public void islemBasariliOlmali() {
        assertNull(hata, "İşlemin başarılı olması bekleniyordu ama reddedildi: " + hata);
    }

    @Then("işlem reddedilmiş olmalı")
    public void islemReddedilmisOlmali() {
        assertNotNull(hata, "İşlemin reddedilmesi bekleniyordu ama başarılı oldu");
    }

    @Then("hesabın bakiyesi {double} TL olmalı")
    public void hesabinBakiyesiOlmali(double beklenen) {
        assertEquals(beklenen, bakiyesi(hesapNo), 0.001);
    }

    @Then("hedef hesabın bakiyesi {double} TL olmalı")
    public void hedefHesabinBakiyesiOlmali(double beklenen) {
        assertEquals(beklenen, bakiyesi(hedefNo), 0.001);
    }

    @Then("hesabın bakiyesi değişmemiş olmalı")
    public void hesabinBakiyesiDegismemisOlmali() {
        assertEquals(oncekiBakiye, bakiyesi(hesapNo), 0.001);
    }

    @Then("hedef hesabın bakiyesi değişmemiş olmalı")
    public void hedefHesabinBakiyesiDegismemisOlmali() {
        assertEquals(oncekiHedefBakiye, bakiyesi(hedefNo), 0.001);
    }

    @Then("hesabın durumu {word} olmalı")
    public void hesabinDurumuOlmali(String durum) {
        assertEquals(AccountStatus.valueOf(durum), accountService.getAccount(hesapNo).getStatus());
    }

    @Then("hesap numarası 10 haneli olmalı")
    public void hesapNumarasi10HaneliOlmali() {
        assertTrue(hesapNo.matches("[1-9][0-9]{9}"), "Geçersiz hesap numarası: " + hesapNo);
    }
}