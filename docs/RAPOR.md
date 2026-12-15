# BIL 002 Dönem Projesi Test Raporu

**Öğrenci Adı:** Josefina Elawar Da Costa  
**Öğrenci No:** 24010903156  
**Tarih:** 15.12.2026    
**Kısım 1 Repo URL (BankAccount API):** [https://github.com/Jenny22-web/bil002-bankaccount-24010903156](https://github.com/Jenny22-web/bil002-bankaccount-24010903156)  
**Kısım 2 Repo URL (Selenium + Cucumber):** [https://github.com/Jenny22-web/bil002-selenium-24010903156](https://github.com/Jenny22-web/bil002-selenium-24010903156)

---

## Özet

| Alan | Sonuç |
|------|-------|
| Kara kutu testleri | 41 test (EP 9, BVA 14, Durum Geçişi 11, Karar Tablosu 7) |
| Beyaz kutu testleri | 24 test — `service` paketinde **%100 dal (branch)** ve **%100 komut** kapsamı |
| TDD | `GET /api/accounts/{no}/summary` — 3 commit (red → green → refactor) |
| BDD | 5 feature dosyası + hocanın örneği, 39 senaryo (26 geçti, 13 `@hata`) |
| Entegrasyon (MockMvc) | 30 test, tüm endpoint'ler için başarılı ve hatalı istek |
| Postman (canlı servis) | 20 istek, 29 doğrulama: 23 geçti, 6 hata (beklenen) |
| Performans (JMeter) | 50 kullanıcı × 60 sn, 4224 istek — eşzamanlılık hatası bulundu |
| Kısım 2 (SauceDemo) | 4 feature, 17 senaryo, 5 sayfa nesnesi — 17/17 geçti, CI yeşil |
| **Bulunan hatalar** | **14 hata (H-01 … H-14)** |

Bir davranışı hata saymak için tek ölçüt `docs/GEREKSINIMLER.md` belgesidir. Her hata için ihlal edilen kural kodu Bölüm 9'da verilmiştir.

---

# KISIM 1 — BankAccount API Testleri

## 1. Statik Test Sonuçları
(Checkstyle + IntelliJ IDEA "Inspect Code" + elle kod incelemesi)

| # | Araç | Dosya:Satır | Kural / Bulgu | Önem | Yorum |
|---|------|-------------|---------------|------|-------|
| 1 | IntelliJ Inspect Code | `AccountService.java:171` | *Integer division in floating-point context*: `account.getBalance().longValue() * annualRate / 100 / 12` | Kritik | Bakiye tam sayıya çevrilip tam sayı bölmesi yapılıyor; kuruşlar kayboluyor. **H-10'un kök nedeni.** Beyaz kutu testleri WB-01…WB-03 ile dinamik olarak doğrulandı. |
| 2 | Elle kod incelemesi | `AccountService.java:79` | `amount < 0` koşulu; R-2.2 `amount <= 0` diyor | Yüksek | Sıfır tutar reddedilmiyor. **H-02'nin kök nedeni.** EP-02 ve BVA-01 ile doğrulandı. |
| 3 | Elle kod incelemesi | `AccountService.deposit()` | Bakiye "oku → topla → yaz" şeklinde güncelleniyor; kilit (`@Version` / `PESSIMISTIC_WRITE` / `synchronized`) yok | Kritik | Eşzamanlı isteklerde güncelleme kaybı (lost update) riski. **H-14** JMeter ile doğrulandı. |
| 4 | IntelliJ Inspect Code | `AccountSummary.java` | *Class can be record class* (Java 16+) | Düşük | Yalnızca stil önerisi; TDD ile eklenen sınıf. |
| 5 | IntelliJ Inspect Code | `src/main` geneli | *Declaration redundancy* (57 uyarı), *Properties files* (14 uyarı) | Düşük | Çoğu Spring'in çalışma zamanında kullandığı getter/setter'lar; hata değil. |
| 6 | Checkstyle (`checkstyle.xml`) | tüm proje | 0 ihlal (`mvn checkstyle:check` → BUILD SUCCESS) | — | Pipeline'daki Checkstyle adımı yeşil. |

![IntelliJ Inspect Code sonuçları](img/statik.png)

**Yorum:** Statik analiz kodu çalıştırmadan üç hatanın **nedenini** gösterdi (H-02, H-10, H-14); dinamik testler ise bu nedenlerin **etkisini** kanıtladı. İki yaklaşım birbirini tamamlıyor.

---

## 2. Kara Kutu Test Vakaları

Test sınıfı: `src/test/java/tr/edu/sakarya/bil002/blackbox/AccountServiceBlackBoxTest.java` (41 test).
Her test kendi yeni hesabını açar; veritabanı bellek içi olduğu için testler birbirinden bağımsızdır.
✘ = test kırmızı (kasıtlı hata yakalandı, `@Tag("hata")` ile etiketli).

### 2.1 Denklik Sınıfı Tablosu

| Test ID | Test Metodu | Giriş | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|-------|----------|-------------|-------|
| EP-01 | `deposit_gecerliMiktar_basarili` | STANDARD 100 TL, yatırma 500 TL (geçerli sınıf) | Bakiye 600 (R-2.5) | Bakiye 600 | ✔ |
| EP-02 | `deposit_sifirMiktar_reddedilmeli` | yatırma 0 TL (geçersiz sınıf, sıfır) | Reddedilir, 400 (R-2.2) | Kabul edildi | ✘ H-02 |
| EP-03 | `deposit_negatifMiktar_reddedilmeli` | yatırma -50 TL (geçersiz sınıf, negatif) | Reddedilir, 400; bakiye değişmez (G-4) | Reddedildi | ✔ |
| EP-04 | `deposit_dondurulmusHesap_reddedilmeli` | FROZEN hesaba 50 TL | Reddedilir, 409 (R-2.3) | Reddedildi | ✔ |
| EP-05 | `deposit_kapaliHesap_reddedilmeli` | CLOSED hesaba 50 TL | Reddedilir, 409 (R-2.3) | Reddedildi | ✔ |
| EP-06 | `createAccount_negatifBaslangicBakiyesi_reddedilmeli` | initialBalance -50 | Reddedilir, 400 (R-1.4) | Hesap -50 bakiyeyle açıldı | ✘ H-01 |
| EP-07 | `createAccount_gecersizTur_reddedilmeli` | accountType "GOLD" | Reddedilir, 400 (R-1.2) | Reddedildi | ✔ |
| EP-08 | `createAccount_bosAd_reddedilmeli` | ownerName "   " | Reddedilir, 400 (R-1.1) | Reddedildi | ✔ |
| EP-09 | `withdraw_dondurulmusHesap_reddedilmeli` | FROZEN hesaptan 100 TL çekme | Reddedilir, 409 (R-3.3) | Para çekildi | ✘ H-04 |

### 2.2 Sınır Değer Analizi Tablosu

En küçük para birimi 0,01 TL'dir (G-1). Her sınırın altı / kendisi / üstü test edildi.

| Test ID | Test Metodu | Değişken | Sınır | Test Değeri | Beklenen | Gerçekleşen | Sonuç |
|---------|-------------|----------|-------|-------------|----------|-------------|-------|
| BVA-01 | `deposit_sifirTL_sinirDegeri` | yatırma tutarı | 0 | 0,00 | Reddedilir (R-2.2) | Kabul edildi | ✘ H-02 |
| BVA-02 | `deposit_birKurus_minimumGecerli` | yatırma tutarı | 0 | 0,01 | Kabul | Kabul, bakiye 0,01 | ✔ |
| BVA-03 | `deposit_standartMaksimum_10000TL` | STANDARD tek yatırma | 10.000 | 10.000,00 | Kabul (dahil) | Kabul | ✔ |
| BVA-04 | `deposit_standartMaksimumuAsan_10001TL` | STANDARD tek yatırma | 10.000 | 10.000,01 | 422 | 422 | ✔ |
| BVA-05 | `deposit_premiumMaksimum_50000TL` | PREMIUM tek yatırma | 50.000 | 50.000,00 | Kabul (dahil) | Kabul | ✔ |
| BVA-06 | `deposit_premiumMaksimumuAsan_50000TL01` | PREMIUM tek yatırma | 50.000 | 50.000,01 | 422 | 422 | ✔ |
| BVA-07 | `withdraw_tamBakiye_cekilebilmeli` | çekme tutarı | bakiye (300) | 300,00 | Kabul, bakiye 0 (R-3.4) | 422 "Yetersiz bakiye" | ✘ H-03 |
| BVA-08 | `withdraw_bakiyedenFazla_reddedilmeli` | çekme tutarı | bakiye (300) | 300,01 | 422 | 422 | ✔ |
| BVA-09 | `withdraw_standartGunlukLimit_5000TL_kabul` | STANDARD günlük çekim | 5.000 | 5.000,00 | Kabul (dahil) | Kabul | ✔ |
| BVA-10 | `withdraw_standartGunlukLimitiAsan_5000TL01_reddedilmeli` | STANDARD günlük çekim | 5.000 | 5.000,01 | 422 | 422 | ✔ |
| BVA-11 | `withdraw_premiumGunlukLimit_20000TL_kabul` | PREMIUM günlük çekim | 20.000 | 20.000,00 | Kabul (dahil) | 422 (limit aşıldı) | ✘ H-05 |
| BVA-12 | `withdraw_premiumGunlukLimitiAsan_20000TL01_reddedilmeli` | PREMIUM günlük çekim | 20.000 | 20.000,01 | 422 | 422 | ✔ |
| BVA-13 | `createAccount_sifirBaslangicBakiyesi_kabul` | initialBalance | 0 | 0,00 | Kabul, ACTIVE (R-1.4, R-1.6) | Kabul, ACTIVE | ✔ |
| BVA-14 | `createAccount_eksiBirKurus_reddedilmeli` | initialBalance | 0 | -0,01 | Reddedilir (R-1.4) | Hesap açıldı | ✘ H-01 |

### 2.3 Karar Tablosu (Transfer, R-4.x)

| Koşul / Eylem | K1 | K2 | K3 | K4 | K5 | K6 | K7 |
|---------------|----|----|----|----|----|----|----|
| **Koşul:** Gönderen ACTIVE | E | **H (FROZEN)** | E | E | E | E | E |
| **Koşul:** Alıcı ACTIVE | E | E | **H (FROZEN)** | **H (CLOSED)** | — | E | E |
| **Koşul:** Gönderen ≠ Alıcı | E | E | E | E | **H** | E | E |
| **Koşul:** Bakiye ≥ tutar | E | E | E | E | E | **H** | E (= tutar) |
| **Eylem:** Transfer yapılır | ✔ | | | | | | ✔ |
| **Eylem:** Reddedilir (kod) | | 409 | 409 | 409 | 400 | 422 | |
| Test ID | KT-K1 | KT-K2 | KT-K3 | KT-K4 | KT-K5 | KT-K6 | KT-K7 |
| Test Metodu | `transfer_ikisiDeAktif_basarili` | `transfer_kaynakDondurulmus_reddedilmeli` | `transfer_hedefDondurulmus_reddedilmeli` | `transfer_hedefKapali_reddedilmeli` | `transfer_ayniHesap_reddedilmeli` | `transfer_yetersizBakiye_reddedilmeli` | `transfer_tamBakiye_basarili` |
| Sonuç | ✔ | ✔ | ✘ H-06 | ✘ H-06 | ✘ H-07 | ✔ | ✔ |

### 2.3.2 Karar Tablosu (Limit kuralları: hesap türü × tutar, Gereksinimler Bölüm 3)

| Kural | Hesap türü | İşlem | Tutar | Limit içinde mi? | Beklenen eylem | Test ID | Sonuç |
|-------|-----------|-------|-------|------------------|----------------|---------|-------|
| L1 | STANDARD | Tek seferlik yatırma | 10.000,00 | E (sınır dahil) | Kabul | BVA-03 | ✔ |
| L2 | STANDARD | Tek seferlik yatırma | 10.000,01 | H | 422 | BVA-04 | ✔ |
| L3 | PREMIUM | Tek seferlik yatırma | 50.000,00 | E (sınır dahil) | Kabul | BVA-05 | ✔ |
| L4 | PREMIUM | Tek seferlik yatırma | 50.000,01 | H | 422 | BVA-06 | ✔ |
| L5 | STANDARD | Günlük çekim | 5.000,00 | E (sınır dahil) | Kabul | BVA-09 | ✔ |
| L6 | STANDARD | Günlük çekim | 5.000,01 | H | 422 | BVA-10 | ✔ |
| L7 | PREMIUM | Günlük çekim | 20.000,00 | E (sınır dahil) | Kabul | BVA-11 | ✘ H-05 |
| L8 | PREMIUM | Günlük çekim | 20.000,01 | H | 422 | BVA-12 | ✔ |

Bu tablo, hesap türü ve işlem türüne göre değişen limit kurallarının tüm birleşimlerini kapsar. Kural birleşimleri sınır değer testleriyle (Bölüm 2.2) uygulanmıştır; L7 kuralı H-05 hatasını ortaya çıkardı.

### 2.4 Durum Geçiş Tablosu (Gereksinimler §4.2 — 11 satırın tamamı)

| Test ID | Test Metodu | Başlangıç Durumu | Olay | Beklenen Durum | Gerçekleşen Durum | Sonuç |
|---------|-------------|------------------|------|----------------|-------------------|-------|
| ST-01 | `hesap_aktiftenDonduruldu` | ACTIVE | freeze | FROZEN, bakiye korunur | FROZEN | ✔ |
| ST-02 | `hesap_aktifHesapCozulemez` | ACTIVE | unfreeze | Reddedilir (409), ACTIVE | Reddedildi | ✔ |
| ST-03 | `hesap_aktiftenKapali` | ACTIVE (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-04 | `hesap_bakiyeliAktifHesapKapatilamaz` | ACTIVE (bakiye 100) | close | Reddedilir (409), ACTIVE | CLOSED | ✘ H-09 |
| ST-05 | `hesap_dondurulmusHesapTekrarDondurulamaz` | FROZEN | freeze | Reddedilir (409) | Kabul edildi | ✘ H-08 |
| ST-06 | `hesap_donduruldutanAktife` | FROZEN | unfreeze | ACTIVE, bakiye korunur | ACTIVE | ✔ |
| ST-07 | `hesap_dondurulmusHesapKapatma_bakiyeSifirsa` | FROZEN (bakiye 0) | close | CLOSED | CLOSED | ✔ |
| ST-08 | `hesap_bakiyeliDondurulmusHesapKapatilamaz` | FROZEN (bakiye 100) | close | Reddedilir (409), FROZEN | CLOSED | ✘ H-09 |
| ST-09 | `hesap_kapaliHesapDondurulamaz` | CLOSED | freeze | Reddedilir (409) | Reddedildi | ✔ |
| ST-10 | `hesap_kapaliHesapYenidenAcilamaz` | CLOSED | unfreeze | Reddedilir (409), CLOSED | Reddedildi | ✔ |
| ST-11 | `hesap_kapaliHesapTekrarKapatilamaz` | CLOSED | close | Reddedilir (409) | Reddedildi | ✔ |

**Çalıştırma sonucu:** `mvn test -DexcludedGroups=hata` → 28 test, 0 hata (yeşil); `mvn test -Dgroups=hata` → 13 test, 13 kırmızı (beklenen).

---

## 3. Beyaz Kutu Test Sonuçları

Test sınıfı: `src/test/java/tr/edu/sakarya/bil002/whitebox/AccountServiceWhiteBoxTest.java` (24 test). Kapsama dosyası: `docs/kapsama/jacoco.csv`.

![JaCoCo kapsama raporu](img/jacoco.png)

| Paket | Komut (Statement/Instruction) | Dal (Branch) |
|-------|-------------------------------|--------------|
| **`tr.edu.sakarya.bil002.service`** | **%100** (622/622) | **%100** (48/48) |
| Proje toplamı | %65 (836/1283) | %96 (50/52) |

- **Branch Coverage (service):** %100
- **Statement Coverage (service):** %100

| Metot | Dal (koşul) | Test Metodu | Kapsandı mı? |
|-------|-------------|-------------|--------------|
| `createAccount` | `ownerName == null` | `createAccount_nullAd_reddedilmeli` (WB-16) | ✔ |
| `createAccount` | `ownerName` boş/boşluk | `createAccount_bosAd_reddedilmeli` (EP-08) | ✔ |
| `createAccount` | tür STANDARD/PREMIUM değil | `createAccount_gecersizTur_reddedilmeli` (EP-07) | ✔ |
| `createAccount` | `initialBalance == null` → 0.0 | `createAccount_nullBakiye_sifirKabul` (WB-17) | ✔ |
| `generateAccountNumber` | 10 hane, ilk hane ≠ 0 | `createAccount_hesapNumarasiFormati` (WB-18) | ✔ |
| `deposit` | `amount == null` | `deposit_nullTutar_reddedilmeli` (WB-19) | ✔ |
| `deposit` | `amount < 0` (doğru / yanlış) | EP-03 / EP-01 | ✔ |
| `deposit` | tek seferlik limit (STANDARD / PREMIUM) | BVA-04 / BVA-06 | ✔ |
| `withdraw` | `amount == null`, `amount <= 0` | `withdraw_nullVeNegatifTutar_reddedilmeli` (WB-20) | ✔ |
| `withdraw` | bakiye yetersiz | BVA-08 | ✔ |
| `checkDailyWithdrawalLimit` | `PREMIUM ? 20000 : 5000` (PREMIUM dalı) | `withdraw_gunlukLimitKontrol_premium` (WB-07) | ✔ |
| `checkDailyWithdrawalLimit` | STANDARD dalı, birikimli toplam | `withdraw_gunlukLimitBirikimli_standart` (WB-08), WB-06 | ✔ |
| `getDailyWithdrawalTotal` | yalnızca WITHDRAWAL sayılır, TRANSFER sayılmaz | `withdraw_transferGunlukLimiteSayilmaz` (WB-09) | ✔ |
| `transfer` | `amount == null`, `amount <= 0` | `transfer_nullVeSifirTutar_reddedilmeli` (WB-21) | ✔ |
| `transfer` | alıcı hesap yok | `transfer_olmayanHedef_bulunamadi` (WB-23) | ✔ |
| `transfer` | gönderen aktif değil | KT-K2 | ✔ |
| `calculateInterest` | `PREMIUM ? 5 : 3` (iki dal) | WB-01 (STANDARD), WB-02 (PREMIUM) | ✔ |
| `calculateInterest` | `requireActive` → FROZEN | `calculateInterest_dondurulmusHesap_reddedilmeli` (WB-04) | ✔ |
| `freeze / unfreeze / close` | durum kontrolleri | ST-01 … ST-11 | ✔ |
| `getAccount` | `orElseThrow` (hesap yok) | `getAccount_olmayanHesap_bulunamadi` (WB-22) | ✔ |
| `TransactionService.record / getHistory` | SUCCESS kaydı, sıralama | WB-10, WB-13, WB-14, WB-15 | ✔ |

**Kapsanmayan dallar ve nedenleri:** `service` paketinde kapsanmayan dal yoktur. Proje toplamında kapsanmayan 2 dal `GlobalExceptionHandler` sınıfındadır; bu sınıf HTTP katmanına aittir ve servis seviyesindeki beyaz kutu testleri controller'dan geçmediği için çalışmaz. Bu kod yolları Bölüm 6'daki MockMvc entegrasyon testleriyle (400/404/409/422 yanıtları) çalıştırılmıştır. `dto` ve `controller` paketlerinin düşük komut kapsamı da aynı nedenle, yalnızca servis testleri ölçüldüğü içindir.

**Beyaz kutu ile bulunan hatalar:** H-10 (faiz hesaplama), H-11 (günlük limit önceki günü sayıyor), H-12 (reddedilen işlemler FAILED kaydı oluşturmuyor). Bu üç hata kara kutu testleriyle görünmez; kodun dallarını ve işlem kayıtlarını incelemeyi gerektirir.

---

## 4. TDD Uygulaması

- **Özellik:** `GET /api/accounts/{no}/summary` — hesabın toplam yatırılan, toplam çekilen tutarı ve işlem sayısı (yalnızca SUCCESS işlemler toplanır).
- **Test sınıfı:** `src/test/java/tr/edu/sakarya/bil002/tdd/HesapOzetiTddTest.java` — 3 MockMvc testi: `ozet_yatirmaVeCekmeler_dogruToplamlar` (500 + 250 yatırma, 300 çekme → 750 / 300 / 3 işlem), `ozet_islemYok_sifirlar`, `ozet_olmayanHesap_404`.

| Adım | Commit | Ne yapıldı | Test sonucu |
|------|--------|-----------|-------------|
| 🔴 Kırmızı (Red) | `f55bb8c` — *test(red): hesap ozeti icin basarisiz test* | Endpoint yokken MockMvc testleri yazıldı ve çalıştırıldı | 2 başarısız, 1 geçti |
| 🟢 Yeşil (Green) | `28a4906` — *feat(green): hesap ozeti endpoint'i* | `AccountController` içine en küçük çözüm: geçmişi dolaşıp toplayan, `Map` döndüren metot | 3/3 geçti |
| 🔵 Yeniden düzenleme (Refactor) | `89b61c1` — *refactor: ozet hesaplamasini TransactionService'e tasi* | Hesaplama `TransactionService.getSummary()` + `sumSuccessful()` metotlarına taşındı, `AccountSummary` DTO'su eklendi, controller tek satıra indi | 3/3 geçti, Checkstyle 0 ihlal |

> **Not (dürüstlük notu):** Red commit'inde test dosyası yalnızca boş sınıf iskeleti olarak kaydedildi; testlerin içeriği yazılıp çalıştırılmış olmasına rağmen `git add` yanlış dosya adıyla (`HesapOzeti…` — dosya adı rakam sıfırla `Hesap0zeti…`) yapıldığı için commit'e girmedi. Bu, teslim öncesi kontrolde fark edildi; test dosyası `3629140` commit'i ile repoya eklendi ve dosya adı sınıf adıyla aynı olacak şekilde `HesapOzetiTddTest.java` olarak düzeltildi. Kırmızı aşamanın çıktısı aşağıdadır.

**Kırmızı testin hata çıktısı** (endpoint henüz yokken):

```
java.lang.AssertionError: Status expected:<200> but was:<404>
Tests run: 3, Failures: 2, Errors: 0
```

404 testi kırmızı aşamada da geçti, çünkü olmayan bir adres zaten 404 döner; yeşil ve refactor aşamalarında da 404 döndüğü (hesap bulunamadı) korunmuştur.

---

## 5. BDD Senaryoları

Feature dosyaları: `src/test/resources/features/` — adım tanımları: `src/test/java/tr/edu/sakarya/bil002/bdd/BankaHesabiAdimlari.java`. Çalıştırma: `CucumberRunnerTest`. Hata yakalayan senaryolar `@hata` ile etiketlidir.

| Feature Dosyası | Senaryo Sayısı | Açıklama | Sonuç |
|-----------------|----------------|----------|-------|
| `para_cekme.feature` | 8 (Scenario Outline: 2 Examples tablosu) | Geçerli çekme, bakiye aşımı, tam bakiye, FROZEN hesap, günlük limit sınırları | 5 ✔, 3 ✘ `@hata` (H-03, H-04, H-05) |
| `transfer.feature` | 7 (Scenario Outline: hedef FROZEN/CLOSED) | Başarılı transfer, yetersiz bakiye, tam bakiye, gönderen FROZEN, alıcı aktif değil, aynı hesap | 4 ✔, 3 ✘ `@hata` (H-06, H-07) |
| `hesap_durumu.feature` | 9 (Scenario Outline: kapalı hesapta 3 işlem) | Dondurma, çözme, kapatma ve geçersiz geçişler | 7 ✔, 2 ✘ `@hata` (H-08, H-09) |
| `faiz.feature` | 6 (Scenario Outline: 2 Examples tablosu) | Aylık faiz örnekleri (R-8.3), FROZEN hesaba faiz | 3 ✔, 3 ✘ `@hata` (H-10) |
| `hesap_acma.feature` | 7 (Scenario Outline: 2 Examples tablosu) | Geçerli hesap açma, sıfır bakiye, boş ad / geçersiz tür / küçük harfli tür, negatif bakiye | 5 ✔, 2 ✘ `@hata` (H-01) |
| `ornek_senaryo.feature` (hocanın örneği) | 2 | Para yatırma örneği | 2 ✔ |
| **Toplam** | **39** | | **26 ✔, 13 ✘ (hepsi `@hata`)** |

**Örnek senaryo (`para_cekme.feature`):**

```gherkin
@hata
Scenario: Bakiyenin tamamını çekme (R-3.4)
  Given STANDARD türünde, bakiyesi 300 TL olan aktif bir hesap var
  When hesaptan 300 TL çekilmeye çalışılır
  Then işlem başarılı olmalı
  And hesabın bakiyesi 0 TL olmalı
```

---

## 6. Entegrasyon ve API Testleri

### 6.1 MockMvc entegrasyon testleri

Test sınıfı: `src/test/java/tr/edu/sakarya/bil002/integration/AccountControllerIntegrationTest.java` (30 test; Spring Boot + MockMvc, gerçek HTTP katmanı ve `GlobalExceptionHandler` dahil).

| Test ID | Metot | Endpoint | Beklenen Kod | Gerçekleşen Kod | Sonuç |
|---------|-------|----------|--------------|-----------------|-------|
| IT-01 | POST | `/api/accounts` (geçerli) | 201 | 201 | ✔ |
| IT-02 | POST | `/api/accounts` (tür "GOLD") | 400 | 400 | ✔ |
| IT-03 | POST | `/api/accounts` (initialBalance -50) | 400 | 201 | ✘ H-01 |
| IT-04 | POST | `/api/accounts` (bozuk JSON) | 400 | 400 | ✔ |
| IT-05 | GET | `/api/accounts` | 200 | 200 | ✔ |
| IT-06 | GET | `/api/accounts/{no}` (mevcut) | 200 | 200 | ✔ |
| IT-07 | GET | `/api/accounts/0000000000` (olmayan) | 404 | 200 (boş gövde) | ✘ H-13 |
| IT-08 | POST | `/api/accounts/{no}/deposit` | 200 | 200 | ✔ |
| IT-09 | POST | `/api/accounts/{no}/deposit` (amount yok) | 400 | 400 | ✔ |
| IT-10 | POST | `/api/accounts/{no}/deposit` (FROZEN) | 409 | 409 | ✔ |
| IT-11 | POST | `/api/accounts/{no}/deposit` (limit aşımı) | 422 | 422 | ✔ |
| IT-12 | POST | `/api/accounts/0000000000/deposit` | 404 | 404 | ✔ |
| IT-13 | POST | `/api/accounts/{no}/withdraw` | 200 | 200 | ✔ |
| IT-14 | POST | `/api/accounts/{no}/withdraw` (yetersiz bakiye) | 422 | 422 | ✔ |
| IT-15 | POST | `/api/accounts/{no}/freeze` | 200 | 200 | ✔ |
| IT-16 | POST | `/api/accounts/{no}/freeze` (CLOSED) | 409 | 409 | ✔ |
| IT-17 | POST | `/api/accounts/{no}/unfreeze` | 200 | 200 | ✔ |
| IT-18 | POST | `/api/accounts/{no}/unfreeze` (ACTIVE) | 409 | 409 | ✔ |
| IT-19 | POST | `/api/accounts/{no}/close` (bakiye 0) | 200 | 200 | ✔ |
| IT-20 | POST | `/api/accounts/{no}/close` (zaten CLOSED) | 409 | 409 | ✔ |
| IT-21 | POST | `/api/accounts/{no}/interest` (12000 → 12030) | 200 | 200 | ✔ |
| IT-22 | POST | `/api/accounts/{no}/interest` (FROZEN) | 409 | 409 | ✔ |
| IT-23 | GET | `/api/accounts/{no}/transactions` | 200 | 200 | ✔ |
| IT-24 | GET | `/api/accounts/0000000000/transactions` | 404 | 404 | ✔ |
| IT-25 | POST | `/api/transactions/transfer` | 200 | 200 | ✔ |
| IT-26 | POST | `/api/transactions/transfer` (eksik alan) | 400 | 400 | ✔ |
| IT-27 | POST | `/api/transactions/transfer` (yetersiz bakiye) | 422 | 422 | ✔ |
| IT-28 | POST | `/api/transactions/transfer` (alıcı yok) | 404 | 404 | ✔ |
| IT-29 | GET | `/api/transactions/{no}` | 200 | 200 | ✔ |
| IT-30 | GET | `/api/transactions/0000000000` (olmayan) | 404 | 404 | ✔ |

**Sonuç:** 30 test — 28 ✔, 2 ✘ (`@Tag("hata")`: IT-03 → H-01, IT-07 → H-13).

### 6.2 Postman — canlı servis (`https://lab.mykucukkara.com/s/<token>/`)

Koleksiyon: `docs/postman/bankaccount.postman_collection.json` (20 istek, her istekte `pm.test` doğrulamaları). Adres `{{baseUrl}}` ortam değişkeninden gelir; token repoya konmamıştır. Açılan hesabın numarası `pm.environment.set("hesapNo", …)` ile sonraki isteklere aktarılır.

| İstek | Metot / Endpoint | Beklenen | Gerçekleşen | Sonuç |
|-------|------------------|----------|-------------|-------|
| API-01 … API-13 | Hesap açma, sorgulama, yatırma, çekme, transfer, dondurma, faiz, geçmiş, doğrulama hataları | 200 / 201 / 400 / 409 / 422 | Beklenen ile aynı | ✔ |
| API-14 [H-08] | POST `/freeze` (zaten FROZEN) | 409 | 200 | ✘ |
| API-15 [H-04] | POST `/withdraw` (FROZEN hesap) | 409 | 200 | ✘ |
| API-16 [H-06] | POST `/transactions/transfer` (alıcı FROZEN) | 409 | 200 | ✘ |
| API-17 [H-07] | POST `/transactions/transfer` (aynı hesap) | 400 | 200 | ✘ |
| API-18 [H-01] | POST `/api/accounts` (initialBalance -50) | 400 | 201 | ✘ |
| API-19 [H-13] | GET `/api/accounts/0000000000` | 404 | 200 | ✘ |
| API-20 | POST `/api/accounts/0000000000/deposit` | 404 | 404 | ✔ |

**Collection Runner sonucu:** 29 doğrulama — **23 geçti, 6 başarısız**, ortalama yanıt süresi 476 ms. Başarısız olan 6 istek, yerelde bulunan hataların canlı serviste de var olduğunu gösterir.

![Postman Collection Runner — canlı servis](img/postman_canli.png)

### 6.3 Canlı Servis Kabul ve Keşif Testi

Canlı servise (`https://lab.mykucukkara.com/s/<token>/`) yalnızca API üzerinden erişilerek `GEREKSINIMLER.md` kuralları sistematik olarak denendi (Postman koleksiyonu, 20 istek; her senaryoda yeni hesap açıldı).

| Hata | İhlal edilen kural | Canlı serviste kanıt | Yalnızca canlı servis / eşzamanlılıkla mı bulundu? |
|------|--------------------|----------------------|-----------------------------------------------------|
| H-01 | R-1.4 | API-18: 400 yerine 201 | Hayır (yerelde de var) |
| H-04 | R-3.3 | API-15: 409 yerine 200 | Hayır |
| H-06 | R-4.3 | API-16: 409 yerine 200 | Hayır |
| H-07 | R-4.4 | API-17: 400 yerine 200 | Hayır |
| H-08 | R-5.1 | API-14: 409 yerine 200 | Hayır |
| H-13 | R-10.2 | API-19: 404 yerine 200 | Hayır (yerelde MockMvc ile de bulundu) |
| **H-14** | **R-2.5** | JMeter: 50 eşzamanlı kullanıcı, 9.040 TL kayıp (Bölüm 7) | **Evet — yalnızca canlı serviste ve eşzamanlı yük altında ortaya çıktı** |

**Sonuç:** Yerelde bulunan hataların canlı serviste de aynen var olduğu doğrulandı (kod aynıdır). **H-14** ise tek isteklerle hiç görünmedi; yalnızca canlı servise karşı eşzamanlı yük uygulandığında bulundu.

---

## 7. Performans Testleri

Plan: `performans/bankaccount-yuk-testi.jmx` — sonuçlar: `performans/sonuclar/sonuclar.csv` ve HTML rapor `performans/sonuclar/rapor/index.html`.
Çalıştırma (GUI olmadan): `jmeter -n -t performans/bankaccount-yuk-testi.jmx -Jtoken=<token> -l performans/sonuclar/sonuclar.csv -e -o performans/sonuclar/rapor`

**Senaryo:** setUp grubu canlı serviste bir PREMIUM hesap açar (bakiye 0). Ardından **50 eşzamanlı kullanıcı** 10 sn ramp-up ile **60 saniye boyunca** aynı hesaba 10 TL yatırır (istekler arasında 500 ms bekleme). Başarılı (200) yatırmalar sayılır. tearDown grubu son bakiyeyi okur ve `bakiye = başarılı yatırma sayısı × 10 TL` olup olmadığını kontrol eder.

| Senaryo | Kullanıcı | İstek | Ort. (ms) | Medyan (ms) | 90p (ms) | 95p (ms) | Throughput (istek/sn) | Hata % |
|---------|-----------|-------|-----------|-------------|----------|----------|------------------------|--------|
| POST para yatır | 50 | 4222 | 142,8 | 137 | 154 | 165 | 70,75 | %0 |
| Toplam (setUp + yük + kontrol) | 50 | 4224 | 143,2 | 137 | 154 | 165 | 66,79 | %0,02 |

(min 123 ms, maks 1754 ms, 99p 304 ms)

![JMeter istatistik tablosu](img/jmeter.png)

**Bakiye tutarlılık kontrolü:**

```
==== BAKIYE TUTARLILIK SONUCU ====
Basarili yatirma: 4222 | Beklenen bakiye: 42220.0 TL | Gercek bakiye: 33180.0 TL | Fark: 9040.0 TL
SONUC: TUTARSIZ (eszamanlilik hatasi)
```

**Yorum:**
- **Darboğaz yok:** 50 kullanıcıda ortalama yanıt 143 ms, 90. yüzdelik 154 ms; HTTP hatası %0. Servis yük altında hızlı ve kararlı yanıt veriyor. Tek "hata" (%0,02) tutarlılık doğrulamasıdır.
- **Doğruluk sorunu var (H-14):** Sunucu 4222 yatırmaya "200 OK" döndü, fakat bakiye 42.220 TL yerine 33.180 TL. **9.040 TL (≈904 yatırma) kayboldu.** Aynı anda gelen iki istek aynı eski bakiyeyi okuyor, her biri 10 TL ekleyip yazıyor; biri diğerinin güncellemesini eziyor (*lost update / race condition*). Statik analizde (Bölüm 1, bulgu 3) güncellemede kilit veya `@Version` olmadığı görülmüştü.
- Bu hata tekil (fonksiyonel) testlerle görünmez; yalnızca eşzamanlı yük altında ortaya çıkar. Etkisi **Kritik**: müşteriye "başarılı" denen paralar hesaba yansımıyor.

---

## 8. CI/CD Pipeline

Dosya: `.github/workflows/ci.yml`. Her `push`'ta sırasıyla: Checkstyle → hata etiketsiz testler (`mvn test -DexcludedGroups=hata`, yeşil olmalı) → `@Tag("hata")` testleri (`-Dgroups=hata`, kırmızı olması beklenir; sonuçları Summary'de listelenir) → JaCoCo raporu.

- Son commit'te pipeline **yeşil** ✔ (Checkstyle 0 ihlal; etiketsiz testler 0 başarısız).
- Actions Summary'deki `@hata` özeti: **Toplam 34 — hatayı yakalayan (kırmızı) 34 — geçen 0**. Dağılım: kara kutu 13 + beyaz kutu 6 + entegrasyon 2 + BDD 13 senaryo. Hepsi Bölüm 9'daki hatalara karşılık gelir; "geçen 0" olması hiçbir hata testinin yanlışlıkla yeşile dönmediğini gösterir.
- Annotations'taki "Process completed with exit code 1" uyarısı `@hata` adımından gelir: bu testlerin kırmızı olması beklenir ve adım pipeline'ı durdurmayacak şekilde yapılandırılmıştır; iş (job) yeşildir.

![GitHub Actions — yeşil pipeline ve @hata özeti](img/ci.png)

---

## 9. Bulunan Hatalar

**Etki seviyeleri:** Kritik = para kaybı veya yanlış bakiye · Yüksek = iş kuralı atlanıyor, yasak işlem yapılabiliyor · Orta = sınır değerinde yanlış davranış veya yanlış hata kodu · Düşük = kayıt/log tutarlılığı.

### 9.1 Özet tablo

| Hata No | Açıklama | Teknik | Etki |
|---------|----------|--------|------|
| H-01 | Negatif başlangıç bakiyesiyle hesap açılabiliyor | EP, BVA | Yüksek |
| H-02 | 0 TL para yatırma kabul ediliyor | EP, BVA, Statik | Yüksek |
| H-03 | Bakiyenin tamamı çekilemiyor | BVA | Orta |
| H-04 | Dondurulmuş hesaptan para çekilebiliyor | EP | Yüksek |
| H-05 | PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor | BVA | Orta |
| H-06 | Dondurulmuş / kapalı hesaba transfer yapılabiliyor | Karar Tablosu | Yüksek |
| H-07 | Hesap kendisine transfer yapabiliyor | Karar Tablosu | Yüksek |
| H-08 | Zaten dondurulmuş hesap tekrar dondurulabiliyor | Durum Geçişi | Yüksek |
| H-09 | Bakiyesi sıfır olmayan hesap kapatılabiliyor | Durum Geçişi | Kritik |
| H-10 | Aylık faizde kuruşlar kayboluyor | Beyaz Kutu, Statik | Kritik |
| H-11 | Günlük çekim limitine önceki günlerin çekimleri de sayılıyor | Beyaz Kutu | Orta |
| H-12 | Reddedilen işlemler için FAILED kaydı oluşmuyor | Beyaz Kutu | Düşük |
| H-13 | Olmayan hesap sorgusu 404 yerine 200 dönüyor | API (MockMvc, Postman) | Orta |
| H-14 | Eşzamanlı para yatırmalarda bakiye güncellemesi kayboluyor | Performans (JMeter) | Kritik |

### 9.2 Hata ayrıntıları

**H-01 — Negatif başlangıç bakiyesiyle hesap açılabiliyor**
- İhlal edilen gereksinim: **R-1.4** (başlangıç bakiyesi negatif olamaz → 400)
- Yeniden üretme: `POST /api/accounts` gövde `{"ownerName":"Ayse","accountType":"STANDARD","initialBalance":-50}`
- Beklenen / Gerçekleşen: 400 Bad Request, hesap açılmaz / **201 Created**, hesap -50 TL bakiyeyle ACTIVE
- Yakalayan test: `AccountServiceBlackBoxTest.createAccount_negatifBaslangicBakiyesi_reddedilmeli` (EP-06), `createAccount_eksiBirKurus_reddedilmeli` (BVA-14), `AccountControllerIntegrationTest.createAccount_negatifBakiye_400Donmeli` (IT-03), `hesap_acma.feature`, Postman API-18
- Teknik: EP + BVA — Etki: **Yüksek**

**H-02 — 0 TL para yatırma kabul ediliyor**
- İhlal edilen gereksinim: **R-2.2** (tutar > 0 olmalı)
- Yeniden üretme: `POST /api/accounts/{no}/deposit` gövde `{"amount":0}`
- Beklenen / Gerçekleşen: 400, işlem yapılmaz / 200, 0 TL'lik SUCCESS işlemi kaydediliyor
- Kök neden: `AccountService.java:79` → `amount < 0` (doğrusu `amount <= 0`)
- Yakalayan test: `AccountServiceBlackBoxTest.deposit_sifirMiktar_reddedilmeli` (EP-02), `deposit_sifirTL_sinirDegeri` (BVA-01)
- Teknik: EP + BVA + Statik — Etki: **Yüksek**

**H-03 — Bakiyenin tamamı çekilemiyor**
- İhlal edilen gereksinim: **R-3.4** (tutar ≤ bakiye ise çekilebilir)
- Yeniden üretme: 300 TL bakiyeli hesapta `POST /withdraw` `{"amount":300}`
- Beklenen / Gerçekleşen: 200, bakiye 0 / 422 "Yetersiz bakiye"
- Yakalayan test: `AccountServiceBlackBoxTest.withdraw_tamBakiye_cekilebilmeli` (BVA-07), `para_cekme.feature` "Bakiyenin tamamını çekme"
- Teknik: BVA — Etki: **Orta**

**H-04 — Dondurulmuş hesaptan para çekilebiliyor**
- İhlal edilen gereksinim: **R-3.3** (FROZEN/CLOSED hesaptan çekim → 409)
- Yeniden üretme: hesabı `POST /freeze` ile dondur, sonra `POST /withdraw` `{"amount":100}`
- Beklenen / Gerçekleşen: 409, bakiye değişmez / 200, para çekildi
- Yakalayan test: `AccountServiceBlackBoxTest.withdraw_dondurulmusHesap_reddedilmeli` (EP-09), `para_cekme.feature`, Postman API-15
- Teknik: EP — Etki: **Yüksek**

**H-05 — PREMIUM hesapta tam 20.000 TL günlük çekim reddediliyor**
- İhlal edilen gereksinim: **Gereksinimler Bölüm 3** (PREMIUM günlük çekim limiti 20.000 TL, sınır dahil)
- Yeniden üretme: 30.000 TL bakiyeli PREMIUM hesapta `POST /withdraw` `{"amount":20000}`
- Beklenen / Gerçekleşen: 200, bakiye 10.000 / 422 (limit aşıldı)
- Yakalayan test: `AccountServiceBlackBoxTest.withdraw_premiumGunlukLimit_20000TL_kabul` (BVA-11), `para_cekme.feature` (Examples `@hata`)
- Teknik: BVA — Etki: **Orta**

**H-06 — Dondurulmuş / kapalı hesaba transfer yapılabiliyor**
- İhlal edilen gereksinim: **R-4.3** (alıcı hesap ACTIVE olmalı → 409)
- Yeniden üretme: alıcıyı dondur veya kapat, `POST /api/transactions/transfer` `{"fromAccount":"A","toAccount":"B","amount":200}`
- Beklenen / Gerçekleşen: 409, iki bakiye de değişmez / 200, para pasif hesaba geçti
- Yakalayan test: `AccountServiceBlackBoxTest.transfer_hedefDondurulmus_reddedilmeli` (KT-K3), `transfer_hedefKapali_reddedilmeli` (KT-K4), `transfer.feature`, Postman API-16
- Teknik: Karar Tablosu — Etki: **Yüksek**

**H-07 — Hesap kendisine transfer yapabiliyor**
- İhlal edilen gereksinim: **R-4.4** (gönderen ve alıcı aynı olamaz → 400)
- Yeniden üretme: `POST /api/transactions/transfer` `{"fromAccount":"A","toAccount":"A","amount":100}`
- Beklenen / Gerçekleşen: 400 / 200, işlem kaydedildi
- Yakalayan test: `AccountServiceBlackBoxTest.transfer_ayniHesap_reddedilmeli` (KT-K5), `transfer.feature`, Postman API-17
- Teknik: Karar Tablosu — Etki: **Yüksek**

**H-08 — Zaten dondurulmuş hesap tekrar dondurulabiliyor**
- İhlal edilen gereksinim: **R-5.1** ve durum geçiş tablosu (FROZEN --freeze--> 409)
- Yeniden üretme: `POST /freeze` iki kez
- Beklenen / Gerçekleşen: ikinci istekte 409 / 200
- Yakalayan test: `AccountServiceBlackBoxTest.hesap_dondurulmusHesapTekrarDondurulamaz` (ST-05), `hesap_durumu.feature`, Postman API-14
- Teknik: Durum Geçişi — Etki: **Yüksek**

**H-09 — Bakiyesi sıfır olmayan hesap kapatılabiliyor**
- İhlal edilen gereksinim: **R-7.2** (yalnızca bakiye 0 iken kapatılabilir → aksi 409)
- Yeniden üretme: 100 TL bakiyeli hesapta `POST /close`
- Beklenen / Gerçekleşen: 409, hesap ACTIVE kalır / 200, hesap CLOSED ve içindeki 100 TL'ye erişilemiyor
- Yakalayan test: `AccountServiceBlackBoxTest.hesap_bakiyeliAktifHesapKapatilamaz` (ST-04), `hesap_bakiyeliDondurulmusHesapKapatilamaz` (ST-08), `hesap_durumu.feature`
- Teknik: Durum Geçişi — Etki: **Kritik** (müşterinin parası kapalı hesapta kalıyor)

**H-10 — Aylık faizde kuruşlar kayboluyor**
- İhlal edilen gereksinim: **R-8.3** (faiz = bakiye × oran / 12, 2 haneye yuvarlanır; örnekler 1000 → 1002,50 / 1004,17)
- Yeniden üretme: 1000 TL STANDARD hesapta `POST /interest`
- Beklenen / Gerçekleşen: 1002,50 TL / 1002,00 TL (PREMIUM 1000 → 1004,00; 2500,50 → 2510,00)
- Kök neden: `AccountService.java:171` → `getBalance().longValue() * annualRate / 100 / 12` (tam sayı bölmesi)
- Yakalayan test: `AccountServiceWhiteBoxTest.calculateInterest_standartHesap_dogruFaiz` (WB-01), `_premiumHesap_dogruFaiz` (WB-02), `_kurusluBakiye_dogruYuvarlama` (WB-03), `faiz.feature`
- Teknik: Beyaz Kutu + Statik analiz — Etki: **Kritik**

**H-11 — Günlük çekim limitine önceki günlerin çekimleri de sayılıyor**
- İhlal edilen gereksinim: **Bölüm 3 / G-6** (limit aynı takvim günündeki çekimlere uygulanır)
- Yeniden üretme: STANDARD hesaba dünün tarihli bir WITHDRAWAL kaydı eklenir, bugün çekilen tutarla birlikte toplam 5.000 TL'yi geçer ama bugünkü toplam 5.000 TL'nin altındadır
- Beklenen / Gerçekleşen: 200 (yalnızca bugünkü çekimler sayılır) / 422 limit aşıldı
- Yakalayan test: `AccountServiceWhiteBoxTest.withdraw_gunlukLimitKontrol_standart` (WB-06 — `TransactionRepository` ile dünün tarihli işlem eklenir)
- Teknik: Beyaz Kutu (günlük toplam hesaplayan dalın incelenmesi) — Etki: **Orta**

**H-12 — Reddedilen işlemler için FAILED kaydı oluşmuyor**
- İhlal edilen gereksinim: **R-2.7 / R-3.8** (reddedilen işlem FAILED durumuyla kaydedilir)
- Yeniden üretme: limit aşan yatırma veya yetersiz bakiyeli çekim, ardından `GET /transactions`
- Beklenen / Gerçekleşen: listede FAILED kaydı / kayıt yok
- Yakalayan test: `AccountServiceWhiteBoxTest.deposit_reddedilen_failedKaydiOlusmali` (WB-11), `withdraw_reddedilen_failedKaydiOlusmali` (WB-12)
- Teknik: Beyaz Kutu — Etki: **Düşük**

**H-13 — Olmayan hesap sorgusu 404 yerine 200 dönüyor**
- İhlal edilen gereksinim: **R-10.2** (hesap bulunamazsa 404)
- Yeniden üretme: `GET /api/accounts/0000000000`
- Beklenen / Gerçekleşen: 404 Not Found / 200 OK, boş gövde
- Yakalayan test: `AccountControllerIntegrationTest.getAccount_bulunamayan_404Donmeli` (IT-07), Postman API-19
- Teknik: API / Entegrasyon — Etki: **Orta**

**H-14 — Eşzamanlı para yatırmalarda bakiye güncellemesi kayboluyor**
- İhlal edilen gereksinim: **R-2.5** (başarılı yatırmada yeni bakiye = eski bakiye + tutar)
- Yeniden üretme: `performans/bankaccount-yuk-testi.jmx` — 50 kullanıcı, 60 sn, aynı hesaba 10 TL
- Beklenen / Gerçekleşen: 4222 başarılı yatırma → 42.220 TL / **33.180 TL** (9.040 TL eksik)
- Kök neden: bakiye kilitsiz "oku–topla–yaz" ile güncelleniyor (lost update)
- Yakalayan test: JMeter tearDown içindeki JSR223 doğrulaması "Bakiye = basarili yatirma sayisi x tutar"
- Teknik: Performans / Eşzamanlılık — Etki: **Kritik**

---

## 10. Sonuç ve Değerlendirme

**Hangi teknik hangi tür hatayı buldu?**
- **EP** geçersiz sınıfların kabul edildiği kural ihlallerini buldu (H-01, H-02, H-04).
- **BVA** sınır değerlerinde dahil/hariç karışıklıklarını buldu (H-03, H-05 ve H-01'in -0,01 sınırı). Örneğin PREMIUM limitinde 20.000,01 doğru reddedilirken tam 20.000 yanlışlıkla reddediliyordu; bunu yalnızca sınırın kendisini test etmek gösterebilirdi.
- **Karar tablosu** transferdeki koşul birleşimlerini sistematik olarak taradı ve alıcı durumu ile aynı hesap kontrolünün eksik olduğunu gösterdi (H-06, H-07).
- **Durum geçiş testi** yasak geçişleri buldu (H-08, H-09). Tablonun 11 satırının tamamı test edildi; geçerli geçişler hatasız, geçersiz olanlardan ikisi hatalıydı.
- **Beyaz kutu** testleri kara kutuyla görülmesi zor hataları buldu: hesaplama hatası (H-10), tarih filtresi hatası (H-11) ve eksik işlem kaydı (H-12). Bunlar için kodun dallarını ve veritabanındaki kayıtları incelemek gerekti.
- **Entegrasyon / API** testleri HTTP katmanındaki yanlış durum kodunu buldu (H-13); servis seviyesinde bu hata görünmüyordu.
- **Performans testi** tek başına hiçbir fonksiyonel testin bulamayacağı eşzamanlılık hatasını buldu (H-14).
- **Statik analiz** kodu çalıştırmadan H-02, H-10 ve H-14'ün nedenini gösterdi.

**Yalnızca tek bir tekniğin yakalayabildiği hatalar:** H-14 yalnızca yük testiyle, H-11 yalnızca beyaz kutu (önceki güne ait işlem kaydı ekleyerek), H-13 yalnızca HTTP seviyesinde test ederek bulunabildi.

**Tekrar başlasaydım farklı ne yapardım?**
- Eşzamanlılık testini en başta, servis seviyesinde de (örneğin `ExecutorService` ile paralel `deposit` çağrıları) yazardım; böylece H-14 daha erken ve tekrarlanabilir şekilde yakalanırdı.
- Postman koleksiyonunu Newman ile CI pipeline'ına eklerdim.
- Test verisi oluşturmayı (hesap açma, dondurma) ortak yardımcı sınıflara taşıyarak tekrarı azaltırdım.
- TDD'de her adımın commit'ini, testi çalıştırdıktan hemen sonra atardım; bir kez red ve green commit'lerini sonradan art arda atmak zorunda kaldım.

**Genel sonuç:** Kasıtlı hatalar düzeltilmeden bırakıldı; `src/main` altına yalnızca TDD özelliği (`/summary`) eklendi. Toplam **14 hata** bulundu ve her biri en az bir otomatik testle (`@Tag("hata")` / `@hata`) kanıtlandı.

---

# KISIM 2 — Selenium + Cucumber (Web UI Otomasyonu)

**Repo:** [https://github.com/Jenny22-web/bil002-selenium-24010903156](https://github.com/Jenny22-web/bil002-selenium-24010903156)

## K2.1 Seçilen Uygulama

- **Site / uygulama:** SauceDemo — [https://www.saucedemo.com](https://www.saucedemo.com)
- **Neden seçildi:** Test otomasyonu için hazırlanmış, herkese açık ve kararlı bir demo e-ticaret sitesi. Sabit demo kullanıcıları (`standard_user`, `locked_out_user`) ve sabit ürün verisi olduğu için senaryolar tekrarlanabilir; CAPTCHA, 2FA veya gerçek ödeme yok.
- **Test edilen akışlar:** (1) giriş / çıkış, (2) ürün listesini sıralama, (3) sepete ekleme / çıkarma, (4) ödeme (checkout) — 4 farklı sayfa/işlev.

**Teknolojiler:** Java 17, Maven, Selenium 4.27, Cucumber 7.20, JUnit 5 Platform Suite, Selenium Manager (chromedriver'ı otomatik indirir), Google Chrome.

## K2.2 Senaryo Tablosu

| Feature Dosyası | Senaryo Sayısı | Pozitif/Negatif | Scenario Outline? | Kısa Açıklama | Sonuç |
|-----------------|:--------------:|:---------------:|:-----------------:|---------------|:-----:|
| `giris.feature` | 6 | 2 pozitif / 4 negatif | Evet (4 örnek) | Geçerli giriş, menüden çıkış; kilitli kullanıcı, yanlış şifre, boş kullanıcı adı, boş şifre | 6/6 ✔ |
| `urun_siralama.feature` | 4 | 4 pozitif | Evet (4 örnek) | Ad A→Z, Z→A, fiyat artan, fiyat azalan sıralama; ilk ürün ve sıralama doğrulanır | 4/4 ✔ |
| `sepet.feature` | 3 | 3 pozitif | Hayır | Tek ürün ekleme, birden fazla ürün (sepet simgesi), sepetten çıkarma | 3/3 ✔ |
| `odeme.feature` | 4 | 1 pozitif / 3 negatif | Evet (3 örnek) | Sipariş tamamlama (ara toplam 39,98 $); eksik ad, soyad, posta kodu uyarıları | 4/4 ✔ |
| **Toplam** | **17** | **10 pozitif / 7 negatif** | **3 Scenario Outline** | 4 feature, 4 farklı sayfa/işlev | **17/17 ✔** |

**Örnek (`giris.feature`):**

```gherkin
Scenario Outline: Geçersiz bilgilerle giriş reddedilir
  When "<kullanici>" kullanıcı adı ve "<sifre>" şifresiyle giriş yaparsam
  Then "<mesaj>" hata mesajını görmeliyim

  Examples:
    | kullanici       | sifre        | mesaj                                               |
    | locked_out_user | secret_sauce | Epic sadface: Sorry, this user has been locked out. |
```

## K2.3 POM Yapısı (Page Object Model)

```
src/test/java/tr/edu/sakarya/bil002/selenium/
├── support/DriverManager.java      ChromeDriver oluşturma/kapatma, headless seçeneği
├── pages/
│   ├── BasePage.java               ortak WebDriverWait ve yardımcılar (bekle, tıkla, yaz, metin)
│   ├── LoginPage.java              ac(), girisYap(), hataMesaji(), girisFormuGorunuyor()
│   ├── UrunlerPage.java            baslik(), sirala(), urunAdlari(), urunFiyatlari(), sepeteEkle(), sepetteKacUrunVar(), sepeteGit(), cikisYap()
│   ├── SepetPage.java              urunAdlari(), sepettenCikar(), odemeyeGec()
│   └── OdemePage.java              bilgileriDoldur(), hataMesaji(), araToplam(), siparisiTamamla(), tamamlandiMesaji()
├── stepdefs/
│   ├── Hooks.java                  @Before tarayıcıyı açar, @After kapatır; başarısız senaryoda ekran görüntüsü
│   ├── GirisSteps.java
│   ├── UrunSepetSteps.java
│   └── OdemeSteps.java
└── runner/CucumberTestRunner.java  @Suite + @IncludeEngines("cucumber"), HTML rapor
```

- Bulucular (`By.id`, `By.cssSelector("[data-test=...]")`) yalnızca sayfa sınıflarında `private static final` alanlar olarak durur.
- Adım tanımları hiçbir bulucuya dokunmaz; yalnızca sayfa metotlarını çağırır ve `assertEquals` / `assertTrue` ile doğrular. Sayfa tasarımı değişirse yalnızca ilgili sayfa sınıfı güncellenir.

## K2.4 Bekleme Stratejisi

- **Örtük bekleme (implicit wait) kapalı:** `driver.manage().timeouts().implicitlyWait(Duration.ZERO)`.
- **`Thread.sleep` hiç kullanılmadı.**
- Her etkileşimden önce `BasePage` içindeki **`WebDriverWait` (en fazla 10 sn) + `ExpectedConditions`** kullanılır:
  - `visibilityOfElementLocated` — metin okuma ve yazma öncesi,
  - `elementToBeClickable` — tıklama öncesi,
  - `visibilityOfAllElementsLocatedBy` — ürün listeleri,
  - `urlContains("inventory" / "checkout-step-two" / "checkout-complete")` — sayfa geçişleri.
- Açık (explicit) bekleme, öğe hazır olur olmaz devam ettiği için testler hem hızlı hem kararlıdır; sabit süreli beklemenin yarattığı "bazen geçen, bazen kalan" (flaky) testler oluşmaz.

## K2.5 Karşılaşılan Sorunlar

| Sorun | Çözüm |
|-------|-------|
| Feature dosyaları çalışmıyordu (Kısım 1'de) — dosyalar proje kökündeki `features/` klasörüne konmuştu | Cucumber yalnızca classpath'i okur; dosyalar `src/test/resources/features` altına taşındı |
| IntelliJ projeyi Maven projesi olarak tanımadı, kod kırmızıydı | `pom.xml` → *Add as Maven Project* |
| Türkçe karakterler Windows terminalinde bozuk görünüyor (`kullanÄ±cÄ±`) | Yalnızca görüntü sorunu; dosyalar UTF-8 (`project.build.sourceEncoding`), testleri etkilemiyor |
| İlk `mvn test` çalıştırması uzun sürdü | Selenium Manager ilk çalıştırmada chromedriver'ı ve Maven bağımlılıkları indiriyor; sonraki çalıştırmalar ≈1 dk |
| CI ortamında ekran yok | `-Dheadless=true` ile Chrome başsız (headless) çalıştırıldı |

## K2.6 Çalıştırma Sonucu

- Yerel: `mvn test` → **Tests run: 17, Failures: 0, Errors: 0 — BUILD SUCCESS** (≈1 dk).
- GitHub Actions: her push'ta `mvn -B test -Dheadless=true` → **yeşil** ✔ (1 dk 4 sn). Cucumber HTML raporu ve hata ekran görüntüleri artifact olarak yüklenir.
- HTML rapor: `target/cucumber-report/cucumber.html`.

![Cucumber HTML raporu — 17 senaryo geçti](img/cucumber_rapor.png)