package tr.edu.sakarya.bil002.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.service.AccountService;

/**
 * Entegrasyon testleri: HTTP katmanından veritabanına kadar tüm akışı test edin.
 * Endpoint ve durum kodları için docs/API.md belgesine bakın.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
class AccountControllerIntegrationTest {

    private static final String OLMAYAN = "0000000000";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    private String hesapAc(String tur, double bakiye) {
        return accountService.createAccount("Entegrasyon Test", tur, bakiye).getAccountNumber();
    }

    private String tutar(double miktar) {
        return "{\"amount\": " + miktar + "}";
    }

    // ===================== POST /api/accounts =====================

    // IT-01 | 201 Created, hesap ACTIVE ve 10 haneli numara
    @Test
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Ali Veli\",\"accountType\":\"STANDARD\",\"initialBalance\":100}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.balance").value(100.0))
                .andExpect(jsonPath("$.accountNumber").value(org.hamcrest.Matchers.matchesPattern("[1-9][0-9]{9}")));
    }

    // IT-02 | geçersiz tür → 400
    @Test
    void createAccount_gecersizTur_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Ayse\",\"accountType\":\"GOLD\",\"initialBalance\":100}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // IT-03 | negatif başlangıç bakiyesi → 400 (R-1.4, Bölüm 7). Rapor: H-01
    @Tag("hata")
    @Test
    void createAccount_negatifBakiye_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"ownerName\":\"Ayse\",\"accountType\":\"STANDARD\",\"initialBalance\":-50}"))
                .andExpect(status().isBadRequest());
    }

    // IT-04 | bozuk JSON → 400 (Bölüm 7)
    @Test
    void createAccount_bozukJson_400Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts").contentType(MediaType.APPLICATION_JSON).content("{bozuk"))
                .andExpect(status().isBadRequest());
    }

    // ===================== GET /api/accounts, GET /api/accounts/{no} =====================

    // IT-05 | tüm hesaplar → 200, dizi
    @Test
    void getAllAccounts_200Donmeli() throws Exception {
        hesapAc("STANDARD", 0.0);
        mockMvc.perform(get("/api/accounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    // IT-06 | mevcut hesap → 200 (R-10.1)
    @Test
    void getAccount_mevcut_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 50.0);
        mockMvc.perform(get("/api/accounts/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accountNumber").value(no));
    }

    // IT-07 | olmayan hesap → 404 (R-10.2). Rapor: H-13
    @Tag("hata")
    @Test
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}", OLMAYAN))
                .andExpect(status().isNotFound());
    }

    // ===================== POST /api/accounts/{no}/deposit =====================

    // IT-08 | aktif hesaba yatırma → 200, yeni bakiye
    @Test
    void deposit_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no).contentType(MediaType.APPLICATION_JSON)
                        .content(tutar(50.0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(150.0));
    }

    // IT-09 | tutar yok → 400
    @Test
    void deposit_eksikTutar_400Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    // IT-10 | FROZEN hesap → 409
    @Test
    void deposit_dondurulmusHesap_409Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        accountService.freezeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no).contentType(MediaType.APPLICATION_JSON)
                        .content(tutar(50.0)))
                .andExpect(status().isConflict());
    }

    // IT-11 | limit aşımı → 422
    @Test
    void deposit_limitAsimi_422Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/accounts/{no}/deposit", no).contentType(MediaType.APPLICATION_JSON)
                        .content(tutar(10_000.01)))
                .andExpect(status().isUnprocessableEntity());
    }

    // IT-12 | olmayan hesap → 404
    @Test
    void deposit_olmayanHesap_404Donmeli() throws Exception {
        mockMvc.perform(post("/api/accounts/{no}/deposit", OLMAYAN).contentType(MediaType.APPLICATION_JSON)
                        .content(tutar(50.0)))
                .andExpect(status().isNotFound());
    }

    // ===================== POST /api/accounts/{no}/withdraw =====================

    // IT-13 | geçerli çekme → 200
    @Test
    void withdraw_gecerli_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        mockMvc.perform(post("/api/accounts/{no}/withdraw", no).contentType(MediaType.APPLICATION_JSON)
                        .content(tutar(200.0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(800.0));
    }

    // IT-14 | yetersiz bakiye → 422
    @Test
    void withdraw_yetersizBakiye_422Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/{no}/withdraw", no).contentType(MediaType.APPLICATION_JSON)
                        .content(tutar(500.0)))
                .andExpect(status().isUnprocessableEntity());
    }

    // ===================== freeze / unfreeze / close =====================

    // IT-15 | dondurma → 200, FROZEN
    @Test
    void freeze_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FROZEN"));
    }

    // IT-16 | kapalı hesabı dondurma → 409
    @Test
    void freeze_kapaliHesap_409Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/freeze", no))
                .andExpect(status().isConflict());
    }

    // IT-17 | dondurmayı kaldırma → 200, ACTIVE
    @Test
    void unfreeze_dondurulmusHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        accountService.freezeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/unfreeze", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    // IT-18 | aktif hesapta unfreeze → 409
    @Test
    void unfreeze_aktifHesap_409Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(post("/api/accounts/{no}/unfreeze", no))
                .andExpect(status().isConflict());
    }

    // IT-19 | bakiyesi 0 olan hesabı kapatma → 200, CLOSED
    @Test
    void close_bakiyeSifir_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/accounts/{no}/close", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));
    }

    // IT-20 | zaten kapalı → 409
    @Test
    void close_zatenKapali_409Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 0.0);
        accountService.closeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/close", no))
                .andExpect(status().isConflict());
    }

    // ===================== interest / transactions =====================

    // IT-21 | faiz → 200 (12.000 × 0,03 / 12 = 30)
    @Test
    void interest_aktifHesap_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 12_000.0);
        mockMvc.perform(post("/api/accounts/{no}/interest", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(12_030.0));
    }

    // IT-22 | dondurulmuş hesaba faiz → 409
    @Test
    void interest_dondurulmusHesap_409Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 1000.0);
        accountService.freezeAccount(no);
        mockMvc.perform(post("/api/accounts/{no}/interest", no))
                .andExpect(status().isConflict());
    }

    // IT-23 | işlem geçmişi → 200, 1 kayıt
    @Test
    void transactions_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        accountService.deposit(no, 10.0);
        mockMvc.perform(get("/api/accounts/{no}/transactions", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].type").value("DEPOSIT"));
    }

    // IT-24 | olmayan hesabın geçmişi → 404
    @Test
    void transactions_olmayanHesap_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/accounts/{no}/transactions", OLMAYAN))
                .andExpect(status().isNotFound());
    }

    // ===================== /api/transactions =====================

    // IT-25 | transfer → 200
    @Test
    void transfer_basarili_200Donmeli() throws Exception {
        String kaynak = hesapAc("STANDARD", 500.0);
        String hedef = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + hedef + "\",\"amount\":200}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Transfer başarılı"));
    }

    // IT-26 | eksik alan → 400
    @Test
    void transfer_eksikAlan_400Donmeli() throws Exception {
        String kaynak = hesapAc("STANDARD", 500.0);
        mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccount\":\"" + kaynak + "\",\"amount\":200}"))
                .andExpect(status().isBadRequest());
    }

    // IT-27 | yetersiz bakiye → 422
    @Test
    void transfer_yetersizBakiye_422Donmeli() throws Exception {
        String kaynak = hesapAc("STANDARD", 100.0);
        String hedef = hesapAc("STANDARD", 0.0);
        mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + hedef + "\",\"amount\":500}"))
                .andExpect(status().isUnprocessableEntity());
    }

    // IT-28 | alıcı hesap yok → 404 (R-4.2)
    @Test
    void transfer_olmayanHesap_404Donmeli() throws Exception {
        String kaynak = hesapAc("STANDARD", 100.0);
        mockMvc.perform(post("/api/transactions/transfer").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fromAccount\":\"" + kaynak + "\",\"toAccount\":\"" + OLMAYAN + "\",\"amount\":10}"))
                .andExpect(status().isNotFound());
    }

    // IT-29 | alternatif işlem geçmişi yolu → 200
    @Test
    void transactionsAlternatifYol_200Donmeli() throws Exception {
        String no = hesapAc("STANDARD", 100.0);
        mockMvc.perform(get("/api/transactions/{no}", no))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());
    }

    // IT-30 | alternatif yol, olmayan hesap → 404
    @Test
    void transactionsAlternatifYol_olmayanHesap_404Donmeli() throws Exception {
        mockMvc.perform(get("/api/transactions/{no}", OLMAYAN))
                .andExpect(status().isNotFound());
    }
}