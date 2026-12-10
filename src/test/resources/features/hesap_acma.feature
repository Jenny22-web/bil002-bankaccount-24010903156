Feature: Hesap Açma
  Yeni bir müşteri banka hesabı açmak istiyor.

  Scenario: Geçerli bilgilerle hesap açılır
    When "Ali Veli" adına STANDARD türünde 100 TL başlangıç bakiyesiyle hesap açılmaya çalışılır
    Then işlem başarılı olmalı
    And hesabın bakiyesi 100 TL olmalı
    And hesabın durumu ACTIVE olmalı
    And hesap numarası 10 haneli olmalı

  Scenario: Sıfır başlangıç bakiyesi kabul edilir
    When "Ayse" adına PREMIUM türünde 0 TL başlangıç bakiyesiyle hesap açılmaya çalışılır
    Then işlem başarılı olmalı
    And hesabın bakiyesi 0 TL olmalı

  Scenario Outline: Geçersiz bilgilerle hesap açılamaz
    When "<ad>" adına <tur> türünde <bakiye> TL başlangıç bakiyesiyle hesap açılmaya çalışılır
    Then işlem reddedilmiş olmalı

    Examples: Ad ve tür kuralları (R-1.1, R-1.2)
      | ad   | tur      | bakiye |
      |      | STANDARD | 100    |
      | Ayse | GOLD     | 100    |
      | Ayse | standard | 100    |

    @hata
    Examples: Negatif başlangıç bakiyesi (R-1.4)
      | ad   | tur      | bakiye |
      | Ayse | STANDARD | -50    |
      | Ayse | STANDARD | -0.01  |